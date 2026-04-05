// FILE: app/src/main/java/com/example/madassignment2/NotesReminderWorker.java
package com.example.madassignment2;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class NotesReminderWorker extends Worker {

    private static final String CHANNEL_ID = "notes_reminder_channel_26";

    public NotesReminderWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        NotesDatabaseHelper dbHelper = new NotesDatabaseHelper(context);
        int count = dbHelper.getNotesCount();

        if (count > 0) {
            createNotificationChannel(context);
            sendNotification(context);
        }

        // --- TEST CODE: Enqueue another OneTimeWorkRequest 1 minute from now ---
        androidx.work.OneTimeWorkRequest nextWork = new androidx.work.OneTimeWorkRequest.Builder(NotesReminderWorker.class)
                .setInitialDelay(1, java.util.concurrent.TimeUnit.MINUTES)
                .build();
        androidx.work.WorkManager.getInstance(context).enqueueUniqueWork(
                "notes_reminder_1_min", 
                androidx.work.ExistingWorkPolicy.REPLACE, 
                nextWork);

        return Result.success();
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Notes Reminder Channel";
            String description = "Channel for Notes reminders";
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void sendNotification(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && 
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Reminder")
                .setContentText("Check your notes and stay prepared")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        notificationManager.notify(2600, builder.build());
    }
}
