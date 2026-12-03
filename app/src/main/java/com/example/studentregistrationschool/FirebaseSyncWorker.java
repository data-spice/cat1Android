package com.example.studentregistrationschool;

import android.content.Context;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.database.FirebaseDatabase;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class FirebaseSyncWorker extends Worker {
    public FirebaseSyncWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    @NonNull @Override public Result doWork() {
        FirebaseDatabase database = FirebaseConfiguration.database(getApplicationContext());
        if (database == null) return Result.success();
        RegistrationStore store = RegistrationStore.get(getApplicationContext());
        List<RegistrationRecord> records = store.pendingSync();
        for (RegistrationRecord record : records) {
            try {
                String key = Base64.encodeToString(record.registrationNumber.getBytes(StandardCharsets.UTF_8),
                        Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
                Tasks.await(database.getReference("registrations").child(key)
                        .setValue(record.toFirebaseMap()), 25, TimeUnit.SECONDS);
                store.markSynced(record.localId);
            } catch (Exception error) {
                store.markSyncFailed(record.localId, error.getMessage());
                return Result.retry();
            }
        }
        return Result.success();
    }
}
