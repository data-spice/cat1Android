package com.example.studentregistrationschool;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;

final class LibraryDateValidator {

    private LibraryDateValidator() {
        // Utility class; do not instantiate.
    }

    static boolean isValidDate(String value) {

        if (value == null || !value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            return false;
        }

        // Year zero is not a valid date in this application.
        if (value.startsWith("0000")) {
            return false;
        }

        SimpleDateFormat dateFormat =
                new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);

        dateFormat.setLenient(false);
        dateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));

        ParsePosition position = new ParsePosition(0);

        return dateFormat.parse(value, position) != null
                && position.getIndex() == value.length();
    }

    static boolean isReturnDateOnOrAfterBorrowed(
            String borrowedDate, String returnDate) {

        if (!isValidDate(borrowedDate) || !isValidDate(returnDate)) {
            return false;
        }

        // ISO yyyy-MM-dd dates can be compared lexicographically.
        return returnDate.compareTo(borrowedDate) >= 0;
    }
}
