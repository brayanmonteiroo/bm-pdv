package br.com.mercadinho.service;

import br.com.mercadinho.dao.UserDao;
import br.com.mercadinho.model.Role;
import br.com.mercadinho.model.User;
import br.com.mercadinho.util.PasswordHasher;
import br.com.mercadinho.util.Session;

import java.time.LocalDateTime;
import java.util.List;

public class UserService {

    private final UserDao userDao;

    public UserService() {
        this(new UserDao());
    }

    public UserService(UserDao userDao) {
        this.userDao = userDao;
    }

    public List<User> listAll() {
        requireAdmin();
        return userDao.findAll();
    }

    public User create(String username, String password, Role role, boolean active) {
        requireAdmin();
        validateUsername(username);
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Senha é obrigatória no cadastro");
        }
        if (role == null) {
            throw new IllegalArgumentException("Perfil é obrigatório");
        }
        if (userDao.existsByUsername(username.trim(), null)) {
            throw new IllegalArgumentException("Já existe um usuário com este nome");
        }

        User user = new User();
        user.setUsername(username.trim());
        user.setPasswordHash(PasswordHasher.hash(password));
        user.setRole(role);
        user.setActive(active);
        user.setCreatedAt(LocalDateTime.now());
        return userDao.insert(user);
    }

    public User update(int id, String username, String passwordOrBlank, Role role, boolean active) {
        requireAdmin();
        validateUsername(username);
        if (role == null) {
            throw new IllegalArgumentException("Perfil é obrigatório");
        }

        User existing = userDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado"));

        if (userDao.existsByUsername(username.trim(), id)) {
            throw new IllegalArgumentException("Já existe um usuário com este nome");
        }

        User current = Session.getCurrentUser();
        boolean demotingOrDisablingLastAdmin =
                existing.isAdmin()
                        && existing.isActive()
                        && (!role.equals(Role.ADMIN) || !active)
                        && userDao.countAdmins() <= 1;

        if (demotingOrDisablingLastAdmin) {
            throw new IllegalArgumentException("Não é permitido remover o último administrador ativo");
        }

        if (current != null && current.getId().equals(id) && !active) {
            throw new IllegalArgumentException("Você não pode desativar o próprio usuário");
        }

        existing.setUsername(username.trim());
        existing.setRole(role);
        existing.setActive(active);
        if (passwordOrBlank != null && !passwordOrBlank.isBlank()) {
            existing.setPasswordHash(PasswordHasher.hash(passwordOrBlank));
        }
        userDao.update(existing);
        return existing;
    }

    public void delete(int id) {
        requireAdmin();
        User existing = userDao.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado"));

        User current = Session.getCurrentUser();
        if (current != null && current.getId().equals(id)) {
            throw new IllegalArgumentException("Você não pode excluir o próprio usuário");
        }

        if (existing.isAdmin() && existing.isActive() && userDao.countAdmins() <= 1) {
            throw new IllegalArgumentException("Não é permitido excluir o último administrador ativo");
        }

        userDao.deleteById(id);
    }

    private void requireAdmin() {
        if (!Session.isAdmin()) {
            throw new IllegalStateException("Apenas administradores podem gerenciar usuários");
        }
    }

    private void validateUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Nome de usuário é obrigatório");
        }
    }
}
