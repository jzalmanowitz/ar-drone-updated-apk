package com.parrot.freeflight.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import com.parrot.freeflight.R;
import com.parrot.freeflight.activities.base.ParrotActivity;

public class SplashActivity extends ParrotActivity {
    private static final long SPLASH_TIME_MS = 1500;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable proceed = this::proceed;

    @Override
    protected boolean handlesScreenEdges() {
        return true;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isTaskRoot()) {
            finish(); // the app is already open: go back to the screen it shows, which may be a flight
            return;
        }
        setContentView(R.layout.splash_screen);
    }

    @Override
    public void onResume() {
        super.onResume();
        this.handler.postDelayed(this.proceed, SPLASH_TIME_MS);
    }

    @Override
    public void onPause() {
        this.handler.removeCallbacks(this.proceed);
        super.onPause();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP) {
            proceed();
        }
        return true;
    }

    private void proceed() {
        this.handler.removeCallbacks(this.proceed);
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }
}
