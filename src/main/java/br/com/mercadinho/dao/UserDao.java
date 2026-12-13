package br.com.mercadinho.dao;

import br.com.mercadinho.model.Role;
import br.com.mercadinho.model.User;
import br.com.mercadinho.util.Database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao {

    public Optional<User> findByUsername(String username) {
        String sql = """
                SELECT id, username, password_hash, role, active, created_at
                FROM users
                WHERE username = ?
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(map(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao buscar usuário por username", e);
        }
    }

    public Optional<User> findById(int id) {
        String sql = """
                SELECT id, username, password_hash, role, active, created_at
                FROM users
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
            throw new IllegalStateException("Erro ao buscar usuário por id", e);
        }
    }

    public List<User> findAll() {
        String sql = """
                SELECT id, username, password_hash, role, active, created_at
                FROM users
                ORDER BY username
                """;
        List<User> users = new ArrayList<>();
        try (Statement statement = Database.getConnection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                users.add(map(rs));
            }
            return users;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao listar usuários", e);
        }
    }

    public User insert(User user) {
        String sql = """
                INSERT INTO users (username, password_hash, role, active, created_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getRole().name());
            ps.setInt(4, user.isActive() ? 1 : 0);
            ps.setString(5, user.getCreatedAt().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setId(keys.getInt(1));
                }
            }
            return user;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao inserir usuário", e);
        }
    }

    public void update(User user) {
        String sql = """
                UPDATE users
                SET username = ?, password_hash = ?, role = ?, active = ?
                WHERE id = ?
                """;
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getRole().name());
            ps.setInt(4, user.isActive() ? 1 : 0);
            ps.setInt(5, user.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao atualizar usuário", e);
        }
    }

    public void deleteById(int id) {
        String sql = "DELETE FROM users WHERE id = ?";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao excluir usuário", e);
        }
    }

    public int countAdmins() {
        String sql = "SELECT COUNT(*) FROM users WHERE role = 'ADMIN' AND active = 1";
        try (Statement statement = Database.getConnection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao contar administradores", e);
        }
    }

    public boolean existsByUsername(String username, Integer excludeId) {
        String sql = excludeId == null
                ? "SELECT COUNT(*) FROM users WHERE username = ?"
                : "SELECT COUNT(*) FROM users WHERE username = ? AND id <> ?";
        try (PreparedStatement ps = Database.getConnection().prepareStatement(sql)) {
            ps.setString(1, username);
            if (excludeId != null) {
                ps.setInt(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erro ao verificar username", e);
        }
    }

    private User map(ResultSet rs) throws SQLException {
        return new User(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                Role.fromString(rs.getString("role")),
                rs.getInt("active") == 1,
                LocalDateTime.parse(rs.getString("created_at"))
        );
    }
}
