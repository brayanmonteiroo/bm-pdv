package br.com.mercadinho.model;

public enum Role {
    ADMIN("Administrador"),
    USER("Operador");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static Role fromString(String value) {
        return Role.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
