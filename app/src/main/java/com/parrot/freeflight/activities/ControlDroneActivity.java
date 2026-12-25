package com.parrot.freeflight.activities;

import androidx.core.content.ContextCompat;
import android.content.Context;
import android.annotation.SuppressLint;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.media.SoundPool;
import android.net.wifi.WifiManager;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.util.Log;
import android.view.KeyEvent;
import android.view.WindowManager;
import com.parrot.freeflight.drone.DroneProxy;
import com.parrot.freeflight.FreeFlightApplication;
import com.parrot.freeflight.R;
import com.parrot.freeflight.activities.base.ParrotActivity;
import com.parrot.freeflight.drone.DroneConfig;
import com.parrot.freeflight.drone.NavData;
import com.parrot.freeflight.receivers.DroneBatteryChangedReceiver;
import com.parrot.freeflight.receivers.DroneBatteryChangedReceiverDelegate;
import com.parrot.freeflight.receivers.DroneCameraReadyActionReceiverDelegate;
import com.parrot.freeflight.receivers.DroneCameraReadyChangeReceiver;
import com.parrot.freeflight.receivers.DroneEmergencyChangeReceiver;
import com.parrot.freeflight.receivers.DroneEmergencyChangeReceiverDelegate;
import com.parrot.freeflight.receivers.DroneFlyingStateReceiver;
import com.parrot.freeflight.receivers.DroneFlyingStateReceiverDelegate;
import com.parrot.freeflight.receivers.DroneRecordReadyActionReceiverDelegate;
import com.parrot.freeflight.receivers.DroneRecordReadyChangeReceiver;
import com.parrot.freeflight.receivers.DroneVideoRecordStateReceiverDelegate;
import com.parrot.freeflight.receivers.DroneVideoRecordingStateReceiver;
import com.parrot.freeflight.receivers.WifiSignalStrengthChangedReceiver;
import com.parrot.freeflight.receivers.WifiSignalStrengthReceiverDelegate;
import com.parrot.freeflight.sensors.DeviceOrientationChangeDelegate;
import com.parrot.freeflight.sensors.DeviceOrientationManager;
import com.parrot.freeflight.sensors.DeviceOrientationManagerFactory;
import com.parrot.freeflight.service.DroneControlService;
import com.parrot.freeflight.settings.ApplicationSettings;
import com.parrot.freeflight.ui.HudViewController;
import com.parrot.freeflight.ui.SettingsDialogDelegate;
import com.parrot.freeflight.ui.controlhandlers.InputEventsHandler;
import com.parrot.freeflight.ui.controlhandlers.InputEventsHandlerFactory;
import com.parrot.freeflight.ui.controlhandlers.OnDroneFlipListener;
import com.parrot.freeflight.ui.controlhandlers.OnGazYawChangedListener;
import com.parrot.freeflight.ui.controlhandlers.OnRollPitchChangedListener;
import com.parrot.freeflight.ui.controlhandlers.OnUiActionsListener;
import com.parrot.freeflight.utils.SystemUtils;
import java.io.File;

@SuppressLint({"NewApi"})
public class ControlDroneActivity extends ParrotActivity implements DeviceOrientationChangeDelegate, WifiSignalStrengthReceiverDelegate, DroneVideoRecordStateReceiverDelegate, DroneEmergencyChangeReceiverDelegate, DroneBatteryChangedReceiverDelegate, DroneFlyingStateReceiverDelegate, DroneCameraReadyActionReceiverDelegate, DroneRecordReadyActionReceiverDelegate, SettingsDialogDelegate, OnDroneFlipListener, OnGazYawChangedListener, OnRollPitchChangedListener, OnUiActionsListener {
    private static final float ACCELERO_TRESHOLD = 0.034906585f;
    private static final int LOW_DISK_SPACE_MB = 200;
    private static final int PITCH = 1;
    private static final int ROLL = 2;
    private static final String TAG = "ControlDroneActivity";
    private static final int WARNING_MESSAGE_DISMISS_TIME = 5000;
    private boolean acceleroEnabled;
    private int batterySoundId;
    private boolean cameraReady;
    private boolean combinedYawEnabled;
    private boolean controlLinkAvailable;
    private DeviceOrientationManager deviceOrientationManager;
    private DroneBatteryChangedReceiver droneBatteryReceiver;
    private DroneCameraReadyChangeReceiver droneCameraReadyChangedReceiver;
    private DroneControlService droneControlService;
    private DroneEmergencyChangeReceiver droneEmergencyReceiver;
    private DroneFlyingStateReceiver droneFlyingStateReceiver;
    private DroneRecordReadyChangeReceiver droneRecordReadyChangeReceiver;
    private int effectsStreamId;
    private boolean flying;
    private InputEventsHandler inputEventsHandler;
    private boolean isGoogleTV;
    private boolean leftJoyPressed;
    private ServiceConnection mConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            ControlDroneActivity.this.droneControlService = ((DroneControlService.LocalBinder) service).getService();
            ControlDroneActivity.this.onDroneServiceConnected();
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            ControlDroneActivity.this.droneControlService = null;
        }
    };
    private boolean magnetoAvailable;
    private boolean magnetoEnabled;
    private boolean pauseVideoWhenOnSettings;
    private float pitchBase;
    private boolean recording;
    private boolean rightJoyPressed;
    private float rollBase;
    private boolean running;
    private int screenRotationIndex;
    private ApplicationSettings settings;
    private SettingsDialog settingsDialog;
    private SoundPool soundPool;
    private DroneVideoRecordingStateReceiver videoRecordingStateReceiver;
    private HudViewController view;
    private WifiSignalStrengthChangedReceiver wifiSignalReceiver;

    @Override
    protected boolean handlesScreenEdges() {
        return true;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(null); // dialogs of an earlier process cannot be restored
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        this.settings = getSettings();
        this.combinedYawEnabled = true;
        this.acceleroEnabled = false;
        this.running = false;
        initViewController();
        initServices();
        applyExternalConfig();
        initDeviceOrientationManager();
        initInputEventsSource();
        initBroadcastReceivers();
        initSounds();
        this.settings.setFirstLaunch(false);
    }

    private void initServices() {
        bindService(new Intent(this, (Class<?>) DroneControlService.class), this.mConnection, 1);
    }

    private void applyExternalConfig() {
        this.pauseVideoWhenOnSettings = getResources().getBoolean(R.bool.settings_pause_video_when_opened);
    }

    private void initDeviceOrientationManager() {
        this.deviceOrientationManager = DeviceOrientationManagerFactory.createDeviceOrienationManager(this, this);
        this.deviceOrientationManager.onCreate();
        if (!this.deviceOrientationManager.isAcceleroAvailable()) {
            this.settings.setControlMode(ApplicationSettings.ControlMode.NORMAL_MODE);
        }
    }

    private void initInputEventsSource() {
        this.inputEventsHandler = InputEventsHandlerFactory.create(this, this.view, this.settings);
        this.screenRotationIndex = this.inputEventsHandler.getInputSourceOrientation();
        this.inputEventsHandler.setOnGazYawChangedListener(this);
        this.inputEventsHandler.setOnRollPitchChangedListener(this);
        this.inputEventsHandler.setOnFlipListener(this);
        this.inputEventsHandler.setOnUiActionsListener(this);
    }

    private void initBroadcastReceivers() {
        this.wifiSignalReceiver = new WifiSignalStrengthChangedReceiver(this);
        this.videoRecordingStateReceiver = new DroneVideoRecordingStateReceiver(this);
        this.droneEmergencyReceiver = new DroneEmergencyChangeReceiver(this);
        this.droneBatteryReceiver = new DroneBatteryChangedReceiver(this);
        this.droneFlyingStateReceiver = new DroneFlyingStateReceiver(this);
        this.droneCameraReadyChangedReceiver = new DroneCameraReadyChangeReceiver(this);
        this.droneRecordReadyChangeReceiver = new DroneRecordReadyChangeReceiver(this);
    }

    private void initSounds() {
        this.soundPool = new SoundPool(2, 3, 0);
        this.batterySoundId = this.soundPool.load(this, R.raw.battery, 1);
    }

    private void initViewController() {
        this.view = new HudViewController(this, DroneProxy.getInstance(this).getVideoFrames());
        this.view.setCameraButtonEnabled(false);
        this.view.setRecordButtonEnabled(false);
        this.view.setUsbIndicatorEnabled(false);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        deinitViewController();
        deinitOrientationManager();
        deinitSounds();
        deinitServices();
        Log.d(TAG, "ControlDroneActivity destroyed");
    }

    private void deinitViewController() {
        if (this.view != null) {
            this.view.onDestroy();
        }
    }

    private void deinitOrientationManager() {
        this.deviceOrientationManager.destroy();
    }

    private void deinitSounds() {
        this.soundPool.release();
        this.soundPool = null;
    }

    private void deinitServices() {
        unbindService(this.mConnection);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (applyKeyEvent(keyCode, event)) {
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (applyKeyEvent(keyCode, event)) {
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    private boolean applyKeyEvent(int keyCode, KeyEvent theEvent) {
        return this.inputEventsHandler.onKey(null, keyCode, theEvent);
    }

    private void registerReceivers() {
        ContextCompat.registerReceiver(this, this.wifiSignalReceiver, new IntentFilter("android.net.wifi.RSSI_CHANGED"),
                ContextCompat.RECEIVER_NOT_EXPORTED);
        LocalBroadcastManager localBroadcastMgr = LocalBroadcastManager.getInstance(getApplicationContext());
        localBroadcastMgr.registerReceiver(this.videoRecordingStateReceiver, new IntentFilter(DroneControlService.VIDEO_RECORDING_STATE_CHANGED_ACTION));
        localBroadcastMgr.registerReceiver(this.droneEmergencyReceiver, new IntentFilter(DroneControlService.DRONE_EMERGENCY_STATE_CHANGED_ACTION));
        localBroadcastMgr.registerReceiver(this.droneBatteryReceiver, new IntentFilter(DroneControlService.DRONE_BATTERY_CHANGED_ACTION));
        localBroadcastMgr.registerReceiver(this.droneFlyingStateReceiver, new IntentFilter(DroneControlService.DRONE_FLYING_STATE_CHANGED_ACTION));
        localBroadcastMgr.registerReceiver(this.droneCameraReadyChangedReceiver, new IntentFilter(DroneControlService.CAMERA_READY_CHANGED_ACTION));
        localBroadcastMgr.registerReceiver(this.droneRecordReadyChangeReceiver, new IntentFilter(DroneControlService.RECORD_READY_CHANGED_ACTION));
    }

    private void unregisterReceivers() {
        unregisterReceiver(this.wifiSignalReceiver);
        LocalBroadcastManager localBroadcastMgr = LocalBroadcastManager.getInstance(getApplicationContext());
        localBroadcastMgr.unregisterReceiver(this.videoRecordingStateReceiver);
        localBroadcastMgr.unregisterReceiver(this.droneEmergencyReceiver);
        localBroadcastMgr.unregisterReceiver(this.droneBatteryReceiver);
        localBroadcastMgr.unregisterReceiver(this.droneFlyingStateReceiver);
        localBroadcastMgr.unregisterReceiver(this.droneCameraReadyChangedReceiver);
        localBroadcastMgr.unregisterReceiver(this.droneRecordReadyChangeReceiver);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (this.view != null) {
            this.view.onResume();
        }
        if (this.droneControlService != null) {
            this.droneControlService.resume();
        }
        registerReceivers();
        refreshWifiSignalStrength();
        this.deviceOrientationManager.resume();
        this.magnetoAvailable = this.deviceOrientationManager.isMagnetoAvailable();
    }

    @Override
    public void onPause() {
        super.onPause();
        // First of all, because stopping the picture may have to wait for the graphics thread.
        if (this.droneControlService != null) {
            this.droneControlService.pause();
        }
        if (this.view != null) {
            this.view.onPause();
        }
        unregisterReceivers();
        this.deviceOrientationManager.pause();
        stopEmergencySound();
    }

    protected void onDroneServiceConnected() {
        this.droneControlService.resume();
        this.droneControlService.requestDroneStatus();
        applySettings(this.settings);
    }

    @Override
    public void onTakeOffLandClicked() {
        if (this.droneControlService != null) {
            this.droneControlService.triggerTakeOff();
        }
    }

    @Override
    public void onEmergencyClicked() {
        if (this.droneControlService != null) {
            this.droneControlService.triggerEmergency();
        }
    }

    @Override
    public void onCameraSwitchClicked() {
        if (this.droneControlService != null) {
            this.droneControlService.switchCamera();
        }
    }

    @Override
    public void onVideoRecordClicked() {
        record();
    }

    @Override
    public void onPhotoTakeClicked() {
        takePhoto();
    }

    @Override
    public void onSettingsClicked() {
        showSettingsDialog();
    }

    @Override
    public void onBackClicked() {
        finish();
    }

    @Override
    public void onRollPitchChanged(float pitch, float roll) {
        if (this.droneControlService != null) {
            this.droneControlService.setRoll(roll);
            this.droneControlService.setPitch(-pitch);
        }
    }

    @Override
    public void onRollPitchActivated() {
        this.leftJoyPressed = true;
        if (this.droneControlService != null) {
            this.droneControlService.setProgressiveCommandEnabled(true);
            if (this.combinedYawEnabled && this.rightJoyPressed) {
                this.droneControlService.setProgressiveCommandCombinedYawEnabled(true);
            } else {
                this.droneControlService.setProgressiveCommandCombinedYawEnabled(false);
            }
        }
        this.running = true;
    }

    @Override
    public void onRollPitchDeactivated() {
        this.leftJoyPressed = false;
        if (this.droneControlService != null) {
            this.droneControlService.setProgressiveCommandEnabled(false);
            if (this.combinedYawEnabled) {
                this.droneControlService.setProgressiveCommandCombinedYawEnabled(false);
            }
        }
        this.running = false;
    }

    @Override
    public void onGazYawChanged(float gaz, float yaw) {
        if (this.droneControlService != null) {
            this.droneControlService.setGaz(gaz);
            this.droneControlService.setYaw(yaw);
        }
    }

    @Override
    public void onGazYawActivated() {
        this.rightJoyPressed = true;
        if (this.droneControlService != null) {
            if (this.combinedYawEnabled && this.leftJoyPressed) {
                this.droneControlService.setProgressiveCommandCombinedYawEnabled(true);
            } else {
                this.droneControlService.setProgressiveCommandCombinedYawEnabled(false);
            }
        }
    }

    @Override
    public void onGazYawDeactivated() {
        this.rightJoyPressed = false;
        if (this.droneControlService != null && this.combinedYawEnabled) {
            this.droneControlService.setProgressiveCommandCombinedYawEnabled(false);
        }
    }

    @Override
    public boolean onFlip() {
        if (!this.settings.isFlipEnabled() || this.droneControlService == null) {
            return false;
        }
        this.droneControlService.doFlip(this.settings.getFlipDirection());
        return true;
    }

    @Override
    public void onDroneFlyingStateChanged(boolean flying) {
        this.flying = flying;
        this.view.setIsFlying(flying);
        updateBackButtonState();
    }

    @Override
    public void onDroneRecordReadyChanged(boolean ready) {
        if (!this.recording) {
            this.view.setRecordButtonEnabled(ready);
        } else {
            this.view.setRecordButtonEnabled(true);
        }
    }

    protected void onNotifyLowDiskSpace() {
        showWarningDialog(getString(R.string.your_device_is_low_on_disk_space), WARNING_MESSAGE_DISMISS_TIME);
    }

    @Override
    public void onCameraReadyChanged(boolean ready) {
        this.view.setCameraButtonEnabled(ready);
        this.cameraReady = ready;
        updateBackButtonState();
    }

    @Override
    public void onDroneEmergencyChanged(int code) {
        this.view.setEmergency(code);
        if (code == 9 || code == 14) {
            playEmergencySound();
        } else {
            stopEmergencySound();
        }
        this.controlLinkAvailable = code != 1;
        if (!this.controlLinkAvailable) {
            this.view.setRecordButtonEnabled(false);
            this.view.setCameraButtonEnabled(false);
            this.view.setSwitchCameraButtonEnabled(false);
        } else {
            this.view.setSwitchCameraButtonEnabled(true);
            this.view.setRecordButtonEnabled(true);
            this.view.setCameraButtonEnabled(true);
        }
        updateBackButtonState();
        this.view.setEmergencyButtonEnabled(NavData.isEmergency(code) ? false : true);
    }

    @Override
    public void onDroneBatteryChanged(int value) {
        this.view.setBatteryValue(value);
    }

    @Override
    public void onWifiSignalStrengthChanged(int strength) {
        this.view.setWifiValue(strength);
    }

    @Override
    public void onDroneRecordVideoStateChanged(boolean recording, boolean usbActive, int remaining) {
        if (this.droneControlService != null) {
            this.recording = recording;
            this.view.setRecording(recording);
            updateBackButtonState();
        }
    }

    protected void onConfigChanged() {
        ApplicationSettings.ControlMode controlMode = this.settings.getControlMode();
        switch (controlMode) {
            case NORMAL_MODE:
                this.acceleroEnabled = false;
                break;
            case ACCELERO_MODE:
                this.acceleroEnabled = true;
                break;
            case ACE_MODE:
                this.acceleroEnabled = true;
                break;
        }
        this.inputEventsHandler.setSettings(this.settings);
    }

    protected void showSettingsDialog() {
        if (this.droneControlService == null || getSupportFragmentManager().isStateSaved()) {
            return;
        }
        this.view.setSettingsButtonEnabled(false);
        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        Fragment prev = getSupportFragmentManager().findFragmentByTag("settings");
        if (prev == null) {
            ft.addToBackStack(null);
            this.settingsDialog = new SettingsDialog(this, this, this.droneControlService, this.magnetoAvailable);
            this.settingsDialog.show(ft, "settings");
            if (this.pauseVideoWhenOnSettings) {
                this.view.onPause();
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (canGoBack()) {
            super.onBackPressed();
        }
    }

    private boolean canGoBack() {
        return ((this.flying || this.recording || !this.cameraReady) && this.controlLinkAvailable) ? false : true;
    }

    private void applySettings(ApplicationSettings settings) {
        applySettings(settings, false);
    }

    public void applySettings(ApplicationSettings settings, boolean skipJoypadConfig) {
        this.magnetoEnabled = settings.isAbsoluteControlEnabled();
        if (this.magnetoEnabled && this.droneControlService != null && (this.droneControlService.getDroneVersion() == DroneConfig.EDroneVersion.DRONE_1 || !this.deviceOrientationManager.isMagnetoAvailable() || SystemUtils.isNook())) {
            this.magnetoEnabled = false;
            settings.setAbsoluteControlEnabled(false);
        }
        if (this.droneControlService != null) {
            this.droneControlService.setMagnetoEnabled(this.magnetoEnabled);
        }
        onConfigChanged();
        this.view.setInterfaceOpacity(this.isGoogleTV ? 0.0f : settings.getInterfaceOpacity());
    }

    public ApplicationSettings getSettings() {
        return ((FreeFlightApplication) getApplication()).getAppSettings();
    }

    public void refreshWifiSignalStrength() {
        WifiManager manager = (WifiManager) getSystemService(Context.WIFI_SERVICE);
        int signalStrength = WifiManager.calculateSignalLevel(manager.getConnectionInfo().getRssi(), 4);
        onWifiSignalStrengthChanged(signalStrength);
    }

    private void showWarningDialog(String message, int forTime) {
        if (getSupportFragmentManager().isStateSaved()) {
            return;
        }
        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        Fragment prev = getSupportFragmentManager().findFragmentByTag(message);
        if (prev == null) {
            WarningDialog dialog = new WarningDialog();
            dialog.setMessage(message);
            dialog.setDismissAfter(forTime);
            dialog.show(ft, message);
        }
    }

    private void playEmergencySound() {
        if (this.effectsStreamId != 0) {
            this.soundPool.stop(this.effectsStreamId);
            this.effectsStreamId = 0;
        }
        this.effectsStreamId = this.soundPool.play(this.batterySoundId, 1.0f, 1.0f, 1, -1, 1.0f);
    }

    private void stopEmergencySound() {
        this.soundPool.stop(this.effectsStreamId);
        this.effectsStreamId = 0;
    }

    private void updateBackButtonState() {
        if (canGoBack()) {
            this.view.setBackButtonVisible(true);
        } else {
            this.view.setBackButtonVisible(false);
        }
    }

    @Override
    public void onDeviceOrientationChanged(float[] orientation, float magneticHeading, int magnetoAccuracy) {
        if (this.droneControlService != null) {
            if (this.magnetoEnabled && this.magnetoAvailable) {
                float heading = magneticHeading * 57.29578f;
                if (this.screenRotationIndex == 1) {
                    heading += 90.0f;
                }
                this.droneControlService.setDeviceOrientation((int) heading, 0);
            } else {
                this.droneControlService.setDeviceOrientation(0, 0);
            }
            if (!this.running) {
                this.pitchBase = orientation[1];
                this.rollBase = orientation[2];
                this.droneControlService.setPitch(0.0f);
                this.droneControlService.setRoll(0.0f);
                return;
            }
            if (!this.acceleroEnabled) {
                return;
            }
            float x = orientation[1] - this.pitchBase;
            float y = orientation[2] - this.rollBase;
            if (Math.abs(x) <= ACCELERO_TRESHOLD && Math.abs(y) <= ACCELERO_TRESHOLD) {
                x = 0.0f; // the original kept sending the last tilt here
                y = 0.0f;
            }
            if (this.screenRotationIndex == 0) {
                this.droneControlService.setPitch(-x);
                this.droneControlService.setRoll(y);
            } else if (this.screenRotationIndex == 1) {
                this.droneControlService.setPitch(-y);
                this.droneControlService.setRoll(-x);
            } else if (this.screenRotationIndex == 3) {
                this.droneControlService.setPitch(y);
                this.droneControlService.setRoll(x);
            }
        }
    }

    @Override
    public void prepareDialog(SettingsDialog dialog) {
        dialog.setAcceleroAvailable(this.deviceOrientationManager.isAcceleroAvailable());
        if (SystemUtils.isNook()) {
            dialog.setMagnetoAvailable(false);
        } else {
            dialog.setMagnetoAvailable(this.deviceOrientationManager.isMagnetoAvailable());
        }
        dialog.setFlying(this.flying);
        dialog.setConnected(this.controlLinkAvailable, true);
        dialog.enableAvailableSettings();
    }

    @Override
    public void onOptionChangedApp(SettingsDialog dialog, ApplicationSettings.EAppSettingProperty property, Object value) {
        if (value == null || value == null) {
            throw new IllegalArgumentException("Property can not be null");
        }
        switch (property) {
            case LEFT_HANDED_PROP:
            case MAGNETO_ENABLED_PROP:
            case CONTROL_MODE_PROP:
            case INTERFACE_OPACITY_PROP:
                onConfigChanged();
                return;
            default:
                return;
        }
    }

    @Override
    public void onDismissed(SettingsDialog settingsDialog) {
        this.screenRotationIndex = this.inputEventsHandler.getInputSourceOrientation();
        if (this.pauseVideoWhenOnSettings) {
            this.view.onResume();
        }
        AsyncTask<Integer, Integer, Boolean> loadPropTask = new AsyncTask<Integer, Integer, Boolean>() {
            @Override
            public Boolean doInBackground(Integer... params) {
                ControlDroneActivity.this.applySettings(ControlDroneActivity.this.getSettings(), true);
                return Boolean.TRUE;
            }

            @Override
            public void onPostExecute(Boolean result) {
                ControlDroneActivity.this.view.setSettingsButtonEnabled(true);
            }
        };
        loadPropTask.execute(new Integer[0]);
    }

    private void record() {
        if (this.droneControlService == null) {
            return;
        }
        if (!this.recording && SystemUtils.getAvailableSpaceInMB(this) < LOW_DISK_SPACE_MB) {
            onNotifyLowDiskSpace();
        }
        this.view.setRecordButtonEnabled(false);
        this.droneControlService.record();
    }

    private void takePhoto() {
        if (this.droneControlService == null) {
            Log.w(TAG, "Can't take photo. Not connected to drone control service.");
        } else {
            this.view.setCameraButtonEnabled(false);
            this.droneControlService.takePhoto();
        }
    }
}
