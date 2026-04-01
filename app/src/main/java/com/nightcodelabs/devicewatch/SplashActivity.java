package com.nightcodelabs.devicewatch;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.nightcodelabs.devicewatch.util.PreferenceHelper;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            PreferenceHelper prefs = new PreferenceHelper(this);
            if (prefs.isRegistered()) {
                startActivity(new Intent(this, MainActivity.class));
            } else {
                startActivity(new Intent(this, RegisterActivity.class));
            }
            finish();
        }, 1500);
    }
}
