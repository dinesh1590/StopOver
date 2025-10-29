package com.stopover.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private EditText limitInput;
    private Button selectAppsBtn, stopBtn;
    private TextView selectedAppsText, phoneUsageText;
    private SharedPreferences prefs;
    private MaterialButton setTimeBtn; // ✅ New button

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        limitInput = findViewById(R.id.limitInput);
        selectAppsBtn = findViewById(R.id.selectAppsBtn);
        stopBtn = findViewById(R.id.stopBtn);
        selectedAppsText = findViewById(R.id.selectedAppsText);
        phoneUsageText = findViewById(R.id.phoneUsageText);
        setTimeBtn = findViewById(R.id.setTimeBtn); // ✅ Initialize new button

        prefs = getSharedPreferences("settings", MODE_PRIVATE);

        // 🕐 Load saved time limit
        long limit = prefs.getLong("daily_limit", 0);
        if (limit > 0) {
            long minutes = limit / 1000 / 60;
            limitInput.setText(String.valueOf(minutes));
        }

        // ✅ Set Time Button logic
        setTimeBtn.setOnClickListener(v -> {
            String limitStr = limitInput.getText().toString();
            if (!limitStr.isEmpty()) {
                long minutes = Long.parseLong(limitStr);
                prefs.edit().putLong("daily_limit", minutes * 60 * 1000).apply();
                Toast.makeText(this, "Time limit set to " + minutes + " mins", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Please enter a valid time limit", Toast.LENGTH_SHORT).show();
            }
        });

        // ✅ Reset usage stats if it's a new day
        resetIfNewDay();

        checkPermissions();

        selectAppsBtn.setOnClickListener(v -> {
            String input = limitInput.getText().toString().trim();
            if (input.isEmpty()) {
                Toast.makeText(this, "Enter time limit in minutes", Toast.LENGTH_SHORT).show();
                return;
            }

            long minutes = Long.parseLong(input);
            prefs.edit()
                    .putLong("daily_limit", minutes * 60 * 1000)
                    .putBoolean("limit_reached", false)
                    .apply();

            startActivity(new Intent(this, AppSelectionActivity.class));
        });

        stopBtn.setOnClickListener(v -> {
            prefs.edit().putBoolean("limit_reached", false).apply();
            stopService(new Intent(this, UsageMonitorService.class));
            Toast.makeText(this, "StopOver stopped. You can now use all apps.", Toast.LENGTH_SHORT).show();
        });

        scheduleDailyReset();
    }

    @Override
    protected void onResume() {
        super.onResume();

        Set<String> blockedApps = prefs.getStringSet("blocked_apps", new HashSet<>());
        if (blockedApps.isEmpty()) {
            selectedAppsText.setText("No apps selected");
        } else {
            selectedAppsText.setText("Blocked Apps:\n" + String.join("\n", blockedApps));
        }

        if (!blockedApps.isEmpty()) {
            startForegroundService(new Intent(this, UsageMonitorService.class));
        }

        updatePhoneUsage();
    }

    /** 🔄 Checks if date changed since last launch; if yes, resets usage */
    private void resetIfNewDay() {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        String lastDate = prefs.getString("last_date", "");

        if (!today.equals(lastDate)) {
            prefs.edit()
                    .putBoolean("limit_reached", false)
                    .putLong("session_start", System.currentTimeMillis())
                    .putString("last_date", today)
                    .apply();

            stopService(new Intent(this, UsageMonitorService.class));
            startForegroundService(new Intent(this, UsageMonitorService.class));
        }
    }

    private void checkPermissions() {
        if (!hasUsageAccess()) {
            Toast.makeText(this, "Please enable Usage Access for StopOver", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
        }

        if (!isAccessibilityEnabled()) {
            Toast.makeText(this, "Please enable Accessibility Service for StopOver", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        }

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Please grant overlay permission", Toast.LENGTH_LONG).show();
            Intent overlayIntent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(overlayIntent);
        }
    }

    private boolean hasUsageAccess() {
        try {
            UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            long now = System.currentTimeMillis();
            List<UsageStats> stats = usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY, now - 1000 * 60, now);
            return stats != null && !stats.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isAccessibilityEnabled() {
        AccessibilityManager am = (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        return am.isEnabled();
    }

    /** 🕒 Calculate today’s total usage */
    private void updatePhoneUsage() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);

        Calendar startOfDay = Calendar.getInstance();
        startOfDay.set(Calendar.HOUR_OF_DAY, 0);
        startOfDay.set(Calendar.MINUTE, 0);
        startOfDay.set(Calendar.SECOND, 0);
        startOfDay.set(Calendar.MILLISECOND, 0);

        long start = startOfDay.getTimeInMillis();
        long end = System.currentTimeMillis();

        List<UsageStats> stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end);
        long totalTime = 0;
        if (stats != null) {
            for (UsageStats s : stats) totalTime += s.getTotalTimeInForeground();
        }

        long minutes = totalTime / 1000 / 60;
        phoneUsageText.setText("Today's Phone Usage: " + minutes + " min");
    }

    private void scheduleDailyReset() {
        AlarmManager alarm = (AlarmManager) getSystemService(ALARM_SERVICE);
        Intent intent = new Intent(this, ResetReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 5);
        long triggerAt = cal.getTimeInMillis();
        if (System.currentTimeMillis() > triggerAt)
            triggerAt += AlarmManager.INTERVAL_DAY;

        alarm.setInexactRepeating(AlarmManager.RTC_WAKEUP, triggerAt, AlarmManager.INTERVAL_DAY, pi);
    }
}
