package cl.duoc.analoglab.repository;

import cl.duoc.analoglab.config.DatabaseConnection;
import cl.duoc.analoglab.model.Cliente;
import cl.duoc.analoglab.model.DetallePedido;
import cl.duoc.analoglab.model.EstadoPedido;
import cl.duoc.analoglab.model.FormatoPelicula;
import cl.duoc.analoglab.model.MaterialFotografico;
import cl.duoc.analoglab.model.Pedido;
import cl.duoc.analoglab.model.PeliculaBlancoNegro;
import cl.duoc.analoglab.model.PeliculaColor;
import cl.duoc.analoglab.model.ServicioFotografico;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PedidoDAOImpl implements PedidoDAO {

    private static final String SELECT_COLUMNS =
            "SELECT p.id_pedido, p.id_cliente, p.id_material, p.fecha_recepcion, "
                    + "p.fecha_entrega, p.estado, p.observaciones, "
                    + "c.nombre AS cliente_nombre, c.telefono AS cliente_telefono, "
                    + "c.correo AS cliente_correo, m.marca AS material_marca, "
                    + "m.formato AS material_formato, m.sensibilidad_iso AS material_iso, "
                    + "m.numero_exposiciones AS material_exposiciones, "
                    + "m.estado AS material_estado, m.tipo_material, "
                    + "pc.proceso_color, pc.perfil_color, pb.tipo_emulsion, "
                    + "pb.revelador_recomendado, d.id_detalle, d.id_servicio, "
                    + "d.cantidad, d.subtotal, s.nombre AS nombre_servicio, "
                    + "s.descripcion AS servicio_descripcion, s.precio AS servicio_precio "
                    + "FROM pedido p LEFT JOIN detalle_pedido d ON d.id_pedido = p.id_pedido "
                    + "LEFT JOIN servicio_fotografico s ON s.id_servicio = d.id_servicio "
                    + "JOIN cliente c ON c.id_cliente = p.id_cliente "
                    + "JOIN material_fotografico m ON m.id_material = p.id_material "
                    + "LEFT JOIN pelicula_color pc ON pc.id_material = m.id_material "
                    + "LEFT JOIN pelicula_blanco_negro pb ON pb.id_material = m.id_material";
    private static final String FIND_ALL = SELECT_COLUMNS + " ORDER BY p.id_pedido DESC";
    private static final String FIND_BY_ID = SELECT_COLUMNS + " WHERE p.id_pedido = ?";
    private static final String INSERT =
            "INSERT INTO pedido (id_cliente, id_material, fecha_recepcion, fecha_entrega, "
                    + "estado, observaciones) VALUES (?, ?, ?, ?, ?, ?)";
    private static final String UPDATE =
            "UPDATE pedido SET id_cliente = ?, id_material = ?, fecha_recepcion = ?, "
                    + "fecha_entrega = ?, estado = ?, observaciones = ? WHERE id_pedido = ?";
    private static final String INSERT_DETAIL =
            "INSERT INTO detalle_pedido (id_pedido, id_servicio, cantidad, subtotal) "
                    + "VALUES (?, ?, ?, ?)";
    private static final String DELETE_DETAILS =
            "DELETE FROM detalle_pedido WHERE id_pedido = ?";

    @Override
    public List<Pedido> findAll() throws SQLException {
        List<Pedido> pedidos = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_ALL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                pedidos.add(mapPedido(resultSet));
            }
        }
        return pedidos;
    }

    @Override
    public Optional<Pedido> findById(int idPedido) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_ID)) {
            statement.setInt(1, idPedido);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(mapPedido(resultSet))
                        : Optional.empty();
            }
        }
    }

    @Override
    public int save(Pedido pedido) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                requireAvailableMaterial(connection, pedido.getIdMaterial());
                int idPedido;
                try (PreparedStatement statement = connection.prepareStatement(
                        INSERT, Statement.RETURN_GENERATED_KEYS)) {
                    setParameters(statement, pedido);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("MySQL no devolvió el identificador del pedido.");
                        }
                        idPedido = keys.getInt(1);
                    }
                }

                insertDetail(connection, idPedido, pedido.getDetallePedido());
                setMaterialState(connection, pedido.getIdMaterial(), stateFor(pedido));
                connection.commit();
                pedido.setIdPedido(idPedido);
                return idPedido;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    @Override
    public boolean update(Pedido pedido) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int oldMaterialId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_material FROM pedido WHERE id_pedido = ? FOR UPDATE")) {
                    statement.setInt(1, pedido.getIdPedido());
                    try (ResultSet resultSet = statement.executeQuery()) {
                        if (!resultSet.next()) {
                            connection.rollback();
                            return false;
                        }
                        oldMaterialId = resultSet.getInt(1);
                    }
                }

                if (oldMaterialId != pedido.getIdMaterial()) {
                    requireAvailableMaterial(connection, pedido.getIdMaterial());
                }
                try (PreparedStatement statement = connection.prepareStatement(UPDATE)) {
                    setParameters(statement, pedido);
                    statement.setInt(7, pedido.getIdPedido());
                    statement.executeUpdate();
                }

                try (PreparedStatement statement = connection.prepareStatement(DELETE_DETAILS)) {
                    statement.setInt(1, pedido.getIdPedido());
                    statement.executeUpdate();
                }
                insertDetail(connection, pedido.getIdPedido(), pedido.getDetallePedido());

                if (oldMaterialId != pedido.getIdMaterial()) {
                    setMaterialAvailableIfProcessing(connection, oldMaterialId);
                }
                setMaterialState(connection, pedido.getIdMaterial(), stateFor(pedido));
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    @Override
    public boolean delete(int idPedido) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int idMaterial;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_material FROM pedido WHERE id_pedido = ? FOR UPDATE")) {
                    statement.setInt(1, idPedido);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        if (!resultSet.next()) {
                            connection.rollback();
                            return false;
                        }
                        idMaterial = resultSet.getInt(1);
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(DELETE_DETAILS)) {
                    statement.setInt(1, idPedido);
                    statement.executeUpdate();
                }
                int affected;
                try (PreparedStatement statement = connection.prepareStatement(
                        "DELETE FROM pedido WHERE id_pedido = ?")) {
                    statement.setInt(1, idPedido);
                    affected = statement.executeUpdate();
                }
                setMaterialAvailableIfProcessing(connection, idMaterial);
                connection.commit();
                return affected > 0;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    private void setParameters(PreparedStatement statement, Pedido pedido) throws SQLException {
        statement.setInt(1, pedido.getIdCliente());
        statement.setInt(2, pedido.getIdMaterial());
        statement.setDate(3, Date.valueOf(pedido.getFechaRecepcion()));
        if (pedido.getFechaEntrega() == null) {
            statement.setDate(4, null);
        } else {
            statement.setDate(4, Date.valueOf(pedido.getFechaEntrega()));
        }
        statement.setString(5, pedido.getEstado().name());
        statement.setString(6, pedido.getObservaciones());
    }

    private void insertDetail(
            Connection connection, int idPedido, DetallePedido detail) throws SQLException {
        if (detail == null) {
            throw new IllegalArgumentException("Selecciona un servicio para el pedido.");
        }
        try (PreparedStatement statement = connection.prepareStatement(INSERT_DETAIL)) {
            statement.setInt(1, idPedido);
            statement.setInt(2, detail.getIdServicio());
            statement.setInt(3, detail.getCantidad());
            statement.setBigDecimal(4, detail.getSubtotal());
            statement.executeUpdate();
        }
    }

    private void requireAvailableMaterial(Connection connection, int idMaterial)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT estado FROM material_fotografico WHERE id_material = ? FOR UPDATE")) {
            statement.setInt(1, idMaterial);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new SQLException("El material seleccionado ya no existe.");
                }
                if (!"Disponible".equals(resultSet.getString(1))) {
                    throw new SQLException("El rollo seleccionado no está disponible.");
                }
            }
        }
    }

    private void setMaterialState(Connection connection, int idMaterial, String state)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE material_fotografico SET estado = ? WHERE id_material = ?")) {
            statement.setString(1, state);
            statement.setInt(2, idMaterial);
            statement.executeUpdate();
        }
    }

    private void setMaterialAvailableIfProcessing(Connection connection, int idMaterial)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE material_fotografico SET estado = 'Disponible' "
                        + "WHERE id_material = ? AND estado = 'En proceso'")) {
            statement.setInt(1, idMaterial);
            statement.executeUpdate();
        }
    }

    private String stateFor(Pedido pedido) {
        return switch (pedido.getEstado()) {
            case RECIBIDO -> "Disponible";
            case EN_PROCESO -> "En proceso";
            case LISTO, ENTREGADO -> "Procesado";
        };
    }

    private Pedido mapPedido(ResultSet resultSet) throws SQLException {
        String estado = resultSet.getString("estado");
        Date fechaRecepcion = resultSet.getDate("fecha_recepcion");
        Date fechaEntrega = resultSet.getDate("fecha_entrega");
        DetallePedido detalle = null;
        int idDetalle = resultSet.getInt("id_detalle");
        if (!resultSet.wasNull()) {
            detalle = new DetallePedido(
                    idDetalle,
                    resultSet.getInt("id_pedido"),
                    resultSet.getInt("id_servicio"),
                    resultSet.getInt("cantidad"),
                    resultSet.getBigDecimal("subtotal"),
                    resultSet.getString("nombre_servicio"));
            detalle.setServicio(new ServicioFotografico(
                    resultSet.getInt("id_servicio"),
                    resultSet.getString("nombre_servicio"),
                    resultSet.getString("servicio_descripcion"),
                    resultSet.getBigDecimal("servicio_precio")));
        }
        try {
            Pedido pedido = new Pedido(
                    resultSet.getInt("id_pedido"),
                    resultSet.getInt("id_cliente"),
                    resultSet.getInt("id_material"),
                    fechaRecepcion == null ? null : fechaRecepcion.toLocalDate(),
                    fechaEntrega == null ? null : fechaEntrega.toLocalDate(),
                    estado == null ? null : EstadoPedido.valueOf(estado),
                    resultSet.getString("observaciones"),
                    detalle);
            pedido.setCliente(new Cliente(
                    resultSet.getInt("id_cliente"),
                    resultSet.getString("cliente_nombre"),
                    resultSet.getString("cliente_telefono"),
                    resultSet.getString("cliente_correo")));
            pedido.setMaterial(mapMaterial(resultSet));
            return pedido;
        } catch (IllegalArgumentException exception) {
            throw new SQLException("El pedido contiene un estado no reconocido.", exception);
        }
    }

    private MaterialFotografico mapMaterial(ResultSet resultSet) throws SQLException {
        int id = resultSet.getInt("id_material");
        String marca = resultSet.getString("material_marca");
        FormatoPelicula formato = FormatoPelicula.valueOf(
                resultSet.getString("material_formato"));
        int iso = resultSet.getInt("material_iso");
        int exposures = resultSet.getInt("material_exposiciones");
        String materialState = resultSet.getString("material_estado");
        return switch (resultSet.getString("tipo_material")) {
            case "PeliculaColor" -> new PeliculaColor(
                    id, marca, formato, iso, exposures, materialState,
                    resultSet.getString("proceso_color"),
                    resultSet.getString("perfil_color"));
            case "PeliculaBlancoNegro" -> new PeliculaBlancoNegro(
                    id, marca, formato, iso, exposures, materialState,
                    resultSet.getString("tipo_emulsion"),
                    resultSet.getString("revelador_recomendado"));
            default -> throw new SQLException("Tipo de material desconocido en el pedido.");
        };
    }
}
