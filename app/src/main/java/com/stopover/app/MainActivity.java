package com.stopover.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.view.accessibility.AccessibilityManager;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    EditText limitInput;
    Button selectAppsBtn, stopBtn;
    TextView selectedAppsText;
    SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        limitInput = findViewById(R.id.limitInput);
        selectAppsBtn = findViewById(R.id.selectAppsBtn);
        stopBtn = findViewById(R.id.stopBtn);
        selectedAppsText = findViewById(R.id.selectedAppsText);

        prefs = getSharedPreferences("settings", MODE_PRIVATE);

        checkPermissions();

        selectAppsBtn.setOnClickListener(v -> {
            String text = limitInput.getText().toString();
            if (text.isEmpty()) {
                Toast.makeText(this, "Enter time limit in seconds", Toast.LENGTH_SHORT).show();
                return;
            }

            long seconds = Long.parseLong(text);
            prefs.edit().putLong("daily_limit", seconds * 1000).apply();
            prefs.edit().putBoolean("limit_reached", false).apply();

            // Go to app selection screen
            startActivity(new Intent(MainActivity.this, AppSelectionActivity.class));
        });

        stopBtn.setOnClickListener(v -> {
            prefs.edit().putBoolean("limit_reached", false).apply();
            stopService(new Intent(this, UsageMonitorService.class));
            Toast.makeText(this, "StopOver stopped. You can now use all apps.", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        Set<String> apps = prefs.getStringSet("blocked_apps", new HashSet<>());
        if (apps.isEmpty()) {
            selectedAppsText.setText("No apps selected");
        } else {
            selectedAppsText.setText("Blocked apps:\n" + String.join("\n", apps));
        }

        // Start monitoring if apps selected
        if (!apps.isEmpty()) {
            startService(new Intent(this, UsageMonitorService.class));
        }
    }

    private void checkPermissions() {
        // Check Usage Stats permission
        if (!hasUsageAccess()) {
            Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            Toast.makeText(this, "Please enable Usage Access for StopOver", Toast.LENGTH_LONG).show();
            startActivity(intent);
        }

        // Check Accessibility permission
        if (!isAccessibilityEnabled()) {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            Toast.makeText(this, "Please enable Accessibility Service for StopOver", Toast.LENGTH_LONG).show();
            startActivity(intent);
        }

        // Check Overlay permission
        if (!Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            Toast.makeText(this, "Please grant overlay permission", Toast.LENGTH_LONG).show();
            startActivity(intent);
        }
    }

    private boolean hasUsageAccess() {
        try {
            UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            long now = System.currentTimeMillis();
            return usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 1000 * 60, now).size() > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isAccessibilityEnabled() {
        AccessibilityManager am = (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        return am.isEnabled();
    }

    private void scheduleDailyReset() {
        AlarmManager alarm = (AlarmManager) getSystemService(ALARM_SERVICE);
        Intent intent = new Intent(this, ResetReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        long triggerAt = cal.getTimeInMillis();
        if (System.currentTimeMillis() > triggerAt) triggerAt += AlarmManager.INTERVAL_DAY;
        alarm.setInexactRepeating(AlarmManager.RTC_WAKEUP, triggerAt, AlarmManager.INTERVAL_DAY, pi);
    }
}
