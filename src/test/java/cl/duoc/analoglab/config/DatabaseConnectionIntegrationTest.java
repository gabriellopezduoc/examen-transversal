package cl.duoc.analoglab.config;

import cl.duoc.analoglab.repository.ClienteRepository;
import cl.duoc.analoglab.repository.MaterialFotograficoRepository;
import cl.duoc.analoglab.repository.PedidoRepository;
import cl.duoc.analoglab.repository.ServicioFotograficoRepository;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DatabaseMetaData;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class DatabaseConnectionIntegrationTest {

    @Test
    void connectsWhenLocalDatabaseConfigurationIsPresent() throws Exception {
        boolean configured = Files.exists(Path.of(".env"))
                || System.getenv("ANALOGLAB_DB_URL") != null;
        assumeTrue(configured, "No local database configuration; integration check skipped.");

        boolean materialForeignKeyPresent;
        String catalog;
        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT 1")) {
            resultSet.next();
            assertEquals(1, resultSet.getInt(1));
            catalog = connection.getCatalog();
            DatabaseMetaData metadata = connection.getMetaData();
            try (ResultSet columns = metadata.getColumns(catalog, null, "pedido", "id_material")) {
                materialForeignKeyPresent = columns.next();
            }
        }
        assumeTrue(materialForeignKeyPresent,
                "La base '" + catalog + "' usa el esquema legado; aplicar database/schema.sql "
                        + "a una base nueva antes de validar DAO/Repository.");

        new ClienteRepository().findAll();
        new MaterialFotograficoRepository().findAll();
        new ServicioFotograficoRepository().findAll();
        new PedidoRepository().findAll();
    }
}
