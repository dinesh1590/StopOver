package com.stopover.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStats;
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
import java.util.List;
import java.util.Set;

public class UsageMonitorService extends Service {

    private Handler handler = new Handler();
    private SharedPreferences prefs;

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        startForegroundNotification();
        handler.post(checkRunnable);
    }

    /** 🔔 Start foreground notification to keep service alive */
    private void startForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "stopover_channel",
                    "StopOver Monitoring",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }

        Notification notification = new NotificationCompat.Builder(this, "stopover_channel")
                .setContentTitle("StopOver is monitoring your usage")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .build();

        startForeground(1, notification);
    }

    /** 🕒 Periodically checks usage every 2 seconds */
    private final Runnable checkRunnable = new Runnable() {
        @Override
        public void run() {
            long limit = prefs.getLong("daily_limit", 0);
            if (limit <= 0) {
                handler.postDelayed(this, 2000);
                return;
            }

            long todayUsage = getTodayUsage();
            boolean limitReached = prefs.getBoolean("limit_reached", false);

            // ✅ Auto-adjust block status when parent changes limit
            if (limit > 0) {
                if (todayUsage >= limit && !limitReached) {
                    prefs.edit().putBoolean("limit_reached", true).apply();
                    limitReached = true;
                } else if (todayUsage < limit && limitReached) {
                    prefs.edit().putBoolean("limit_reached", false).apply();
                    limitReached = false;
                }
            }

            // 🚫 Block foreground app if limit reached
            if (limitReached) {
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

    /** 📊 Calculate today's total phone usage in milliseconds */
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
            List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end);
            if (stats != null) {
                for (UsageStats s : stats) total += s.getTotalTimeInForeground();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return total;
    }

    /** 🔍 Detects current foreground app */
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

    /** ♻️ Keep service running after system restarts */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        handler.post(checkRunnable);
        return START_STICKY;
    }

    /** 🚨 Restart service if killed */
    @Override
    public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(checkRunnable);
        sendBroadcast(new Intent(this, ServiceRestarter.class));
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
