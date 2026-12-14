
package smartanalytics;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Properties;

public class FacultyStore {

    private final Path file = Paths.get("data", "faculty.properties");
    private final Properties properties = new Properties();

    public FacultyStore() {
        try {
            Files.createDirectories(file.getParent());

            if (Files.exists(file)) {
                try (InputStream in = Files.newInputStream(file)) {
                    properties.load(in);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Unable to load faculty details: " + e.getMessage(), e);
        }
    }

    public String get(String section, String role) {
        return properties.getProperty(section + "." + role, "Not assigned");
    }

    public void saveSection(String section, Map<String, String> details) {
        for (Map.Entry<String, String> entry : details.entrySet()) {
            properties.setProperty(
                section + "." + entry.getKey(),
                entry.getValue().trim()
            );
        }

        try (OutputStream out = Files.newOutputStream(file)) {
            properties.store(out, "Class mentors and subject teachers");
        } catch (IOException e) {
            throw new RuntimeException("Unable to save faculty details: " + e.getMessage(), e);
        }
    }
}
