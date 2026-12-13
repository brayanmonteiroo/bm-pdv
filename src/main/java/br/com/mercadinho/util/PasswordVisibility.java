package br.com.mercadinho.util;

import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import org.kordamp.ikonli.javafx.FontIcon;

public final class PasswordVisibility {

    private PasswordVisibility() {
    }

    /**
     * Liga PasswordField e TextField espelhados com botão de olho.
     * O TextField começa oculto; ao clicar, troca a visibilidade.
     */
    public static void bind(PasswordField passwordField, TextField visibleField, Button toggleButton) {
        visibleField.managedProperty().bind(visibleField.visibleProperty());
        passwordField.managedProperty().bind(passwordField.visibleProperty());

        visibleField.setVisible(false);
        passwordField.setVisible(true);

        visibleField.textProperty().bindBidirectional(passwordField.textProperty());

        FontIcon eye = new FontIcon("mdi2e-eye");
        eye.setIconSize(16);
        FontIcon eyeOff = new FontIcon("mdi2e-eye-off");
        eyeOff.setIconSize(16);
        toggleButton.setGraphic(eye);
        toggleButton.setText(null);
        toggleButton.getStyleClass().add("icon-only");

        toggleButton.setOnAction(e -> {
            boolean show = !visibleField.isVisible();
            visibleField.setVisible(show);
            passwordField.setVisible(!show);
            toggleButton.setGraphic(show ? eyeOff : eye);
            if (show) {
                visibleField.requestFocus();
                visibleField.positionCaret(visibleField.getText().length());
            } else {
                passwordField.requestFocus();
                passwordField.positionCaret(passwordField.getText().length());
            }
        });
    }

    public static void grow(TextField field) {
        HBox.setHgrow(field, Priority.ALWAYS);
    }
}
