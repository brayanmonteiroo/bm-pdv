package br.com.mercadinho;

import br.com.mercadinho.util.AppIcons;
import br.com.mercadinho.util.Database;
import br.com.mercadinho.util.ViewNavigator;
import javafx.application.Application;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage primaryStage) {
        Database.initialize();
        AppIcons.applyTo(primaryStage);
        ViewNavigator.init(primaryStage);
        ViewNavigator.showLogin();
        primaryStage.setTitle("BM PDV");
        primaryStage.setMinWidth(480);
        primaryStage.setMinHeight(360);
        primaryStage.show();
    }

    @Override
    public void stop() {
        Database.close();
    }
}
