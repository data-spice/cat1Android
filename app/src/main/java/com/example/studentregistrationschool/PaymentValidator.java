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
}
