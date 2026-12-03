package vault;

/** Status of a PC or other asset. The numeric codes are shared with the C++ (DS) and OpenGL (CG) modules. */
public enum Status {
    WORKING(0, "Working"),
    FAULT(1, "Faulty"),
    INSPECTION(2, "Inspection");

    private final int code;
    private final String label;

    Status(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() { return code; }
    public String label() { return label; }

    public static Status parse(String text) {
        return valueOf(text.trim().toUpperCase());
    }
}
