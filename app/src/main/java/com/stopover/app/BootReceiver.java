package com.stopover.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.util.HashSet;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            SharedPreferences prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE);
            if (!prefs.getStringSet("blocked_apps", new HashSet<>()).isEmpty()) {
                context.startForegroundService(new Intent(context, UsageMonitorService.class));
            }
        }
    }
}
