package com.example.studentregistrationschool;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/** Imports drafts saved by the original SharedPreferences implementation once. */
final class LegacyDataMigrator {
    private static final String PREFS = "registrations";
    private static final String MIGRATED = "sqlite_migration_complete";
    private LegacyDataMigrator() { }

    static void migrate(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (preferences.getBoolean(MIGRATED, false)) return;
        JSONArray oldRows;
        try { oldRows = new JSONArray(preferences.getString("items", "[]")); }
        catch (Exception invalidData) { oldRows = new JSONArray(); }
        RegistrationStore store = RegistrationStore.get(context);
        for (int i = 0; i < oldRows.length(); i++) {
            JSONObject old = oldRows.optJSONObject(i);
            if (old == null || old.optString("registration_number").isEmpty()) continue;
            RegistrationRecord r = new RegistrationRecord();
            r.fullName = old.optString("full_name"); r.idNumber = old.optString("id_number");
            r.registrationNumber = old.optString("registration_number"); r.gender = old.optString("gender");
            r.course = old.optString("course"); r.department = old.optString("department");
            r.bookIsbn = old.optString("book_isbn"); r.bookAuthor = old.optString("book_author");
            r.bookTitle = old.optString("book_title"); r.dateBorrowed = old.optString("date_borrowed");
            r.dateReturn = old.optString("date_return"); r.hostelLocation = old.optString("hostel_location");
            r.roomType = old.optString("room_type"); r.sharing = old.optString("sharing");
            store.saveDraft(r);
        }
        preferences.edit().putBoolean(MIGRATED, true).apply();
    }
}
