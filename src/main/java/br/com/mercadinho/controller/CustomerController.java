package br.com.mercadinho.controller;

import br.com.mercadinho.model.Customer;
import br.com.mercadinho.service.CustomerService;
import br.com.mercadinho.util.Dialogs;
import br.com.mercadinho.util.Session;
import br.com.mercadinho.util.ViewNavigator;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

public class CustomerController {

    @FXML
    private TableView<Customer> customersTable;

    @FXML
    private TableColumn<Customer, Integer> idColumn;

    @FXML
    private TableColumn<Customer, String> nameColumn;

    @FXML
    private TableColumn<Customer, String> phoneColumn;

    @FXML
    private TextField nameField;

    @FXML
    private TextField phoneField;

    @FXML
    private Label formHintLabel;

    @FXML
    private Label messageLabel;

    private final CustomerService customerService = new CustomerService();
    private Integer editingId;

    @FXML
    private void initialize() {
        if (!Session.isLoggedIn()) {
            ViewNavigator.showLogin();
            return;
        }

        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        phoneColumn.setCellValueFactory(cell -> {
            String phone = cell.getValue().getPhone();
            return new SimpleStringProperty(phone == null ? "" : phone);
        });

        customersTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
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
            if (editingId == null) {
                customerService.create(nameField.getText(), phoneField.getText());
                messageLabel.setText("Cliente cadastrado");
            } else {
                customerService.update(editingId, nameField.getText(), phoneField.getText());
                messageLabel.setText("Cliente atualizado");
            }
            reload();
            clearForm();
        } catch (IllegalArgumentException | IllegalStateException e) {
            messageLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void onNew() {
        customersTable.getSelectionModel().clearSelection();
        clearForm();
        messageLabel.setText("");
    }

    @FXML
    private void onDelete() {
        messageLabel.setText("");
        Customer selected = customersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messageLabel.setText("Selecione um cliente para excluir");
            return;
        }
        if (!Dialogs.confirm("Excluir cliente",
                "Excluir o cliente \"" + selected.getName() + "\"?")) {
            return;
        }
        try {
            customerService.delete(selected.getId());
            messageLabel.setText("Cliente excluído");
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

    private void fillForm(Customer customer) {
        editingId = customer.getId();
        nameField.setText(customer.getName());
        phoneField.setText(customer.getPhone() == null ? "" : customer.getPhone());
        formHintLabel.setText("Editando cliente #" + customer.getId());
    }

    private void clearForm() {
        editingId = null;
        nameField.clear();
        phoneField.clear();
        formHintLabel.setText("Novo cliente");
    }

    private void reload() {
        customersTable.setItems(FXCollections.observableArrayList(customerService.listAll()));
    }
}
