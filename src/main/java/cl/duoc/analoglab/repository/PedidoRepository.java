package cl.duoc.analoglab.repository;

import cl.duoc.analoglab.model.Pedido;
import cl.duoc.analoglab.model.EstadoPedido;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class PedidoRepository {

    private final PedidoDAO pedidoDAO;

    public PedidoRepository() {
        this(new PedidoDAOImpl());
    }

    public PedidoRepository(PedidoDAO pedidoDAO) {
        this.pedidoDAO = pedidoDAO;
    }

    public List<Pedido> findAll() throws SQLException {
        return pedidoDAO.findAll();
    }

    public Optional<Pedido> findById(int idPedido) throws SQLException {
        return pedidoDAO.findById(idPedido);
    }

    public int save(Pedido pedido) throws SQLException {
        validate(pedido);
        if (pedido.getEstado() != EstadoPedido.RECIBIDO) {
            throw new IllegalArgumentException(
                    "Un pedido nuevo debe comenzar en estado Recibido.");
        }
        return pedidoDAO.save(pedido);
    }

    public boolean update(Pedido pedido) throws SQLException {
        validate(pedido);
        Optional<Pedido> current = pedidoDAO.findById(pedido.getIdPedido());
        if (current.isEmpty()) {
            return false;
        }
        validateTransition(current.get().getEstado(), pedido.getEstado());
        return pedidoDAO.update(pedido);
    }

    public boolean delete(int idPedido) throws SQLException {
        return pedidoDAO.delete(idPedido);
    }

    private void validate(Pedido pedido) {
        if (pedido == null) {
            throw new IllegalArgumentException("Los datos del pedido son obligatorios.");
        }
        if (pedido.getIdCliente() <= 0) {
            throw new IllegalArgumentException("Selecciona un cliente.");
        }
        if (pedido.getIdMaterial() <= 0) {
            throw new IllegalArgumentException("Selecciona un rollo fotográfico.");
        }
        if (pedido.getFechaRecepcion() == null) {
            throw new IllegalArgumentException("Ingresa la fecha de recepción.");
        }
        if (pedido.getFechaEntrega() != null
                && pedido.getFechaEntrega().isBefore(pedido.getFechaRecepcion())) {
            throw new IllegalArgumentException(
                    "La fecha de entrega no puede ser anterior a la recepción.");
        }
        if (pedido.getEstado() == null) {
            throw new IllegalArgumentException("Selecciona el estado del pedido.");
        }
        if (pedido.getDetallePedido() == null
                || pedido.getDetallePedido().getIdServicio() <= 0
                || pedido.getDetallePedido().getCantidad() <= 0
                || pedido.getDetallePedido().getSubtotal() == null
                || pedido.getDetallePedido().getSubtotal().signum() < 0) {
            throw new IllegalArgumentException(
                    "Selecciona un servicio e ingresa una cantidad válida.");
        }
    }

    private void validateTransition(EstadoPedido current, EstadoPedido next) {
        if (current == next) {
            return;
        }
        boolean valid = switch (current) {
            case RECIBIDO -> next == EstadoPedido.EN_PROCESO;
            case EN_PROCESO -> next == EstadoPedido.LISTO;
            case LISTO -> next == EstadoPedido.ENTREGADO;
            case ENTREGADO -> false;
        };
        if (!valid) {
            throw new IllegalArgumentException(
                    "Transición de estado no permitida: " + current + " → " + next + ".");
        }
    }
}
