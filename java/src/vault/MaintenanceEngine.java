package vault;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The brain of CollegeAsset-Vault. It uses the data structures from the DS subject:
 * linked list (history), circular queue (dispatch), stack (undo), QuickSort and linear search.
 * Every change is saved through the Store and the lab status file for the 3D module is refreshed.
 */
public class MaintenanceEngine {
    public static final int ROWS = 3;
    public static final int COLS = 4;
    private static final int QUEUE_CAPACITY = 500;
    private static final int UNDO_LIMIT = 100;

    private final Store store;
    private final Path statusFile;
    private final Map<String, Asset> assets = new TreeMap<>();
    private final DispatchQueue queue = new DispatchQueue(QUEUE_CAPACITY);
    private final UndoStack undo = new UndoStack(UNDO_LIMIT);
    private TicketList tickets = new TicketList();

    public MaintenanceEngine(Store store, Path statusFile) {
        this.store = store;
        this.statusFile = statusFile;
    }

    // ---------------------------------------------------------------- loading

    /** Reads everything from the store. The undo history is cleared. */
    public void load() throws VaultException {
        List<Asset> loadedAssets = store.loadAssets();
        List<Ticket> loadedTickets = store.loadTickets();

        assets.clear();
        for (Asset a : loadedAssets) assets.put(a.getId().toUpperCase(), a);

        tickets = new TicketList();
        for (Ticket t : loadedTickets) tickets.add(t);

        undo.clear();
        rebuildQueue();
        exportStatus();
    }

    public String storeName() { return store.name(); }

    // ---------------------------------------------------------------- queries

    public Collection<Asset> assets() { return Collections.unmodifiableCollection(assets.values()); }

    public List<Ticket> allTickets() {
        List<Ticket> list = new ArrayList<>();
        for (Ticket t : tickets) list.add(t);
        return list;
    }

    /** Pending tickets, highest priority first (QuickSort). */
    public List<Ticket> pending() {
        List<Ticket> list = new ArrayList<>();
        for (Ticket t : tickets) {
            if (t.getState() == TicketState.PENDING) list.add(t);
        }
        Ticket[] array = list.toArray(new Ticket[0]);
        Sorter.quickSort(array, 0, array.length - 1);

        List<Ticket> sorted = new ArrayList<>();
        Collections.addAll(sorted, array);
        return sorted;
    }

    /** Linear search by asset id or by barcode. Returns null when not found. */
    public Asset findAsset(String key) {
        if (key == null || key.trim().isEmpty()) return null;
        String k = key.trim();

        Asset byId = assets.get(k.toUpperCase());
        if (byId != null) return byId;

        for (Asset a : assets.values()) {
            if (a.getBarcode().equalsIgnoreCase(k)) return a;
        }
        return null;
    }

    /** Linear search in the linked list. Returns null when not found. */
    public Ticket findTicket(int id) { return tickets.find(id); }

    public int count(Status status) {
        int n = 0;
        for (Asset a : assets.values()) {
            if (a.getStatus() == status) n++;
        }
        return n;
    }

    public int total() { return assets.size(); }

    public Priority defaultPriorityFor(Asset asset) {
        return asset.isCritical() ? Priority.HIGH : Priority.MEDIUM;
    }

    // ---------------------------------------------------------------- asset management

    public void addAsset(String type, String id, Status status, String issue) throws VaultException {
        String cleanId = id == null ? "" : id.trim().toUpperCase();
        if (!cleanId.matches("[A-Z0-9-]{2,20}")) {
            throw new VaultException("Asset ID must be 2-20 letters, digits or '-'. Example: PC-13");
        }
        if (assets.containsKey(cleanId)) {
            throw new VaultException("Asset " + cleanId + " already exists.");
        }

        String cleanIssue = cleanIssue(issue);
        if (status == Status.FAULT && "None".equals(cleanIssue)) {
            throw new VaultException("Enter the fault details.");
        }

        Asset asset = Asset.create(type, cleanId, status, status == Status.WORKING ? "None" : cleanIssue);
        asset.setBarcode("BC-" + cleanId);
        store.insertAsset(asset);
        assets.put(cleanId, asset);
        exportStatus();
    }

    public void deleteAsset(String id) throws VaultException {
        Asset a = requireAsset(id);
        for (Ticket t : tickets) {
            if (t.getAssetId().equals(a.getId())) {
                throw new VaultException(a.getId() + " has repair history, so it cannot be deleted.");
            }
        }
        store.deleteAsset(a.getId());
        assets.remove(a.getId().toUpperCase());
        exportStatus();
    }

    /** Manual status change (can be undone). */
    public void updateStatus(String id, Status status, String issue) throws VaultException {
        Asset a = requireAsset(id);
        String cleanIssue = status == Status.WORKING ? "None" : cleanIssue(issue);

        if (status == Status.FAULT && "None".equals(cleanIssue)) {
            throw new VaultException("Enter the fault details.");
        }
        if (a.getStatus() == status && a.getIssue().equals(cleanIssue)) {
            throw new VaultException("Nothing to change: status and note are already the same.");
        }

        UndoStack.Action action = new UndoStack.Action("Status change of " + a.getId(), a);
        a.setStatus(status);
        a.setIssue(cleanIssue);
        store.updateAsset(a);
        undo.push(action);
        exportStatus();
    }

    // ---------------------------------------------------------------- complaints

    public Ticket reportFault(String assetId, FaultType type, String description, Priority priority) throws VaultException {
        Asset a = requireAsset(assetId);

        for (Ticket t : tickets) {
            if (t.getAssetId().equals(a.getId()) && t.getFaultType() == type && t.getState().isOpen()) {
                throw new VaultException("A " + type.label() + " fault is already open for " + a.getId()
                        + " (ticket " + t.getId() + ").");
            }
        }

        String text = (description == null || description.trim().isEmpty())
                ? type.label() + " fault" : description.trim();

        UndoStack.Action action = new UndoStack.Action("Fault report on " + a.getId(), a);
        Ticket ticket = new Ticket(a.getId(), type, text, priority);
        ticket.setId(store.insertTicket(ticket));
        tickets.add(ticket);

        action.ticket = ticket;
        action.ticketCreated = true;
        undo.push(action);

        syncAsset(a);
        finishChange();
        return ticket;
    }

    /** Takes the most urgent pending ticket from the queue and sends a technician. */
    public Ticket dispatchNext(String technician) throws VaultException {
        while (!queue.isEmpty()) {
            Ticket t = tickets.find(queue.dequeue());
            if (t == null || t.getState() != TicketState.PENDING) continue;

            Asset a = requireAsset(t.getAssetId());
            UndoStack.Action action = new UndoStack.Action("Dispatch of ticket " + t.getId(), a);
            action.remember(t);

            t.setState(TicketState.DISPATCHED);
            t.setDispatchedAt(LocalDateTime.now());
            t.setTechnician(orDefault(technician, "Unassigned"));
            store.updateTicket(t);
            undo.push(action);

            syncAsset(a);
            finishChange();
            return t;
        }
        throw new VaultException("No pending complaints in the queue.");
    }

    /** Resolves a ticket. The repair history is kept. */
    public void resolve(int ticketId, String technician, String parts) throws VaultException {
        Ticket t = tickets.find(ticketId);
        if (t == null) throw new VaultException("Ticket " + ticketId + " not found.");
        if (!t.getState().isOpen()) {
            throw new VaultException("Ticket " + ticketId + " is already " + t.getState().toString().toLowerCase() + ".");
        }

        Asset a = requireAsset(t.getAssetId());
        UndoStack.Action action = new UndoStack.Action("Resolve of ticket " + t.getId(), a);
        action.remember(t);

        t.setState(TicketState.RESOLVED);
        t.setResolvedAt(LocalDateTime.now());
        if (technician != null && !technician.trim().isEmpty()) t.setTechnician(technician.trim());
        t.setParts(orDefault(parts, "None"));
        store.updateTicket(t);
        undo.push(action);

        syncAsset(a);
        finishChange();
    }

    /** Undoes the last change, whatever it was. Returns a message for the status bar. */
    public String undo() throws VaultException {
        UndoStack.Action action = undo.pop();
        if (action == null) throw new VaultException("No action available to undo.");

        Asset a = requireAsset(action.assetId);

        if (action.ticket != null) {
            Ticket t = action.ticket;
            if (action.ticketCreated) {
                t.setState(TicketState.CANCELLED);
            } else {
                t.setState(action.oldState);
                t.setDispatchedAt(action.oldDispatchedAt);
                t.setResolvedAt(action.oldResolvedAt);
                t.setTechnician(action.oldTechnician);
                t.setParts(action.oldParts);
            }
            store.updateTicket(t);
        }

        a.setStatus(action.oldStatus);
        a.setIssue(action.oldIssue);
        store.updateAsset(a);

        finishChange();
        return "Undone: " + action.label + ".";
    }

    // ---------------------------------------------------------------- helpers

    private Asset requireAsset(String id) throws VaultException {
        Asset a = findAsset(id);
        if (a == null) throw new VaultException("Asset '" + id + "' not found.");
        return a;
    }

    private static String cleanIssue(String issue) {
        return issue == null || issue.trim().isEmpty() ? "None" : issue.trim();
    }

    private static String orDefault(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    /** The asset status always follows its open tickets: pending = fault, dispatched = inspection. */
    private void syncAsset(Asset a) throws VaultException {
        Ticket pending = null;
        Ticket dispatched = null;

        for (Ticket t : tickets) {
            if (!t.getAssetId().equals(a.getId())) continue;
            if (t.getState() == TicketState.PENDING && (pending == null || Sorter.compare(t, pending) < 0)) pending = t;
            if (t.getState() == TicketState.DISPATCHED && (dispatched == null || Sorter.compare(t, dispatched) < 0)) dispatched = t;
        }

        if (pending != null) {
            a.setStatus(Status.FAULT);
            a.setIssue(pending.getDescription());
        } else if (dispatched != null) {
            a.setStatus(Status.INSPECTION);
            a.setIssue(dispatched.getDescription() + " [under inspection]");
        } else {
            a.setStatus(Status.WORKING);
            a.setIssue("None");
        }
        store.updateAsset(a);
    }

    private void finishChange() {
        rebuildQueue();
        exportStatus();
    }

    /** The dispatch queue always holds the pending tickets in priority order. */
    private void rebuildQueue() {
        queue.clear();
        for (Ticket t : pending()) queue.enqueue(t.getId());
    }

    /** Writes lab_status.csv, which the 3D (OpenGL) module reads. */
    public void exportStatus() {
        if (statusFile == null) return;

        StringBuilder sb = new StringBuilder("# pcNumber,statusCode(0=Working 1=Faulty 2=Inspection),assetId\n");
        for (Asset a : assets.values()) {
            if (a.getRow() >= 0) {
                sb.append(a.getRow() * COLS + a.getCol() + 1).append(',')
                  .append(a.getStatus().code()).append(',')
                  .append(a.getId()).append('\n');
            }
        }

        try {
            Path dir = statusFile.toAbsolutePath().getParent();
            Files.createDirectories(dir);
            Path temp = dir.resolve(statusFile.getFileName() + ".tmp");
            Files.write(temp, sb.toString().getBytes(StandardCharsets.UTF_8));
            Files.move(temp, statusFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("Could not write " + statusFile + ": " + e.getMessage());
        }
    }
}
