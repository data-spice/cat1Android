package com.example.studentregistrationschool;

import android.content.Context;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;
import java.util.Locale;

public class SummaryActivity extends AppCompatActivity {
    private List<RegistrationRecord> records;
    private LinearLayout list;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setPadding(24, 24, 24, 24);
        scroll.addView(root);

        TextView title = new TextView(this); title.setText("Registration Reports");
        title.setTextSize(22); title.setPadding(0, 0, 0, 8); root.addView(title);
        status = new TextView(this); status.setPadding(0, 0, 0, 12); root.addView(status);
        Button sync = new Button(this); sync.setText("Sync now"); root.addView(sync);
        Button printAll = new Button(this); printAll.setText("Print all registered students"); root.addView(printAll);
        list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); root.addView(list);
        setContentView(scroll);

        sync.setOnClickListener(v -> {
            if (!FirebaseConfiguration.isConfigured()) {
                Toast.makeText(this, "Add Firebase settings before cloud sync", Toast.LENGTH_LONG).show();
            } else if (!NetworkUtils.isOnline(this)) {
                Toast.makeText(this, "No internet connection. Sync will resume automatically.", Toast.LENGTH_LONG).show();
            } else {
                SyncScheduler.enqueue(this);
                Toast.makeText(this, "Firebase sync queued", Toast.LENGTH_SHORT).show();
            }
            loadRecords();
        });
        printAll.setOnClickListener(v -> {
            if (records.isEmpty()) Toast.makeText(this, "There are no completed registrations", Toast.LENGTH_SHORT).show();
            else print("All registration reports", html(-1));
        });
    }

    @Override protected void onResume() { super.onResume(); loadRecords(); }

    private void loadRecords() {
        RegistrationStore store = RegistrationStore.get(this);
        records = store.confirmed();
        int waiting = store.pendingSyncCount();
        status.setText(String.format(Locale.getDefault(),
                "%d completed registration(s) • %d waiting for Firebase sync",
                records.size(), waiting));
        render();
    }

    private void render() {
        list.removeAllViews();
        for (int i = 0; i < records.size(); i++) {
            RegistrationRecord item = records.get(i);
            Button button = new Button(this);
            button.setText(item.fullName + " — " + item.registrationNumber + "\nPrint individual summary");
            final int index = i;
            button.setOnClickListener(v -> print("Registration - " + item.registrationNumber, html(index)));
            list.addView(button);
        }
        if (records.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No completed student registrations are available to print.");
            empty.setPadding(0, 18, 0, 0); list.addView(empty);
        }
    }

    private String html(int index) {
        StringBuilder page = new StringBuilder("<html><head><meta charset='utf-8'><style>body{font-family:sans-serif;color:#222}table{width:100%;border-collapse:collapse}td{padding:6px;border-bottom:1px solid #ddd}td:first-child{font-weight:bold;width:38%}.student{page-break-after:always}</style></head><body><h1>Student registration summary</h1>");
        for (int i = 0; i < records.size(); i++) {
            if (index >= 0 && i != index) continue;
            RegistrationRecord r = records.get(i);
            page.append("<section class='student'><h2>").append(escape(r.fullName)).append("</h2><table>");
            row(page, "ID number", r.idNumber); row(page, "Registration number", r.registrationNumber);
            row(page, "Gender", r.gender); row(page, "Course", r.course); row(page, "Department", r.department);
            row(page, "Book ISBN", r.bookIsbn); row(page, "Author", r.bookAuthor); row(page, "Book title", r.bookTitle);
            row(page, "Date borrowed", r.dateBorrowed); row(page, "Date of return", r.dateReturn);
            row(page, "Hostel location", r.hostelLocation); row(page, "Room type", r.roomType); row(page, "Sharing", r.sharing);
            row(page, "Payment", "Confirmed"); row(page, "Amount", String.format(Locale.US, "KES %.2f", r.paymentAmount));
            row(page, "M-PESA receipt", r.paymentReceipt); row(page, "Cloud status", r.syncStatus);
            page.append("</table></section>");
        }
        return page.append("</body></html>").toString();
    }

    private void row(StringBuilder page, String label, String value) {
        page.append("<tr><td>").append(escape(label)).append("</td><td>")
                .append(escape(value)).append("</td></tr>");
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void print(String name, String content) {
        WebView web = new WebView(this);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                PrintManager manager = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                manager.print(name, view.createPrintDocumentAdapter(name), new PrintAttributes.Builder().build());
            }
        });
        web.loadDataWithBaseURL(null, content, "text/html", "UTF-8", null);
    }
}
