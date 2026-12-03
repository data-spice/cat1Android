package com.example.studentregistrationschool;

import android.app.Application;

public class RegistrationApplication extends Application {
    @Override public void onCreate() {
        super.onCreate();
        RegistrationStore.get(this).getWritableDatabase();
        LegacyDataMigrator.migrate(this);
        FirebaseConfiguration.initialize(this);
        SyncScheduler.enqueue(this);
    }
}
