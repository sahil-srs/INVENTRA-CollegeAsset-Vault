package vault;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Database settings from config.properties. Environment variables override the file. */
public final class Config {
    final String url;
    final String user;
    final String password;

    private Config(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    public static Config load(Path file) {
        Properties p = new Properties();
        if (Files.isReadable(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                p.load(in);
            } catch (IOException ignored) {
                // fall back to defaults
            }
        }
        return new Config(
                pick("VAULT_DB_URL", p.getProperty("db.url"), "jdbc:postgresql://localhost:5432/inventra_db"),
                pick("VAULT_DB_USER", p.getProperty("db.user"), "postgres"),
                pick("VAULT_DB_PASSWORD", p.getProperty("db.password"), ""));
    }

    private static String pick(String env, String fromFile, String fallback) {
        String e = System.getenv(env);
        if (e != null && !e.isEmpty()) return e;
        return fromFile != null ? fromFile.trim() : fallback;
    }
}
