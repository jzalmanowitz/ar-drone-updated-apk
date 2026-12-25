package com.parrot.freeflight.activities;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.util.Log;
import com.parrot.freeflight.R;
import com.parrot.freeflight.activities.base.ParrotActivity;
import com.parrot.freeflight.receivers.DroneConnectionChangeReceiverDelegate;
import com.parrot.freeflight.receivers.DroneConnectionChangedReceiver;
import com.parrot.freeflight.receivers.DroneReadyReceiver;
import com.parrot.freeflight.receivers.DroneReadyReceiverDelegate;
import com.parrot.freeflight.service.DroneControlService;
import java.util.Random;

public class ConnectActivity extends ParrotActivity implements ServiceConnection, DroneReadyReceiverDelegate, DroneConnectionChangeReceiverDelegate {
    private BroadcastReceiver droneConnectionChangeReceiver;
    private BroadcastReceiver droneReadyReceiver;
    private DroneControlService mService;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable openHud = this::openHud;
    private static final int[] TIPS = {R.layout.hint_screen_joypad_mode, R.layout.hint_screen_absolute_control, R.layout.hint_screen_record, R.layout.hint_screen_switch, R.layout.hint_screen_landing, R.layout.hint_screen_take_off, R.layout.hint_screen_emergency, R.layout.hint_screen_altitude, R.layout.hint_screen_hovering, R.layout.hint_screen_share, R.layout.hint_screen_flip};
    private static final String TAG = ConnectActivity.class.getSimpleName();

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(TIPS[new Random().nextInt(TIPS.length)]);
        this.droneReadyReceiver = new DroneReadyReceiver(this);
        this.droneConnectionChangeReceiver = new DroneConnectionChangedReceiver(this);
        bindService(new Intent(this, (Class<?>) DroneControlService.class), this, 1);
    }

    @Override
    public void onDestroy() {
        Log.d(TAG, "==>>onDestroy()");
        super.onDestroy();
        unbindService(this);
        Log.d(TAG, "Connect activity destroyed");
    }

    @Override
    public void onPause() {
        Log.d(TAG, "==>>onPause()");
        if (this.mService != null) {
            this.mService.pause();
        }
        this.handler.removeCallbacks(this.openHud);
        LocalBroadcastManager manager = LocalBroadcastManager.getInstance(getApplicationContext());
        manager.unregisterReceiver(this.droneReadyReceiver);
        manager.unregisterReceiver(this.droneConnectionChangeReceiver);
        super.onPause();
    }

    @Override
    public void onResume() {
        Log.d(TAG, "==>>onResume()");
        super.onResume();
        if (this.mService != null) {
            this.mService.resume();
        }
        LocalBroadcastManager manager = LocalBroadcastManager.getInstance(getApplicationContext());
        manager.registerReceiver(this.droneReadyReceiver, new IntentFilter(DroneControlService.DRONE_STATE_READY_ACTION));
        manager.registerReceiver(this.droneConnectionChangeReceiver, new IntentFilter(DroneControlService.DRONE_CONNECTION_CHANGED_ACTION));
    }

    @Override
    public void onServiceConnected(ComponentName name, IBinder service) {
        this.mService = ((DroneControlService.LocalBinder) service).getService();
        this.mService.resume();
        this.mService.requestDroneStatus();
    }

    private void openHud() {
        startActivity(new Intent(this, ControlDroneActivity.class));
        finish();
    }

    @Override
    public void onDroneConnected() {
    }

    @Override
    public void onDroneReady() {
        this.handler.postDelayed(this.openHud, 500);
    }

    @Override
    public void onDroneDisconnected() {
    }

    @Override
    public void onServiceDisconnected(ComponentName name) {
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.nothing, R.anim.nothing);
    }
}
