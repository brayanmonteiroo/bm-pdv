package br.com.mercadinho.controller;

import br.com.mercadinho.service.AuthService;
import br.com.mercadinho.util.PasswordVisibility;
import br.com.mercadinho.util.ViewNavigator;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField visiblePasswordField;

    @FXML
    private Button togglePasswordButton;

    @FXML
    private Label messageLabel;

    private final AuthService authService = new AuthService();

    @FXML
    private void initialize() {
        PasswordVisibility.bind(passwordField, visiblePasswordField, togglePasswordButton);
        visiblePasswordField.setOnAction(e -> onLogin());
    }

    @FXML
    private void onLogin() {
        messageLabel.setText("");
        var user = authService.login(usernameField.getText(), passwordField.getText());
        if (user.isEmpty()) {
            messageLabel.setText("Usuário ou senha inválidos");
            return;
        }
        ViewNavigator.showHome();
    }
}
