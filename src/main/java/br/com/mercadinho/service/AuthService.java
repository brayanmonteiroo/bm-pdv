package br.com.mercadinho.service;

import br.com.mercadinho.dao.UserDao;
import br.com.mercadinho.model.User;
import br.com.mercadinho.util.PasswordHasher;
import br.com.mercadinho.util.Session;

import java.util.Optional;

public class AuthService {

    private final UserDao userDao;

    public AuthService() {
        this(new UserDao());
    }

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    public Optional<User> login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return Optional.empty();
        }

        Optional<User> found = userDao.findByUsername(username.trim());
        if (found.isEmpty()) {
            return Optional.empty();
        }

        User user = found.get();
        if (!user.isActive()) {
            return Optional.empty();
        }

        if (!PasswordHasher.verify(password, user.getPasswordHash())) {
            return Optional.empty();
        }

        Session.setCurrentUser(user);
        return Optional.of(user);
    }

    public void logout() {
        Session.clear();
    }
}
