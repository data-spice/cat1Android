package com.example.studentregistrationschool;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class PaymentValidatorTest {
    @Test public void normalizesCommonKenyanPhoneFormats() {
        assertEquals("254712345678", PaymentValidator.normalizeKenyanPhone("0712 345 678"));
        assertEquals("254112345678", PaymentValidator.normalizeKenyanPhone("+254 112 345 678"));
        assertEquals("254712345678", PaymentValidator.normalizeKenyanPhone("712345678"));
    }

    @Test public void rejectsInvalidPhoneNumbers() {
        assertNull(PaymentValidator.normalizeKenyanPhone("0201234567"));
        assertNull(PaymentValidator.normalizeKenyanPhone("07123"));
        assertNull(PaymentValidator.normalizeKenyanPhone(null));
    }
}
