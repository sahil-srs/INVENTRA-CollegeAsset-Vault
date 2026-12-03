package vault;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** One maintenance complaint. Its history is kept even after it is resolved. */
public class Ticket {
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private int id;
    private final String assetId;
    private final FaultType faultType;
    private final String description;
    private final Priority priority;
    private TicketState state = TicketState.PENDING;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime dispatchedAt;
    private LocalDateTime resolvedAt;
    private String technician = "Unassigned";
    private String parts = "None";

    public Ticket(String assetId, FaultType faultType, String description, Priority priority) {
        this.assetId = assetId;
        this.faultType = faultType;
        this.description = description;
        this.priority = priority;
    }

    public int getId() { return id; }
    public String getAssetId() { return assetId; }
    public FaultType getFaultType() { return faultType; }
    public String getDescription() { return description; }
    public Priority getPriority() { return priority; }
    public TicketState getState() { return state; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getDispatchedAt() { return dispatchedAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public String getTechnician() { return technician; }
    public String getParts() { return parts; }

    public void setId(int id) { this.id = id; }
    public void setState(TicketState state) { this.state = state; }
    public void setCreatedAt(LocalDateTime t) { this.createdAt = t; }
    public void setDispatchedAt(LocalDateTime t) { this.dispatchedAt = t; }
    public void setResolvedAt(LocalDateTime t) { this.resolvedAt = t; }
    public void setTechnician(String technician) { this.technician = technician; }
    public void setParts(String parts) { this.parts = parts; }

    public static String format(LocalDateTime t) { return t == null ? "-" : t.format(FULL); }

    public String getDetails() {
        return "Ticket ID   : " + id
                + "\nAsset ID    : " + assetId
                + "\nFault       : " + faultType.label()
                + "\nProblem     : " + description
                + "\nPriority    : " + priority.label()
                + "\nState       : " + state
                + "\nReported    : " + format(createdAt)
                + "\nDispatched  : " + format(dispatchedAt)
                + "\nResolved    : " + format(resolvedAt)
                + "\nTechnician  : " + technician
                + "\nParts used  : " + parts;
    }
}
