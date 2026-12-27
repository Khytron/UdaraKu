package com.example.udaraku.feature.alerts;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.example.udaraku.MainActivity;
import com.example.udaraku.R;
import com.example.udaraku.core.constants.AppConstants;

/**
 * Helper managing the AQI alert NotificationChannel, API 33+ runtime permission checks,
 * and posting threshold-based local notifications via Android's NotificationManager.
 */
public final class AqiNotificationHelper {

    private AqiNotificationHelper() {
    }

    public static void ensureChannelCreated(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                AppConstants.CHANNEL_ID_AQI_ALERTS,
                AppConstants.CHANNEL_NAME_AQI_ALERTS,
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription("Alerts when Universiti Malaya AQI exceeds your personal limit.");
        manager.createNotificationChannel(channel);
    }

    public static boolean hasNotificationPermission(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true;
        }
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Posts a high-priority local notification when permission allows.
     *
     * @return {@code true} if the notification was posted, {@code false} if blocked by permission
     * or missing NotificationManager.
     */
    public static boolean sendAqiAlertNotification(@NonNull Context context,
                                                     @NonNull String title,
                                                     @NonNull String body,
                                                     int notificationId) {
        ensureChannelCreated(context);
        if (!hasNotificationPermission(context)) {
            return false;
        }

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return false;
        }

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(
                context, AppConstants.CHANNEL_ID_AQI_ALERTS)
                .setSmallIcon(R.drawable.ic_nav_alerts)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        manager.notify(notificationId, builder.build());
        return true;
    }
}
