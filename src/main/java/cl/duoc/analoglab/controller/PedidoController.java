package cl.duoc.analoglab.controller;

import cl.duoc.analoglab.model.Cliente;
import cl.duoc.analoglab.model.DetallePedido;
import cl.duoc.analoglab.model.EstadoPedido;
import cl.duoc.analoglab.model.MaterialFotografico;
import cl.duoc.analoglab.model.Pedido;
import cl.duoc.analoglab.model.PeliculaColor;
import cl.duoc.analoglab.model.Procesable;
import cl.duoc.analoglab.model.ServicioFotografico;
import cl.duoc.analoglab.repository.ClienteRepository;
import cl.duoc.analoglab.repository.MaterialFotograficoRepository;
import cl.duoc.analoglab.repository.PedidoRepository;
import cl.duoc.analoglab.repository.ServicioFotograficoRepository;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class PedidoController {

    @FXML private TableView<Pedido> orderTable;
    @FXML private TableColumn<Pedido, Number> idColumn;
    @FXML private TableColumn<Pedido, String> clientColumn;
    @FXML private TableColumn<Pedido, String> materialColumn;
    @FXML private TableColumn<Pedido, String> serviceColumn;
    @FXML private TableColumn<Pedido, String> receivedColumn;
    @FXML private TableColumn<Pedido, String> deliveryColumn;
    @FXML private TableColumn<Pedido, String> stateColumn;
    @FXML private TextField filterField;
    @FXML private ComboBox<Cliente> clientCombo;
    @FXML private ComboBox<MaterialFotografico> materialCombo;
    @FXML private ComboBox<ServicioFotografico> serviceCombo;
    @FXML private TextField quantityField;
    @FXML private DatePicker receivedDatePicker;
    @FXML private DatePicker deliveryDatePicker;
    @FXML private ComboBox<EstadoPedido> stateCombo;
    @FXML private TextArea observationsArea;
    @FXML private Label feedbackLabel;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;

    private final PedidoRepository orderRepository = new PedidoRepository();
    private final ClienteRepository clientRepository = new ClienteRepository();
    private final MaterialFotograficoRepository materialRepository =
            new MaterialFotograficoRepository();
    private final ServicioFotograficoRepository serviceRepository =
            new ServicioFotograficoRepository();
    private List<Pedido> orders = new ArrayList<>();
    private List<Cliente> clients = new ArrayList<>();
    private List<MaterialFotografico> materials = new ArrayList<>();
    private List<ServicioFotografico> services = new ArrayList<>();
    private Pedido selectedOrder;
    private final ObservableList<Pedido> orderItems = FXCollections.observableArrayList();
    private FilteredList<Pedido> filteredOrders;

    @FXML
    private void initialize() {
        stateCombo.setItems(FXCollections.observableArrayList(EstadoPedido.values()));
        stateCombo.setValue(EstadoPedido.RECIBIDO);
        quantityField.setText("1");
        receivedDatePicker.setValue(LocalDate.now());
        configureComboConverters();
        configureTable();
        orderTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldOrder, order) -> selectOrder(order));
        filterField.textProperty().addListener(
                (observable, oldValue, newValue) -> filterOrders(newValue));
        loadReferenceData();
    }

    private void configureComboConverters() {
        clientCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Cliente client) {
                return client == null ? "" : client.getNombre() + " · #" + client.getIdCliente();
            }

            @Override
            public Cliente fromString(String value) {
                return null;
            }
        });
        materialCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(MaterialFotografico material) {
                return material == null ? "" : "#" + material.getIdMaterial() + " · "
                        + material.getMarca() + " · " + formatName(material);
            }

            @Override
            public MaterialFotografico fromString(String value) {
                return null;
            }
        });
        serviceCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(ServicioFotografico service) {
                return service == null ? "" : service.getNombre() + " · $"
                        + service.getPrecio().toPlainString();
            }

            @Override
            public ServicioFotografico fromString(String value) {
                return null;
            }
        });
    }

    private void configureTable() {
        idColumn.setCellValueFactory(cell ->
                new SimpleIntegerProperty(cell.getValue().getIdPedido()));
        clientColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(clientName(cell.getValue().getIdCliente())));
        materialColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(materialName(cell.getValue().getIdMaterial())));
        serviceColumn.setCellValueFactory(cell -> {
            DetallePedido detail = cell.getValue().getDetallePedido();
            return new SimpleStringProperty(detail == null ? "—" : detail.getNombreServicio());
        });
        receivedColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(formatDate(cell.getValue().getFechaRecepcion())));
        deliveryColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(formatDate(cell.getValue().getFechaEntrega())));
        stateColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(stateName(cell.getValue().getEstado())));
        filteredOrders = new FilteredList<>(orderItems, order -> true);
        orderTable.setItems(filteredOrders);
    }

    private void loadReferenceData() {
        try {
            clients = clientRepository.findAll();
            materials = materialRepository.findAll();
            services = serviceRepository.findAll();
            clientCombo.setItems(FXCollections.observableArrayList(clients));
            materialCombo.setItems(FXCollections.observableArrayList(availableMaterials()));
            serviceCombo.setItems(FXCollections.observableArrayList(services));
            refreshOrders();
            if (clients.isEmpty()) {
                setFeedback("Agrega un cliente con + antes de registrar un pedido.");
            } else if (services.isEmpty()) {
                setFeedback("No hay servicios: ejecuta database/seed.sql en MySQL.");
            }
        } catch (SQLException exception) {
            setFeedback("No se pudieron cargar los datos de referencia.");
            showError("Revisa la conexión y ejecuta database/schema.sql.", exception);
        }
    }

    @FXML
    private void refreshOrders() {
        try {
            orders = orderRepository.findAll();
            filterOrders(filterField.getText());
        } catch (SQLException exception) {
            showError("No se pudieron cargar los pedidos.", exception);
        }
    }

    @FXML
    private void saveOrder() {
        try {
            Pedido pedido = buildOrder(0);
            orderRepository.save(pedido);
            loadReferenceData();
            clearForm();
            setFeedback("Pedido #" + pedido.getIdPedido() + " registrado correctamente.");
        } catch (IllegalArgumentException exception) {
            setFeedback(exception.getMessage());
        } catch (SQLException exception) {
            showError("No se pudo registrar el pedido.", exception);
        }
    }

    @FXML
    private void updateOrder() {
        if (selectedOrder == null) {
            setFeedback("Selecciona un pedido de la tabla para editarlo.");
            return;
        }
        try {
            Pedido pedido = buildOrder(selectedOrder.getIdPedido());
            if (!orderRepository.update(pedido)) {
                setFeedback("El pedido ya no existe; actualiza la tabla.");
                return;
            }
            loadReferenceData();
            clearForm();
            setFeedback("Pedido actualizado correctamente.");
        } catch (IllegalArgumentException exception) {
            setFeedback(exception.getMessage());
        } catch (SQLException exception) {
            showError("No se pudo actualizar el pedido.", exception);
        }
    }

    @FXML
    private void deleteOrder() {
        if (selectedOrder == null) {
            setFeedback("Selecciona un pedido de la tabla.");
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Eliminar pedido");
        confirmation.setHeaderText("¿Eliminar el pedido #" + selectedOrder.getIdPedido() + "?");
        confirmation.setContentText(
                "Se eliminará su detalle y el rollo volverá a estar disponible.");
        if (confirmation.showAndWait().orElse(null) != ButtonType.OK) {
            return;
        }
        try {
            orderRepository.delete(selectedOrder.getIdPedido());
            loadReferenceData();
            clearForm();
            setFeedback("Pedido eliminado.");
        } catch (SQLException exception) {
            showError("No se pudo eliminar el pedido.", exception);
        }
    }

    @FXML
    private void addClient() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Nuevo cliente");
        dialog.setHeaderText("Registrar cliente");
        dialog.setContentText("Nombre:");
        Optional<String> answer = dialog.showAndWait();
        if (answer.isEmpty() || answer.get().isBlank()) {
            return;
        }
        try {
            Cliente client = new Cliente(answer.get().trim(), "", "");
            clientRepository.save(client);
            loadReferenceData();
            clientCombo.getSelectionModel().select(
                    clients.stream().filter(item -> item.getIdCliente() == client.getIdCliente())
                            .findFirst().orElse(null));
            setFeedback("Cliente agregado.");
        } catch (SQLException exception) {
            showError("No se pudo agregar el cliente.", exception);
        }
    }

    @FXML
    private void clearForm() {
        selectedOrder = null;
        orderTable.getSelectionModel().clearSelection();
        clientCombo.getSelectionModel().clearSelection();
        materialCombo.setItems(FXCollections.observableArrayList(availableMaterials()));
        materialCombo.getSelectionModel().clearSelection();
        serviceCombo.getSelectionModel().clearSelection();
        quantityField.setText("1");
        receivedDatePicker.setValue(LocalDate.now());
        deliveryDatePicker.setValue(null);
        stateCombo.setValue(EstadoPedido.RECIBIDO);
        observationsArea.clear();
        updateButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    private Pedido buildOrder(int id) {
        Cliente client = clientCombo.getValue();
        MaterialFotografico material = materialCombo.getValue();
        ServicioFotografico service = serviceCombo.getValue();
        if (client == null) {
            throw new IllegalArgumentException("Selecciona un cliente.");
        }
        if (material == null) {
            throw new IllegalArgumentException("Selecciona un rollo disponible.");
        }
        if (service == null) {
            throw new IllegalArgumentException("Selecciona el servicio solicitado.");
        }
        int quantity = parseQuantity(quantityField.getText());
        DetallePedido detail = new DetallePedido(
                service.getIdServicio(), quantity, BigDecimal.ZERO);
        detail.setSubtotal(detail.calcularSubtotal(service.getPrecio()));
        detail.setServicio(service);
        Pedido pedido = new Pedido(id, client.getIdCliente(), material.getIdMaterial(),
                receivedDatePicker.getValue(), deliveryDatePicker.getValue(),
                stateCombo.getValue(), observationsArea.getText().trim(), detail);
        pedido.setCliente(client);
        pedido.setMaterial(material);
        return pedido;
    }

    private int parseQuantity(String value) {
        try {
            int quantity = Integer.parseInt(value.trim());
            if (quantity > 0) {
                return quantity;
            }
        } catch (NumberFormatException ignored) {
            // Si la cantidad no tiene sentido, le avisamos antes de continuar.
        }
        throw new IllegalArgumentException("La cantidad debe ser un entero mayor a cero.");
    }

    private List<MaterialFotografico> availableMaterials() {
        return materials.stream()
                .filter(material -> "Disponible".equals(material.getEstado()))
                .toList();
    }

    private void selectOrder(Pedido order) {
        selectedOrder = order;
        boolean selected = order != null;
        updateButton.setDisable(!selected);
        deleteButton.setDisable(!selected);
        if (!selected) {
            return;
        }
        clientCombo.getSelectionModel().select(findClient(order.getIdCliente()));
        order.setCliente(clientCombo.getValue());
        List<MaterialFotografico> selectableMaterials = new ArrayList<>(availableMaterials());
        MaterialFotografico assignedMaterial = findMaterial(order.getIdMaterial());
        if (assignedMaterial != null && !selectableMaterials.contains(assignedMaterial)) {
            selectableMaterials.add(assignedMaterial);
        }
        materialCombo.getItems().setAll(selectableMaterials);
        materialCombo.getSelectionModel().select(findMaterial(order.getIdMaterial()));
        order.setMaterial(materialCombo.getValue());
        serviceCombo.getSelectionModel().select(findService(order.getDetallePedido()));
        if (order.getDetallePedido() != null) {
            quantityField.setText(Integer.toString(order.getDetallePedido().getCantidad()));
        }
        receivedDatePicker.setValue(order.getFechaRecepcion());
        deliveryDatePicker.setValue(order.getFechaEntrega());
        stateCombo.setValue(order.getEstado());
        observationsArea.setText(order.getObservaciones());
    }

    private Cliente findClient(int id) {
        return clients.stream().filter(client -> client.getIdCliente() == id)
                .findFirst().orElse(null);
    }

    private MaterialFotografico findMaterial(int id) {
        return materials.stream().filter(material -> material.getIdMaterial() == id)
                .findFirst().orElse(null);
    }

    private ServicioFotografico findService(DetallePedido detail) {
        if (detail == null) {
            return null;
        }
        return services.stream().filter(service -> service.getIdServicio() == detail.getIdServicio())
                .findFirst().orElse(null);
    }

    private void filterOrders(String rawQuery) {
        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        orderItems.setAll(orders);
        filteredOrders.setPredicate(order -> query.isEmpty()
                || searchableText(order).contains(query));
    }

    private String searchableText(Pedido order) {
        String service = order.getDetallePedido() == null
                ? "" : order.getDetallePedido().getNombreServicio();
        return (order.getIdPedido() + " " + clientName(order.getIdCliente()) + " "
                + materialName(order.getIdMaterial()) + " " + service + " "
                + stateName(order.getEstado()))
                .toLowerCase(Locale.ROOT);
    }

    private String clientName(int id) {
        return clients.stream().filter(client -> client.getIdCliente() == id)
                .map(Cliente::getNombre).findFirst().orElse("#" + id);
    }

    private String materialName(int id) {
        return materials.stream().filter(material -> material.getIdMaterial() == id)
                .map(material -> "#" + id + " · " + material.getMarca() + " · "
                        + formatName(material))
                .findFirst().orElse("#" + id);
    }

    private String formatName(MaterialFotografico material) {
        String type = material instanceof PeliculaColor ? "Color" : "Blanco y negro";
        String format = material.getFormato().name().equals("MM35") ? "35 mm" : "120";
        return type + " " + format;
    }

    private String formatDate(LocalDate date) {
        return date == null ? "—" : date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private String stateName(EstadoPedido state) {
        if (state == null) {
            return "";
        }
        return switch (state) {
            case RECIBIDO -> "Recibido";
            case EN_PROCESO -> "En proceso";
            case LISTO -> "Listo";
            case ENTREGADO -> "Entregado";
        };
    }

    private void setFeedback(String message) {
        feedbackLabel.setText(message == null ? "" : message);
    }

    private void showError(String message, Exception exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("AnalogLab · Pedidos");
        alert.setHeaderText(message);
        alert.setContentText(exception.getMessage());
        alert.showAndWait();
    }
}
