package br.com.mercadinho.service;

import br.com.mercadinho.dao.ProductDao;
import br.com.mercadinho.dao.SaleDao;
import br.com.mercadinho.model.PaymentMethod;
import br.com.mercadinho.model.Product;
import br.com.mercadinho.model.Sale;
import br.com.mercadinho.model.SaleItem;
import br.com.mercadinho.model.SaleStatus;
import br.com.mercadinho.model.User;
import br.com.mercadinho.util.Database;
import br.com.mercadinho.util.Money;
import br.com.mercadinho.util.Session;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SaleService {

    private final ProductDao productDao;
    private final SaleDao saleDao;

    public SaleService() {
        this(new ProductDao(), new SaleDao());
    }

    public SaleService(ProductDao productDao, SaleDao saleDao) {
        this.productDao = productDao;
        this.saleDao = saleDao;
    }

    public List<Product> listAvailableProducts() {
        requireLoggedIn();
        return productDao.findAvailable();
    }

    public List<Product> searchAvailable(String term) {
        requireLoggedIn();
        return productDao.searchAvailable(term);
    }

    public List<Sale> listSales() {
        requireLoggedIn();
        return saleDao.findAll();
    }

    public List<Sale> listSales(LocalDate from, LocalDate to) {
        requireLoggedIn();
        return saleDao.findByPeriod(from, to, false);
    }

    public Sale getSale(int id) {
        requireLoggedIn();
        return saleDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Venda não encontrada"));
    }

    public BigDecimal cashTotal() {
        return cashTotal(null, null);
    }

    public BigDecimal cashTotal(LocalDate from, LocalDate to) {
        requireLoggedIn();
        return saleDao.sumCompletedTotals(from, to).setScale(2, RoundingMode.HALF_UP);
    }

    public Map<String, BigDecimal> totalsByOperator(LocalDate from, LocalDate to) {
        requireLoggedIn();
        return saleDao.totalsByOperator(from, to);
    }

    public Map<String, Integer> topProducts(LocalDate from, LocalDate to, int limit) {
        requireLoggedIn();
        return saleDao.topProducts(from, to, limit);
    }

    public Sale checkout(
            List<SaleItem> cartItems,
            PaymentMethod paymentMethod,
            BigDecimal amountPaid,
            Integer customerId
    ) {
        requireLoggedIn();
        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalArgumentException("Adicione pelo menos um produto à venda");
        }
        if (paymentMethod == null) {
            throw new IllegalArgumentException("Forma de pagamento é obrigatória");
        }

        List<SaleItem> consolidated = consolidate(cartItems);
        validateStock(consolidated);

        User user = Session.getCurrentUser();
        BigDecimal total = consolidated.stream()
                .map(SaleItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal paid;
        BigDecimal change;
        if (paymentMethod == PaymentMethod.DINHEIRO) {
            if (amountPaid == null) {
                throw new IllegalArgumentException("Informe o valor pago");
            }
            paid = amountPaid.setScale(2, RoundingMode.HALF_UP);
            if (paid.compareTo(total) < 0) {
                throw new IllegalArgumentException(
                        "Valor pago insuficiente. Total: " + Money.format(total));
            }
            change = paid.subtract(total).setScale(2, RoundingMode.HALF_UP);
        } else {
            paid = total;
            change = Money.zero();
        }

        Sale sale = new Sale();
        sale.setUserId(user.getId());
        sale.setUsername(user.getUsername());
        sale.setCustomerId(customerId);
        sale.setTotal(total);
        sale.setPaymentMethod(paymentMethod);
        sale.setAmountPaid(paid);
        sale.setChangeAmount(change);
        sale.setStatus(SaleStatus.COMPLETED);
        sale.setCreatedAt(LocalDateTime.now());
        sale.setItems(consolidated);

        Connection connection = Database.getConnection();
        boolean previousAutoCommit;
        try {
            previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                saleDao.insert(sale);
                for (SaleItem item : consolidated) {
                    item.setSaleId(sale.getId());
                    if (!productDao.decreaseStock(item.getProductId(), item.getQuantity())) {
                        throw new IllegalArgumentException(
                                "Estoque insuficiente para: " + item.getProductName());
                    }
                    saleDao.insertItem(item);
                }
                connection.commit();
                return sale;
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(previousAutoCommit);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao finalizar venda", e);
        }
    }

    public Sale cancel(int saleId) {
        requireLoggedIn();
        Sale sale = saleDao.findById(saleId)
                .orElseThrow(() -> new IllegalArgumentException("Venda não encontrada"));
        if (sale.isCancelled()) {
            throw new IllegalArgumentException("Esta venda já está cancelada");
        }

        Connection connection = Database.getConnection();
        boolean previousAutoCommit;
        try {
            previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                saleDao.markCancelled(saleId);
                for (SaleItem item : sale.getItems()) {
                    productDao.increaseStock(item.getProductId(), item.getQuantity());
                }
                connection.commit();
                sale.setStatus(SaleStatus.CANCELLED);
                return sale;
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(previousAutoCommit);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Falha ao cancelar venda", e);
        }
    }

    private List<SaleItem> consolidate(List<SaleItem> cartItems) {
        Map<Integer, SaleItem> byProduct = new LinkedHashMap<>();
        for (SaleItem item : cartItems) {
            if (item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Quantidade deve ser positiva");
            }
            SaleItem existing = byProduct.get(item.getProductId());
            if (existing == null) {
                byProduct.put(item.getProductId(), new SaleItem(
                        null,
                        null,
                        item.getProductId(),
                        item.getProductName(),
                        item.getUnitPrice(),
                        item.getQuantity(),
                        item.getSubtotal()
                ));
            } else {
                existing.addQuantity(item.getQuantity());
            }
        }
        return new ArrayList<>(byProduct.values());
    }

    private void validateStock(List<SaleItem> items) {
        for (SaleItem item : items) {
            Product product = productDao.findById(item.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Produto não encontrado: " + item.getProductName()));
            if (product.getQuantity() < item.getQuantity()) {
                throw new IllegalArgumentException(
                        "Estoque insuficiente para \"" + product.getName()
                                + "\" (disponível: " + product.getQuantity() + ")");
            }
        }
    }

    private void requireLoggedIn() {
        if (!Session.isLoggedIn()) {
            throw new IllegalStateException("É necessário estar autenticado");
        }
    }
}
