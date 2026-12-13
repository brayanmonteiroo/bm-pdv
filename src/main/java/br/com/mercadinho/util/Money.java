package br.com.mercadinho.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.text.ParseException;
import java.util.Locale;

public final class Money {

    private static final Locale PT_BR = Locale.of("pt", "BR");
    private static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance(PT_BR);

    private Money() {
    }

    public static String format(BigDecimal value) {
        if (value == null) {
            return CURRENCY.format(BigDecimal.ZERO);
        }
        return CURRENCY.format(value.setScale(2, RoundingMode.HALF_UP));
    }

    public static BigDecimal parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Valor monetário é obrigatório");
        }
        String cleaned = raw.trim()
                .replace("R$", "")
                .replace("\u00A0", "")
                .replace(" ", "");

        // Formato BR com milhar: 1.234,56
        if (cleaned.matches(".*\\.\\d{3},\\d{1,2}$") || cleaned.matches("^\\d{1,3}(\\.\\d{3})+,\\d{1,2}$")) {
            cleaned = cleaned.replace(".", "").replace(",", ".");
        } else if (cleaned.contains(",")) {
            cleaned = cleaned.replace(".", "").replace(",", ".");
        }

        try {
            return new BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            try {
                Number number = CURRENCY.parse(raw.trim());
                return BigDecimal.valueOf(number.doubleValue()).setScale(2, RoundingMode.HALF_UP);
            } catch (ParseException ignored) {
                throw new IllegalArgumentException("Valor monetário inválido");
            }
        }
    }

    public static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }
}
