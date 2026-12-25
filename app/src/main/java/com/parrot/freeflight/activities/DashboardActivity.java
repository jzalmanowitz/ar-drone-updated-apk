package com.parrot.freeflight.activities;

import android.Manifest;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import com.parrot.freeflight.R;
import com.parrot.freeflight.activities.base.DashboardActivityBase;
import com.parrot.freeflight.receivers.DroneConnectionChangeReceiverDelegate;
import com.parrot.freeflight.receivers.DroneConnectionChangedReceiver;
import com.parrot.freeflight.receivers.MediaReadyDelegate;
import com.parrot.freeflight.receivers.MediaReadyReceiver;
import com.parrot.freeflight.service.DroneControlService;
import com.parrot.freeflight.tasks.CheckMediaAvailabilityTask;
import com.parrot.freeflight.utils.SystemUtils;
import java.io.File;

public class DashboardActivity extends DashboardActivityBase
        implements ServiceConnection, MediaReadyDelegate, DroneConnectionChangeReceiverDelegate {
    private static final long DRONE_CHECK_MS = 500;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable droneCheck = this::checkDrone;
    private CheckMediaAvailabilityTask checkMediaTask;
    private DroneConnectionChangedReceiver connectionReceiver;
    private MediaReadyReceiver mediaReadyReceiver;
    private DroneControlService service;
    private boolean droneOnNetwork;
    private EPhotoVideoState mediaState = EPhotoVideoState.NO_MEDIA;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.mediaReadyReceiver = new MediaReadyReceiver(this);
        this.connectionReceiver = new DroneConnectionChangedReceiver(this);
        bindService(new Intent(this, DroneControlService.class), this, BIND_AUTO_CREATE);
        // From Android 10 on, an app may add to the gallery and read its own pictures without any permission.
        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED && savedInstanceState == null) {
            requestPermissions(new String[] {Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        unbindService(this);
    }

    @Override
    public void onResume() {
        super.onResume();
        LocalBroadcastManager manager = LocalBroadcastManager.getInstance(this);
        manager.registerReceiver(this.mediaReadyReceiver, MediaReadyReceiver.createFilter());
        manager.registerReceiver(this.connectionReceiver, DroneConnectionChangedReceiver.createFilter());
        this.handler.post(this.droneCheck);
        checkMedia();
        if (SystemUtils.getAvailableSpaceInMB(this) < SystemUtils.MIN_STORAGE_SPACE) {
            showAlertDialog(getString(R.string.INFORMATIONS), getString(R.string.please_free_up_storage_space), null);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        this.handler.removeCallbacks(this.droneCheck);
        LocalBroadcastManager manager = LocalBroadcastManager.getInstance(this);
        manager.unregisterReceiver(this.mediaReadyReceiver);
        manager.unregisterReceiver(this.connectionReceiver);
    }

    private void checkDrone() {
        boolean present = this.service != null && this.service.isDronePresent();
        if (present != this.droneOnNetwork) {
            this.droneOnNetwork = present;
            requestUpdateButtonsState();
        }
        this.handler.postDelayed(this.droneCheck, DRONE_CHECK_MS);
    }

    private void checkMedia() {
        if (this.checkMediaTask != null && this.checkMediaTask.getStatus() != AsyncTask.Status.FINISHED) {
            return;
        }
        this.checkMediaTask = new CheckMediaAvailabilityTask(this) {
            @Override
            public void onPostExecute(Boolean available) {
                DashboardActivity.this.mediaState = available ? EPhotoVideoState.READY : EPhotoVideoState.NO_MEDIA;
                requestUpdateButtonsState();
            }
        };
        this.checkMediaTask.execute();
    }

    @Override
    public void onServiceConnected(ComponentName name, IBinder binder) {
        this.service = ((DroneControlService.LocalBinder) binder).getService();
    }

    @Override
    public void onServiceDisconnected(ComponentName name) {
        this.service = null;
    }

    @Override
    public void onDroneConnected() {
        if (this.service != null) {
            this.service.pause(); // no video or low-latency wifi needed on this screen
        }
    }

    @Override
    public void onDroneDisconnected() {
    }

    @Override
    public void onMediaReady(File mediaFile) {
        checkMedia();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        checkMedia();
    }

    @Override
    protected boolean isFreeFlightEnabled() {
        return this.droneOnNetwork;
    }

    @Override
    protected EPhotoVideoState getPhotoVideoState() {
        return this.mediaState;
    }

    @Override
    protected boolean onStartFreeflight() {
        startActivity(new Intent(this, ConnectActivity.class));
        return true;
    }

    @Override
    protected boolean onStartPhotosVideos() {
        startActivity(new Intent(this, MediaActivity.class));
        return true;
    }
}
