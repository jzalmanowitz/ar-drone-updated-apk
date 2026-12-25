package com.parrot.freeflight.service;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.util.Log;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import com.parrot.freeflight.drone.DroneConfig;
import com.parrot.freeflight.drone.DroneProxy;
import com.parrot.freeflight.drone.NavData;
import com.parrot.freeflight.service.commands.DroneServiceCommand;
import com.parrot.freeflight.service.states.DisconnectedServiceState;
import com.parrot.freeflight.service.states.PausedServiceState;
import com.parrot.freeflight.video.VideoPipeline;
import org.freeflight.link.FlightController;

/** Keeps the drone connected while any screen of the app is open and broadcasts what changes. */
public class DroneControlService extends Service implements VideoPipeline.MediaListener {
    public static final String CAMERA_READY_CHANGED_ACTION = "com.parrot.camera.ready.changed";
    public static final String DRONE_BATTERY_CHANGED_ACTION = "com.parrot.battery.changed";
    public static final String DRONE_CONFIG_STATE_CHANGED_ACTION = "com.parrot.config.changed";
    public static final String DRONE_CONNECTION_CHANGED_ACTION = "com.parrot.drone.connection.changed";
    public static final String DRONE_EMERGENCY_STATE_CHANGED_ACTION = "com.parrot.emergency.changed";
    public static final String DRONE_FLYING_STATE_CHANGED_ACTION = "com.parrot.flying.changed";
    public static final String DRONE_STATE_READY_ACTION = "com.parrot.drone.ready";
    public static final String EXTRA_CAMERA_READY = "com.parrot.extra.camera.ready";
    public static final String EXTRA_CONNECTION_STATE = "connection.state";
    public static final String EXTRA_DRONE_BATTERY = "com.parrot.battery.extra.value";
    public static final String EXTRA_DRONE_FLYING = "com.parrot.flying.extra";
    public static final String EXTRA_EMERGENCY_CODE = "com.parrot.emergency.extra.code";
    public static final String EXTRA_MEDIA_PATH = "controlservice.media.path";
    public static final String EXTRA_RECORDING_STATE = "com.parrot.recording.extra.state";
    public static final String EXTRA_RECORD_READY = "com.parrot.extra.record.ready";
    public static final String EXTRA_USB_ACTIVE = "com.parrot.extra.usbactive";
    public static final String EXTRA_USB_REMAINING_TIME = "com.parrot.extra.usbremaining";
    public static final String NEW_MEDIA_IS_AVAILABLE_ACTION = "com.parrot.controlservice.media.available";
    public static final String RECORD_READY_CHANGED_ACTION = "com.parrot.record.ready.changed";
    public static final String VIDEO_RECORDING_STATE_CHANGED_ACTION = "com.parrot.recording.changed";
    private static final String TAG = "DroneControlService";
    private static final long POLL_MS = 100;

    public enum DroneFlipDirection {
        LEFT,
        RIGHT,
        FRONT,
        BACK
    }

    public class LocalBinder extends Binder {
        public DroneControlService getService() {
            return DroneControlService.this;
        }
    }

    private final IBinder binder = new LocalBinder();
    private final Runnable poll = this::pollNavData;
    private HandlerThread worker;
    private Handler workerHandler;
    private volatile ServiceStateBase currState;
    private DroneProxy droneProxy;
    private volatile NavData navData = new NavData();

    @Override
    public IBinder onBind(Intent intent) {
        return this.binder;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        this.droneProxy = DroneProxy.getInstance(this);
        this.worker = new HandlerThread("Drone Worker Thread");
        this.worker.start();
        this.workerHandler = new Handler(this.worker.getLooper());
        setState(new DisconnectedServiceState(this));
        this.currState.connect();
        this.workerHandler.post(this.poll);
    }

    @Override
    public void onDestroy() {
        this.workerHandler.removeCallbacksAndMessages(null);
        this.worker.quit();
        this.droneProxy.doDisconnect(); // lands the drone if necessary
        setState(null);
        super.onDestroy();
    }

    public void pause() {
        this.currState.pause();
    }

    public void resume() {
        this.currState.resume();
        this.droneProxy.hover();
        setDeviceOrientation(0, 0);
    }

    /** Runs a command on the worker thread. */
    public void startCommand(DroneServiceCommand command) {
        this.workerHandler.post(() -> {
            try {
                command.execute();
            } catch (RuntimeException e) {
                Log.e(TAG, command.getClass().getSimpleName() + " failed", e);
            }
        });
    }

    public void onCommandFinished(DroneServiceCommand command) {
        ServiceStateBase state = this.currState;
        if (state != null) {
            state.onCommandFinished(command);
        }
    }

    public synchronized void setState(ServiceStateBase state) {
        Log.d(TAG, "State: " + (state == null ? "none" : state.getStateName()));
        if (this.currState != null) {
            this.currState.onFinalize();
        }
        this.currState = state;
        if (state != null) {
            state.onPrepare();
        }
    }

    public void onConnected() {
        broadcast(new Intent(DRONE_CONNECTION_CHANGED_ACTION).putExtra(EXTRA_CONNECTION_STATE, "connected"));
    }

    public void onDisconnected() {
        broadcast(new Intent(DRONE_CONNECTION_CHANGED_ACTION).putExtra(EXTRA_CONNECTION_STATE, "disconnected"));
    }

    public void onPaused() {
        Log.d(TAG, "Paused");
    }

    public void onResumed() {
        Log.d(TAG, "Resumed");
    }

    public void onConfigStateChanged() {
        broadcast(new Intent(DRONE_CONFIG_STATE_CHANGED_ACTION));
    }

    private void pollNavData() {
        if (!(this.currState instanceof PausedServiceState)) {
            NavData old = this.navData;
            NavData now = this.droneProxy.readNavData();
            this.navData = now;
            if (now.emergencyState != old.emergencyState) {
                onEmergencyStateChanged(now.emergencyState);
            }
            if (now.batteryStatus != old.batteryStatus) {
                onBatteryStateChanged(now.batteryStatus);
            }
            if (now.recording != old.recording) {
                onRecordChanged(now.recording);
            }
            if (now.cameraReady != old.cameraReady) {
                onCameraReadyChanged(now.cameraReady);
            }
            if (now.recordReady != old.recordReady || now.recording != old.recording) {
                onRecordReadyChanged(now.recordReady);
            }
            if (now.flying != old.flying) {
                onFlyingChanged(now.flying);
            }
            if (now.initialized && !old.initialized) {
                onDroneReady();
            }
        }
        this.workerHandler.postDelayed(this.poll, POLL_MS);
    }

    /** Repeats the complete state for a screen that has just opened. */
    public void requestDroneStatus() {
        NavData now = this.droneProxy.readNavData();
        onBatteryStateChanged(now.batteryStatus);
        onRecordChanged(now.recording);
        onCameraReadyChanged(now.cameraReady);
        onRecordReadyChanged(now.recordReady);
        onEmergencyStateChanged(now.emergencyState);
        onFlyingChanged(now.flying);
        if (now.initialized) {
            onDroneReady();
        }
    }

    private void broadcast(Intent intent) {
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
    }

    private void onFlyingChanged(boolean flying) {
        broadcast(new Intent(DRONE_FLYING_STATE_CHANGED_ACTION).putExtra(EXTRA_DRONE_FLYING, flying));
    }

    private void onBatteryStateChanged(int percent) {
        broadcast(new Intent(DRONE_BATTERY_CHANGED_ACTION).putExtra(EXTRA_DRONE_BATTERY, percent));
    }

    private void onEmergencyStateChanged(int code) {
        broadcast(new Intent(DRONE_EMERGENCY_STATE_CHANGED_ACTION).putExtra(EXTRA_EMERGENCY_CODE, code));
    }

    private void onRecordChanged(boolean inProgress) {
        broadcast(new Intent(VIDEO_RECORDING_STATE_CHANGED_ACTION).putExtra(EXTRA_RECORDING_STATE, inProgress));
    }

    private void onRecordReadyChanged(boolean ready) {
        broadcast(new Intent(RECORD_READY_CHANGED_ACTION).putExtra(EXTRA_RECORD_READY, ready));
    }

    private void onCameraReadyChanged(boolean ready) {
        broadcast(new Intent(CAMERA_READY_CHANGED_ACTION).putExtra(EXTRA_CAMERA_READY, ready));
    }

    private void onDroneReady() {
        broadcast(new Intent(DRONE_STATE_READY_ACTION));
    }

    @Override
    public void onMediaSaved(String name) {
        broadcast(new Intent(NEW_MEDIA_IS_AVAILABLE_ACTION).putExtra(EXTRA_MEDIA_PATH, name));
    }

    public boolean isDronePresent() {
        return this.droneProxy.isDronePresent();
    }

    public DroneConfig.EDroneVersion getDroneVersion() {
        return this.droneProxy.getDroneVersion();
    }

    public DroneConfig getDroneConfig() {
        return this.droneProxy.getConfig();
    }

    public void triggerConfigUpdate() {
        this.droneProxy.requestConfig();
    }

    public void requestConfigUpdate() {
        this.droneProxy.requestConfig();
    }

    public void resetConfigToDefaults() {
        this.droneProxy.resetConfigToDefaults();
    }

    public void triggerTakeOff() {
        this.droneProxy.triggerTakeOff();
    }

    public void triggerEmergency() {
        this.droneProxy.triggerEmergency();
    }

    public void calibrateMagneto() {
        this.droneProxy.calibrateMagneto();
    }

    public void flatTrim() {
        this.droneProxy.flatTrim();
    }

    public void doFlip(DroneFlipDirection direction) {
        switch (direction) {
            case FRONT:
                this.droneProxy.flip(0);
                return;
            case BACK:
                this.droneProxy.flip(1);
                return;
            case LEFT:
                this.droneProxy.flip(2);
                return;
            case RIGHT:
                this.droneProxy.flip(3);
                return;
        }
    }

    public void switchCamera() {
        this.droneProxy.switchCamera();
    }

    public void takePhoto() {
        this.droneProxy.takePhoto();
    }

    public void record() {
        this.droneProxy.toggleRecording();
    }

    public void setYaw(float value) {
        this.droneProxy.setControlValue(FlightController.AXIS_YAW, value);
    }

    public void setGaz(float value) {
        this.droneProxy.setControlValue(FlightController.AXIS_GAZ, value);
    }

    public void setPitch(float value) {
        this.droneProxy.setControlValue(FlightController.AXIS_PITCH, value);
    }

    public void setRoll(float value) {
        this.droneProxy.setControlValue(FlightController.AXIS_ROLL, value);
    }

    public void setDeviceOrientation(int heading, int accuracy) {
        this.droneProxy.setDeviceOrientation(heading, accuracy);
    }

    public void setMagnetoEnabled(boolean enabled) {
        this.droneProxy.setMagnetoEnabled(enabled);
    }

    public void setProgressiveCommandEnabled(boolean enabled) {
        this.droneProxy.setCommandFlag(FlightController.FLAG_PROGRESSIVE, enabled);
    }

    public void setProgressiveCommandCombinedYawEnabled(boolean enabled) {
        this.droneProxy.setCommandFlag(FlightController.FLAG_COMBINED_YAW, enabled);
    }
}
