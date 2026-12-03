package vault;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/** CO3: Java Swing dashboard. The main screen of CollegeAsset-Vault. */
public class Dashboard extends JFrame {
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("dd MMM HH:mm");

    private interface Task { void run() throws VaultException; }

    private final MaintenanceEngine engine;
    private final ModuleLauncher launcher;
    private final List<DashboardWidget> widgets = new ArrayList<>();

    private final JLabel totalLabel = stat(new Color(220, 230, 245));
    private final JLabel workingLabel = stat(new Color(190, 240, 200));
    private final JLabel faultLabel = stat(new Color(255, 190, 190));
    private final JLabel inspectionLabel = stat(new Color(255, 225, 170));
    private final JLabel statusBar = new JLabel(" ");

    // lab map tab
    private final LabMapPanel mapPanel;
    private final JTextArea mapDetails = new JTextArea(11, 26);
    private final JTextField descField = new JTextField();
    private final JComboBox<Priority> priorityBox = new JComboBox<>(Priority.values());

    // tickets tab
    private final DefaultTableModel ticketModel = readOnlyModel("Ticket", "Asset", "Fault", "Priority", "State", "Technician", "Reported", "Parts used");
    private final JTable ticketTable = new JTable(ticketModel);
    private final JComboBox<String> ticketView = new JComboBox<>(new String[]{"Pending queue (priority order)", "All tickets (history)"});
    private final JTextField ticketSearch = new JTextField(8);
    private String lastTechnician = "";

    // assets tab
    private final DefaultTableModel assetModel = readOnlyModel("Asset ID", "Type", "Status", "Issue");
    private final JTable assetTable = new JTable(assetModel);
    private final JTextField idField = new JTextField();
    private final JTextField issueField = new JTextField();
    private final JTextField assetSearch = new JTextField();
    private final JComboBox<String> typeBox = new JComboBox<>(new String[]{"COMPUTER", "LAPTOP", "FURNITURE"});
    private final JComboBox<Status> statusBox = new JComboBox<>(Status.values());
    private final JTextArea assetInfo = new JTextArea(8, 30);
    private boolean faultyOnly;

    public Dashboard(MaintenanceEngine engine, ModuleLauncher launcher) {
        this.engine = engine;
        this.launcher = launcher;
        this.mapPanel = new LabMapPanel(engine);

        setTitle("INVENTRA CollegeAsset-Vault - Smart IT Infrastructure & Maintenance Dispatch");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 720);
        setMinimumSize(new Dimension(950, 620));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(6, 6));

        add(buildHeader(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Lab Map & Report Fault", buildMapTab());
        tabs.addTab("Tickets & Dispatch", buildTicketTab());
        tabs.addTab("Assets", buildAssetTab());
        add(tabs, BorderLayout.CENTER);

        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 12, 6, 12));
        add(statusBar, BorderLayout.SOUTH);

        widgets.add(mapPanel);
        refreshAll();
        status("Ready. Data source: " + engine.storeName() + ".");
    }

    // ------------------------------------------------------------------ layout

    private JPanel buildHeader() {
        JLabel heading = new JLabel("INVENTRA | COLLEGEASSET-VAULT", JLabel.CENTER);
        heading.setFont(new Font("SansSerif", Font.BOLD, 24));
        heading.setOpaque(true);
        heading.setBackground(new Color(25, 45, 80));
        heading.setForeground(Color.WHITE);
        heading.setBorder(BorderFactory.createEmptyBorder(14, 5, 14, 5));

        JPanel stats = new JPanel(new GridLayout(1, 4, 8, 8));
        stats.add(totalLabel);
        stats.add(workingLabel);
        stats.add(faultLabel);
        stats.add(inspectionLabel);

        JPanel tools = new JPanel(new GridLayout(1, 5, 8, 8));
        tools.add(button("Open 3D Lab (CG)", () -> perform(launcher::open3DLab)));
        tools.add(button("COA Module", () -> perform(launcher::openCoaModule)));
        tools.add(button("DS Console", () -> perform(launcher::openDsConsole)));
        tools.add(button("Print Report", this::showReport));
        tools.add(button("Reload Data", () -> perform(() -> {
            engine.load();
            refreshAll();
            status("Data reloaded from " + engine.storeName() + ". Undo history cleared.");
        })));

        JPanel below = new JPanel(new BorderLayout(6, 6));
        below.setBorder(BorderFactory.createEmptyBorder(8, 12, 0, 12));
        below.add(stats, BorderLayout.NORTH);
        below.add(tools, BorderLayout.SOUTH);

        JPanel header = new JPanel(new BorderLayout());
        header.add(heading, BorderLayout.NORTH);
        header.add(below, BorderLayout.CENTER);
        return header;
    }

    private JPanel buildMapTab() {
        mapDetails.setEditable(false);
        mapDetails.setFont(new Font("Monospaced", Font.PLAIN, 12));
        mapDetails.setText("Click a bench on the map.");

        JPanel report = new JPanel(new GridLayout(2, 3, 6, 6));
        for (FaultType ft : FaultType.values()) {
            report.add(button(ft.label(), () -> reportFault(ft)));
        }

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createTitledBorder("Report a fault in one click"));
        form.add(new JLabel("1. Click a bench on the map"));
        form.add(Box.createVerticalStrut(6));
        form.add(new JLabel("2. Details (optional)"));
        form.add(descField);
        form.add(Box.createVerticalStrut(6));
        form.add(new JLabel("Priority"));
        form.add(priorityBox);
        form.add(Box.createVerticalStrut(6));
        form.add(new JLabel("3. Choose the problem"));
        form.add(report);

        StatusChartPanel chart = new StatusChartPanel(engine);
        widgets.add(chart);

        JPanel side = new JPanel(new BorderLayout(6, 6));
        side.setPreferredSize(new Dimension(330, 100));
        side.add(new JScrollPane(mapDetails), BorderLayout.NORTH);
        side.add(form, BorderLayout.CENTER);
        side.add(chart, BorderLayout.SOUTH);

        mapPanel.setSelectionListener(this::onMapSelect);

        JPanel tab = new JPanel(new BorderLayout(8, 8));
        tab.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        tab.add(mapPanel, BorderLayout.CENTER);
        tab.add(side, BorderLayout.EAST);
        return tab;
    }

    private JPanel buildTicketTab() {
        ticketTable.setRowHeight(26);
        ticketTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ticketView.addActionListener(e -> refreshTickets());

        JPanel top = new JPanel(new BorderLayout(6, 6));
        top.add(ticketView, BorderLayout.WEST);
        JPanel search = new JPanel(new BorderLayout(6, 6));
        search.add(new JLabel("Ticket ID:"), BorderLayout.WEST);
        search.add(ticketSearch, BorderLayout.CENTER);
        search.add(button("Search", () -> perform(this::searchTicket)), BorderLayout.EAST);
        top.add(search, BorderLayout.EAST);

        JPanel buttons = new JPanel(new GridLayout(1, 3, 8, 8));
        buttons.add(button("Dispatch Next (highest priority)", () -> perform(this::dispatchNext)));
        buttons.add(button("Resolve Selected Ticket", () -> perform(this::resolveSelected)));
        buttons.add(button("Undo Last Change", () -> perform(() -> {
            status(engine.undo());
            refreshAll();
        })));

        JPanel tab = new JPanel(new BorderLayout(8, 8));
        tab.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        tab.add(top, BorderLayout.NORTH);
        tab.add(new JScrollPane(ticketTable), BorderLayout.CENTER);
        tab.add(buttons, BorderLayout.SOUTH);
        return tab;
    }

    private JPanel buildAssetTab() {
        assetTable.setRowHeight(26);
        assetTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        assetTable.getSelectionModel().addListSelectionListener(e -> {
            int row = assetTable.getSelectedRow();
            if (e.getValueIsAdjusting() || row < 0) return;
            Asset a = engine.findAsset(assetModel.getValueAt(assetTable.convertRowIndexToModel(row), 0).toString());
            if (a == null) return;
            idField.setText(a.getId());
            statusBox.setSelectedItem(a.getStatus());
            issueField.setText("None".equals(a.getIssue()) ? "" : a.getIssue());
            typeBox.setSelectedItem(a.typeName());
            assetInfo.setText(a.describe());
        });

        assetInfo.setEditable(false);
        assetInfo.setFont(new Font("Monospaced", Font.PLAIN, 12));

        JPanel form = new JPanel(new GridLayout(4, 2, 6, 6));
        form.setBorder(BorderFactory.createTitledBorder("Asset Management"));
        form.add(new JLabel("Asset ID"));
        form.add(idField);
        form.add(new JLabel("Type (for new assets)"));
        form.add(typeBox);
        form.add(new JLabel("Status"));
        form.add(statusBox);
        form.add(new JLabel("Issue / note"));
        form.add(issueField);

        JPanel buttons = new JPanel(new GridLayout(2, 3, 6, 6));
        buttons.add(button("Add Asset", () -> perform(() -> {
            engine.addAsset((String) typeBox.getSelectedItem(), idField.getText(), (Status) statusBox.getSelectedItem(), issueField.getText());
            status("Asset " + idField.getText().trim().toUpperCase() + " added.");
            clearForm();
            refreshAll();
        })));
        buttons.add(button("Update Status", () -> perform(() -> {
            engine.updateStatus(idField.getText(), (Status) statusBox.getSelectedItem(), issueField.getText());
            status("Status of " + idField.getText().trim().toUpperCase() + " updated.");
            refreshAll();
        })));
        buttons.add(button("Delete Asset", () -> perform(this::deleteAsset)));
        buttons.add(button("Show Faulty Only", () -> { faultyOnly = true; refreshAssets(); }));
        buttons.add(button("Show All", () -> { faultyOnly = false; refreshAssets(); }));
        buttons.add(button("Clear Form", this::clearForm));

        JPanel lookup = new JPanel(new BorderLayout(6, 6));
        lookup.setBorder(BorderFactory.createTitledBorder("Quick lookup by Asset ID or barcode"));
        lookup.add(assetSearch, BorderLayout.CENTER);
        lookup.add(button("Lookup", () -> perform(this::lookupAsset)), BorderLayout.EAST);

        JPanel right = new JPanel(new BorderLayout(6, 6));
        right.setPreferredSize(new Dimension(390, 100));
        right.add(lookup, BorderLayout.NORTH);
        right.add(new JScrollPane(assetInfo), BorderLayout.CENTER);
        JPanel lower = new JPanel(new BorderLayout(6, 6));
        lower.add(form, BorderLayout.CENTER);
        lower.add(buttons, BorderLayout.SOUTH);
        right.add(lower, BorderLayout.SOUTH);

        JPanel tab = new JPanel(new BorderLayout(8, 8));
        tab.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        tab.add(new JScrollPane(assetTable), BorderLayout.CENTER);
        tab.add(right, BorderLayout.EAST);
        return tab;
    }

    // ------------------------------------------------------------------ actions

    private void onMapSelect(String id) {
        Asset a = engine.findAsset(id);
        if (a == null) return;
        mapDetails.setText(a.describe());
        mapDetails.setCaretPosition(0);
        priorityBox.setSelectedItem(engine.defaultPriorityFor(a));
    }

    private void reportFault(FaultType type) {
        String id = mapPanel.getSelectedId();
        if (id == null) {
            JOptionPane.showMessageDialog(this, "Click a bench on the map first.", "CollegeAsset-Vault", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        perform(() -> {
            Ticket t = engine.reportFault(id, type, descField.getText(), (Priority) priorityBox.getSelectedItem());
            descField.setText("");
            status("Ticket " + t.getId() + " created for " + id + ". The bench is now marked Faulty.");
            refreshAll();
            onMapSelect(id);
        });
    }

    private void dispatchNext() throws VaultException {
        String tech = JOptionPane.showInputDialog(this, "Technician name (optional):", lastTechnician);
        if (tech == null) return;
        lastTechnician = tech.trim();

        Ticket t = engine.dispatchNext(tech);
        status("Ticket " + t.getId() + " (" + t.getPriority().label() + " priority) dispatched for " + t.getAssetId() + ".");
        refreshAll();
    }

    private void resolveSelected() throws VaultException {
        int row = ticketTable.getSelectedRow();
        if (row < 0) throw new VaultException("Select a ticket in the table first.");
        int id = Integer.parseInt(ticketModel.getValueAt(ticketTable.convertRowIndexToModel(row), 0).toString());

        JTextField tech = new JTextField(lastTechnician);
        JTextField parts = new JTextField();
        Object[] form = {"Technician who fixed it:", tech, "Parts replaced (leave empty if none):", parts};
        if (JOptionPane.showConfirmDialog(this, form, "Resolve ticket " + id, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;

        lastTechnician = tech.getText().trim();
        engine.resolve(id, tech.getText(), parts.getText());
        status("Ticket " + id + " resolved. Repair history kept.");
        refreshAll();
    }

    private void searchTicket() throws VaultException {
        int id;
        try {
            id = Integer.parseInt(ticketSearch.getText().trim());
        } catch (NumberFormatException e) {
            throw new VaultException("Enter a numeric ticket ID, for example 1001.");
        }
        Ticket t = engine.findTicket(id);
        if (t == null) throw new VaultException("Ticket " + id + " not found.");

        JTextArea area = new JTextArea(t.getDetails());
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, area, "Ticket " + id, JOptionPane.INFORMATION_MESSAGE);
    }

    private void deleteAsset() throws VaultException {
        String id = idField.getText().trim().toUpperCase();
        if (id.isEmpty()) throw new VaultException("Select an asset or enter its ID.");
        if (JOptionPane.showConfirmDialog(this, "Delete asset " + id + "?", "Confirm delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        engine.deleteAsset(id);
        status("Asset " + id + " deleted.");
        clearForm();
        refreshAll();
    }

    private void lookupAsset() throws VaultException {
        String key = assetSearch.getText().trim();
        if (key.isEmpty()) throw new VaultException("Enter an Asset ID or barcode.");
        Asset a = engine.findAsset(key);
        if (a == null) throw new VaultException("No asset found for '" + key + "'.");

        faultyOnly = false;
        refreshAssets();
        for (int r = 0; r < assetModel.getRowCount(); r++) {
            if (assetModel.getValueAt(r, 0).equals(a.getId())) {
                assetTable.setRowSelectionInterval(r, r);
                break;
            }
        }
        assetInfo.setText(a.describe());
    }

    private void clearForm() {
        idField.setText("");
        issueField.setText("");
        assetSearch.setText("");
        statusBox.setSelectedIndex(0);
        assetTable.clearSelection();
    }

    private void showReport() {
        JTextArea area = new JTextArea(new ReportBuilder(engine).printReport(), 28, 82);
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));

        JDialog dialog = new JDialog(this, "Maintenance Report", true);
        JPanel buttons = new JPanel(new GridLayout(1, 3, 8, 8));
        buttons.add(button("Print", () -> {
            try {
                area.print();
            } catch (java.awt.print.PrinterException e) {
                JOptionPane.showMessageDialog(dialog, "Printing failed: " + e.getMessage());
            }
        }));
        buttons.add(button("Save as text file", () -> {
            try {
                File dir = new File("reports");
                Files.createDirectories(dir.toPath());
                File out = new File(dir, "report-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".txt");
                Files.write(out.toPath(), area.getText().getBytes(StandardCharsets.UTF_8));
                status("Report saved: " + out.getPath());
                dialog.dispose();
            } catch (IOException e) {
                JOptionPane.showMessageDialog(dialog, "Could not save: " + e.getMessage());
            }
        }));
        buttons.add(button("Close", dialog::dispose));

        dialog.setLayout(new BorderLayout(8, 8));
        dialog.add(new JScrollPane(area), BorderLayout.CENTER);
        dialog.add(buttons, BorderLayout.SOUTH);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // ------------------------------------------------------------------ refresh

    private void refreshAll() {
        totalLabel.setText("TOTAL: " + engine.total());
        workingLabel.setText("WORKING: " + engine.count(Status.WORKING));
        faultLabel.setText("FAULTY: " + engine.count(Status.FAULT));
        inspectionLabel.setText("INSPECTION: " + engine.count(Status.INSPECTION));

        refreshTickets();
        refreshAssets();
        for (DashboardWidget w : widgets) w.render();   // CO2: polymorphism
    }

    private void refreshTickets() {
        ticketModel.setRowCount(0);
        List<Ticket> rows = ticketView.getSelectedIndex() == 0 ? engine.pending() : engine.allTickets();
        for (Ticket t : rows) {
            ticketModel.addRow(new Object[]{t.getId(), t.getAssetId(), t.getFaultType().label(), t.getPriority().label(),
                    t.getState(), t.getTechnician(), t.getCreatedAt().format(SHORT), t.getParts()});
        }
    }

    private void refreshAssets() {
        assetModel.setRowCount(0);
        for (Asset a : engine.assets()) {
            if (faultyOnly && a.getStatus() != Status.FAULT) continue;
            assetModel.addRow(new Object[]{a.getId(), a.displayType(), a.getStatus().label(), a.getIssue()});
        }
    }

    // ------------------------------------------------------------------ helpers

    private void perform(Task task) {
        try {
            task.run();
        } catch (VaultException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "CollegeAsset-Vault", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void status(String text) { statusBar.setText(text); }

    private static JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    private static JLabel stat(Color color) {
        JLabel label = new JLabel("", JLabel.CENTER);
        label.setOpaque(true);
        label.setBackground(color);
        label.setFont(new Font("SansSerif", Font.BOLD, 14));
        label.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 4));
        return label;
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int col) { return false; }
        };
    }
}
