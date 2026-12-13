package br.com.mercadinho.controller;

import br.com.mercadinho.model.Product;
import br.com.mercadinho.model.User;
import br.com.mercadinho.service.AuthService;
import br.com.mercadinho.service.ProductService;
import br.com.mercadinho.util.Session;
import br.com.mercadinho.util.ViewNavigator;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.util.List;
import java.util.stream.Collectors;

public class HomeController {

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label lowStockLabel;

    @FXML
    private Button usersButton;

    private final AuthService authService = new AuthService();
    private final ProductService productService = new ProductService();

    @FXML
    private void initialize() {
        User user = Session.getCurrentUser();
        if (user == null) {
            ViewNavigator.showLogin();
            return;
        }
        welcomeLabel.setText("Olá, " + user.getUsername() + " (" + user.getRole().getLabel() + ")");
        usersButton.setVisible(user.isAdmin());
        usersButton.setManaged(user.isAdmin());
        showLowStockAlert();
    }

    private void showLowStockAlert() {
        List<Product> low = productService.listLowStock();
        if (low.isEmpty()) {
            lowStockLabel.setVisible(false);
            lowStockLabel.setManaged(false);
            return;
        }
        String names = low.stream()
                .limit(5)
                .map(p -> p.getName() + " (" + p.getQuantity() + ")")
                .collect(Collectors.joining(", "));
        String more = low.size() > 5 ? " e mais " + (low.size() - 5) : "";
        lowStockLabel.setText("Estoque baixo: " + names + more);
        lowStockLabel.setVisible(true);
        lowStockLabel.setManaged(true);
    }

    @FXML
    private void onUsers() {
        ViewNavigator.showUsers();
    }

    @FXML
    private void onProducts() {
        ViewNavigator.showProducts();
    }

    @FXML
    private void onCustomers() {
        ViewNavigator.showCustomers();
    }

    @FXML
    private void onSale() {
        ViewNavigator.showSale();
    }

    @FXML
    private void onCash() {
        ViewNavigator.showCash();
    }

    @FXML
    private void onLogout() {
        authService.logout();
        ViewNavigator.showLogin();
    }
}
