package cl.duoc.analoglab.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

// Aquí concentramos los datos que necesita AnalogLab para conectarse a MySQL.
// Si configuras otros valores en tu equipo, la aplicación también los puede usar.
public final class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/analoglab"
                    + "?useSSL=false&serverTimezone=UTC"
                    + "&allowPublicKeyRetrieval=true";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";
    private static final Map<String, String> ENV_FILE_VALUES = loadEnvFile();

    private DatabaseConnection() {
        // La conexión se obtiene directamente desde esta clase.
    }

    // Aquí abrimos una conexión nueva para que el DAO la cierre al terminar.
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                getEnvironmentValue("ANALOGLAB_DB_URL", DEFAULT_URL),
                getEnvironmentValue("ANALOGLAB_DB_USER", DEFAULT_USER),
                getEnvironmentValue("ANALOGLAB_DB_PASSWORD", DEFAULT_PASSWORD)
        );
    }

    private static String getEnvironmentValue(String name, String defaultValue) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            value = ENV_FILE_VALUES.get(name);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }

    // Si hay un .env local, aquí buscamos la configuración de MySQL.
    private static Map<String, String> loadEnvFile() {
        Map<String, String> values = new HashMap<>();
        Path envFile = Path.of(".env");

        if (!Files.exists(envFile)) {
            return values;
        }

        try {
            for (String line : Files.readAllLines(envFile)) {
                String trimmedLine = line.trim();

                if (trimmedLine.isEmpty() || trimmedLine.startsWith("#")
                        || !trimmedLine.contains("=")) {
                    continue;
                }

                String[] parts = trimmedLine.split("=", 2);
                String key = parts[0].trim();
                String value = parts[1].trim();

                if ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'"))) {
                    value = value.substring(1, value.length() - 1);
                }

                values.put(key, value);
            }
        } catch (IOException exception) {
            System.err.println("No se pudo leer el archivo .env.");
        }

        return values;
    }
}
