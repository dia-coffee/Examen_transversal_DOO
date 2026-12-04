package app;

import controller.MainController;
import dao.ContratanteDAO;
import dao.ContratanteMySQLDAO;
import dao.OrdenLimpiezaDAO;
import dao.OrdenLimpiezaMySQLDAO;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import repository.RutaLimpiaRepository;

public class App extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        ContratanteDAO contratanteDAO = new ContratanteMySQLDAO();
        OrdenLimpiezaDAO ordenDAO = new OrdenLimpiezaMySQLDAO();
        RutaLimpiaRepository repository = new RutaLimpiaRepository(ordenDAO, contratanteDAO);

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/main-view.fxml"));
        loader.setControllerFactory(tipoControlador -> {
            if (tipoControlador == MainController.class) {
                return new MainController(repository);
            }
            try {
                return tipoControlador.getDeclaredConstructor().newInstance();
            } catch (Exception e) {
                throw new RuntimeException("No se pudo instanciar el controlador: " + tipoControlador.getName(), e);
            }
        });

        Parent root = loader.load();
        Scene scene = new Scene(root);
        stage.setTitle("RutaLimpia — Sistema de Gestión de Limpieza");
        stage.setScene(scene);
        stage.setMinWidth(980);
        stage.setMinHeight(640);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}