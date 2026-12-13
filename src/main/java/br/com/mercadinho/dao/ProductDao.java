package br.com.mercadinho.dao;

import br.com.mercadinho.model.Product;
import br.com.mercadinho.util.Database;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ProductDao {

    public List<Product> findAll() {
        String sql = """
                SELECT id, name, sku, price, quantity, category, unit, min_quantity, created_at
                FROM products
                ORDER BY name
                """;
        return queryList(sql);
    }

    public List<Product> findAvailable() {
        String sql = """
                SELECT id, name, sku, price, quantity, category, unit, min_quantity, created_at
                FROM products
                WHERE quantity > 0
                ORDER BY name
                """;
        return queryList(sql);
    }

    public List<Product> findLowStock() {
        String sql = """
                SELECT id, name, sku, price, quantity, category, unit, min_quantity, created_at
                FROM products
                WHERE quantity <= min_quantity
                ORDER BY name
                """;
        return queryList(sql);
    }

    public Optional<Product> findById(int id) {
        String sql = """
                SELECT id, name, sku, price, quantity, category, unit, min_quantity, created_at
                FROM products
                WHERE id = ?
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar produto", e);
        }
    }

    public Optional<Product> findBySku(String sku) {
        if (sku == null || sku.isBlank()) {
            return Optional.empty();
        }
        String sql = """
                SELECT id, name, sku, price, quantity, category, unit, min_quantity, created_at
                FROM products
                WHERE lower(sku) = lower(?)
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setString(1, sku.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar produto por SKU", e);
        }
    }

    public List<Product> searchAvailable(String term) {
        if (term == null || term.isBlank()) {
            return findAvailable();
        }
        String sql = """
                SELECT id, name, sku, price, quantity, category, unit, min_quantity, created_at
                FROM products
                WHERE quantity > 0
                  AND (lower(name) LIKE lower(?) OR lower(COALESCE(sku, '')) LIKE lower(?))
                ORDER BY name
                """;
        String like = "%" + term.trim() + "%";
        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setString(1, like);
            ps.setString(2, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(map(rs));
                }
            }
            return products;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar produtos", e);
        }
    }

    public Product insert(Product product) {
        String sql = """
                INSERT INTO products (name, sku, price, quantity, category, unit, min_quantity, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindInsert(ps, product);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    product.setId(keys.getInt(1));
                }
            }
            return product;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao inserir produto", e);
        }
    }

    public void update(Product product) {
        String sql = """
                UPDATE products
                SET name = ?, sku = ?, price = ?, quantity = ?, category = ?, unit = ?, min_quantity = ?
                WHERE id = ?
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setString(1, product.getName());
            ps.setString(2, blankToNull(product.getSku()));
            ps.setDouble(3, product.getPrice().doubleValue());
            ps.setInt(4, product.getQuantity());
            ps.setString(5, blankToNull(product.getCategory()));
            ps.setString(6, product.getUnit() == null || product.getUnit().isBlank() ? "UN" : product.getUnit().trim());
            ps.setInt(7, product.getMinQuantity());
            ps.setInt(8, product.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao atualizar produto", e);
        }
    }

    public void deleteById(int id) {
        String sql = "DELETE FROM products WHERE id = ?";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao excluir produto", e);
        }
    }

    public boolean decreaseStock(int productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantidade para baixa deve ser positiva");
        }
        String sql = """
                UPDATE products
                SET quantity = quantity - ?
                WHERE id = ? AND quantity >= ?
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, productId);
            ps.setInt(3, quantity);
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao baixar estoque", e);
        }
    }

    public void increaseStock(int productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantidade para devolução deve ser positiva");
        }
        String sql = "UPDATE products SET quantity = quantity + ? WHERE id = ?";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, productId);
            if (ps.executeUpdate() != 1) {
                throw new IllegalStateException("Produto não encontrado para devolver estoque");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao devolver estoque", e);
        }
    }

    public boolean existsBySku(String sku, Integer excludeId) {
        if (sku == null || sku.isBlank()) {
            return false;
        }
        String sql = excludeId == null
                ? "SELECT COUNT(*) FROM products WHERE sku = ?"
                : "SELECT COUNT(*) FROM products WHERE sku = ? AND id <> ?";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setString(1, sku.trim());
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao verificar SKU", e);
        }
    }

    private List<Product> queryList(String sql) {
        List<Product> products = new ArrayList<>();
        try (Statement statement = Database.getConnection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                products.add(map(rs));
            }
            return products;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao listar produtos", e);
        }
    }

    private void bindInsert(PreparedStatement ps, Product product) throws SQLException {
        ps.setString(1, product.getName());
        ps.setString(2, blankToNull(product.getSku()));
        ps.setDouble(3, product.getPrice().doubleValue());
        ps.setInt(4, product.getQuantity());
        ps.setString(5, blankToNull(product.getCategory()));
        ps.setString(6, product.getUnit() == null || product.getUnit().isBlank() ? "UN" : product.getUnit().trim());
        ps.setInt(7, product.getMinQuantity());
        ps.setString(8, product.getCreatedAt().toString());
    }

    private Product map(ResultSet rs) throws SQLException {
        return new Product(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("sku"),
                BigDecimal.valueOf(rs.getDouble("price")),
                rs.getInt("quantity"),
                rs.getString("category"),
                rs.getString("unit") == null ? "UN" : rs.getString("unit"),
                rs.getInt("min_quantity"),
                LocalDateTime.parse(rs.getString("created_at"))
        );
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
