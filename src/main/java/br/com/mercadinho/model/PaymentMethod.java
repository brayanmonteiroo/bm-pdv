package br.com.mercadinho.model;

public enum PaymentMethod {
    DINHEIRO("Dinheiro"),
    PIX("PIX"),
    CARTAO("Cartão");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static PaymentMethod fromString(String value) {
        return PaymentMethod.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
