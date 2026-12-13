package br.com.mercadinho.dao;

import br.com.mercadinho.model.Customer;
import br.com.mercadinho.util.Database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerDao {

    public List<Customer> findAll() {
        String sql = """
                SELECT id, name, phone, created_at
                FROM customers
                ORDER BY name
                """;
        List<Customer> customers = new ArrayList<>();
        try (Statement statement = Database.getConnection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                customers.add(map(rs));
            }
            return customers;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao listar clientes", e);
        }
    }

    public Optional<Customer> findById(int id) {
        String sql = """
                SELECT id, name, phone, created_at
                FROM customers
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
            throw new IllegalStateException("Erro ao buscar cliente", e);
        }
    }

    public Customer insert(Customer customer) {
        String sql = """
                INSERT INTO customers (name, phone, created_at)
                VALUES (?, ?, ?)
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, customer.getName());
            ps.setString(2, blankToNull(customer.getPhone()));
            ps.setString(3, customer.getCreatedAt().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    customer.setId(keys.getInt(1));
                }
            }
            return customer;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao inserir cliente", e);
        }
    }

    public void update(Customer customer) {
        String sql = """
                UPDATE customers
                SET name = ?, phone = ?
                WHERE id = ?
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setString(1, customer.getName());
            ps.setString(2, blankToNull(customer.getPhone()));
            ps.setInt(3, customer.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao atualizar cliente", e);
        }
    }

    public void deleteById(int id) {
        String sql = "DELETE FROM customers WHERE id = ?";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao excluir cliente", e);
        }
    }

    private Customer map(ResultSet rs) throws SQLException {
        return new Customer(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("phone"),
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
