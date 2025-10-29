package com.stopover.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class PasswordActivity extends AppCompatActivity {

    private SharedPreferences prefs;
    private EditText passwordInput;
    private Button confirmBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("settings", MODE_PRIVATE);

        // Simple UI without XML
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 200, 60, 60);

        passwordInput = new EditText(this);
        passwordInput.setHint("Enter Parent Password");
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(passwordInput);

        confirmBtn = new Button(this);
        confirmBtn.setText("Confirm");
        layout.addView(confirmBtn);

        setContentView(layout);

        confirmBtn.setOnClickListener(v -> handlePassword());
    }

    private void handlePassword() {
        String entered = passwordInput.getText().toString().trim();
        if (entered.isEmpty()) {
            Toast.makeText(this, "Please enter password", Toast.LENGTH_SHORT).show();
            return;
        }

        String saved = prefs.getString("parent_password", null);

        if (saved == null) {
            // First time setup
            prefs.edit().putString("parent_password", entered).apply();
            Toast.makeText(this, "Password set successfully!", Toast.LENGTH_SHORT).show();
            goToMain();
        } else if (saved.equals(entered)) {
            // Correct password
            goToMain();
        } else {
            Toast.makeText(this, "Incorrect password!", Toast.LENGTH_SHORT).show();
        }
    }

    private void goToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
