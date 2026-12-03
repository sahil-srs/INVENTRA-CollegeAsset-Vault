package vault;

/** Life cycle of a maintenance ticket. */
public enum TicketState {
    PENDING("Pending"),
    DISPATCHED("Dispatched"),
    RESOLVED("Resolved"),
    CANCELLED("Cancelled");

    private final String label;

    TicketState(String label) { this.label = label; }

    public boolean isOpen() { return this == PENDING || this == DISPATCHED; }

    @Override
    public String toString() { return label; }
}
