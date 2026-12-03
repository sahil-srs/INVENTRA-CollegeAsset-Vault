package vault;

/** Fault categories. Codes 1-4 are the same fault codes used by the COA (assembly) module. */
public enum FaultType {
    MOUSE(1, "Mouse"),
    KEYBOARD(2, "Keyboard"),
    DISPLAY(3, "Display"),
    NETWORK(4, "Network"),
    OTHER(5, "Other");

    private final int code;
    private final String label;

    FaultType(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() { return code; }
    public String label() { return label; }

    @Override
    public String toString() { return label; }
}
