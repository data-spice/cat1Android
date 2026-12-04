package com.example.studentregistrationschool;

final class PaymentValidator {
    private PaymentValidator() { }

    static String normalizeKenyanPhone(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (digits.matches("0(7|1)\\d{8}")) return "254" + digits.substring(1);
        if (digits.matches("(7|1)\\d{8}")) return "254" + digits;
        if (digits.matches("254(7|1)\\d{8}")) return digits;
        return null;
    }

    static Long parseWholeShillingAmount(String raw) {
        try {
            java.math.BigDecimal amount = new java.math.BigDecimal(raw == null ? "" : raw.trim());
            long value = amount.longValueExact();
            return value >= 1 ? value : null;
        } catch (ArithmeticException | NumberFormatException error) {
            return null;
        }
    }
}
