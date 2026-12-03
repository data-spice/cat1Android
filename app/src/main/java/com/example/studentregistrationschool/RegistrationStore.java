package com.example.studentregistrationschool;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/** SQLite is the source of truth. Paid rows are uploaded by {@link FirebaseSyncWorker}. */
final class RegistrationStore extends SQLiteOpenHelper {
    static final String PAYMENT_PENDING = "PENDING";
    static final String PAYMENT_CONFIRMED = "CONFIRMED";
    static final String SYNC_PENDING = "PENDING";
    static final String SYNC_SYNCED = "SYNCED";
    static final String SYNC_FAILED = "FAILED";

    private static final String DB_NAME = "student_registration.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE = "registrations";
    private static RegistrationStore instance;

    static synchronized RegistrationStore get(Context context) {
        if (instance == null) instance = new RegistrationStore(context.getApplicationContext());
        return instance;
    }

    private RegistrationStore(Context context) { super(context, DB_NAME, null, DB_VERSION); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "full_name TEXT NOT NULL,id_number TEXT NOT NULL," +
                "registration_number TEXT NOT NULL UNIQUE,gender TEXT NOT NULL," +
                "course TEXT NOT NULL,department TEXT NOT NULL," +
                "book_isbn TEXT NOT NULL,book_author TEXT NOT NULL,book_title TEXT NOT NULL," +
                "date_borrowed TEXT NOT NULL,date_return TEXT NOT NULL," +
                "hostel_location TEXT NOT NULL,room_type TEXT NOT NULL,sharing TEXT NOT NULL," +
                "payment_status TEXT NOT NULL,payment_receipt TEXT NOT NULL," +
                "payment_phone TEXT NOT NULL,payment_amount REAL NOT NULL DEFAULT 0," +
                "sync_status TEXT NOT NULL,sync_error TEXT NOT NULL,updated_at INTEGER NOT NULL)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { }

    synchronized long saveDraft(RegistrationRecord record) {
        record.updatedAt = System.currentTimeMillis();
        RegistrationRecord existing = findByRegistrationNumber(record.registrationNumber);
        if (existing != null && PAYMENT_CONFIRMED.equals(existing.paymentStatus)) return existing.localId;
        return getWritableDatabase().insertWithOnConflict(
                TABLE, null, values(record), SQLiteDatabase.CONFLICT_REPLACE);
    }

    synchronized void confirmPayment(String registrationNumber, String phone, double amount, String receipt) {
        ContentValues values = new ContentValues();
        values.put("payment_status", PAYMENT_CONFIRMED);
        values.put("payment_phone", phone);
        values.put("payment_amount", amount);
        values.put("payment_receipt", receipt);
        values.put("sync_status", SYNC_PENDING);
        values.put("sync_error", "");
        values.put("updated_at", System.currentTimeMillis());
        getWritableDatabase().update(TABLE, values, "registration_number=?", new String[]{registrationNumber});
    }

    synchronized List<RegistrationRecord> confirmed() {
        return query("payment_status=?", new String[]{PAYMENT_CONFIRMED}, "updated_at DESC");
    }

    synchronized List<RegistrationRecord> pendingSync() {
        return query("payment_status=? AND sync_status<>?",
                new String[]{PAYMENT_CONFIRMED, SYNC_SYNCED}, "updated_at ASC");
    }

    synchronized int pendingPaymentCount() {
        return count("payment_status<>?", new String[]{PAYMENT_CONFIRMED});
    }

    synchronized int pendingSyncCount() {
        return count("payment_status=? AND sync_status<>?", new String[]{PAYMENT_CONFIRMED, SYNC_SYNCED});
    }

    synchronized RegistrationRecord findByRegistrationNumber(String registrationNumber) {
        List<RegistrationRecord> rows = query("registration_number=?", new String[]{registrationNumber}, null);
        return rows.isEmpty() ? null : rows.get(0);
    }

    synchronized void markSynced(long localId) { updateSync(localId, SYNC_SYNCED, ""); }

    synchronized void markSyncFailed(long localId, String message) {
        updateSync(localId, SYNC_FAILED, message == null ? "Upload failed" : message);
    }

    private void updateSync(long localId, String status, String error) {
        ContentValues values = new ContentValues();
        values.put("sync_status", status); values.put("sync_error", error);
        getWritableDatabase().update(TABLE, values, "_id=?", new String[]{String.valueOf(localId)});
    }

    private int count(String selection, String[] args) {
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM " + TABLE + " WHERE " + selection, args)) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    private List<RegistrationRecord> query(String selection, String[] args, String orderBy) {
        List<RegistrationRecord> result = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(TABLE, null, selection, args, null, null, orderBy)) {
            while (cursor.moveToNext()) result.add(fromCursor(cursor));
        }
        return result;
    }

    private static ContentValues values(RegistrationRecord r) {
        ContentValues v = new ContentValues();
        v.put("full_name", r.fullName); v.put("id_number", r.idNumber);
        v.put("registration_number", r.registrationNumber); v.put("gender", r.gender);
        v.put("course", r.course); v.put("department", r.department);
        v.put("book_isbn", r.bookIsbn); v.put("book_author", r.bookAuthor);
        v.put("book_title", r.bookTitle); v.put("date_borrowed", r.dateBorrowed);
        v.put("date_return", r.dateReturn); v.put("hostel_location", r.hostelLocation);
        v.put("room_type", r.roomType); v.put("sharing", r.sharing);
        v.put("payment_status", r.paymentStatus); v.put("payment_receipt", r.paymentReceipt);
        v.put("payment_phone", r.paymentPhone); v.put("payment_amount", r.paymentAmount);
        v.put("sync_status", r.syncStatus); v.put("sync_error", r.syncError); v.put("updated_at", r.updatedAt);
        return v;
    }

    private static RegistrationRecord fromCursor(Cursor c) {
        RegistrationRecord r = new RegistrationRecord();
        r.localId = lng(c, "_id"); r.fullName = str(c, "full_name"); r.idNumber = str(c, "id_number");
        r.registrationNumber = str(c, "registration_number"); r.gender = str(c, "gender");
        r.course = str(c, "course"); r.department = str(c, "department");
        r.bookIsbn = str(c, "book_isbn"); r.bookAuthor = str(c, "book_author");
        r.bookTitle = str(c, "book_title"); r.dateBorrowed = str(c, "date_borrowed");
        r.dateReturn = str(c, "date_return"); r.hostelLocation = str(c, "hostel_location");
        r.roomType = str(c, "room_type"); r.sharing = str(c, "sharing");
        r.paymentStatus = str(c, "payment_status"); r.paymentReceipt = str(c, "payment_receipt");
        r.paymentPhone = str(c, "payment_phone"); r.paymentAmount = dbl(c, "payment_amount");
        r.syncStatus = str(c, "sync_status"); r.syncError = str(c, "sync_error"); r.updatedAt = lng(c, "updated_at");
        return r;
    }

    private static String str(Cursor c, String name) { return c.getString(c.getColumnIndexOrThrow(name)); }
    private static long lng(Cursor c, String name) { return c.getLong(c.getColumnIndexOrThrow(name)); }
    private static double dbl(Cursor c, String name) { return c.getDouble(c.getColumnIndexOrThrow(name)); }
}
