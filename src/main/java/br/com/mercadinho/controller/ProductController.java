package br.com.mercadinho.controller;

import br.com.mercadinho.model.Product;
import br.com.mercadinho.service.ProductService;
import br.com.mercadinho.util.Dialogs;
import br.com.mercadinho.util.Money;
import br.com.mercadinho.util.Session;
import br.com.mercadinho.util.ViewNavigator;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;

public class ProductController {

    @FXML
    private TableView<Product> productsTable;

    @FXML
    private TableColumn<Product, Integer> idColumn;

    @FXML
    private TableColumn<Product, String> nameColumn;

    @FXML
    private TableColumn<Product, String> skuColumn;

    @FXML
    private TableColumn<Product, String> categoryColumn;

    @FXML
    private TableColumn<Product, String> priceColumn;

    @FXML
    private TableColumn<Product, Integer> quantityColumn;

    @FXML
    private TableColumn<Product, String> unitColumn;

    @FXML
    private TableColumn<Product, Integer> minQuantityColumn;

    @FXML
    private TextField nameField;

    @FXML
    private TextField skuField;

    @FXML
    private TextField categoryField;

    @FXML
    private TextField priceField;

    @FXML
    private TextField unitField;

    @FXML
    private Spinner<Integer> quantitySpinner;

    @FXML
    private Spinner<Integer> minQuantitySpinner;

    @FXML
    private Label formHintLabel;

    @FXML
    private Label messageLabel;

    private final ProductService productService = new ProductService();
    private Integer editingId;

    @FXML
    private void initialize() {
        if (!Session.isLoggedIn()) {
            ViewNavigator.showLogin();
            return;
        }

        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        skuColumn.setCellValueFactory(cell -> {
            String sku = cell.getValue().getSku();
            return new SimpleStringProperty(sku == null ? "" : sku);
        });
        categoryColumn.setCellValueFactory(cell -> {
            String category = cell.getValue().getCategory();
            return new SimpleStringProperty(category == null ? "" : category);
        });
        priceColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(Money.format(cell.getValue().getPrice())));
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        unitColumn.setCellValueFactory(new PropertyValueFactory<>("unit"));
        minQuantityColumn.setCellValueFactory(new PropertyValueFactory<>("minQuantity"));

        quantitySpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(0, Integer.MAX_VALUE, 0));
        quantitySpinner.setEditable(true);
        minQuantitySpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(0, Integer.MAX_VALUE, 0));
        minQuantitySpinner.setEditable(true);

        productsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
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
            String name = nameField.getText();
            String sku = skuField.getText();
            String category = categoryField.getText();
            String unit = unitField.getText();
            BigDecimal price = Money.parse(priceField.getText());
            int quantity = quantitySpinner.getValue() == null ? 0 : quantitySpinner.getValue();
            int minQuantity = minQuantitySpinner.getValue() == null ? 0 : minQuantitySpinner.getValue();

            if (editingId == null) {
                productService.create(name, sku, price, quantity, category, unit, minQuantity);
                messageLabel.setText("Produto cadastrado");
            } else {
                productService.update(editingId, name, sku, price, quantity, category, unit, minQuantity);
                messageLabel.setText("Produto atualizado");
            }
            reload();
            clearForm();
        } catch (IllegalArgumentException | IllegalStateException e) {
            messageLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void onNew() {
        productsTable.getSelectionModel().clearSelection();
        clearForm();
        messageLabel.setText("");
    }

    @FXML
    private void onDelete() {
        messageLabel.setText("");
        Product selected = productsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messageLabel.setText("Selecione um produto para excluir");
            return;
        }
        if (!Dialogs.confirm("Excluir produto",
                "Excluir o produto \"" + selected.getName() + "\"?")) {
            return;
        }

        try {
            productService.delete(selected.getId());
            messageLabel.setText("Produto excluído");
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

    private void fillForm(Product product) {
        editingId = product.getId();
        nameField.setText(product.getName());
        skuField.setText(product.getSku() == null ? "" : product.getSku());
        categoryField.setText(product.getCategory() == null ? "" : product.getCategory());
        priceField.setText(product.getPrice().toPlainString().replace('.', ','));
        unitField.setText(product.getUnit() == null ? "UN" : product.getUnit());
        quantitySpinner.getValueFactory().setValue(product.getQuantity());
        minQuantitySpinner.getValueFactory().setValue(product.getMinQuantity());
        formHintLabel.setText("Editando produto #" + product.getId());
    }

    private void clearForm() {
        editingId = null;
        nameField.clear();
        skuField.clear();
        categoryField.clear();
        priceField.clear();
        unitField.setText("UN");
        quantitySpinner.getValueFactory().setValue(0);
        minQuantitySpinner.getValueFactory().setValue(0);
        formHintLabel.setText("Novo produto");
    }

    private void reload() {
        productsTable.setItems(FXCollections.observableArrayList(productService.listAll()));
    }
}
