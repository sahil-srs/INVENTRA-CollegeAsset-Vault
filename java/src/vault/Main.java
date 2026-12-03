package vault;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Start here. Run from the project folder: java -cp "out:lib/postgresql-42.7.14.jar" vault.Main */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception ignored) {
            // default look and feel is fine
        }

        Path root = Paths.get(System.getProperty("vault.home", ".")).toAbsolutePath().normalize();
        boolean demo = Arrays.asList(args).contains("--demo");
        Store store = null;

        if (!demo) {
            try {
                PostgresStore pg = new PostgresStore(Config.load(root.resolve("config.properties")));
                pg.testConnection();
                store = pg;
            } catch (VaultException ex) {
                int choice = JOptionPane.showOptionDialog(null,
                        ex.getMessage() + "\n\nCheck that PostgreSQL is running, the settings in config.properties are correct,"
                                + "\nand database/schema.sql has been executed.\n\nYou can continue in demo mode (data is not saved).",
                        "Database Connection Error", JOptionPane.DEFAULT_OPTION, JOptionPane.ERROR_MESSAGE, null,
                        new String[]{"Run in Demo Mode", "Exit"}, "Exit");
                if (choice != 0) return;
            }
        }
        if (store == null) store = new MemoryStore();

        Path statusFile = root.resolve("data").resolve("lab_status.csv");
        MaintenanceEngine engine = new MaintenanceEngine(store, statusFile);
        try {
            engine.load();
        } catch (VaultException ex) {
            JOptionPane.showMessageDialog(null, ex.getMessage(), "Cannot load data", JOptionPane.ERROR_MESSAGE);
            return;
        }

        ModuleLauncher launcher = new ModuleLauncher(root.toFile(), statusFile.toFile());
        SwingUtilities.invokeLater(() -> new Dashboard(engine, launcher).setVisible(true));
    }
}
