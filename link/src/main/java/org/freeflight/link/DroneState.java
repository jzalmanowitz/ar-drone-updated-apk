package org.freeflight.link;

/** Bits of the 32-bit state word that starts every navdata packet. */
public final class DroneState {
    public static final int FLYING = 1;
    public static final int VISION = 1 << 2;
    public static final int USER_FEEDBACK_START = 1 << 5;
    public static final int COMMAND_ACK = 1 << 6;
    public static final int CAMERA_READY = 1 << 7;
    public static final int USB_READY = 1 << 9;
    public static final int NAVDATA_BOOTSTRAP = 1 << 11;
    public static final int MOTORS_PROBLEM = 1 << 12;
    public static final int VBAT_LOW = 1 << 15;
    public static final int USER_EMERGENCY_LANDING = 1 << 16;
    public static final int ANGLES_OUT_OF_RANGE = 1 << 19;
    public static final int ULTRASOUND_DEAF = 1 << 21;
    public static final int CUTOUT = 1 << 22;
    public static final int PIC_VERSION_OK = 1 << 23;
    public static final int VIDEO_THREAD_ON = 1 << 26;
    public static final int ADC_WATCHDOG = 1 << 29;
    public static final int COM_WATCHDOG = 1 << 30;
    public static final int EMERGENCY = 1 << 31;

    private DroneState() {
    }
}
