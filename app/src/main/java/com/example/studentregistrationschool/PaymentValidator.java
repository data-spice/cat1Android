package com.example.studentregistrationschool;

final class PaymentValidator {
    private PaymentValidator() { }

    static String normalizeKenyanPhone(String raw) {
        String input = raw == null ? "" : raw.trim();

        // Allow digits and common phone formatting characters.
        // A plus sign is allowed only at the beginning.
        if (!input.matches("\\+?[0-9() -]+")) {
            return null;
        }

        // Remove formatting characters.
        String digits = input.replaceAll("[() -]", "");

        // Remove the optional international prefix symbol.
        if (digits.startsWith("+")) {
            digits = digits.substring(1);
        }

        // Local Kenyan format: 07XXXXXXXX or 01XXXXXXXX.
        if (digits.matches("0(7|1)\\d{8}")) {
            return "254" + digits.substring(1);
        }

        // Kenyan format without the leading zero.
        if (digits.matches("(7|1)\\d{8}")) {
            return "254" + digits;
        }

        // International Kenyan format.
        if (digits.matches("254(7|1)\\d{8}")) {
            return digits;
        }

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
