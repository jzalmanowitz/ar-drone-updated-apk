package com.parrot.freeflight.drone;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import com.parrot.freeflight.utils.FlightLog;
import com.parrot.freeflight.video.VideoFrames;
import com.parrot.freeflight.video.VideoPipeline;
import java.util.function.Consumer;
import org.freeflight.link.DroneLink;
import org.freeflight.link.DroneState;
import org.freeflight.link.FlightController;
import org.freeflight.link.FlightJournal;
import org.freeflight.link.Navdata;

/** Connects the app's screens and service to the drone link. */
public class DroneProxy implements DroneLink.Listener {
    public static final String DRONE_PROXY_CONFIG_CHANGED_ACTION = "drone.proxy.config.changed.action";
    public static final String DRONE_PROXY_CONNECTED_ACTION = "drone.proxy.connected.action";
    public static final String DRONE_PROXY_CONNECTION_FAILED_ACTION = "drone.proxy.connection.failed";
    public static final String DRONE_PROXY_DISCONNECTED_ACTION = "drone.proxy.disconnected.action";

    /** How long the drone hovers after the pilot has left the flight screen before it lands. */
    private static final long LAND_WHEN_AWAY_MS = 5000;

    private static final String[] FLIPS = {"16,15", "17,15", "18,15", "19,15"};

    private static DroneProxy instance;

    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable landWhenAway = this::landWhenAway;
    private final VideoFrames frames = new VideoFrames();
    private final FlightJournal journal = new FlightJournal(FlightLog::write);
    private volatile DroneLink link;
    private volatile VideoPipeline video;
    private volatile boolean magnetoEnabled;

    public static synchronized DroneProxy getInstance(Context context) {
        if (instance == null) {
            instance = new DroneProxy(context.getApplicationContext());
        }
        return instance;
    }

    private DroneProxy(Context context) {
        this.context = context;
        FlightLog.open(context);
    }

    public synchronized void doConnect(VideoPipeline.MediaListener mediaListener) {
        shutDown(false);
        DroneNetwork.useWifi(context);
        String id = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
        video = new VideoPipeline(context, frames, mediaListener);
        link = new DroneLink(DroneEndpoints.get(), id == null ? "freeflight" : id, this, video);
        link.flight().setMagnetoAllowed(magnetoEnabled);
        link.start();
    }

    public synchronized void doDisconnect() {
        shutDown(true);
        broadcast(DRONE_PROXY_DISCONNECTED_ACTION);
    }

    private void shutDown(boolean landFirst) {
        handler.removeCallbacks(landWhenAway);
        if (video != null) {
            video.close();
            video = null;
        }
        if (link != null) {
            link.setVideoPaused(true);
            if (landFirst) {
                link.landAndClose();
            } else {
                link.close();
            }
            link = null;
        }
        DroneNetwork.setLowLatency(context, false);
    }

    /** The pilot has left the flight screen. */
    public synchronized void doPause() {
        if (link == null) {
            return;
        }
        FlightLog.write("App: flight controls off");
        link.setVideoPaused(true);
        video.stopRecording();
        handler.removeCallbacks(landWhenAway);
        handler.postDelayed(landWhenAway, LAND_WHEN_AWAY_MS);
        DroneNetwork.setLowLatency(context, false);
    }

    public synchronized void doResume() {
        handler.removeCallbacks(landWhenAway);
        if (link != null) {
            FlightLog.write("App: flight controls on");
            link.setVideoPaused(false);
            DroneNetwork.setLowLatency(context, true);
        }
    }

    private void landWhenAway() {
        DroneLink l = link;
        if (l != null && (l.flight().isStartRequested() || l.navdata() != null && l.navdata().isAirborne())) {
            FlightLog.write("App: landing, because the flight screen was left while flying");
            l.flight().land();
        }
    }

    @Override
    public void onConnected() {
        broadcast(DRONE_PROXY_CONNECTED_ACTION);
    }

    @Override
    public void onReady() {
        // The service polls this together with the rest of the state.
        withLink(l -> FlightLog.write("Connected to an AR.Drone " + l.droneFamily() + ", firmware "
                + l.config("general:num_version_soft") + ", altitude limit " + l.config("control:altitude_max")
                + " mm, outdoor " + l.config("control:outdoor")));
    }

    @Override
    public void onConfigChanged() {
        broadcast(DRONE_PROXY_CONFIG_CHANGED_ACTION);
    }

    private void broadcast(String action) {
        LocalBroadcastManager.getInstance(context).sendBroadcast(new Intent(action));
    }

    public VideoFrames getVideoFrames() {
        return frames;
    }

    /** The drone's current state in the form that the screens use. */
    public NavData readNavData() {
        NavData result = new NavData();
        DroneLink l = link;
        VideoPipeline v = video;
        Navdata n = l == null ? null : l.navdata();
        if (l == null || v == null) {
            return result;
        }
        result.emergencyState = l.alertCode();
        journal.update(n, result.emergencyState, l.flight().isStartRequested());
        result.initialized = l.isReady();
        result.numFrames = l.videoFrameCount();
        result.recording = v.isRecording();
        result.cameraReady = v.isPhotoPossible();
        result.recordReady = v.isRecordingPossible();
        if (n != null) {
            result.batteryStatus = Math.max(0, Math.min(100, n.batteryPercent));
            result.flying = n.has(DroneState.USER_FEEDBACK_START);
        }
        return result;
    }

    /** True while a drone answers on the network. */
    public boolean isDronePresent() {
        DroneLink l = link;
        return l != null && !l.isLinkLost();
    }

    public DroneConfig getConfig() {
        return new DroneConfig(link);
    }

    public DroneConfig.EDroneVersion getDroneVersion() {
        DroneLink l = link;
        switch (l == null ? 0 : l.droneFamily()) {
            case 1:
                return DroneConfig.EDroneVersion.DRONE_1;
            case 2:
                return DroneConfig.EDroneVersion.DRONE_2;
            default:
                return DroneConfig.EDroneVersion.UNKNOWN;
        }
    }

    private void withLink(Consumer<DroneLink> action) {
        DroneLink l = link;
        if (l != null) {
            action.accept(l);
        }
    }

    public void triggerTakeOff() {
        withLink(l -> {
            Navdata before = l.navdata();
            l.flight().takeOffOrLand(System.nanoTime() / 1_000_000);
            FlightLog.write("Pilot: " + (before != null && before.isEmergency() ? "clear the emergency"
                    : l.flight().isStartRequested() ? "take off" : "land"));
        });
    }

    public void triggerEmergency() {
        withLink(l -> {
            l.flight().emergency();
            FlightLog.write("Pilot: EMERGENCY button");
        });
    }

    /** @param axis one of the FlightController.AXIS constants, value -1..1 */
    public void setControlValue(int axis, float value) {
        withLink(l -> l.flight().setAxis(axis, value));
    }

    /** @param flag one of the FlightController.FLAG constants */
    public void setCommandFlag(int flag, boolean on) {
        withLink(l -> l.flight().setFlag(flag, on));
    }

    public void setPiloted(boolean on) {
        withLink(l -> l.flight().setPiloted(on));
    }

    public void setDeviceOrientation(int heading, int accuracy) {
        withLink(l -> l.flight().setHeading(heading, accuracy));
    }

    public void setMagnetoEnabled(boolean enabled) {
        magnetoEnabled = enabled;
        withLink(l -> {
            l.flight().setMagnetoAllowed(enabled);
            if (!enabled) {
                l.flight().setFlag(FlightController.FLAG_MAGNETO, false);
            }
        });
    }

    public void calibrateMagneto() {
        withLink(DroneLink::calibrateMagnetometer);
    }

    public void flatTrim() {
        withLink(DroneLink::flatTrim);
    }

    public void requestConfig() {
        withLink(DroneLink::requestConfig);
    }

    public void resetConfigToDefaults() {
        getConfig().resetToDefaults();
    }

    /** @param direction 0 front, 1 back, 2 left, 3 right */
    public void flip(int direction) {
        withLink(l -> l.setConfig("control:flight_anim", FLIPS[direction]));
        FlightLog.write("Pilot: flip " + direction);
    }

    public void switchCamera() {
        withLink(l -> {
            int count = l.droneFamily() == 1 ? 4 : 2; // only the first drone can show both cameras at once
            String current = l.config("video:video_channel");
            int next = current != null && current.matches("[0-3]") ? (Integer.parseInt(current) + 1) % count : 1;
            l.setConfig("video:video_channel", Integer.toString(next));
        });
    }

    public void takePhoto() {
        VideoPipeline v = video;
        if (v != null) {
            v.takePhoto();
        }
    }

    public void toggleRecording() {
        VideoPipeline v = video;
        if (v != null) {
            v.toggleRecording();
        }
    }
}
