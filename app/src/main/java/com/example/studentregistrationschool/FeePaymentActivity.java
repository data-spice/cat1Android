package com.example.studentregistrationschool;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;
import java.util.UUID;

public class FeePaymentActivity extends AppCompatActivity {
    private EditText paymentStudentId, phoneNumber, amount;
    private Button payButton, viewSummaryButton, newRegistrationButton;
    private TextView paymentStatus;
    private RegistrationRecord record;
    private RegistrationStore store;
    private MpesaGateway.Request activePayment;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_feepayment);
        paymentStudentId = findViewById(R.id.paymentStudentId);
        phoneNumber = findViewById(R.id.phoneNumber);
        amount = findViewById(R.id.amount);
        payButton = findViewById(R.id.payButton);
        paymentStatus = findViewById(R.id.paymentStatus);
        viewSummaryButton = findViewById(R.id.viewSummaryButton);
        newRegistrationButton = findViewById(R.id.newRegistrationButton);

        record = recordFromIntent();
        store = RegistrationStore.get(this);
        store.saveDraft(record);
        paymentStudentId.setText(record.idNumber);

        RegistrationRecord saved = store.findByRegistrationNumber(record.registrationNumber);
        if (saved != null && RegistrationStore.PAYMENT_CONFIRMED.equals(saved.paymentStatus)) {
            showConfirmed(saved.paymentReceipt, saved.syncStatus);
        }

        payButton.setOnClickListener(v -> initiatePayment());
        viewSummaryButton.setOnClickListener(v -> startActivity(new Intent(this, SummaryActivity.class)));
        newRegistrationButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent); finish();
        });
    }

    private RegistrationRecord recordFromIntent() {
        RegistrationRecord r = new RegistrationRecord();
        r.fullName = extra("student_name"); r.idNumber = extra("student_id");
        r.registrationNumber = extra("registration_number"); r.gender = extra("gender");
        r.course = extra("course"); r.department = extra("department");
        r.bookIsbn = extra("isbn"); r.bookAuthor = extra("author"); r.bookTitle = extra("book_title");
        r.dateBorrowed = extra("date_borrowed"); r.dateReturn = extra("date_return");
        r.hostelLocation = extra("hostel_location"); r.roomType = extra("room_type"); r.sharing = extra("sharing");
        return r;
    }

    private String extra(String name) {
        String value = getIntent().getStringExtra(name);
        return value == null ? "" : value;
    }

    private void initiatePayment() {
        String normalizedPhone = PaymentValidator.normalizeKenyanPhone(phoneNumber.getText().toString());
        if (normalizedPhone == null) {
            phoneNumber.setError("Enter a valid Safaricom number, for example 0712345678");
            return;
        }
        Long parsedAmount = PaymentValidator.parseWholeShillingAmount(
                amount.getText().toString());
        if (parsedAmount == null) {
            amount.setError("Enter a whole amount of at least KES 1");
            return;
        }
        long value = parsedAmount;

        if (BuildConfig.DEBUG && BuildConfig.MPESA_DEMO_MODE) {
            showDemoConfirmation(normalizedPhone, value);
            return;
        }

        payButton.setEnabled(false);
        paymentStatus.setText("Sending M-PESA payment prompt…");
        activePayment = MpesaGateway.request(normalizedPhone, value, record.registrationNumber,
                new MpesaGateway.Callback() {
                    @Override public void onConfirmed(String receipt) {
                        activePayment = null;
                        completePayment(normalizedPhone, value, receipt);
                    }

                    @Override public void onFailure(String message) {
                        activePayment = null;
                        payButton.setEnabled(true);
                        paymentStatus.setText(message + ". Registration is not confirmed.");
                    }
                });
    }

    private void showDemoConfirmation(String normalizedPhone, long value) {
        new AlertDialog.Builder(this)
                .setTitle("Demo payment — no money will move")
                .setMessage(String.format(Locale.getDefault(),
                        "Simulate a payment of KES %d from %s?", value, normalizedPhone))
                .setPositiveButton("Confirm demo payment", (dialog, which) ->
                        completePayment(normalizedPhone, value,
                                "DEMO-" + UUID.randomUUID().toString()
                                        .replace("-", "").substring(0, 8)
                                        .toUpperCase(Locale.ROOT)))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void completePayment(String normalizedPhone, long value, String receipt) {
        store.confirmPayment(record.registrationNumber, normalizedPhone, value, receipt);
        SyncScheduler.enqueue(this);
        showConfirmed(receipt, RegistrationStore.SYNC_PENDING);
        Toast.makeText(this,
                "Payment confirmed. Registration complete.", Toast.LENGTH_LONG).show();
    }

    @Override protected void onDestroy() {
        if (activePayment != null) activePayment.cancel();
        super.onDestroy();
    }

    private void showConfirmed(String receipt, String syncStatus) {
        payButton.setEnabled(false); phoneNumber.setEnabled(false); amount.setEnabled(false);
        String cloud = RegistrationStore.SYNC_SYNCED.equals(syncStatus)
                ? "Saved locally and synced to Firebase."
                : FirebaseConfiguration.isConfigured()
                    ? "Saved locally; Firebase sync is queued."
                    : "Saved locally; Firebase configuration is required before cloud sync.";
        paymentStatus.setText(String.format(Locale.getDefault(),
                "Payment confirmed\nReceipt: %s\nRegistration complete\n%s", receipt, cloud));
        viewSummaryButton.setVisibility(View.VISIBLE);
        newRegistrationButton.setVisibility(View.VISIBLE);
    }
}
