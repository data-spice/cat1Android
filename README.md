# Student Registration Android App

The app covers the complete registration flow: student details, library request,
hostel selection, M-PESA payment confirmation, offline SQLite storage, automatic
Firebase Realtime Database sync, and printable individual/all-student summaries.

## Run the project

1. Open this `Assignment1` directory in Android Studio.
2. Let Gradle sync, then run the `app` configuration on an emulator or Android device.
3. Registration forms work without internet. A completed payment is stored in the
   local `student_registration.db` SQLite database and queued with WorkManager.

## Connect Firebase Realtime Database

1. Create a Firebase Android app with package name
   `com.example.studentregistrationschool` and create a Realtime Database.
2. Copy `firebase.properties.example` to `firebase.properties`.
3. In Firebase **Project settings > Your apps**, copy the API key, app ID, and project
   ID into that file. Copy the Realtime Database URL from the Database page.
4. Paste `firebase-database-rules.json` into the Firebase Realtime Database **Rules**
   tab and publish it.
5. Rebuild the app. Paid registrations upload under `/registrations` whenever the
   device has validated internet access.

`firebase.properties` and `google-services.json` are ignored by Git. The included
rules are intentionally small for a supervised demonstration; use Firebase
Authentication and user-scoped rules before using the app with real student data.

## M-PESA modes

With no payment server configured, the app presents a local M-PESA confirmation
prompt so the full registration workflow can be demonstrated without credentials.
It generates a receipt only after the user confirms payment.

For an STK-push backend, add these values to `firebase.properties`:

```properties
MPESA_ENDPOINT=https://your-server.example.com/mpesa/stk-push
MPESA_API_KEY=your-server-token
```

The endpoint receives:

```json
{"phone":"254712345678","amount":1.0,"account_reference":"REG/001"}
```

It must wait for/verify the Daraja callback and respond with:

```json
{"success":true,"receipt":"QAB12CDE34"}
```

Daraja consumer secrets should stay on that server and must not be embedded in the
Android APK.
