package br.com.mercadinho.controller;

import br.com.mercadinho.model.Customer;
import br.com.mercadinho.model.PaymentMethod;
import br.com.mercadinho.model.Product;
import br.com.mercadinho.model.Sale;
import br.com.mercadinho.model.SaleItem;
import br.com.mercadinho.service.CustomerService;
import br.com.mercadinho.service.SaleService;
import br.com.mercadinho.util.Dialogs;
import br.com.mercadinho.util.Money;
import br.com.mercadinho.util.Session;
import br.com.mercadinho.util.ViewNavigator;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class SaleController {

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<Product> productCombo;

    @FXML
    private Spinner<Integer> quantitySpinner;

    @FXML
    private ComboBox<Customer> customerCombo;

    @FXML
    private ComboBox<PaymentMethod> paymentCombo;

    @FXML
    private TextField amountPaidField;

    @FXML
    private Label changeLabel;

    @FXML
    private TableView<SaleItem> cartTable;

    @FXML
    private TableColumn<SaleItem, String> nameColumn;

    @FXML
    private TableColumn<SaleItem, String> priceColumn;

    @FXML
    private TableColumn<SaleItem, Integer> quantityColumn;

    @FXML
    private TableColumn<SaleItem, String> subtotalColumn;

    @FXML
    private Label totalLabel;

    @FXML
    private Label messageLabel;

    private final SaleService saleService = new SaleService();
    private final CustomerService customerService = new CustomerService();
    private final ObservableList<SaleItem> cart = FXCollections.observableArrayList();
    private List<Product> allAvailable = List.of();

    @FXML
    private void initialize() {
        if (!Session.isLoggedIn()) {
            ViewNavigator.showLogin();
            return;
        }

        quantitySpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 9999, 1));
        quantitySpinner.setEditable(true);

        productCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Product product) {
                if (product == null) {
                    return "";
                }
                String sku = product.getSku() == null ? "" : " [" + product.getSku() + "]";
                return product.getName() + sku
                        + " — " + Money.format(product.getPrice())
                        + " (estoque: " + product.getQuantity() + ")";
            }

            @Override
            public Product fromString(String string) {
                return null;
            }
        });

        customerCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Customer customer) {
                return customer == null ? "Sem cliente" : customer.toString();
            }

            @Override
            public Customer fromString(String string) {
                return null;
            }
        });

        paymentCombo.setItems(FXCollections.observableArrayList(PaymentMethod.values()));
        paymentCombo.getSelectionModel().select(PaymentMethod.DINHEIRO);
        paymentCombo.valueProperty().addListener((obs, o, n) -> updatePaymentFields());

        amountPaidField.textProperty().addListener((obs, o, n) -> updateChangePreview());

        nameColumn.setCellValueFactory(new PropertyValueFactory<>("productName"));
        priceColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(Money.format(cell.getValue().getUnitPrice())));
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        subtotalColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(Money.format(cell.getValue().getSubtotal())));

        cartTable.setItems(cart);
        reloadProducts();
        reloadCustomers();
        updateTotal();
        updatePaymentFields();

        searchField.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene != null) {
                scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onGlobalKey);
            }
        });
    }

    private void onGlobalKey(KeyEvent event) {
        if (event.getCode() == KeyCode.F2) {
            searchField.requestFocus();
            searchField.selectAll();
            event.consume();
        } else if (event.getCode() == KeyCode.F12) {
            onCheckout();
            event.consume();
        } else if (event.getCode() == KeyCode.ESCAPE) {
            searchField.getParent().requestFocus();
            event.consume();
        }
    }

    @FXML
    private void onSearch() {
        messageLabel.setText("");
        String term = searchField.getText() == null ? "" : searchField.getText().trim();
        if (term.isEmpty()) {
            reloadProducts();
            return;
        }

        // SKU exato: adiciona direto
        Product bySku = allAvailable.stream()
                .filter(p -> p.getSku() != null && p.getSku().equalsIgnoreCase(term))
                .findFirst()
                .orElse(null);
        if (bySku == null) {
            bySku = saleService.searchAvailable(term).stream()
                    .filter(p -> p.getSku() != null && p.getSku().equalsIgnoreCase(term))
                    .findFirst()
                    .orElse(null);
        }
        if (bySku != null) {
            productCombo.setValue(bySku);
            addProduct(bySku, quantitySpinner.getValue() == null ? 1 : quantitySpinner.getValue());
            searchField.clear();
            return;
        }

        List<Product> filtered = saleService.searchAvailable(term);
        productCombo.setItems(FXCollections.observableArrayList(filtered));
        if (!filtered.isEmpty()) {
            productCombo.getSelectionModel().selectFirst();
        }
        messageLabel.setText(filtered.size() + " produto(s) encontrado(s)");
    }

    @FXML
    private void onAdd() {
        messageLabel.setText("");
        Product product = productCombo.getValue();
        Integer qty = quantitySpinner.getValue();
        if (product == null) {
            messageLabel.setText("Selecione um produto");
            return;
        }
        if (qty == null || qty <= 0) {
            messageLabel.setText("Quantidade inválida");
            return;
        }
        addProduct(product, qty);
    }

    private void addProduct(Product product, int qty) {
        int alreadyInCart = cart.stream()
                .filter(item -> item.getProductId() == product.getId())
                .mapToInt(SaleItem::getQuantity)
                .sum();
        if (alreadyInCart + qty > product.getQuantity()) {
            messageLabel.setText(
                    "Estoque insuficiente. Disponível: " + product.getQuantity()
                            + ", no carrinho: " + alreadyInCart);
            return;
        }

        SaleItem existing = cart.stream()
                .filter(item -> item.getProductId() == product.getId())
                .findFirst()
                .orElse(null);
        if (existing != null) {
            existing.addQuantity(qty);
            cartTable.refresh();
        } else {
            cart.add(SaleItem.of(product, qty));
        }
        quantitySpinner.getValueFactory().setValue(1);
        updateTotal();
        updateChangePreview();
    }

    @FXML
    private void onRemove() {
        messageLabel.setText("");
        SaleItem selected = cartTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            messageLabel.setText("Selecione um item do carrinho");
            return;
        }
        if (!Dialogs.confirm("Remover item",
                "Remover \"" + selected.getProductName() + "\" do carrinho?")) {
            return;
        }
        cart.remove(selected);
        updateTotal();
        updateChangePreview();
    }

    @FXML
    private void onClear() {
        if (!cart.isEmpty() && !Dialogs.confirm("Limpar carrinho", "Limpar todos os itens?")) {
            return;
        }
        cart.clear();
        messageLabel.setText("");
        updateTotal();
        updateChangePreview();
    }

    @FXML
    private void onCheckout() {
        messageLabel.setText("");
        try {
            PaymentMethod method = paymentCombo.getValue();
            BigDecimal amountPaid = null;
            if (method == PaymentMethod.DINHEIRO) {
                amountPaid = Money.parse(amountPaidField.getText());
            }
            Customer customer = customerCombo.getValue();
            Integer customerId = customer == null || customer.getId() == null ? null : customer.getId();

            Sale sale = saleService.checkout(cart, method, amountPaid, customerId);
            cart.clear();
            updateTotal();
            reloadProducts();
            updatePaymentFields();

            StringBuilder msg = new StringBuilder();
            msg.append("Venda #").append(sale.getId()).append(" registrada.\n");
            msg.append("Total: ").append(Money.format(sale.getTotal())).append("\n");
            msg.append("Pagamento: ").append(sale.getPaymentMethod().getLabel());
            if (sale.getPaymentMethod() == PaymentMethod.DINHEIRO) {
                msg.append("\nPago: ").append(Money.format(sale.getAmountPaid()));
                msg.append("\nTroco: ").append(Money.format(sale.getChangeAmount()));
            }
            messageLabel.setText("Venda #" + sale.getId() + " finalizada — " + Money.format(sale.getTotal()));
            Dialogs.info("Venda concluída", msg.toString());
        } catch (IllegalArgumentException | IllegalStateException e) {
            messageLabel.setText(e.getMessage());
            reloadProducts();
        }
    }

    @FXML
    private void onBack() {
        ViewNavigator.showHome();
    }

    @FXML
    private void onCash() {
        ViewNavigator.showCash();
    }

    private void reloadProducts() {
        allAvailable = saleService.listAvailableProducts();
        Product selected = productCombo.getValue();
        Integer selectedId = selected == null ? null : selected.getId();
        var products = FXCollections.observableArrayList(allAvailable);
        productCombo.setItems(products);
        if (selectedId != null) {
            products.stream()
                    .filter(p -> p.getId().equals(selectedId))
                    .findFirst()
                    .ifPresentOrElse(
                            productCombo::setValue,
                            () -> productCombo.getSelectionModel().clearSelection()
                    );
        } else if (!products.isEmpty()) {
            productCombo.getSelectionModel().selectFirst();
        }
    }

    private void reloadCustomers() {
        ObservableList<Customer> customers = FXCollections.observableArrayList();
        Customer none = new Customer();
        none.setName("Sem cliente");
        customers.add(none);
        customers.addAll(customerService.listAll());
        customerCombo.setItems(customers);
        customerCombo.getSelectionModel().selectFirst();
    }

    private void updateTotal() {
        BigDecimal total = cart.stream()
                .map(SaleItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        totalLabel.setText("Total: " + Money.format(total));
        updateChangePreview();
    }

    private void updatePaymentFields() {
        boolean cash = paymentCombo.getValue() == PaymentMethod.DINHEIRO;
        amountPaidField.setDisable(!cash);
        if (!cash) {
            amountPaidField.clear();
            changeLabel.setText("Troco: R$ 0,00");
        } else {
            updateChangePreview();
        }
    }

    private void updateChangePreview() {
        if (paymentCombo.getValue() != PaymentMethod.DINHEIRO) {
            changeLabel.setText("Troco: R$ 0,00");
            return;
        }
        BigDecimal total = cart.stream()
                .map(SaleItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        try {
            if (amountPaidField.getText() == null || amountPaidField.getText().isBlank()) {
                changeLabel.setText("Troco: —");
                return;
            }
            BigDecimal paid = Money.parse(amountPaidField.getText());
            BigDecimal change = paid.subtract(total).setScale(2, RoundingMode.HALF_UP);
            if (change.compareTo(BigDecimal.ZERO) < 0) {
                changeLabel.setText("Faltam " + Money.format(change.abs()));
            } else {
                changeLabel.setText("Troco: " + Money.format(change));
            }
        } catch (IllegalArgumentException e) {
            changeLabel.setText("Troco: —");
        }
    }
}
