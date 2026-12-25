package com.parrot.freeflight.drone;

import java.util.Locale;
import org.freeflight.link.DroneLink;

/** A live view of the drone's settings in the units of the settings screen. */
public class DroneConfig {
    public static final int ALTITUDE_MAX = 100;
    public static final int ALTITUDE_MIN = 3;
    public static final int DEVICE_TILTMAX_MAX = 50;
    public static final int DEVICE_TILTMAX_MIN = 5;
    public static final int TILT_MAX = 30;
    public static final int TILT_MIN = 5;
    public static final int VERT_SPEED_MAX = 2000;
    public static final int VERT_SPEED_MIN = 200;
    public static final int YAW_MAX = 350;
    public static final int YAW_MIN = 40;

    public static final String NULL_MAC = "00:00:00:00:00:00";

    public enum EDroneVersion {
        UNKNOWN,
        DRONE_1,
        DRONE_2
    }

    private final DroneLink link;

    DroneConfig(DroneLink link) {
        this.link = link;
    }

    private String get(String key) {
        String value = link == null ? null : link.config(key);
        return value == null ? "" : value;
    }

    private void set(String key, String value) {
        if (link != null) {
            link.setConfig(key, value);
        }
    }

    private void set(String key, boolean value) {
        set(key, value ? "TRUE" : "FALSE");
    }

    private void setRadians(String key, int degrees) {
        set(key, String.format(Locale.US, "%.6f", Math.toRadians(degrees)));
    }

    private double number(String key) {
        try {
            return Double.parseDouble(get(key));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private boolean flag(String key) {
        return get(key).equalsIgnoreCase("TRUE") || get(key).equals("1");
    }

    private static int clamp(double value, int min, int max) {
        return (int) Math.max(min, Math.min(max, Math.round(value)));
    }

    /** Values of the drone after a factory reset, for indoor and outdoor flight. */
    void resetToDefaults() {
        setSpeedLimits("control:indoor_", 12, 700, 100);
        setSpeedLimits("control:outdoor_", 20, 1000, 200);
        setSpeedLimits("control:", 12, 700, 100);
        setOutdoorFlight(false);
        setOutdoorHull(false);
        setAltitudeLimit(3);
        setDeviceTiltMax(20);
    }

    private void setSpeedLimits(String prefix, int tiltDegrees, int verticalMmPerSecond, int yawDegreesPerSecond) {
        setRadians(prefix + "euler_angle_max", tiltDegrees);
        set(prefix + "control_vz_max", Integer.toString(verticalMmPerSecond));
        setRadians(prefix + "control_yaw", yawDegreesPerSecond);
    }

    public void setOutdoorHull(boolean enabled) {
        set("control:flight_without_shell", enabled);
    }

    public boolean isOutdoorHull() {
        return flag("control:flight_without_shell");
    }

    public void setOutdoorFlight(boolean enabled) {
        set("control:outdoor", enabled);
    }

    public boolean isOutdoorFlight() {
        return flag("control:outdoor");
    }

    public void setAdaptiveVideo(boolean enabled) {
        set("video:bitrate_ctrl_mode", enabled ? "1" : "0");
    }

    public boolean isAdaptiveVideo() {
        return number("video:bitrate_ctrl_mode") != 0;
    }

    public void setAltitudeLimit(int metres) {
        set("control:altitude_max", Integer.toString(metres * 1000));
    }

    public int getAltitudeLimit() {
        return clamp(number("control:altitude_max") / 1000, ALTITUDE_MIN, ALTITUDE_MAX);
    }

    public void setYawSpeedMax(int degreesPerSecond) {
        setRadians("control:control_yaw", degreesPerSecond);
    }

    public int getYawSpeedMax() {
        return clamp(Math.toDegrees(number("control:control_yaw")), YAW_MIN, YAW_MAX);
    }

    public void setVertSpeedMax(int mmPerSecond) {
        set("control:control_vz_max", Integer.toString(mmPerSecond));
    }

    public int getVertSpeedMax() {
        return clamp(number("control:control_vz_max"), VERT_SPEED_MIN, VERT_SPEED_MAX);
    }

    public void setTilt(int degrees) {
        setRadians("control:euler_angle_max", degrees);
    }

    public int getTilt() {
        return clamp(Math.toDegrees(number("control:euler_angle_max")), TILT_MIN, TILT_MAX);
    }

    public void setDeviceTiltMax(int degrees) {
        setRadians("control:control_iphone_tilt", degrees);
    }

    public int getDeviceTiltMax() {
        return clamp(Math.toDegrees(number("control:control_iphone_tilt")), DEVICE_TILTMAX_MIN, DEVICE_TILTMAX_MAX);
    }

    public void setNetworkName(String name) {
        set("network:ssid_single_player", name);
    }

    public String getNetworkName() {
        return get("network:ssid_single_player");
    }

    /**
     * Android no longer tells apps the real MAC address of the phone, so pairing could only lock the owner out.
     * A drone that was paired with an old phone can still be unpaired.
     */
    public void unpair() {
        set("network:owner_mac", NULL_MAC);
    }

    public boolean isPaired() {
        String mac = get("network:owner_mac");
        return !mac.isEmpty() && !mac.equals(NULL_MAC);
    }

    public String getHardwareVersion() {
        int v = (int) number("general:num_version_mb");
        try {
            v = Integer.decode(get("general:num_version_mb"));
        } catch (NumberFormatException ignored) {
            // keep the decimal interpretation
        }
        return String.format(Locale.US, "%x.%x", v >> 4, v & 15);
    }

    public String getSoftwareVersion() {
        return get("general:num_version_soft");
    }

    private int picVersion() {
        try {
            return Long.decode(get("pic:pic_version")).intValue();
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public String getInertialHardwareVersion() {
        int v = picVersion();
        return (v >>> 27) + "." + (v >>> 24 & 7);
    }

    public String getInertialSoftwareVersion() {
        int v = picVersion();
        return (v >> 16 & 0xFF) + "." + (v & 0xFFFF);
    }

    /** @param motor 1 to 4 */
    public String getMotorSoftVersion(int motor) {
        return get("general:motor" + motor + "_soft");
    }

    public String getMotorHardVersion(int motor) {
        return get("general:motor" + motor + "_hard");
    }

    public String getMotorVendor(int motor) {
        return get("general:motor" + motor + "_supplier");
    }
}
