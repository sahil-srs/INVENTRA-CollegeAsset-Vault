package vault;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Saves assets and tickets in PostgreSQL (tables vault_assets and vault_tickets). */
public class PostgresStore implements Store {
    private final Config config;

    public PostgresStore(Config config) { this.config = config; }

    @Override public String name() { return "PostgreSQL"; }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(config.url, config.user, config.password);
    }

    public void testConnection() throws VaultException {
        try (Connection c = connect(); Statement st = c.createStatement()) {
            st.execute("SELECT 1 FROM vault_assets LIMIT 1");
        } catch (SQLException e) {
            throw fail("Database check", e);
        }
    }

    private VaultException fail(String action, SQLException e) {
        String state = e.getSQLState();
        if ("42P01".equals(state)) {
            return new VaultException("The tables were not found. Run database/schema.sql first.", e);
        }
        if ("23505".equals(state)) {
            return new VaultException("This record already exists in the database.", e);
        }
        return new VaultException(action + " failed: " + e.getMessage(), e);
    }

    private static String nz(String s) { return s == null ? "" : s; }

    private static String dash(String s) { return "-".equals(s) ? null : s; }

    @Override
    public List<Asset> loadAssets() throws VaultException {
        String sql = "SELECT asset_id, asset_type, status, issue, barcode, ram, processor, os, "
                + "warranty_until, department, critical, grid_row, grid_col FROM vault_assets ORDER BY asset_id";
        List<Asset> list = new ArrayList<>();

        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Asset a = Asset.create(rs.getString("asset_type"), rs.getString("asset_id"),
                        Status.parse(rs.getString("status")), nz(rs.getString("issue")));
                a.setBarcode(rs.getString("barcode"));
                a.setRam(rs.getString("ram"));
                a.setProcessor(rs.getString("processor"));
                a.setOs(rs.getString("os"));
                java.sql.Date w = rs.getDate("warranty_until");
                a.setWarranty(w == null ? null : w.toString());
                a.setDepartment(rs.getString("department"));
                a.setCritical(rs.getBoolean("critical"));

                int row = rs.getInt("grid_row");
                boolean noRow = rs.wasNull();
                int col = rs.getInt("grid_col");
                boolean noCol = rs.wasNull();
                if (!noRow && !noCol) a.setPosition(row, col);

                list.add(a);
            }
        } catch (SQLException e) {
            throw fail("Loading assets", e);
        }
        return list;
    }

    @Override
    public List<Ticket> loadTickets() throws VaultException {
        String sql = "SELECT ticket_id, asset_id, fault_type, description, priority, state, created_at, "
                + "dispatched_at, resolved_at, technician, parts_used FROM vault_tickets ORDER BY ticket_id";
        List<Ticket> list = new ArrayList<>();

        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Ticket t = new Ticket(rs.getString("asset_id"), FaultType.valueOf(rs.getString("fault_type")),
                        nz(rs.getString("description")), Priority.fromCode(rs.getInt("priority")));
                t.setId(rs.getInt("ticket_id"));
                t.setState(TicketState.valueOf(rs.getString("state")));
                t.setCreatedAt(toLocal(rs.getTimestamp("created_at")));
                t.setDispatchedAt(toLocal(rs.getTimestamp("dispatched_at")));
                t.setResolvedAt(toLocal(rs.getTimestamp("resolved_at")));
                if (rs.getString("technician") != null) t.setTechnician(rs.getString("technician"));
                if (rs.getString("parts_used") != null) t.setParts(rs.getString("parts_used"));
                list.add(t);
            }
        } catch (SQLException e) {
            throw fail("Loading tickets", e);
        }
        return list;
    }

    private static LocalDateTime toLocal(Timestamp t) { return t == null ? null : t.toLocalDateTime(); }

    private static Timestamp toStamp(LocalDateTime t) { return t == null ? null : Timestamp.valueOf(t); }

    @Override
    public void insertAsset(Asset a) throws VaultException {
        String sql = "INSERT INTO vault_assets(asset_id, asset_type, status, issue, barcode, ram, processor, os, "
                + "department, critical, grid_row, grid_col) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";

        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a.getId());
            ps.setString(2, a.typeName());
            ps.setString(3, a.getStatus().name());
            ps.setString(4, a.getIssue());
            ps.setString(5, dash(a.getBarcode()));
            ps.setString(6, dash(a.getRam()));
            ps.setString(7, dash(a.getProcessor()));
            ps.setString(8, dash(a.getOs()));
            ps.setString(9, dash(a.getDepartment()));
            ps.setBoolean(10, a.isCritical());
            if (a.getRow() >= 0) {
                ps.setInt(11, a.getRow());
                ps.setInt(12, a.getCol());
            } else {
                ps.setNull(11, java.sql.Types.INTEGER);
                ps.setNull(12, java.sql.Types.INTEGER);
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new VaultException("Asset " + a.getId() + " (or its barcode) already exists.", e);
            }
            throw fail("Adding asset", e);
        }
    }

    @Override
    public void updateAsset(Asset a) throws VaultException {
        String sql = "UPDATE vault_assets SET status=?, issue=?, updated_at=CURRENT_TIMESTAMP WHERE asset_id=?";

        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a.getStatus().name());
            ps.setString(2, a.getIssue());
            ps.setString(3, a.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("Updating asset", e);
        }
    }

    @Override
    public void deleteAsset(String assetId) throws VaultException {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement("DELETE FROM vault_assets WHERE asset_id=?")) {
            ps.setString(1, assetId);
            ps.executeUpdate();
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new VaultException("This asset has repair history and cannot be deleted.", e);
            }
            throw fail("Deleting asset", e);
        }
    }

    @Override
    public int insertTicket(Ticket t) throws VaultException {
        String sql = "INSERT INTO vault_tickets(asset_id, fault_type, description, priority, state, created_at, "
                + "technician, parts_used) VALUES (?,?,?,?,?,?,?,?) RETURNING ticket_id";

        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.getAssetId());
            ps.setString(2, t.getFaultType().name());
            ps.setString(3, t.getDescription());
            ps.setInt(4, t.getPriority().code());
            ps.setString(5, t.getState().name());
            ps.setTimestamp(6, toStamp(t.getCreatedAt()));
            ps.setString(7, t.getTechnician());
            ps.setString(8, t.getParts());

            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw fail("Saving ticket", e);
        }
    }

    @Override
    public void updateTicket(Ticket t) throws VaultException {
        String sql = "UPDATE vault_tickets SET state=?, dispatched_at=?, resolved_at=?, technician=?, parts_used=? "
                + "WHERE ticket_id=?";

        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.getState().name());
            ps.setTimestamp(2, toStamp(t.getDispatchedAt()));
            ps.setTimestamp(3, toStamp(t.getResolvedAt()));
            ps.setString(4, t.getTechnician());
            ps.setString(5, t.getParts());
            ps.setInt(6, t.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw fail("Updating ticket", e);
        }
    }
}
