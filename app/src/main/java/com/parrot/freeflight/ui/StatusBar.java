package com.parrot.freeflight.ui;

import androidx.core.content.ContextCompat;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import com.parrot.freeflight.R;
import java.util.Date;

public final class StatusBar {
    private final Activity activity;
    private final int[] batteryIndicatorIds = {R.drawable.ff2_battery_000, R.drawable.ff2_battery_020, R.drawable.ff2_battery_040, R.drawable.ff2_battery_060, R.drawable.ff2_battery_080, R.drawable.ff2_battery_100};
    private final View headerView;
    private BroadcastReceiver mBatInfoReceiver;
    private BroadcastReceiver mTimeInfoReceiver;

    public StatusBar(Activity activity, View headerView) {
        this.activity = activity;
        this.headerView = headerView;
        initBroadcastReceivers();
        updateTime();
    }

    protected void onStartPreferences() {
        Toast.makeText(this.activity, "Not implemented yet", Toast.LENGTH_SHORT).show();
    }

    public void startUpdating() {
        updateTime();
        ContextCompat.registerReceiver(this.activity, this.mBatInfoReceiver, new IntentFilter("android.intent.action.BATTERY_CHANGED"),
                ContextCompat.RECEIVER_NOT_EXPORTED);
        ContextCompat.registerReceiver(this.activity, this.mTimeInfoReceiver, new IntentFilter("android.intent.action.TIME_TICK"),
                ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    public void stopUpdating() {
        this.activity.unregisterReceiver(this.mBatInfoReceiver);
        this.activity.unregisterReceiver(this.mTimeInfoReceiver);
    }

    private void initBroadcastReceivers() {
        this.mBatInfoReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                StatusBar.this.processBatteryEvent(intent);
            }
        };
        this.mTimeInfoReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (action.equals("android.intent.action.TIME_TICK")) {
                    StatusBar.this.updateTime();
                }
            }
        };
    }

    public void updateTime() {
        TextView txtTime = (TextView) this.headerView.findViewById(R.id.txtTime);
        Date date = new Date(System.currentTimeMillis());
        String time = DateFormat.getTimeFormat(this.activity).format(date);
        txtTime.setText(time);
    }

    public void processBatteryEvent(Intent intent) {
        TextView txtBatteryState = (TextView) this.headerView.findViewById(R.id.txtBatteryStatus);
        ImageView imgBatteryIcon = (ImageView) this.headerView.findViewById(R.id.imgBattery);
        String action = intent.getAction();
        if (action.equals("android.intent.action.BATTERY_CHANGED")) {
            int level = intent.getIntExtra("level", 0);
            txtBatteryState.setText("" + level + "%");
            Resources res = this.activity.getResources();
            int levelIdx = 0;
            if (level <= 20) {
                levelIdx = 1;
            } else if (level <= 40) {
                levelIdx = 2;
            } else if (level <= 60) {
                levelIdx = 3;
            } else if (level <= 80) {
                levelIdx = 4;
            } else if (level <= 100) {
                levelIdx = 5;
            }
            imgBatteryIcon.setImageDrawable(res.getDrawable(this.batteryIndicatorIds[levelIdx]));
        }
    }
}
