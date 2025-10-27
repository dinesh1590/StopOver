package com.stopover.app;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferencesManager {
    private static final String NAME = "settings";
    private SharedPreferences prefs;

    public PreferencesManager(Context ctx) {
        prefs = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public void setDailyLimit(long ms) { prefs.edit().putLong("daily_limit", ms).apply(); }
    public long getDailyLimit() { return prefs.getLong("daily_limit", 0); }

    public void setLimitReached(boolean v) { prefs.edit().putBoolean("limit_reached", v).apply(); }
    public boolean isLimitReached() { return prefs.getBoolean("limit_reached", false); }
}
