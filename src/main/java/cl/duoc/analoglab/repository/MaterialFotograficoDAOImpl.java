package cl.duoc.analoglab.repository;

import cl.duoc.analoglab.config.DatabaseConnection;
import cl.duoc.analoglab.model.FormatoPelicula;
import cl.duoc.analoglab.model.MaterialFotografico;
import cl.duoc.analoglab.model.PeliculaBlancoNegro;
import cl.duoc.analoglab.model.PeliculaColor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MaterialFotograficoDAOImpl implements MaterialFotograficoDAO {

    private static final String SELECT_ALL =
            "SELECT m.id_material, m.marca, m.formato, m.sensibilidad_iso, "
                    + "m.numero_exposiciones, m.estado, m.tipo_material, "
                    + "pc.proceso_color, pc.perfil_color, "
                    + "pb.tipo_emulsion, pb.revelador_recomendado "
                    + "FROM material_fotografico m "
                    + "LEFT JOIN pelicula_color pc ON pc.id_material = m.id_material "
                    + "LEFT JOIN pelicula_blanco_negro pb ON pb.id_material = m.id_material "
                    + "ORDER BY m.id_material";
    private static final String SELECT_BY_ID =
            SELECT_ALL.replace(" ORDER BY m.id_material", " WHERE m.id_material = ?");
    private static final String INSERT_MATERIAL =
            "INSERT INTO material_fotografico "
                    + "(marca, formato, sensibilidad_iso, numero_exposiciones, estado, tipo_material) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
    private static final String UPDATE_MATERIAL =
            "UPDATE material_fotografico SET marca = ?, formato = ?, sensibilidad_iso = ?, "
                    + "numero_exposiciones = ?, estado = ?, tipo_material = ? WHERE id_material = ?";
    private static final String INSERT_COLOR =
            "INSERT INTO pelicula_color (id_material, proceso_color, perfil_color) VALUES (?, ?, ?)";
    private static final String UPDATE_COLOR =
            "UPDATE pelicula_color SET proceso_color = ?, perfil_color = ? WHERE id_material = ?";
    private static final String INSERT_BW =
            "INSERT INTO pelicula_blanco_negro "
                    + "(id_material, tipo_emulsion, revelador_recomendado) VALUES (?, ?, ?)";
    private static final String UPDATE_BW =
            "UPDATE pelicula_blanco_negro SET tipo_emulsion = ?, revelador_recomendado = ? "
                    + "WHERE id_material = ?";
    private static final String DELETE_COLOR =
            "DELETE FROM pelicula_color WHERE id_material = ?";
    private static final String DELETE_BW =
            "DELETE FROM pelicula_blanco_negro WHERE id_material = ?";
    private static final String DELETE_MATERIAL =
            "DELETE FROM material_fotografico WHERE id_material = ?";

    @Override
    public List<MaterialFotografico> findAll() throws SQLException {
        List<MaterialFotografico> materiales = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                materiales.add(mapMaterial(resultSet));
            }
        }
        return materiales;
    }

    @Override
    public Optional<MaterialFotografico> findById(int idMaterial) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID)) {
            statement.setInt(1, idMaterial);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(mapMaterial(resultSet))
                        : Optional.empty();
            }
        }
    }

    @Override
    public int save(MaterialFotografico material) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int id = insertMaterial(connection, material);
                insertSubtype(connection, id, material);
                connection.commit();
                material.setIdMaterial(id);
                return id;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    @Override
    public boolean update(MaterialFotografico material) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                boolean exists;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT 1 FROM material_fotografico WHERE id_material = ?")) {
                    statement.setInt(1, material.getIdMaterial());
                    try (ResultSet resultSet = statement.executeQuery()) {
                        exists = resultSet.next();
                    }
                }
                if (!exists) {
                    connection.rollback();
                    return false;
                }

                try (PreparedStatement statement = connection.prepareStatement(UPDATE_MATERIAL)) {
                    setBaseParameters(statement, material);
                    statement.setInt(7, material.getIdMaterial());
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(DELETE_COLOR)) {
                    statement.setInt(1, material.getIdMaterial());
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(DELETE_BW)) {
                    statement.setInt(1, material.getIdMaterial());
                    statement.executeUpdate();
                }
                insertSubtype(connection, material.getIdMaterial(), material);
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    @Override
    public boolean delete(int idMaterial) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE_MATERIAL)) {
            statement.setInt(1, idMaterial);
            return statement.executeUpdate() > 0;
        }
    }

    private int insertMaterial(Connection connection, MaterialFotografico material)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                INSERT_MATERIAL, Statement.RETURN_GENERATED_KEYS)) {
            setBaseParameters(statement, material);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("MySQL no devolvió el identificador del material.");
                }
                return keys.getInt(1);
            }
        }
    }

    private void setBaseParameters(
            PreparedStatement statement, MaterialFotografico material) throws SQLException {
        statement.setString(1, material.getMarca());
        statement.setString(2, material.getFormato().name());
        statement.setInt(3, material.getSensibilidadISO());
        statement.setInt(4, material.getNumeroExposiciones());
        statement.setString(5, material.getEstado());
        statement.setString(6, material instanceof PeliculaColor
                ? "PeliculaColor" : "PeliculaBlancoNegro");
    }

    private void insertSubtype(
            Connection connection, int id, MaterialFotografico material) throws SQLException {
        if (material instanceof PeliculaColor color) {
            try (PreparedStatement statement = connection.prepareStatement(INSERT_COLOR)) {
                statement.setInt(1, id);
                statement.setString(2, color.getProcesoColor());
                statement.setString(3, color.getPerfilColor());
                statement.executeUpdate();
            }
        } else if (material instanceof PeliculaBlancoNegro blancoNegro) {
            try (PreparedStatement statement = connection.prepareStatement(INSERT_BW)) {
                statement.setInt(1, id);
                statement.setString(2, blancoNegro.getTipoEmulsion());
                statement.setString(3, blancoNegro.getReveladorRecomendado());
                statement.executeUpdate();
            }
        } else {
            throw new IllegalArgumentException("Tipo de material fotográfico no reconocido.");
        }
    }

    private MaterialFotografico mapMaterial(ResultSet resultSet) throws SQLException {
        int id = resultSet.getInt("id_material");
        String marca = resultSet.getString("marca");
        FormatoPelicula formato = FormatoPelicula.valueOf(resultSet.getString("formato"));
        int iso = resultSet.getInt("sensibilidad_iso");
        int exposiciones = resultSet.getInt("numero_exposiciones");
        String estado = resultSet.getString("estado");
        String tipo = resultSet.getString("tipo_material");

        return switch (tipo) {
            case "PeliculaColor" -> new PeliculaColor(
                    id, marca, formato, iso, exposiciones, estado,
                    resultSet.getString("proceso_color"),
                    resultSet.getString("perfil_color"));
            case "PeliculaBlancoNegro" -> new PeliculaBlancoNegro(
                    id, marca, formato, iso, exposiciones, estado,
                    resultSet.getString("tipo_emulsion"),
                    resultSet.getString("revelador_recomendado"));
            default -> throw new SQLException("Tipo de material desconocido en la base de datos.");
        };
    }
}
