package com.jefrymm.recordandroid;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;

public class KeepAliveService extends Service {
    static void start(Context context) {
        try { context.startForegroundService(new Intent(context, KeepAliveService.class)); }
        catch (RuntimeException ignored) { /* Android may deny a background start; retry when the app is visible. */ }
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        manager.createNotificationChannel(new NotificationChannel("recorder_active", "Control de grabaciones", NotificationManager.IMPORTANCE_LOW));
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(this, "recorder_active")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("Mis grabaciones está disponible")
                .setContentText("Toca para abrir la app y administrar la burbuja.")
                .setContentIntent(content).setOngoing(true).build();
        try { startForeground(1001, notification); }
        catch (RuntimeException e) { stopSelf(); return START_NOT_STICKY; }
        return START_STICKY;
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
