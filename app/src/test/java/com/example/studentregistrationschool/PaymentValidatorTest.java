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

    @Test
    public void acceptsCommonPhoneFormattingCharacters() {
        assertEquals("254712345678", PaymentValidator.normalizeKenyanPhone("0712-345-678"));
        assertEquals("254712345678", PaymentValidator.normalizeKenyanPhone("(0712) 345 678"));
    }

    @Test
    public void rejectsLettersAndUnsupportedCharacters() {
        assertNull(PaymentValidator.normalizeKenyanPhone("0712abc345678"));
        assertNull(PaymentValidator.normalizeKenyanPhone("0712@345678"));
        assertNull(PaymentValidator.normalizeKenyanPhone("0712+345678"));
        assertNull(PaymentValidator.normalizeKenyanPhone(""));
    }

    @Test public void acceptsWholeShillingAmounts() {
        assertEquals(Long.valueOf(1), PaymentValidator.parseWholeShillingAmount("1"));
        assertEquals(Long.valueOf(1250), PaymentValidator.parseWholeShillingAmount(" 1250 "));
        assertEquals(Long.valueOf(25), PaymentValidator.parseWholeShillingAmount("25.00"));
    }

    @Test public void rejectsFractionalOrInvalidAmounts() {
        assertNull(PaymentValidator.parseWholeShillingAmount("10.50"));
        assertNull(PaymentValidator.parseWholeShillingAmount("0"));
        assertNull(PaymentValidator.parseWholeShillingAmount("-1"));
        assertNull(PaymentValidator.parseWholeShillingAmount("not-a-number"));
        assertNull(PaymentValidator.parseWholeShillingAmount(null));
    }
}
