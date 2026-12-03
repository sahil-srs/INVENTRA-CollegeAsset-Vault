package vault;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Builds the printable maintenance report for college audits. */
public class ReportBuilder implements PrintableWidget {
    private final MaintenanceEngine engine;

    public ReportBuilder(MaintenanceEngine engine) { this.engine = engine; }

    @Override
    public String printReport() {
        StringBuilder sb = new StringBuilder();
        String bar = "=".repeat(78);

        sb.append(bar).append('\n');
        sb.append("INVENTRA COLLEGEASSET-VAULT - LAB MAINTENANCE REPORT\n");
        sb.append("Generated: ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"))).append('\n');
        sb.append(bar).append("\n\n");

        sb.append("SUMMARY\n");
        sb.append(String.format("  Total assets : %d%n", engine.total()));
        sb.append(String.format("  Working      : %d%n", engine.count(Status.WORKING)));
        sb.append(String.format("  Faulty       : %d%n", engine.count(Status.FAULT)));
        sb.append(String.format("  Inspection   : %d%n%n", engine.count(Status.INSPECTION)));

        sb.append("ASSETS NEEDING ATTENTION\n");
        boolean any = false;
        for (Asset a : engine.assets()) {
            if (a.getStatus() != Status.WORKING) {
                sb.append(String.format("  %-10s %-11s %s%n", a.getId(), a.getStatus().label(), a.getIssue()));
                any = true;
            }
        }
        if (!any) sb.append("  None. All assets are working.\n");

        sb.append("\nPENDING COMPLAINTS (dispatch order)\n");
        List<Ticket> pending = engine.pending();
        if (pending.isEmpty()) sb.append("  None.\n");
        for (Ticket t : pending) {
            sb.append(String.format("  #%-5d %-10s %-9s %-8s %s%n", t.getId(), t.getAssetId(),
                    t.getFaultType().label(), t.getPriority().label(), t.getDescription()));
        }

        sb.append("\nREPAIR HISTORY\n");
        boolean history = false;
        for (Ticket t : engine.allTickets()) {
            if (t.getState() == TicketState.RESOLVED) {
                sb.append(String.format("  #%-5d %-10s fixed by %s on %s%n", t.getId(), t.getAssetId(),
                        t.getTechnician(), Ticket.format(t.getResolvedAt())));
                sb.append(String.format("         problem: %s | parts used: %s%n", t.getDescription(), t.getParts()));
                history = true;
            }
        }
        if (!history) sb.append("  No repairs completed yet.\n");

        sb.append('\n').append(bar).append('\n');
        return sb.toString();
    }
}
