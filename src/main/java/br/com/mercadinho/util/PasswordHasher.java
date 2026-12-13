package br.com.mercadinho.util;

import at.favre.lib.crypto.bcrypt.BCrypt;

public final class PasswordHasher {

    private static final int COST = 12;

    private PasswordHasher() {
    }

    public static String hash(String plainPassword) {
        return BCrypt.withDefaults().hashToString(COST, plainPassword.toCharArray());
    }

    public static boolean verify(String plainPassword, String passwordHash) {
        if (plainPassword == null || passwordHash == null) {
            return false;
        }
        BCrypt.Result result = BCrypt.verifyer().verify(plainPassword.toCharArray(), passwordHash);
        return result.verified;
    }
}
