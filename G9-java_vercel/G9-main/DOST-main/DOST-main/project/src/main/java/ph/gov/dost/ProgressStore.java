package ph.gov.dost;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;
import java.util.Properties;

/** Persists how many lessons of each module are completed, in a small properties file. */
public final class ProgressStore {

    private static final String LAST_ACTIVITY = "lastActivity";

    private final Path file;
    private final Properties props = new Properties();

    public ProgressStore(Path file, Map<String, Integer> seed) {
        this.file = file;
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                props.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + file, e);
            }
        } else {
            seed.forEach((id, done) -> props.setProperty(id, String.valueOf(done)));
            props.setProperty(LAST_ACTIVITY, Instant.now().toString());
            save();
        }
    }

    public synchronized int completed(String moduleId) {
        try {
            return Math.max(0, Integer.parseInt(props.getProperty(moduleId, "0")));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public synchronized void set(String moduleId, int completed) {
        props.setProperty(moduleId, String.valueOf(completed));
        props.setProperty(LAST_ACTIVITY, Instant.now().toString());
        save();
    }

    public synchronized Instant lastActivity() {
        try {
            return Instant.parse(props.getProperty(LAST_ACTIVITY));
        } catch (RuntimeException e) {
            return Instant.now();
        }
    }

    private void save() {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                props.store(out, "DOST course progress");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot write " + file, e);
        }
    }
}
