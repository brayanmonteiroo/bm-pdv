package br.com.mercadinho.controller;

import br.com.mercadinho.model.Role;
import br.com.mercadinho.model.User;
import br.com.mercadinho.service.UserService;
import br.com.mercadinho.util.Dialogs;
import br.com.mercadinho.util.PasswordVisibility;
import br.com.mercadinho.util.Session;
import br.com.mercadinho.util.ViewNavigator;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.StringConverter;

public class UserController {

    @FXML
    private TableView<User> usersTable;

    @FXML
    private TableColumn<User, Integer> idColumn;

    @FXML
    private TableColumn<User, String> usernameColumn;

    @FXML
    private TableColumn<User, String> roleColumn;

    @FXML
    private TableColumn<User, String> activeColumn;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField visiblePasswordField;

    @FXML
    private Button togglePasswordButton;

    @FXML
    private ComboBox<Role> roleCombo;

    @FXML
    private CheckBox activeCheck;

    @FXML
    private Label formHintLabel;

    @FXML
    private Label messageLabel;

    private final UserService userService = new UserService();
    private Integer editingId;

    @FXML
    private void initialize() {
        if (!Session.isAdmin()) {
            ViewNavigator.showHome();
            return;
        }

        PasswordVisibility.bind(passwordField, visiblePasswordField, togglePasswordButton);

        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        roleColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getRole().getLabel()));
        activeColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().isActive() ? "Sim" : "Não"));

        roleCombo.setItems(FXCollections.observableArrayList(Role.values()));
        roleCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Role role) {
                return role == null ? "" : role.getLabel();
            }

            @Override
            public Role fromString(String string) {
                return null;
            }
        });
        roleCombo.getSelectionModel().select(Role.USER);
        activeCheck.setSelected(true);

        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) {
                fillForm(selected);
            }
        });

        reload();
        clearForm();
    }

    @FXML
    private void onSave() {
        messageLabel.setText("");
        try {
            String username = usernameField.getText();
            String password = passwordField.getText();
            Role role = roleCombo.getValue();
            boolean active = activeCheck.isSelected();

            if (editingId == null) {
                userService.create(username, password, role, active);
                messageLabel.setText("Usuário cadastrado");
            } else {
                userService.update(editingId, username, password, role, active);
                messageLabel.setText("Usuário atualizado");
            }
            reload();
            clearForm();
        } catch (IllegalArgumentException | IllegalStateException e) {
            messageLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void onNew() {
        usersTable.getSelectionModel().clearSelection();
        clearForm();
        messageLabel.setText("");
    }

    @FXML
    private void onDelete() {
        messageLabel.setText("");
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messageLabel.setText("Selecione um usuário para excluir");
            return;
        }
        if (!Dialogs.confirm("Excluir usuário",
                "Excluir o usuário \"" + selected.getUsername() + "\"?")) {
            return;
        }

        try {
            userService.delete(selected.getId());
            messageLabel.setText("Usuário excluído");
            reload();
            clearForm();
        } catch (IllegalArgumentException | IllegalStateException e) {
            messageLabel.setText(e.getMessage());
            Dialogs.warn("Atenção", e.getMessage());
        }
    }

    @FXML
    private void onBack() {
        ViewNavigator.showHome();
    }

    private void fillForm(User user) {
        editingId = user.getId();
        usernameField.setText(user.getUsername());
        passwordField.clear();
        roleCombo.getSelectionModel().select(user.getRole());
        activeCheck.setSelected(user.isActive());
        formHintLabel.setText("Editando #" + user.getId() + " — deixe a senha em branco para manter");
    }

    private void clearForm() {
        editingId = null;
        usernameField.clear();
        passwordField.clear();
        roleCombo.getSelectionModel().select(Role.USER);
        activeCheck.setSelected(true);
        formHintLabel.setText("Novo usuário — senha obrigatória");
    }

    private void reload() {
        usersTable.setItems(FXCollections.observableArrayList(userService.listAll()));
    }
}
