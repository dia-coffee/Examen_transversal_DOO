package controller;

import dao.ContratanteMySQLDAO;
import dao.OrdenLimpiezaMySQLDAO;
import dao.PersistenciaException;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.stage.Modality;
import javafx.stage.Stage;
import model.OrdenLimpieza;
import model.ValidacionException;
import repository.RutaLimpiaRepository;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class MainController {

    @FXML private Label lblTotalOrdenes;
    @FXML private Label lblPendientes;
    @FXML private Label lblEnProceso;
    @FXML private Label lblTotalGeneral;

    @FXML private TextField txtBuscar;
    @FXML private ComboBox<String> cmbFiltroEstado;
    @FXML private TableView<OrdenLimpieza> tablaOrdenes;
    @FXML private TableColumn<OrdenLimpieza, String> colCodigo;
    @FXML private TableColumn<OrdenLimpieza, String> colTipo;
    @FXML private TableColumn<OrdenLimpieza, String> colContratante;
    @FXML private TableColumn<OrdenLimpieza, String> colDescripcion;
    @FXML private TableColumn<OrdenLimpieza, String> colVisitas;
    @FXML private TableColumn<OrdenLimpieza, String> colEstado;
    @FXML private TableColumn<OrdenLimpieza, String> colValor;
    @FXML private TextArea txtResumen;
    @FXML private Label lblEstadoBarra;

    private final RutaLimpiaRepository repository;
    private final ObservableList<OrdenLimpieza> datosTabla = FXCollections.observableArrayList();

    public MainController() {
        this(new RutaLimpiaRepository(new OrdenLimpiezaMySQLDAO(), new ContratanteMySQLDAO()));
    }

    public MainController(RutaLimpiaRepository repository) {
        this.repository = Objects.requireNonNull(repository, "RutaLimpiaRepository no puede ser nulo.");
    }

    @FXML
    public void initialize() {
        configurarColumnas();
        configurarInteraccionTabla();
        configurarFiltros();
        recargarTabla();

        tablaOrdenes.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
            if (actual != null) {
                txtResumen.setText(actual.obtenerResumen());
            } else {
                txtResumen.clear();
            }
        });
    }

    private void configurarColumnas() {
        colCodigo.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCodigo()));
        colTipo.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTipo()));
        colContratante.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getContratante().getCodigo() + " - " + data.getValue().getContratante().getNombre()
        ));
        colDescripcion.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDescripcion()));
        colVisitas.setCellValueFactory(data -> new SimpleStringProperty(
                String.valueOf(data.getValue().getCantidadVisitas())
        ));
        colEstado.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getEstado()));
        colValor.setCellValueFactory(data -> new SimpleStringProperty(
                String.format("$%,.0f", data.getValue().calcularValor())
        ));

        // Píldoras visuales de color para la columna Estado
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String estado, boolean empty) {
                super.updateItem(estado, empty);
                if (empty || estado == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label badge = new Label(estado);
                    badge.getStyleClass().clear();
                    switch (estado.toUpperCase()) {
                        case "PENDIENTE" -> badge.getStyleClass().add("badge-pendiente");
                        case "EN PROCESO" -> badge.getStyleClass().add("badge-proceso");
                        default -> badge.getStyleClass().add("badge-finalizada");
                    }
                    setGraphic(badge);
                    setAlignment(Pos.CENTER);
                    setText(null);
                }
            }
        });

        tablaOrdenes.setItems(datosTabla);
    }

    private void configurarInteraccionTabla() {
        tablaOrdenes.setRowFactory(tv -> {
            TableRow<OrdenLimpieza> row = new TableRow<>();

            ContextMenu menuContextual = new ContextMenu();
            MenuItem itemEditar = new MenuItem("Editar orden");
            itemEditar.setOnAction(e -> onEditarOrden());

            MenuItem itemAvanzar = new MenuItem("Avanzar estado");
            itemAvanzar.setOnAction(e -> onCambiarEstado());

            MenuItem itemEliminar = new MenuItem("Eliminar orden");
            itemEliminar.setOnAction(e -> onEliminarOrden());

            menuContextual.getItems().addAll(itemEditar, itemAvanzar, itemEliminar);

            row.contextMenuProperty().bind(
                    Bindings.when(row.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(menuContextual)
            );

            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    abrirFormulario(row.getItem());
                }
            });

            return row;
        });

        tablaOrdenes.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.DELETE) {
                onEliminarOrden();
            } else if (event.getCode() == KeyCode.ENTER) {
                onEditarOrden();
            }
        });
    }

    private void configurarFiltros() {
        cmbFiltroEstado.setItems(FXCollections.observableArrayList(
                "TODOS", "PENDIENTE", "EN PROCESO", "FINALIZADA"
        ));
        cmbFiltroEstado.setValue("TODOS");

        txtBuscar.textProperty().addListener((obs, oldVal, newVal) -> recargarTabla());
        cmbFiltroEstado.valueProperty().addListener((obs, oldVal, newVal) -> recargarTabla());
    }

    private void recargarTabla() {
        try {
            String texto = txtBuscar.getText();
            String estado = cmbFiltroEstado.getValue();
            List<OrdenLimpieza> filtradas = repository.buscar(texto, estado);
            List<OrdenLimpieza> todas = repository.listarOrdenes();

            long pendientes = todas.stream().filter(o -> "PENDIENTE".equalsIgnoreCase(o.getEstado())).count();
            long enProceso = todas.stream().filter(o -> "EN PROCESO".equalsIgnoreCase(o.getEstado())).count();

            datosTabla.setAll(filtradas);
            lblTotalOrdenes.setText(String.valueOf(todas.size()));
            lblPendientes.setText(String.valueOf(pendientes));
            lblEnProceso.setText(String.valueOf(enProceso));
            lblTotalGeneral.setText(String.format("$%,.0f", repository.calcularTotalGeneral()));
            lblEstadoBarra.setText("Mostrando " + filtradas.size() + " de " + todas.size() + " órdenes.");
        } catch (PersistenciaException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error de Base de Datos", e.getMessage());
        }
    }

    @FXML
    private void onLimpiarFiltros() {
        txtBuscar.clear();
        cmbFiltroEstado.setValue("TODOS");
    }

    @FXML
    private void onRecargar() {
        recargarTabla();
    }

    @FXML
    private void onCopiarResumen() {
        String resumen = txtResumen.getText();
        if (resumen == null || resumen.isBlank()) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Sin selección", "Seleccione una orden para copiar su resumen.");
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(resumen);
        Clipboard.getSystemClipboard().setContent(content);
        lblEstadoBarra.setText("Resumen copiado al portapapeles.");
    }

    @FXML
    private void onNuevaOrden() {
        abrirFormulario(null);
    }

    @FXML
    private void onEditarOrden() {
        OrdenLimpieza seleccionada = tablaOrdenes.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección requerida", "Seleccione una orden en la tabla para editar.");
            return;
        }
        abrirFormulario(seleccionada);
    }

    @FXML
    private void onCambiarEstado() {
        OrdenLimpieza seleccionada = tablaOrdenes.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección requerida", "Seleccione una orden para avanzar su estado.");
            return;
        }

        String siguienteEstado = switch (seleccionada.getEstado().toUpperCase()) {
            case "PENDIENTE" -> "EN PROCESO";
            case "EN PROCESO" -> "FINALIZADA";
            default -> "PENDIENTE";
        };

        try {
            seleccionada.setEstado(siguienteEstado);
            repository.actualizarOrden(seleccionada);
            recargarTabla();
            lblEstadoBarra.setText("Estado de " + seleccionada.getCodigo() + " actualizado a " + siguienteEstado + ".");
        } catch (ValidacionException | PersistenciaException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "No se pudo actualizar el estado", e.getMessage());
        }
    }

    @FXML
    private void onEliminarOrden() {
        OrdenLimpieza seleccionada = tablaOrdenes.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selección requerida", "Seleccione una orden para eliminar.");
            return;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.setTitle("Confirmar eliminación");
        confirmacion.setHeaderText("¿Eliminar la orden " + seleccionada.getCodigo() + "?");
        confirmacion.setContentText("Esta acción eliminará el registro de MySQL de forma permanente.");
        aplicarEstilo(confirmacion);

        Optional<ButtonType> resultado = confirmacion.showAndWait();
        if (resultado.isPresent() && resultado.get() == ButtonType.OK) {
            try {
                repository.eliminarOrden(seleccionada.getCodigo());
                recargarTabla();
                txtResumen.clear();
                lblEstadoBarra.setText("Orden " + seleccionada.getCodigo() + " eliminada.");
            } catch (PersistenciaException e) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error al eliminar", e.getMessage());
            }
        }
    }

    private void abrirFormulario(OrdenLimpieza ordenEditar) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/formulario-orden.fxml"));
            Parent root = loader.load();

            FormularioOrdenController controller = loader.getController();
            controller.inicializarDatos(repository, ordenEditar);

            Stage stage = new Stage();
            stage.setTitle(ordenEditar == null ? "Nueva Orden de Limpieza" : "Editar Orden " + ordenEditar.getCodigo());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.showAndWait();

            if (controller.isGuardadoExitoso()) {
                recargarTabla();
            }
        } catch (IOException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error de interfaz", "No se pudo abrir el formulario: " + e.getMessage());
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        aplicarEstilo(alert);
        alert.showAndWait();
    }

    private void aplicarEstilo(Alert alert) {
        var cssUrl = getClass().getResource("/view/estilos.css");
        if (cssUrl != null) {
            alert.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }
    }
}