package controller;

import dao.PersistenciaException;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import model.Contratante;
import model.LimpiezaTapices;
import model.LimpiezaVidrios;
import model.OrdenLimpieza;
import model.ValidacionException;
import repository.RutaLimpiaRepository;

public class FormularioOrdenController {

    @FXML private Label lblTitulo;
    @FXML private TextField txtCodigo;
    @FXML private ComboBox<String> cmbTipo;
    @FXML private ComboBox<Contratante> cmbContratante;
    @FXML private CheckBox chkNuevoContratante;

    @FXML private VBox boxNuevoContratante;
    @FXML private TextField txtNuevoContratanteCodigo;
    @FXML private TextField txtNuevoContratanteNombre;
    @FXML private TextField txtNuevoContratanteCorreo;

    @FXML private TextField txtDescripcion;
    @FXML private TextField txtCantidadVisitas;
    @FXML private ComboBox<String> cmbEstado;

    @FXML private VBox boxVidrios;
    @FXML private TextField txtMetrosCuadrados;
    @FXML private ComboBox<String> cmbAcceso;

    @FXML private VBox boxTapices;
    @FXML private ComboBox<String> cmbMaterial;
    @FXML private ComboBox<String> cmbTratamiento;

    private RutaLimpiaRepository repository;
    private OrdenLimpieza ordenEnEdicion;
    private boolean guardadoExitoso = false;

    @FXML
    public void initialize() {
        cmbTipo.setItems(FXCollections.observableArrayList("VIDRIOS", "TAPICES"));
        cmbTipo.setValue("VIDRIOS");

        cmbEstado.setItems(FXCollections.observableArrayList("PENDIENTE", "EN PROCESO", "FINALIZADA"));
        cmbEstado.setValue("PENDIENTE");

        cmbAcceso.setItems(FXCollections.observableArrayList("NORMAL", "ESPECIAL"));
        cmbAcceso.setValue("NORMAL");

        cmbMaterial.setItems(FXCollections.observableArrayList("TELA", "CUERO"));
        cmbMaterial.setValue("TELA");

        cmbTratamiento.setItems(FXCollections.observableArrayList("NORMAL", "PROFUNDO"));
        cmbTratamiento.setValue("NORMAL");

        cmbContratante.setConverter(new StringConverter<>() {
            @Override
            public String toString(Contratante c) {
                return c == null ? "" : c.getCodigo() + " - " + c.getNombre();
            }

            @Override
            public Contratante fromString(String string) {
                return null;
            }
        });

        cmbTipo.valueProperty().addListener((obs, oldVal, newVal) -> actualizarPanelSubtipo(newVal));
        chkNuevoContratante.selectedProperty().addListener((obs, oldVal, esNuevo) -> actualizarPanelContratante(esNuevo));
    }

    public void inicializarDatos(RutaLimpiaRepository repository, OrdenLimpieza ordenEditar) {
        this.repository = repository;
        this.ordenEnEdicion = ordenEditar;

        try {
            cmbContratante.setItems(FXCollections.observableArrayList(repository.listarContratantes()));
        } catch (PersistenciaException e) {
            mostrarError("Error al cargar contratantes", e.getMessage());
        }

        if (ordenEditar != null) {
            lblTitulo.setText("Editar Orden " + ordenEditar.getCodigo());
            txtCodigo.setText(ordenEditar.getCodigo());
            txtCodigo.setDisable(true);
            cmbTipo.setDisable(true);
            chkNuevoContratante.setVisible(false);
            chkNuevoContratante.setManaged(false);
            cmbContratante.setValue(ordenEditar.getContratante());
            txtDescripcion.setText(ordenEditar.getDescripcion());
            txtCantidadVisitas.setText(String.valueOf(ordenEditar.getCantidadVisitas()));
            cmbEstado.setValue(ordenEditar.getEstado());

            if (ordenEditar instanceof LimpiezaVidrios vidrios) {
                cmbTipo.setValue("VIDRIOS");
                txtMetrosCuadrados.setText(String.valueOf(vidrios.getMetrosCuadrados()));
                cmbAcceso.setValue(vidrios.getAcceso());
            } else if (ordenEditar instanceof LimpiezaTapices tapices) {
                cmbTipo.setValue("TAPICES");
                cmbMaterial.setValue(tapices.getMaterial());
                cmbTratamiento.setValue(tapices.getTratamiento());
            }
        }
    }

    private void actualizarPanelContratante(boolean esNuevo) {
        cmbContratante.setDisable(esNuevo);
        boxNuevoContratante.setVisible(esNuevo);
        boxNuevoContratante.setManaged(esNuevo);
        if (txtCodigo.getScene() != null && txtCodigo.getScene().getWindow() instanceof Stage stage) {
            stage.sizeToScene();
        }
    }

    private void actualizarPanelSubtipo(String tipo) {
        boolean esVidrios = "VIDRIOS".equals(tipo);
        boxVidrios.setVisible(esVidrios);
        boxVidrios.setManaged(esVidrios);
        boxTapices.setVisible(!esVidrios);
        boxTapices.setManaged(!esVidrios);
        if (txtCodigo.getScene() != null && txtCodigo.getScene().getWindow() instanceof Stage stage) {
            stage.sizeToScene();
        }
    }

    @FXML
    private void onGuardar() {
        try {
            Contratante contratante;
            if (chkNuevoContratante.isSelected()) {
                contratante = new Contratante(
                        txtNuevoContratanteCodigo.getText(),
                        txtNuevoContratanteNombre.getText(),
                        txtNuevoContratanteCorreo.getText()
                );
                repository.registrarContratante(contratante);

                // Dejarlo seleccionado en el combo por si algún campo de la orden requiere corrección
                cmbContratante.getItems().add(contratante);
                cmbContratante.setValue(contratante);
                chkNuevoContratante.setSelected(false);
            } else {
                contratante = cmbContratante.getValue();
                if (contratante == null) {
                    throw new ValidacionException("Debe seleccionar un contratante existente o crear uno nuevo.");
                }
            }

            String codigo = txtCodigo.getText();
            String descripcion = txtDescripcion.getText();
            int visitas = parsearEntero(txtCantidadVisitas.getText(), "La cantidad de visitas debe ser un número entero (1 a 100).");
            String estado = cmbEstado.getValue();

            OrdenLimpieza orden;
            if ("VIDRIOS".equals(cmbTipo.getValue())) {
                int metros = parsearEntero(txtMetrosCuadrados.getText(), "Los metros cuadrados deben ser un número entero (1 a 500).");
                orden = new LimpiezaVidrios(
                        codigo, descripcion, visitas, estado, contratante,
                        metros, cmbAcceso.getValue()
                );
            } else {
                orden = new LimpiezaTapices(
                        codigo, descripcion, visitas, estado, contratante,
                        cmbMaterial.getValue(), cmbTratamiento.getValue()
                );
            }

            if (ordenEnEdicion == null) {
                repository.registrarOrden(orden);
            } else {
                repository.actualizarOrden(orden);
            }

            guardadoExitoso = true;
            cerrarVentana();
        } catch (ValidacionException | PersistenciaException e) {
            mostrarError("No se pudo guardar la orden", e.getMessage());
        }
    }

    @FXML
    private void onCancelar() {
        cerrarVentana();
    }

    public boolean isGuardadoExitoso() {
        return guardadoExitoso;
    }

    private int parsearEntero(String texto, String mensajeError) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (Exception e) {
            throw new ValidacionException(mensajeError);
        }
    }

    private void cerrarVentana() {
        Stage stage = (Stage) txtCodigo.getScene().getWindow();
        stage.close();
    }

    private void mostrarError(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}