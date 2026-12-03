package vault;

/** Complaint priority. A smaller code means it is served first. */
public enum Priority {
    HIGH(1, "High"),
    MEDIUM(2, "Medium"),
    LOW(3, "Low");

    private final int code;
    private final String label;

    Priority(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() { return code; }
    public String label() { return label; }

    public static Priority fromCode(int code) {
        for (Priority p : values()) if (p.code == code) return p;
        throw new IllegalArgumentException("Unknown priority " + code);
    }

    @Override
    public String toString() { return label; }
}
