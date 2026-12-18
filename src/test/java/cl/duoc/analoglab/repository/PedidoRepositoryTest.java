package cl.duoc.analoglab.repository;

import cl.duoc.analoglab.model.DetallePedido;
import cl.duoc.analoglab.model.EstadoPedido;
import cl.duoc.analoglab.model.Cliente;
import cl.duoc.analoglab.model.FormatoPelicula;
import cl.duoc.analoglab.model.PeliculaColor;
import cl.duoc.analoglab.model.Pedido;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PedidoRepositoryTest {

    @Test
    void onlyAllowsNextOrderState() throws SQLException {
        InMemoryPedidoDAO dao = new InMemoryPedidoDAO(pedido(EstadoPedido.RECIBIDO));
        PedidoRepository repository = new PedidoRepository(dao);

        assertTrue(repository.update(pedido(EstadoPedido.EN_PROCESO)));
    }

    @Test
    void rejectsSkippingOrderStates() {
        PedidoRepository repository = new PedidoRepository(
                new InMemoryPedidoDAO(pedido(EstadoPedido.RECIBIDO)));

        assertThrows(IllegalArgumentException.class,
                () -> repository.update(pedido(EstadoPedido.ENTREGADO)));
    }

    @Test
    void rejectsDeliveryBeforeReception() {
        Pedido invalid = new Pedido(
                7, 1, 2, LocalDate.of(2026, 12, 18),
                LocalDate.of(2026, 12, 17), EstadoPedido.RECIBIDO,
                "", new DetallePedido(3, 1, new BigDecimal("1000.00")));
        PedidoRepository repository = new PedidoRepository(
                new InMemoryPedidoDAO(pedido(EstadoPedido.RECIBIDO)));

        assertThrows(IllegalArgumentException.class, () -> repository.update(invalid));
    }

    @Test
    void calculatesSubtotalWithEitherQuantitySignature() {
        DetallePedido detail =
                new DetallePedido(3, 2, new BigDecimal("1250.00"));

        assertEquals(new BigDecimal("2500.00"),
                detail.calcularSubtotal(new BigDecimal("1250.00")));
        assertEquals(new BigDecimal("3750.00"),
                detail.calcularSubtotal(new BigDecimal("1250.00"), 3));
    }

    @Test
    void orderKeepsReferencesToItsCustomerAndFilm() {
        Pedido order = new Pedido();
        Cliente client = new Cliente(4, "Camila", "", "");
        PeliculaColor film = new PeliculaColor(
                9, "Kodak", FormatoPelicula.MM35, 400, 36,
                "Disponible", "C-41", "Color");

        order.setCliente(client);
        order.setMaterial(film);

        assertEquals(4, order.getIdCliente());
        assertEquals(9, order.getIdMaterial());
        assertEquals(client, order.getCliente());
        assertEquals(film, order.getMaterial());
    }

    private static Pedido pedido(EstadoPedido state) {
        return new Pedido(
                7, 1, 2, LocalDate.of(2026, 12, 18), null, state,
                "", new DetallePedido(3, 1, new BigDecimal("1000.00")));
    }

    private static final class InMemoryPedidoDAO implements PedidoDAO {
        private Pedido current;

        private InMemoryPedidoDAO(Pedido current) {
            this.current = current;
        }

        @Override
        public List<Pedido> findAll() {
            return List.of(current);
        }

        @Override
        public Optional<Pedido> findById(int idPedido) {
            return current.getIdPedido() == idPedido ? Optional.of(current) : Optional.empty();
        }

        @Override
        public int save(Pedido pedido) {
            current = pedido;
            return pedido.getIdPedido();
        }

        @Override
        public boolean update(Pedido pedido) {
            current = pedido;
            return true;
        }

        @Override
        public boolean delete(int idPedido) {
            return current.getIdPedido() == idPedido;
        }
    }
}
