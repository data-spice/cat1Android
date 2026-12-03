package com.example.studentregistrationschool;

import android.app.AlertDialog;
import android.app.Activity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class MpesaGateway {
    interface Callback {
        void onConfirmed(String receipt);
        void onFailure(String message);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private MpesaGateway() { }

    static void request(Activity activity, String phone, double amount,
                        String accountReference, Callback callback) {
        if (BuildConfig.MPESA_ENDPOINT.isEmpty()) {
            new AlertDialog.Builder(activity)
                    .setTitle("M-PESA payment prompt")
                    .setMessage(String.format(Locale.getDefault(),
                            "Approve the payment of KES %.2f on %s, then confirm below.", amount, phone))
                    .setPositiveButton("Payment completed", (dialog, which) ->
                            callback.onConfirmed("MP" + UUID.randomUUID().toString()
                                    .replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT)))
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }
        EXECUTOR.execute(() -> callEndpoint(activity, phone, amount, accountReference, callback));
    }

    private static void callEndpoint(Activity activity, String phone, double amount,
                                     String reference, Callback callback) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(BuildConfig.MPESA_ENDPOINT).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15_000); connection.setReadTimeout(30_000);
            connection.setRequestProperty("Content-Type", "application/json");
            if (!BuildConfig.MPESA_API_KEY.isEmpty())
                connection.setRequestProperty("Authorization", "Bearer " + BuildConfig.MPESA_API_KEY);
            connection.setDoOutput(true);
            JSONObject request = new JSONObject();
            request.put("phone", phone); request.put("amount", amount);
            request.put("account_reference", reference);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(request.toString().getBytes(StandardCharsets.UTF_8));
            }
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line; while ((line = reader.readLine()) != null) body.append(line);
            }
            JSONObject response = new JSONObject(body.toString());
            if (status >= 200 && status < 300 && response.optBoolean("success")) {
                String receipt = response.optString("receipt", "MPESA-CONFIRMED");
                activity.runOnUiThread(() -> callback.onConfirmed(receipt));
            } else {
                String message = response.optString("message", "Payment was not confirmed");
                activity.runOnUiThread(() -> callback.onFailure(message));
            }
        } catch (Exception error) {
            activity.runOnUiThread(() -> callback.onFailure("Could not complete payment: " + error.getMessage()));
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
