package br.com.mercadinho.dao;

import br.com.mercadinho.model.PaymentMethod;
import br.com.mercadinho.model.Sale;
import br.com.mercadinho.model.SaleItem;
import br.com.mercadinho.model.SaleStatus;
import br.com.mercadinho.util.Database;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SaleDao {

    public Sale insert(Sale sale) {
        String sql = """
                INSERT INTO sales (
                    user_id, customer_id, total, payment_method, amount_paid, change_amount, status, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, sale.getUserId());
            if (sale.getCustomerId() == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, sale.getCustomerId());
            }
            ps.setDouble(3, sale.getTotal().doubleValue());
            ps.setString(4, sale.getPaymentMethod().name());
            ps.setDouble(5, sale.getAmountPaid().doubleValue());
            ps.setDouble(6, sale.getChangeAmount().doubleValue());
            ps.setString(7, sale.getStatus().name());
            ps.setString(8, sale.getCreatedAt().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    sale.setId(keys.getInt(1));
                }
            }
            return sale;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao registrar venda", e);
        }
    }

    public void insertItem(SaleItem item) {
        String sql = """
                INSERT INTO sale_items (sale_id, product_id, product_name, unit_price, quantity, subtotal)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, item.getSaleId());
            ps.setInt(2, item.getProductId());
            ps.setString(3, item.getProductName());
            ps.setDouble(4, item.getUnitPrice().doubleValue());
            ps.setInt(5, item.getQuantity());
            ps.setDouble(6, item.getSubtotal().doubleValue());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    item.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao registrar item da venda", e);
        }
    }

    public List<Sale> findAll() {
        return findByPeriod(null, null, false);
    }

    public List<Sale> findByPeriod(LocalDate from, LocalDate to, boolean onlyCompleted) {
        StringBuilder sql = new StringBuilder("""
                SELECT s.id, s.user_id, u.username, s.customer_id, c.name AS customer_name,
                       s.total, s.payment_method, s.amount_paid, s.change_amount, s.status, s.created_at
                FROM sales s
                JOIN users u ON u.id = s.user_id
                LEFT JOIN customers c ON c.id = s.customer_id
                WHERE 1 = 1
                """);
        List<Object> params = new ArrayList<>();
        if (onlyCompleted) {
            sql.append(" AND s.status = 'COMPLETED'");
        }
        if (from != null) {
            sql.append(" AND s.created_at >= ?");
            params.add(from.atStartOfDay().toString());
        }
        if (to != null) {
            sql.append(" AND s.created_at <= ?");
            params.add(to.atTime(LocalTime.MAX).toString());
        }
        sql.append(" ORDER BY s.created_at DESC, s.id DESC");

        List<Sale> sales = new ArrayList<>();
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i).toString());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    sales.add(mapSale(rs));
                }
            }
            return sales;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao listar vendas", e);
        }
    }

    public Optional<Sale> findById(int id) {
        String sql = """
                SELECT s.id, s.user_id, u.username, s.customer_id, c.name AS customer_name,
                       s.total, s.payment_method, s.amount_paid, s.change_amount, s.status, s.created_at
                FROM sales s
                JOIN users u ON u.id = s.user_id
                LEFT JOIN customers c ON c.id = s.customer_id
                WHERE s.id = ?
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Sale sale = mapSale(rs);
                sale.setItems(findItemsBySaleId(id));
                return Optional.of(sale);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar venda", e);
        }
    }

    public List<SaleItem> findItemsBySaleId(int saleId) {
        String sql = """
                SELECT id, sale_id, product_id, product_name, unit_price, quantity, subtotal
                FROM sale_items
                WHERE sale_id = ?
                ORDER BY id
                """;
        List<SaleItem> items = new ArrayList<>();
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, saleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapItem(rs));
                }
            }
            return items;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao listar itens da venda", e);
        }
    }

    public void markCancelled(int saleId) {
        String sql = "UPDATE sales SET status = 'CANCELLED' WHERE id = ? AND status = 'COMPLETED'";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, saleId);
            if (ps.executeUpdate() != 1) {
                throw new IllegalArgumentException("Venda não encontrada ou já cancelada");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao cancelar venda", e);
        }
    }

    public BigDecimal sumCompletedTotals(LocalDate from, LocalDate to) {
        StringBuilder sql = new StringBuilder(
                "SELECT COALESCE(SUM(total), 0) FROM sales WHERE status = 'COMPLETED'");
        List<String> params = new ArrayList<>();
        if (from != null) {
            sql.append(" AND created_at >= ?");
            params.add(from.atStartOfDay().toString());
        }
        if (to != null) {
            sql.append(" AND created_at <= ?");
            params.add(to.atTime(LocalTime.MAX).toString());
        }
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return BigDecimal.valueOf(rs.getDouble(1));
                }
                return BigDecimal.ZERO;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao totalizar caixa", e);
        }
    }

    public Map<String, BigDecimal> totalsByOperator(LocalDate from, LocalDate to) {
        StringBuilder sql = new StringBuilder("""
                SELECT u.username, COALESCE(SUM(s.total), 0) AS total
                FROM sales s
                JOIN users u ON u.id = s.user_id
                WHERE s.status = 'COMPLETED'
                """);
        List<String> params = new ArrayList<>();
        if (from != null) {
            sql.append(" AND s.created_at >= ?");
            params.add(from.atStartOfDay().toString());
        }
        if (to != null) {
            sql.append(" AND s.created_at <= ?");
            params.add(to.atTime(LocalTime.MAX).toString());
        }
        sql.append(" GROUP BY u.username ORDER BY total DESC");

        Map<String, BigDecimal> map = new LinkedHashMap<>();
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("username"), BigDecimal.valueOf(rs.getDouble("total")));
                }
            }
            return map;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao agrupar por operador", e);
        }
    }

    public Map<String, Integer> topProducts(LocalDate from, LocalDate to, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT si.product_name, SUM(si.quantity) AS qty
                FROM sale_items si
                JOIN sales s ON s.id = si.sale_id
                WHERE s.status = 'COMPLETED'
                """);
        List<String> params = new ArrayList<>();
        if (from != null) {
            sql.append(" AND s.created_at >= ?");
            params.add(from.atStartOfDay().toString());
        }
        if (to != null) {
            sql.append(" AND s.created_at <= ?");
            params.add(to.atTime(LocalTime.MAX).toString());
        }
        sql.append(" GROUP BY si.product_name ORDER BY qty DESC LIMIT ?");

        Map<String, Integer> map = new LinkedHashMap<>();
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql.toString())) {
            int idx = 1;
            for (String param : params) {
                ps.setString(idx++, param);
            }
            ps.setInt(idx, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getString("product_name"), rs.getInt("qty"));
                }
            }
            return map;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar top produtos", e);
        }
    }

    private Sale mapSale(ResultSet rs) throws SQLException {
        Sale sale = new Sale();
        sale.setId(rs.getInt("id"));
        sale.setUserId(rs.getInt("user_id"));
        sale.setUsername(rs.getString("username"));
        int customerId = rs.getInt("customer_id");
        if (!rs.wasNull()) {
            sale.setCustomerId(customerId);
        }
        sale.setCustomerName(rs.getString("customer_name"));
        sale.setTotal(BigDecimal.valueOf(rs.getDouble("total")));
        String payment = rs.getString("payment_method");
        sale.setPaymentMethod(payment == null ? PaymentMethod.DINHEIRO : PaymentMethod.fromString(payment));
        sale.setAmountPaid(BigDecimal.valueOf(rs.getDouble("amount_paid")));
        sale.setChangeAmount(BigDecimal.valueOf(rs.getDouble("change_amount")));
        String status = rs.getString("status");
        sale.setStatus(status == null ? SaleStatus.COMPLETED : SaleStatus.fromString(status));
        sale.setCreatedAt(LocalDateTime.parse(rs.getString("created_at")));
        return sale;
    }

    private SaleItem mapItem(ResultSet rs) throws SQLException {
        return new SaleItem(
                rs.getInt("id"),
                rs.getInt("sale_id"),
                rs.getInt("product_id"),
                rs.getString("product_name"),
                BigDecimal.valueOf(rs.getDouble("unit_price")),
                rs.getInt("quantity"),
                BigDecimal.valueOf(rs.getDouble("subtotal"))
        );
    }
}
