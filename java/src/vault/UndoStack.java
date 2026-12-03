package vault;

import java.time.LocalDateTime;

/** CO3: stack that remembers every change so the last one can be undone. */
public class UndoStack {

    /** Snapshot of what was changed, taken before the change. */
    public static class Action {
        final String label;
        final String assetId;
        final Status oldStatus;
        final String oldIssue;
        Ticket ticket;               // ticket touched by this action (may be null)
        boolean ticketCreated;       // true when the action created the ticket
        TicketState oldState;
        LocalDateTime oldDispatchedAt;
        LocalDateTime oldResolvedAt;
        String oldTechnician;
        String oldParts;

        Action(String label, Asset asset) {
            this.label = label;
            this.assetId = asset.getId();
            this.oldStatus = asset.getStatus();
            this.oldIssue = asset.getIssue();
        }

        void remember(Ticket t) {
            ticket = t;
            oldState = t.getState();
            oldDispatchedAt = t.getDispatchedAt();
            oldResolvedAt = t.getResolvedAt();
            oldTechnician = t.getTechnician();
            oldParts = t.getParts();
        }
    }

    private final Action[] items;
    private int top = -1;

    public UndoStack(int capacity) { items = new Action[capacity]; }

    /** When full, the oldest action is dropped so new changes are never blocked. */
    public void push(Action a) {
        if (top == items.length - 1) {
            System.arraycopy(items, 1, items, 0, items.length - 1);
            top--;
        }
        items[++top] = a;
    }

    public Action pop() { return top < 0 ? null : items[top--]; }
    public boolean isEmpty() { return top < 0; }
    public void clear() { top = -1; }
}
