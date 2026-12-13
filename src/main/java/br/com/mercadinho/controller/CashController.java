package br.com.mercadinho.controller;

import br.com.mercadinho.model.Sale;
import br.com.mercadinho.model.SaleItem;
import br.com.mercadinho.service.SaleService;
import br.com.mercadinho.util.Dialogs;
import br.com.mercadinho.util.Money;
import br.com.mercadinho.util.Session;
import br.com.mercadinho.util.ViewNavigator;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class CashController {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML
    private DatePicker fromDatePicker;

    @FXML
    private DatePicker toDatePicker;

    @FXML
    private TableView<Sale> salesTable;

    @FXML
    private TableColumn<Sale, Integer> idColumn;

    @FXML
    private TableColumn<Sale, String> dateColumn;

    @FXML
    private TableColumn<Sale, String> userColumn;

    @FXML
    private TableColumn<Sale, String> customerColumn;

    @FXML
    private TableColumn<Sale, String> paymentColumn;

    @FXML
    private TableColumn<Sale, String> statusColumn;

    @FXML
    private TableColumn<Sale, String> totalColumn;

    @FXML
    private TableView<SaleItem> itemsTable;

    @FXML
    private TableColumn<SaleItem, String> itemNameColumn;

    @FXML
    private TableColumn<SaleItem, String> itemPriceColumn;

    @FXML
    private TableColumn<SaleItem, Integer> itemQtyColumn;

    @FXML
    private TableColumn<SaleItem, String> itemSubtotalColumn;

    @FXML
    private Label cashTotalLabel;

    @FXML
    private Label summaryLabel;

    @FXML
    private Label operatorsLabel;

    @FXML
    private Label topProductsLabel;

    @FXML
    private Label detailLabel;

    private final SaleService saleService = new SaleService();

    @FXML
    private void initialize() {
        if (!Session.isLoggedIn()) {
            ViewNavigator.showLogin();
            return;
        }

        LocalDate today = LocalDate.now();
        fromDatePicker.setValue(today);
        toDatePicker.setValue(today);

        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        dateColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(DATE_TIME.format(cell.getValue().getCreatedAt())));
        userColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        customerColumn.setCellValueFactory(cell -> {
            String name = cell.getValue().getCustomerName();
            return new SimpleStringProperty(name == null ? "—" : name);
        });
        paymentColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getPaymentMethod().getLabel()));
        statusColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getStatus().getLabel()));
        totalColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(Money.format(cell.getValue().getTotal())));

        itemNameColumn.setCellValueFactory(new PropertyValueFactory<>("productName"));
        itemPriceColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(Money.format(cell.getValue().getUnitPrice())));
        itemQtyColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        itemSubtotalColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(Money.format(cell.getValue().getSubtotal())));

        salesTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected == null) {
                itemsTable.getItems().clear();
                detailLabel.setText("Selecione uma venda para ver os itens");
                return;
            }
            Sale full = saleService.getSale(selected.getId());
            itemsTable.setItems(FXCollections.observableArrayList(full.getItems()));
            detailLabel.setText("Itens da venda #" + selected.getId()
                    + (full.isCancelled() ? " (cancelada)" : ""));
        });

        reload();
    }

    @FXML
    private void onToday() {
        LocalDate today = LocalDate.now();
        fromDatePicker.setValue(today);
        toDatePicker.setValue(today);
        reload();
    }

    @FXML
    private void onRefresh() {
        reload();
    }

    @FXML
    private void onCancelSale() {
        Sale selected = salesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.warn("Atenção", "Selecione uma venda para cancelar");
            return;
        }
        if (selected.isCancelled()) {
            Dialogs.warn("Atenção", "Esta venda já está cancelada");
            return;
        }
        if (!Dialogs.confirm("Cancelar venda",
                "Cancelar a venda #" + selected.getId()
                        + " e devolver os itens ao estoque?")) {
            return;
        }
        try {
            saleService.cancel(selected.getId());
            Dialogs.info("Venda cancelada", "Venda #" + selected.getId() + " cancelada e estoque devolvido.");
            reload();
        } catch (IllegalArgumentException | IllegalStateException e) {
            Dialogs.warn("Atenção", e.getMessage());
        }
    }

    @FXML
    private void onExportCsv() {
        List<Sale> sales = currentSales();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Exportar vendas CSV");
        chooser.setInitialFileName("vendas-bm-pdv.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
        File file = chooser.showSaveDialog(salesTable.getScene().getWindow());
        if (file == null) {
            return;
        }
        try {
            StringBuilder csv = new StringBuilder();
            csv.append("id;data;operador;cliente;pagamento;status;total;pago;troco\n");
            for (Sale sale : sales) {
                csv.append(sale.getId()).append(';')
                        .append(DATE_TIME.format(sale.getCreatedAt())).append(';')
                        .append(sale.getUsername()).append(';')
                        .append(sale.getCustomerName() == null ? "" : sale.getCustomerName()).append(';')
                        .append(sale.getPaymentMethod().getLabel()).append(';')
                        .append(sale.getStatus().getLabel()).append(';')
                        .append(sale.getTotal().toPlainString().replace('.', ',')).append(';')
                        .append(sale.getAmountPaid().toPlainString().replace('.', ',')).append(';')
                        .append(sale.getChangeAmount().toPlainString().replace('.', ','))
                        .append('\n');
            }
            Files.writeString(file.toPath(), csv.toString(), StandardCharsets.UTF_8);
            Dialogs.info("Exportação", "Arquivo salvo em:\n" + file.getAbsolutePath());
        } catch (IOException e) {
            Dialogs.warn("Erro", "Não foi possível exportar o CSV");
        }
    }

    @FXML
    private void onBack() {
        ViewNavigator.showHome();
    }

    @FXML
    private void onSale() {
        ViewNavigator.showSale();
    }

    private void reload() {
        LocalDate from = fromDatePicker.getValue();
        LocalDate to = toDatePicker.getValue();
        List<Sale> sales = saleService.listSales(from, to);
        salesTable.setItems(FXCollections.observableArrayList(sales));

        BigDecimal total = saleService.cashTotal(from, to);
        long completed = sales.stream().filter(s -> !s.isCancelled()).count();
        BigDecimal ticket = completed == 0
                ? Money.zero()
                : total.divide(BigDecimal.valueOf(completed), 2, RoundingMode.HALF_UP);

        cashTotalLabel.setText("Caixa (concluídas): " + Money.format(total));
        summaryLabel.setText(
                "Vendas concluídas: " + completed
                        + "  |  Ticket médio: " + Money.format(ticket)
                        + "  |  Total listado: " + sales.size());

        Map<String, BigDecimal> byOp = saleService.totalsByOperator(from, to);
        if (byOp.isEmpty()) {
            operatorsLabel.setText("Por operador: —");
        } else {
            operatorsLabel.setText("Por operador: " + byOp.entrySet().stream()
                    .map(e -> e.getKey() + " " + Money.format(e.getValue()))
                    .collect(Collectors.joining(" · ")));
        }

        Map<String, Integer> top = saleService.topProducts(from, to, 5);
        if (top.isEmpty()) {
            topProductsLabel.setText("Top produtos: —");
        } else {
            topProductsLabel.setText("Top produtos: " + top.entrySet().stream()
                    .map(e -> e.getKey() + " (" + e.getValue() + ")")
                    .collect(Collectors.joining(" · ")));
        }

        itemsTable.getItems().clear();
        detailLabel.setText("Selecione uma venda para ver os itens");
    }

    private List<Sale> currentSales() {
        return salesTable.getItems();
    }
}
