package com.example.studentregistrationschool;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LibraryDateValidatorTest {

    @Test
    public void acceptsValidCalendarDates() {
        assertTrue(LibraryDateValidator.isValidDate("2026-12-04"));
        assertTrue(LibraryDateValidator.isValidDate("2024-02-29"));
        assertTrue(LibraryDateValidator.isValidDate("2026-01-01"));
    }

    @Test
    public void rejectsInvalidCalendarDates() {
        assertFalse(LibraryDateValidator.isValidDate("2026-02-30"));
        assertFalse(LibraryDateValidator.isValidDate("2025-02-29"));
        assertFalse(LibraryDateValidator.isValidDate("2026-13-01"));
        assertFalse(LibraryDateValidator.isValidDate("2026-00-10"));
        assertFalse(LibraryDateValidator.isValidDate("2026-12-00"));
        assertFalse(LibraryDateValidator.isValidDate("2026-12-32"));
    }

    @Test
    public void rejectsMalformedDateStrings() {
        assertFalse(LibraryDateValidator.isValidDate(null));
        assertFalse(LibraryDateValidator.isValidDate(""));
        assertFalse(LibraryDateValidator.isValidDate("04-12-2026"));
        assertFalse(LibraryDateValidator.isValidDate("2026-2-04"));
        assertFalse(LibraryDateValidator.isValidDate("2026/12/04"));
        assertFalse(LibraryDateValidator.isValidDate("2026-12-04 extra"));
        assertFalse(LibraryDateValidator.isValidDate("0000-01-01"));
    }

    @Test
    public void acceptsReturnDateEqualToBorrowedDate() {
        assertTrue(
                LibraryDateValidator.isReturnDateOnOrAfterBorrowed(
                        "2026-12-04",
                        "2026-12-04"
                )
        );
    }

    @Test
    public void acceptsReturnDateAfterBorrowedDate() {
        assertTrue(
                LibraryDateValidator.isReturnDateOnOrAfterBorrowed(
                        "2026-12-04",
                        "2026-12-10"
                )
        );
    }

    @Test
    public void rejectsReturnDateBeforeBorrowedDate() {
        assertFalse(
                LibraryDateValidator.isReturnDateOnOrAfterBorrowed(
                        "2026-12-10",
                        "2026-12-04"
                )
        );
    }

    @Test
    public void rejectsDateRangeContainingInvalidDates() {
        assertFalse(
                LibraryDateValidator.isReturnDateOnOrAfterBorrowed(
                        "2026-02-30",
                        "2026-03-01"
                )
        );

        assertFalse(
                LibraryDateValidator.isReturnDateOnOrAfterBorrowed(
                        "2026-12-04",
                        "not-a-date"
                )
        );
    }
}
