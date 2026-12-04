# Student Registration Android App

This Android app covers student details, library and hostel requests, M-PESA fee
payment, offline SQLite storage, WorkManager synchronization, Firebase Realtime
Database sync, and registration summaries.

## Clone and run

```bash
git clone https://github.com/data-spice/cat1Android.git
cd cat1Android
./gradlew test
```

Open the repository root in Android Studio and run the `app` configuration on an
emulator or Android device.

## M-PESA architecture

Daraja credentials must never be placed in an Android application. APK contents and
BuildConfig fields can be extracted by anyone who installs the app.

The integration therefore uses this flow:

1. Android sends the phone, whole-shilling amount, and registration reference to
   your HTTPS backend.
2. The backend obtains a Daraja OAuth token and initiates an STK Push.
3. The backend immediately returns `202 PENDING` with a status URL.
4. Safaricom calls the backend's public callback URL after the customer acts.
5. Android polls the status URL and completes registration only after the backend
   reports `SUCCESS` with an M-PESA receipt.

The `server/` directory contains a minimal Node.js sandbox implementation of this
contract. It is suitable for learning and end-to-end sandbox tests, not production:
payment state is held in memory and is lost whenever the process restarts.

## 1. Create a Daraja sandbox app

1. Sign in to the [Safaricom Daraja portal](https://developer.safaricom.co.ke/).
2. Create a sandbox app with the M-PESA Express/STK Push API.
3. Copy its consumer key and consumer secret.
4. Obtain the sandbox shortcode and passkey shown by Daraja.
5. Prepare a public HTTPS hostname for the callback. A localhost URL cannot receive
   Safaricom callbacks.

## 2. Run the payment backend

Requires Node.js 20 or newer.

```bash
cd server
npm install
cp .env.example .env
```

Fill in `server/.env`:

```properties
DARAJA_BASE_URL=https://sandbox.safaricom.co.ke
DARAJA_CONSUMER_KEY=...
DARAJA_CONSUMER_SECRET=...
DARAJA_SHORTCODE=174379
DARAJA_PASSKEY=...
DARAJA_CALLBACK_URL=https://your-public-host.example.com/mpesa/callback
```

Then run:

```bash
npm start
```

Check `GET /healthz`. Deploy this server to a host with HTTPS before testing an
actual callback. The Android endpoint is:

```text
https://your-public-host.example.com/mpesa/stk-push
```

## 3. Configure Android

Copy `firebase.properties.example` to `firebase.properties` in the repository
root and set:

```properties
MPESA_ENDPOINT=https://your-public-host.example.com/mpesa/stk-push
MPESA_DEMO_MODE=false
```

Leave every Daraja key, secret, passkey, and shortcode on the backend. There is no
M-PESA API key field in the Android build.

For UI-only testing in a debug build, set `MPESA_DEMO_MODE=true`. The app clearly
marks generated receipts with `DEMO-` and makes no network or Daraja request.
Demo mode is ignored by release builds.

## Android/backend contract

Start a payment:

```http
POST /mpesa/stk-push
Content-Type: application/json

{
  "phone": "254712345678",
  "amount": 1,
  "account_reference": "REG/001",
  "client_request_id": "generated-uuid"
}
```

Accepted response:

```json
{
  "payment_id": "server-generated-id",
  "status": "PENDING",
  "status_url": "/mpesa/payments/server-generated-id"
}
```

Status response while waiting:

```json
{
  "payment_id": "server-generated-id",
  "status": "PENDING",
  "status_url": "/mpesa/payments/server-generated-id"
}
```

Successful status response:

```json
{
  "payment_id": "server-generated-id",
  "status": "SUCCESS",
  "status_url": "/mpesa/payments/server-generated-id",
  "receipt": "QAB12CDE34"
}
```

The Android app accepts only HTTPS endpoints and only polls a status URL on the same
host and port as the configured backend.

## Firebase Realtime Database

1. Create a Firebase Android app with package name
   `com.example.studentregistrationschool`.
2. Create a Realtime Database.
3. Copy `firebase.properties.example` to `firebase.properties`.
4. Add the Firebase API key, app ID, project ID, and database URL.
5. Review and publish `firebase-database-rules.json`.

The current rules are for a supervised demonstration. Add Firebase Authentication
and user-scoped rules before storing real student data.

## Before production

- Rotate any Firebase or payment credentials that were previously committed. Removing
  a file from the latest commit does not remove it from Git history.
- Authenticate Android users and verify their ID tokens on the backend.
- Derive the payable fee on the backend; never trust a client-supplied amount.
- Replace the in-memory payment map with a durable database and unique/idempotency
  constraints.
- Verify callback data against the original payment, including amount, phone,
  shortcode, and CheckoutRequestID.
- Add structured audit logs without recording access tokens, passkeys, full phone
  numbers, or student personal data.
- Apply per-user and per-reference rate limits and monitor repeated failures.
- Use production Daraja credentials and `https://api.safaricom.co.ke` only after
  Safaricom approves the production app.
- Treat a timeout as unknown, not failed. Reconcile with a server-side status query
  before allowing another charge.
