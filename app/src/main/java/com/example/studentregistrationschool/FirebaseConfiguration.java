package com.example.studentregistrationschool;

import android.content.Context;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.database.FirebaseDatabase;

final class FirebaseConfiguration {
    private static FirebaseApp app;
    private FirebaseConfiguration() { }

    static boolean isConfigured() {
        return !BuildConfig.FIREBASE_API_KEY.isEmpty()
                && !BuildConfig.FIREBASE_APP_ID.isEmpty()
                && !BuildConfig.FIREBASE_PROJECT_ID.isEmpty()
                && !BuildConfig.FIREBASE_DATABASE_URL.isEmpty()
                && !BuildConfig.FIREBASE_DATABASE_URL.contains("YOUR_PROJECT_ID");
    }

    static synchronized FirebaseApp initialize(Context context) {
        if (!isConfigured()) return null;
        if (app != null) return app;
        try {
            app = FirebaseApp.getInstance();
        } catch (IllegalStateException notInitialized) {
            FirebaseOptions options = new FirebaseOptions.Builder()
                    .setApiKey(BuildConfig.FIREBASE_API_KEY)
                    .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                    .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                    .setDatabaseUrl(BuildConfig.FIREBASE_DATABASE_URL)
                    .build();
            app = FirebaseApp.initializeApp(context.getApplicationContext(), options);
        }
        return app;
    }

    static FirebaseDatabase database(Context context) {
        FirebaseApp configured = initialize(context);
        return configured == null ? null : FirebaseDatabase.getInstance(configured);
    }
}
