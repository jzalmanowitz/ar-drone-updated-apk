package org.freeflight.link;

/** Maps the drone state to the alert codes the FreeFlight screens expect, in the original's priority order. */
public final class AlertCode {
    public static final int NONE = 0;
    public static final int NAVDATA_CONNECTION = 1;
    public static final int START_NOT_RECEIVED = 2;
    public static final int VIDEO_CONNECTION = 13;

    private AlertCode() {
    }

    public static int of(Navdata n, boolean linkLost, boolean videoLost, boolean startRequested) {
        if (linkLost || n == null) {
            return NAVDATA_CONNECTION;
        }
        if (n.isEmergency()) {
            if (n.has(DroneState.CUTOUT)) return 3;
            if (n.has(DroneState.MOTORS_PROBLEM)) return 4;
            if (!n.has(DroneState.VIDEO_THREAD_ON)) return 5;
            if (n.has(DroneState.ADC_WATCHDOG)) return 6;
            if (!n.has(DroneState.PIC_VERSION_OK)) return 7;
            if (n.has(DroneState.ANGLES_OUT_OF_RANGE)) return 8;
            if (n.has(DroneState.VBAT_LOW)) return 9;
            if (n.has(DroneState.USER_EMERGENCY_LANDING)) return 10;
            if (n.has(DroneState.ULTRASOUND_DEAF)) return 11;
            return 12;
        }
        if (startRequested && !n.has(DroneState.USER_FEEDBACK_START)) return START_NOT_RECEIVED;
        if (videoLost) return VIDEO_CONNECTION;
        if (n.has(DroneState.VBAT_LOW)) return 14;
        if (n.has(DroneState.ULTRASOUND_DEAF)) return 15;
        if (!n.has(DroneState.VISION) && n.isAirborne() && n.controlState != 6 && n.controlState != 8) return 16;
        return NONE;
    }
}
