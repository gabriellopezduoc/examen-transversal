package cl.duoc.analoglab.controller;

import cl.duoc.analoglab.model.FormatoPelicula;
import cl.duoc.analoglab.model.MaterialFotografico;
import cl.duoc.analoglab.model.PeliculaBlancoNegro;
import cl.duoc.analoglab.model.PeliculaColor;
import cl.duoc.analoglab.model.Procesable;
import cl.duoc.analoglab.repository.MaterialFotograficoRepository;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

public class MainController {

    @FXML private TableView<MaterialFotografico> materialTable;
    @FXML private TableColumn<MaterialFotografico, Number> idColumn;
    @FXML private TableColumn<MaterialFotografico, String> typeColumn;
    @FXML private TableColumn<MaterialFotografico, String> brandColumn;
    @FXML private TableColumn<MaterialFotografico, String> formatColumn;
    @FXML private TableColumn<MaterialFotografico, Number> isoColumn;
    @FXML private TableColumn<MaterialFotografico, Number> exposuresColumn;
    @FXML private TableColumn<MaterialFotografico, String> processColumn;
    @FXML private TableColumn<MaterialFotografico, String> stateColumn;
    @FXML private TextField filterField;
    @FXML private ComboBox<String> typeCombo;
    @FXML private TextField brandField;
    @FXML private ComboBox<FormatoPelicula> formatCombo;
    @FXML private TextField isoField;
    @FXML private TextField exposuresField;
    @FXML private ComboBox<String> stateCombo;
    @FXML private VBox colorFields;
    @FXML private VBox bwFields;
    @FXML private TextField colorProcessField;
    @FXML private TextField colorProfileField;
    @FXML private TextField emulsionField;
    @FXML private TextField developerField;
    @FXML private Label feedbackLabel;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;

    private final MaterialFotograficoRepository repository =
            new MaterialFotograficoRepository();
    private final ObservableList<MaterialFotografico> materialItems =
            FXCollections.observableArrayList();
    private FilteredList<MaterialFotografico> filteredMaterials;
    private List<MaterialFotografico> materials = List.of();
    private MaterialFotografico selectedMaterial;

    @FXML
    private void initialize() {
        typeCombo.setItems(FXCollections.observableArrayList(
                "Película color", "Película blanco y negro"));
        typeCombo.setValue("Película color");
        formatCombo.setItems(FXCollections.observableArrayList(FormatoPelicula.values()));
        formatCombo.setValue(FormatoPelicula.MM35);
        stateCombo.setItems(FXCollections.observableArrayList(
                "Disponible", "En proceso", "Procesado"));
        stateCombo.setValue("Disponible");

        idColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleIntegerProperty(
                        cell.getValue().getIdMaterial()));
        typeColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(typeName(cell.getValue())));
        brandColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(cell.getValue().getMarca()));
        formatColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(
                        formatName(cell.getValue().getFormato())));
        isoColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleIntegerProperty(
                        cell.getValue().getSensibilidadISO()));
        exposuresColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleIntegerProperty(
                        cell.getValue().getNumeroExposiciones()));
        processColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(
                        processName(cell.getValue())));
        stateColumn.setCellValueFactory(cell ->
                new javafx.beans.property.SimpleStringProperty(cell.getValue().getEstado()));

        filteredMaterials = new FilteredList<>(materialItems, material -> true);
        materialTable.setItems(filteredMaterials);
        filterField.textProperty().addListener((observable, oldValue, newValue) -> {
            String query = newValue == null ? "" : newValue.trim().toLowerCase(Locale.ROOT);
            filteredMaterials.setPredicate(material -> query.isEmpty()
                    || searchableText(material).contains(query));
        });
        typeCombo.valueProperty().addListener(
                (observable, oldValue, newValue) -> updateSubtypeFields());
        materialTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, material) -> selectMaterial(material));
        updateSubtypeFields();
        refreshMaterials();
    }

    @FXML
    private void refreshMaterials() {
        try {
            materials = repository.findAll();
            materialItems.setAll(materials);
            setFeedback(materials.size() + " rollo(s) registrados.");
        } catch (SQLException exception) {
            setFeedback("No se pudieron cargar los materiales.");
            showError("Revisa la conexión y ejecuta database/schema.sql.", exception);
        }
    }

    @FXML
    private void saveMaterial() {
        try {
            MaterialFotografico material = buildMaterial(0);
            repository.save(material);
            refreshMaterials();
            clearForm();
            setFeedback("Material registrado correctamente.");
        } catch (IllegalArgumentException exception) {
            setFeedback(exception.getMessage());
        } catch (SQLException exception) {
            showError("No se pudo registrar el material.", exception);
        }
    }

    @FXML
    private void updateMaterial() {
        if (selectedMaterial == null) {
            setFeedback("Selecciona un material de la tabla para editarlo.");
            return;
        }
        try {
            MaterialFotografico material = buildMaterial(selectedMaterial.getIdMaterial());
            if (!repository.update(material)) {
                setFeedback("El material ya no existe; actualiza la tabla.");
                return;
            }
            refreshMaterials();
            clearForm();
            setFeedback("Material actualizado correctamente.");
        } catch (IllegalArgumentException exception) {
            setFeedback(exception.getMessage());
        } catch (SQLException exception) {
            showError("No se pudo actualizar el material.", exception);
        }
    }

    @FXML
    private void deleteMaterial() {
        if (selectedMaterial == null) {
            setFeedback("Selecciona un material de la tabla.");
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Eliminar material");
        confirmation.setHeaderText("¿Eliminar el rollo " + selectedMaterial.getMarca() + "?");
        confirmation.setContentText(
                "No se puede eliminar si ya forma parte de un pedido.");
        if (confirmation.showAndWait().orElse(null) != javafx.scene.control.ButtonType.OK) {
            return;
        }
        try {
            repository.delete(selectedMaterial.getIdMaterial());
            refreshMaterials();
            clearForm();
            setFeedback("Material eliminado.");
        } catch (SQLException exception) {
            showError("No se pudo eliminar: el material puede estar asociado a un pedido.",
                    exception);
        }
    }

    @FXML
    private void clearForm() {
        selectedMaterial = null;
        materialTable.getSelectionModel().clearSelection();
        brandField.clear();
        isoField.clear();
        exposuresField.clear();
        colorProcessField.clear();
        colorProfileField.clear();
        emulsionField.clear();
        developerField.clear();
        typeCombo.setValue("Película color");
        formatCombo.setValue(FormatoPelicula.MM35);
        stateCombo.setValue("Disponible");
        updateButton.setDisable(true);
        deleteButton.setDisable(true);
    }

    @FXML
    private void openOrders() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/cl/duoc/analoglab/view/order-view.fxml"));
            Stage stage = new Stage();
            stage.setTitle("AnalogLab · Gestión de pedidos");
            stage.initModality(Modality.NONE);
            stage.initOwner(materialTable.getScene().getWindow());
            stage.setScene(new Scene(loader.load()));
            stage.setMinWidth(980);
            stage.setMinHeight(680);
            stage.setOnHidden(event -> refreshMaterials());
            stage.show();
        } catch (IOException exception) {
            showError("No se pudo abrir la ventana de pedidos.", exception);
        }
    }

    private MaterialFotografico buildMaterial(int id) {
        String marca = brandField.getText().trim();
        FormatoPelicula formato = formatCombo.getValue();
        int iso = parsePositiveInt(isoField.getText(), "La sensibilidad ISO");
        int exposures = parsePositiveInt(exposuresField.getText(), "Las exposiciones");
        String estado = stateCombo.getValue();
        if ("Película color".equals(typeCombo.getValue())) {
            return new PeliculaColor(id, marca, formato, iso, exposures, estado,
                    colorProcessField.getText().trim(), colorProfileField.getText().trim());
        }
        return new PeliculaBlancoNegro(id, marca, formato, iso, exposures, estado,
                emulsionField.getText().trim(), developerField.getText().trim());
    }

    private int parsePositiveInt(String value, String fieldName) {
        try {
            int parsed = Integer.parseInt(value.trim());
            if (parsed > 0) {
                return parsed;
            }
        } catch (NumberFormatException ignored) {
            // Si el número no sirve, le contamos a la persona qué debe corregir.
        }
        throw new IllegalArgumentException(fieldName + " debe ser un número entero mayor a cero.");
    }

    private void selectMaterial(MaterialFotografico material) {
        selectedMaterial = material;
        boolean selected = material != null;
        updateButton.setDisable(!selected);
        deleteButton.setDisable(!selected);
        if (!selected) {
            return;
        }
        typeCombo.setValue(material instanceof PeliculaColor
                ? "Película color" : "Película blanco y negro");
        brandField.setText(material.getMarca());
        formatCombo.setValue(material.getFormato());
        isoField.setText(Integer.toString(material.getSensibilidadISO()));
        exposuresField.setText(Integer.toString(material.getNumeroExposiciones()));
        stateCombo.setValue(material.getEstado());
        if (material instanceof PeliculaColor color) {
            colorProcessField.setText(color.getProcesoColor());
            colorProfileField.setText(color.getPerfilColor());
        } else if (material instanceof PeliculaBlancoNegro blancoNegro) {
            emulsionField.setText(blancoNegro.getTipoEmulsion());
            developerField.setText(blancoNegro.getReveladorRecomendado());
        }
    }

    private void updateSubtypeFields() {
        boolean isColor = "Película color".equals(typeCombo.getValue());
        colorFields.setVisible(isColor);
        colorFields.setManaged(isColor);
        bwFields.setVisible(!isColor);
        bwFields.setManaged(!isColor);
    }

    private String typeName(MaterialFotografico material) {
        return material instanceof PeliculaColor ? "Color" : "Blanco y negro";
    }

    private String formatName(FormatoPelicula format) {
        return format == FormatoPelicula.MM35 ? "35 mm" : "120";
    }

    private String processName(MaterialFotografico material) {
        String processName = material.obtenerTipoRevelado();
        if (material instanceof Procesable procesable) {
            String specificProcess = procesable.obtenerProcesoRevelado();
            return processName.equals(specificProcess)
                    ? processName
                    : processName + " · " + specificProcess;
        }
        return processName;
    }

    private String searchableText(MaterialFotografico material) {
        return (typeName(material) + " " + material.getMarca() + " "
                + formatName(material.getFormato()) + " "
                + material.getSensibilidadISO() + " "
                + material.getEstado() + " " + processName(material))
                .toLowerCase(Locale.ROOT);
    }

    private void setFeedback(String message) {
        feedbackLabel.setText(message == null ? "" : message);
    }

    private void showError(String message, Exception exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("AnalogLab");
        alert.setHeaderText(message);
        alert.setContentText(exception.getMessage());
        alert.showAndWait();
    }
}
