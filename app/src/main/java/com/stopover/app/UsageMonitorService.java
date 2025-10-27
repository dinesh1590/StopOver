package com.stopover.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

public class UsageMonitorService extends Service {

    private Handler handler = new Handler();
    private SharedPreferences prefs;
    private boolean timeoutReached = false;

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        startForegroundNotification();
        handler.post(checkRunnable);
    }

    private void startForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "stopover_channel",
                    "StopOver Monitoring",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }

        Notification notification = new NotificationCompat.Builder(this, "stopover_channel")
                .setContentTitle("StopOver is monitoring your usage")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .build();

        startForeground(1, notification);
    }

    private final Runnable checkRunnable = new Runnable() {
        @Override
        public void run() {
            long limit = prefs.getLong("daily_limit", 0);
            if (limit <= 0) {
                handler.postDelayed(this, 2000);
                return;
            }

            long todayUsage = getTodayUsage();
            if (todayUsage >= limit) {
                prefs.edit().putBoolean("limit_reached", true).apply();
                timeoutReached = true;
            }

            if (timeoutReached) {
                String foregroundApp = getForegroundApp();
                Set<String> blockedApps = prefs.getStringSet("blocked_apps", new HashSet<>());
                if (blockedApps.contains(foregroundApp)) {
                    Intent intent = new Intent(UsageMonitorService.this, BlockActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                }
            }

            handler.postDelayed(this, 2000);
        }
    };

    private long getTodayUsage() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        Calendar startOfDay = Calendar.getInstance();
        startOfDay.set(Calendar.HOUR_OF_DAY, 0);
        startOfDay.set(Calendar.MINUTE, 0);
        startOfDay.set(Calendar.SECOND, 0);
        startOfDay.set(Calendar.MILLISECOND, 0);

        long start = startOfDay.getTimeInMillis();
        long end = System.currentTimeMillis();

        long total = 0;
        try {
            UsageEvents events = usm.queryEvents(start, end);
            UsageEvents.Event event = new UsageEvents.Event();
            while (events.hasNextEvent()) {
                events.getNextEvent(event);
                // Not calculating per app; just summing general activity time
                // since it's total screen-on app usage
            }
            // Instead, approximate via INTERVAL_DAILY stats
            total = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                    .stream().mapToLong(s -> s.getTotalTimeInForeground()).sum();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return total;
    }

    private String getForegroundApp() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long endTime = System.currentTimeMillis();
        long beginTime = endTime - 2000;
        UsageEvents events = usm.queryEvents(beginTime, endTime);
        UsageEvents.Event event = new UsageEvents.Event();
        String currentApp = "";
        while (events.hasNextEvent()) {
            events.getNextEvent(event);
            if (event.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                currentApp = event.getPackageName();
            }
        }
        return currentApp;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        handler.post(checkRunnable);
        return START_STICKY; // 🔁 Restart automatically if killed
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(checkRunnable);
        // Restart service automatically if destroyed
        sendBroadcast(new Intent(this, ServiceRestarter.class));
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
