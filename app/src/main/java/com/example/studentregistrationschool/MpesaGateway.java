package com.example.studentregistrationschool;

import android.os.Handler;
import android.os.Looper;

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
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

final class MpesaGateway {
    interface Callback {
        void onConfirmed(String receipt);
        void onFailure(String message);
    }

    static final class Request {
        private final AtomicBoolean cancelled = new AtomicBoolean();
        private final AtomicBoolean completed = new AtomicBoolean();
        private volatile Future<?> future;

        synchronized void setFuture(Future<?> next) {
            if (cancelled.get()) {
                next.cancel(true);
            } else {
                future = next;
            }
        }

        void cancel() {
            cancelled.set(true);
            Future<?> current = future;
            if (current != null) current.cancel(true);
        }

        boolean isActive() {
            return !cancelled.get() && !completed.get();
        }

        boolean finish() {
            return !cancelled.get() && completed.compareAndSet(false, true);
        }
    }

    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 30_000;
    private static final int MAX_POLL_ATTEMPTS = 40;
    private static final long POLL_INTERVAL_SECONDS = 3;
    private static final ScheduledExecutorService EXECUTOR =
            Executors.newScheduledThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private MpesaGateway() { }

    static Request request(String phone, long amount, String accountReference, Callback callback) {
        Request request = new Request();
        if (BuildConfig.MPESA_ENDPOINT.isEmpty()) {
            deliverFailure(request, callback,
                    "M-PESA is not configured. Set MPESA_ENDPOINT to your HTTPS backend");
            return request;
        }

        request.setFuture(EXECUTOR.submit(() ->
                startPayment(request, phone, amount, accountReference, callback)));
        return request;
    }

    private static void startPayment(Request request, String phone, long amount,
                                     String reference, Callback callback) {
        if (!request.isActive()) return;
        try {
            URL endpoint = requireHttps(new URL(BuildConfig.MPESA_ENDPOINT));
            JSONObject body = new JSONObject();
            body.put("phone", phone);
            body.put("amount", amount);
            body.put("account_reference", reference);
            body.put("client_request_id", UUID.randomUUID().toString());

            HttpResult result = execute(endpoint, "POST", body);
            if (!result.isSuccessful()) {
                deliverFailure(request, callback, errorMessage(result,
                        "The payment server rejected the request"));
                return;
            }
            handlePaymentState(request, callback, endpoint, result.body, 0);
        } catch (Exception error) {
            deliverFailure(request, callback, networkMessage(error));
        }
    }

    private static void handlePaymentState(Request request, Callback callback, URL endpoint,
                                           JSONObject response, int pollAttempt) throws Exception {
        String receipt = response.optString("receipt", "").trim();
        String status = response.optString("status", "").trim().toUpperCase(Locale.ROOT);

        // Supports a completed response from an older backend while favoring the async contract.
        if ((response.optBoolean("success") || "SUCCESS".equals(status)
                || "COMPLETED".equals(status)) && !receipt.isEmpty()) {
            deliverSuccess(request, callback, receipt);
            return;
        }

        if ("FAILED".equals(status) || "CANCELLED".equals(status)
                || "TIMED_OUT".equals(status)) {
            deliverFailure(request, callback,
                    response.optString("message", "Payment was not completed"));
            return;
        }

        if ("PENDING".equals(status) || "PROCESSING".equals(status)
                || "ACCEPTED".equals(status)) {
            String rawStatusUrl = response.optString("status_url", "").trim();
            if (rawStatusUrl.isEmpty()) {
                deliverFailure(request, callback,
                        "Payment server did not provide a status URL");
                return;
            }
            URL statusUrl = resolveStatusUrl(endpoint, rawStatusUrl);
            scheduleStatusPoll(request, callback, endpoint, statusUrl, pollAttempt);
            return;
        }

        deliverFailure(request, callback,
                response.optString("message", "Payment server returned an unknown status"));
    }

    private static void scheduleStatusPoll(Request request, Callback callback, URL endpoint,
                                           URL statusUrl, int pollAttempt) {
        if (!request.isActive()) return;
        if (pollAttempt >= MAX_POLL_ATTEMPTS) {
            deliverFailure(request, callback,
                    "Payment confirmation timed out. Check the M-PESA message before retrying");
            return;
        }

        request.setFuture(EXECUTOR.schedule(() -> {
            if (!request.isActive()) return;
            try {
                HttpResult result = execute(statusUrl, "GET", null);
                if (!result.isSuccessful()) {
                    deliverFailure(request, callback, errorMessage(result,
                            "Could not check the payment status"));
                    return;
                }
                handlePaymentState(request, callback, endpoint, result.body, pollAttempt + 1);
            } catch (Exception error) {
                deliverFailure(request, callback, networkMessage(error));
            }
        }, POLL_INTERVAL_SECONDS, TimeUnit.SECONDS));
    }

    private static HttpResult execute(URL url, String method, JSONObject body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) requireHttps(url).openConnection();
        try {
            connection.setRequestMethod(method);
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setRequestProperty("Accept", "application/json");

            if (body != null) {
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setDoOutput(true);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }

            int statusCode = connection.getResponseCode();
            InputStream stream = statusCode >= 200 && statusCode < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            String responseBody = readBody(stream);
            JSONObject json = responseBody.isEmpty()
                    ? new JSONObject() : new JSONObject(responseBody);
            return new HttpResult(statusCode, json);
        } finally {
            connection.disconnect();
        }
    }

    private static String readBody(InputStream stream) throws Exception {
        if (stream == null) return "";
        StringBuilder body = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
        }
        return body.toString();
    }

    private static URL requireHttps(URL url) {
        if (!"https".equalsIgnoreCase(url.getProtocol())) {
            throw new IllegalArgumentException("M-PESA backend must use HTTPS");
        }
        return url;
    }

    private static URL resolveStatusUrl(URL endpoint, String rawStatusUrl) throws Exception {
        URL statusUrl = requireHttps(new URL(endpoint, rawStatusUrl));
        if (!endpoint.getHost().equalsIgnoreCase(statusUrl.getHost())
                || effectivePort(endpoint) != effectivePort(statusUrl)) {
            throw new IllegalArgumentException(
                    "Payment status URL must use the configured backend host");
        }
        return statusUrl;
    }

    private static int effectivePort(URL url) {
        if (url.getPort() >= 0) return url.getPort();
        return url.getDefaultPort();
    }

    private static String errorMessage(HttpResult result, String fallback) {
        String message = result.body.optString("message", "").trim();
        return message.isEmpty() ? fallback + " (HTTP " + result.statusCode + ")" : message;
    }

    private static String networkMessage(Exception error) {
        String detail = error.getMessage();
        return detail == null || detail.trim().isEmpty()
                ? "Could not reach the payment server"
                : "Could not reach the payment server: " + detail;
    }

    private static void deliverSuccess(Request request, Callback callback, String receipt) {
        if (!request.finish()) return;
        MAIN.post(() -> callback.onConfirmed(receipt));
    }

    private static void deliverFailure(Request request, Callback callback, String message) {
        if (!request.finish()) return;
        MAIN.post(() -> callback.onFailure(message));
    }

    private static final class HttpResult {
        final int statusCode;
        final JSONObject body;

        HttpResult(int statusCode, JSONObject body) {
            this.statusCode = statusCode;
            this.body = body;
        }

        boolean isSuccessful() {
            return statusCode >= 200 && statusCode < 300;
        }
    }
}
