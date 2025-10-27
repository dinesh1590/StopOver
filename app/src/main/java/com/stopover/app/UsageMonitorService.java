package com.stopover.app;

import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.IBinder;
import java.util.HashSet;
import java.util.Set;

public class UsageMonitorService extends Service {
    private Handler handler = new Handler();
    private SharedPreferences prefs;
    private long startTime;
    private boolean timeoutReached = false;

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        startTime = System.currentTimeMillis();
        handler.post(checkRunnable);
    }

    private Runnable checkRunnable = new Runnable() {
        @Override
        public void run() {
            long limit = prefs.getLong("daily_limit", 10000); // 10 sec for testing
            long elapsed = System.currentTimeMillis() - startTime;

            if (elapsed > limit) timeoutReached = true;

            if (timeoutReached) {
                String foreground = getForegroundApp();
                Set<String> blocked = prefs.getStringSet("blocked_apps", new HashSet<>());
                if (blocked.contains(foreground)) {
                    Intent intent = new Intent(UsageMonitorService.this, BlockActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                }
            }

            handler.postDelayed(this, 2000);
        }
    };

    private String getForegroundApp() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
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
    public IBinder onBind(Intent intent) {
        return null;
    }
}
