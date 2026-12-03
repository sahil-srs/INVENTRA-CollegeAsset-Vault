package vault;

/**
 * CO1: Encapsulation and inheritance.
 * Base class for everything the college tracks. Fields are private and reached only through methods.
 */
public class Asset {
    private final String id;
    private Status status;
    private String issue;
    private String barcode = "-";
    private String ram = "-";
    private String processor = "-";
    private String os = "-";
    private String warranty = "-";
    private String department = "-";
    private boolean critical;      // faculty PC, server, projector: always served first
    private int row = -1;          // position on the lab map, -1 = not on the map
    private int col = -1;

    public Asset(String id, Status status, String issue) {
        this.id = id;
        this.status = status;
        this.issue = issue;
    }

    /** Factory: builds the right subclass from the asset type stored in the database. */
    public static Asset create(String type, String id, Status status, String issue) {
        String t = type == null ? "COMPUTER" : type.trim().toUpperCase();
        switch (t) {
            case "LAPTOP":    return new Laptop(id, status, issue);
            case "FURNITURE": return new FurnitureAsset(id, status, issue);
            default:          return new ComputerAsset(id, status, issue);
        }
    }

    /** Value stored in the database. */
    public String typeName() { return "COMPUTER"; }

    /** Text shown to the user. */
    public String displayType() { return "Asset"; }

    /** Polymorphic: subclasses add their own details. */
    public String describe() {
        StringBuilder sb = new StringBuilder();
        line(sb, "Asset ID", id);
        line(sb, "Type", displayType());
        line(sb, "Status", status.label());
        line(sb, "Issue", issue);
        line(sb, "Barcode", barcode);
        line(sb, "Department", department);
        line(sb, "Location", row >= 0 ? "Row " + (row + 1) + ", Bench " + (col + 1) : "Not on lab map");
        if (critical) line(sb, "Priority asset", "Yes (served first)");
        return sb.toString();
    }

    protected static void line(StringBuilder sb, String name, String value) {
        sb.append(String.format("%-17s: %s%n", name, value));
    }

    public String getId() { return id; }
    public Status getStatus() { return status; }
    public String getIssue() { return issue; }
    public String getBarcode() { return barcode; }
    public String getRam() { return ram; }
    public String getProcessor() { return processor; }
    public String getOs() { return os; }
    public String getWarranty() { return warranty; }
    public String getDepartment() { return department; }
    public boolean isCritical() { return critical; }
    public int getRow() { return row; }
    public int getCol() { return col; }

    public void setStatus(Status status) { this.status = status; }
    public void setIssue(String issue) { this.issue = issue; }
    public void setBarcode(String v) { barcode = orDash(v); }
    public void setRam(String v) { ram = orDash(v); }
    public void setProcessor(String v) { processor = orDash(v); }
    public void setOs(String v) { os = orDash(v); }
    public void setWarranty(String v) { warranty = orDash(v); }
    public void setDepartment(String v) { department = orDash(v); }
    public void setCritical(boolean critical) { this.critical = critical; }

    public void setPosition(int row, int col) {
        this.row = row;
        this.col = col;
    }

    private static String orDash(String v) { return v == null || v.trim().isEmpty() ? "-" : v.trim(); }
}

class ComputerAsset extends Asset {
    ComputerAsset(String id, Status status, String issue) { super(id, status, issue); }

    @Override public String typeName() { return "COMPUTER"; }
    @Override public String displayType() { return "Computer"; }

    @Override
    public String describe() {
        StringBuilder sb = new StringBuilder(super.describe());
        line(sb, "RAM", getRam());
        line(sb, "Processor", getProcessor());
        line(sb, "Operating system", getOs());
        line(sb, "Warranty until", getWarranty());
        return sb.toString();
    }
}

class Laptop extends ComputerAsset {
    Laptop(String id, Status status, String issue) { super(id, status, issue); }

    @Override public String typeName() { return "LAPTOP"; }
    @Override public String displayType() { return "Laptop"; }
}

class FurnitureAsset extends Asset {
    FurnitureAsset(String id, Status status, String issue) { super(id, status, issue); }

    @Override public String typeName() { return "FURNITURE"; }
    @Override public String displayType() { return "Furniture"; }
}
