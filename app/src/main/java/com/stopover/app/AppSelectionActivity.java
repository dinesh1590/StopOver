package com.stopover.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AppSelectionActivity extends AppCompatActivity {

    private ListView appsListView;
    private Button saveAppsBtn;
    private SharedPreferences prefs;
    private ArrayAdapter<String> adapter;
    private List<ApplicationInfo> launchableApps;
    private Set<String> selectedApps;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_selection);

        appsListView = findViewById(R.id.appsListView);
        saveAppsBtn = findViewById(R.id.saveAppsBtn);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);

        selectedApps = new HashSet<>(prefs.getStringSet("blocked_apps", new HashSet<>()));
        launchableApps = getLaunchableApps();

        List<String> appNames = new ArrayList<>();
        for (ApplicationInfo app : launchableApps) {
            appNames.add(app.loadLabel(getPackageManager()).toString());
        }

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_multiple_choice, appNames);
        appsListView.setAdapter(adapter);
        appsListView.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);

        // Pre-check already selected apps
        for (int i = 0; i < launchableApps.size(); i++) {
            if (selectedApps.contains(launchableApps.get(i).packageName)) {
                appsListView.setItemChecked(i, true);
            }
        }

        appsListView.setOnItemClickListener((parent, view, position, id) -> {
            String pkg = launchableApps.get(position).packageName;
            if (appsListView.isItemChecked(position)) selectedApps.add(pkg);
            else selectedApps.remove(pkg);
        });

        saveAppsBtn.setOnClickListener(v -> {
            prefs.edit().putStringSet("blocked_apps", selectedApps).apply();
            Toast.makeText(this, "Blocked apps saved!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private List<ApplicationInfo> getLaunchableApps() {
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> allApps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        List<ApplicationInfo> launchable = new ArrayList<>();

        for (ApplicationInfo app : allApps) {
            // Only show apps with launch intent (visible in launcher)
            Intent launchIntent = pm.getLaunchIntentForPackage(app.packageName);
            if (launchIntent != null && !app.packageName.equals(getPackageName())) {
                launchable.add(app);
            }
        }
        return launchable;
    }
}
