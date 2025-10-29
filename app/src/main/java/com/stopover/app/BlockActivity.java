package com.stopover.app;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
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
        textView.setText("⛔ StopOver\nTime Limit Reached");
        textView.setTextColor(Color.WHITE);
        textView.setTextSize(32);
        textView.setTypeface(Typeface.DEFAULT_BOLD);
        textView.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.BL_TR,
                new int[]{Color.parseColor("#FF5252"), Color.parseColor("#E53935")}));
        textView.setGravity(Gravity.CENTER);
        textView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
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
