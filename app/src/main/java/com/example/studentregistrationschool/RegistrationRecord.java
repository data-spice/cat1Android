package com.example.studentregistrationschool;

import java.util.HashMap;
import java.util.Map;

final class RegistrationRecord {
    long localId;
    String fullName = "", idNumber = "", registrationNumber = "", gender = "";
    String course = "", department = "", bookIsbn = "", bookAuthor = "", bookTitle = "";
    String dateBorrowed = "", dateReturn = "", hostelLocation = "", roomType = "", sharing = "";
    String paymentStatus = RegistrationStore.PAYMENT_PENDING;
    String paymentReceipt = "", paymentPhone = "";
    double paymentAmount;
    String syncStatus = RegistrationStore.SYNC_PENDING, syncError = "";
    long updatedAt;

    Map<String, Object> toFirebaseMap() {
        Map<String, Object> data = new HashMap<>();
        data.put("full_name", fullName);
        data.put("id_number", idNumber);
        data.put("registration_number", registrationNumber);
        data.put("gender", gender);
        data.put("course", course);
        data.put("department", department);
        data.put("library", nested("isbn", bookIsbn, "author", bookAuthor, "title", bookTitle,
                "date_borrowed", dateBorrowed, "date_return", dateReturn));
        data.put("hostel", nested("location", hostelLocation, "room_type", roomType, "sharing", sharing));
        data.put("payment", nested("status", paymentStatus, "receipt", paymentReceipt,
                "phone", paymentPhone, "amount", paymentAmount));
        data.put("updated_at", updatedAt);
        return data;
    }

    private static Map<String, Object> nested(Object... values) {
        Map<String, Object> result = new HashMap<>();
        for (int i = 0; i < values.length; i += 2) result.put(String.valueOf(values[i]), values[i + 1]);
        return result;
    }
}
