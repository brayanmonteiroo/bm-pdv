package br.com.mercadinho.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.Objects;

public final class ViewNavigator {

    private static Stage stage;

    private ViewNavigator() {
    }

    public static void init(Stage primaryStage) {
        stage = primaryStage;
    }

    public static void showLogin() {
        load("/fxml/login.fxml", 480, 360, false);
    }

    public static void showHome() {
        load("/fxml/home.fxml", 960, 640, true);
    }

    public static void showUsers() {
        load("/fxml/users.fxml", 960, 640, true);
    }

    public static void showProducts() {
        load("/fxml/products.fxml", 960, 640, true);
    }

    public static void showSale() {
        load("/fxml/sale.fxml", 1024, 700, true);
    }

    public static void showCash() {
        load("/fxml/cash.fxml", 1100, 760, true);
    }

    public static void showCustomers() {
        load("/fxml/customers.fxml", 960, 640, true);
    }

    private static void load(String fxmlPath, double width, double height, boolean resizable) {
        try {
            URL resource = Objects.requireNonNull(
                    ViewNavigator.class.getResource(fxmlPath),
                    "FXML não encontrado: " + fxmlPath
            );
            Parent root = FXMLLoader.load(resource);
            Scene scene = stage.getScene();
            if (scene == null) {
                scene = new Scene(root, width, height);
                URL css = ViewNavigator.class.getResource("/css/app.css");
                if (css != null) {
                    scene.getStylesheets().add(css.toExternalForm());
                }
                stage.setScene(scene);
            } else {
                scene.setRoot(root);
                stage.setWidth(Math.max(stage.getWidth(), width));
                stage.setHeight(Math.max(stage.getHeight(), height));
            }
            stage.setResizable(resizable);
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao carregar tela: " + fxmlPath, e);
        }
    }
}
