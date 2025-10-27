package com.stopover.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

public class BlockActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Make fullscreen overlay (safe)
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        TextView textView = new TextView(this);
        textView.setText("⛔ StopOver\nTime limit reached!");
        textView.setTextColor(0xFFFFFFFF);
        textView.setTextSize(26);
        textView.setBackgroundColor(0xFFE53935);
        textView.setGravity(Gravity.CENTER);
        textView.setLayoutParams(new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
        ));

        setContentView(textView);
    }

    @Override
    public void onBackPressed() {
        // Prevent leaving block screen
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Reopen immediately if user tries to exit
        finish();
    }
}
