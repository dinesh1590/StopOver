package com.stopover.app;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityEvent;

import java.util.HashSet;
import java.util.Set;

public class AppBlockerService extends AccessibilityService {

    private SharedPreferences prefs;

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        prefs = getSharedPreferences("settings", MODE_PRIVATE);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (prefs == null) return;

        String currentApp = String.valueOf(event.getPackageName());
        Set<String> blockedApps = prefs.getStringSet("blocked_apps", new HashSet<>());

        boolean timeOver = prefs.getBoolean("limit_reached", false);

        if (timeOver && blockedApps.contains(currentApp)) {
            // User is trying to open a blocked app
            Intent intent = new Intent(this, BlockActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }
    }

    @Override
    public void onInterrupt() { }
}
