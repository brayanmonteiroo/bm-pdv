package br.com.mercadinho.model;

public enum SaleStatus {
    COMPLETED("Concluída"),
    CANCELLED("Cancelada");

    private final String label;

    SaleStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static SaleStatus fromString(String value) {
        return SaleStatus.valueOf(value.trim().toUpperCase());
    }

    @Override
    public String toString() {
        return label;
    }
}
