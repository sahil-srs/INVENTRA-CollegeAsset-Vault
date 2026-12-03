package vault;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Sample data. The same data is inserted by database/schema.sql. */
final class SeedData {
    private SeedData() { }

    static List<Asset> assets() {
        List<Asset> list = new ArrayList<>();

        // 12 lab PCs on a 3 x 4 floor map. PC-03 and PC-09 faulty, PC-08 under inspection.
        for (int i = 1; i <= 12; i++) {
            String id = String.format("PC-%02d", i);
            Status status = (i == 3 || i == 9) ? Status.FAULT : (i == 8 ? Status.INSPECTION : Status.WORKING);
            String issue = i == 3 ? "Mouse not working"
                         : i == 9 ? "Display flickering"
                         : i == 8 ? "Keyboard keys not responding [under inspection]" : "None";

            Asset pc = Asset.create("COMPUTER", id, status, issue);
            pc.setBarcode(String.format("BC-%04d", 1000 + i));
            pc.setRam("16 GB");
            pc.setProcessor("Intel Core i5-12400");
            pc.setOs("Windows 11");
            pc.setWarranty("2028-06-30");
            pc.setDepartment("Computer Engineering");
            pc.setPosition((i - 1) / MaintenanceEngine.COLS, (i - 1) % MaintenanceEngine.COLS);
            list.add(pc);
        }

        Asset faculty = Asset.create("COMPUTER", "FAC-PC-01", Status.WORKING, "None");
        faculty.setBarcode("BC-2001");
        faculty.setRam("32 GB");
        faculty.setProcessor("Intel Core i7-12700");
        faculty.setOs("Windows 11");
        faculty.setWarranty("2029-03-31");
        faculty.setDepartment("Computer Engineering");
        faculty.setCritical(true);
        list.add(faculty);

        Asset server = Asset.create("COMPUTER", "SRV-01", Status.WORKING, "None");
        server.setBarcode("BC-2002");
        server.setRam("64 GB");
        server.setProcessor("Intel Xeon Silver 4310");
        server.setOs("Ubuntu Server 22.04");
        server.setWarranty("2029-12-31");
        server.setDepartment("Computer Engineering");
        server.setCritical(true);
        list.add(server);

        Asset laptop = Asset.create("LAPTOP", "LAP-01", Status.WORKING, "None");
        laptop.setBarcode("BC-3001");
        laptop.setRam("8 GB");
        laptop.setProcessor("AMD Ryzen 5 5500U");
        laptop.setOs("Windows 11");
        laptop.setWarranty("2027-08-15");
        laptop.setDepartment("Computer Engineering");
        list.add(laptop);

        Asset table = Asset.create("FURNITURE", "TBL-01", Status.WORKING, "None");
        table.setBarcode("BC-4001");
        table.setDepartment("Computer Engineering");
        list.add(table);

        return list;
    }

    static List<Ticket> tickets() {
        List<Ticket> list = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        Ticket a = new Ticket("PC-03", FaultType.MOUSE, "Mouse not working", Priority.MEDIUM);
        a.setId(1001);
        a.setCreatedAt(now.minusHours(5));
        list.add(a);

        Ticket b = new Ticket("PC-08", FaultType.KEYBOARD, "Keyboard keys not responding", Priority.MEDIUM);
        b.setId(1002);
        b.setCreatedAt(now.minusHours(4));
        b.setState(TicketState.DISPATCHED);
        b.setDispatchedAt(now.minusHours(1));
        b.setTechnician("Lab Technician");
        list.add(b);

        Ticket c = new Ticket("PC-09", FaultType.DISPLAY, "Display flickering", Priority.HIGH);
        c.setId(1003);
        c.setCreatedAt(now.minusHours(2));
        list.add(c);

        return list;
    }
}
