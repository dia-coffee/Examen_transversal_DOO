package controller;

import dao.ContratanteMySQLDAO;
import dao.OrdenLimpiezaMySQLDAO;
import dao.PersistenciaException;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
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
    @FXML private Label lblTotalGeneral;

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

        tablaOrdenes.setItems(datosTabla);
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

            datosTabla.setAll(filtradas);
            lblTotalGeneral.setText(String.format("Total General: $%,.0f", repository.calcularTotalGeneral()));
            lblEstadoBarra.setText("Mostrando " + filtradas.size() + " orden(es).");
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
        confirmacion.setContentText("Se eliminará de forma permanente de MySQL.");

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
        alert.showAndWait();
    }
}