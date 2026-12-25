package org.freeflight.link;


/**
 * Pilot intent -> the REF and PCMD commands that go out every 25 ms.
 *
 * The take-off and emergency rules follow the original FreeFlight native code: take-off/land toggles on the
 * start state the drone itself reports, and the emergency bit is held until the drone's emergency state flips.
 */
public final class FlightController {
    public static final int FLAG_PROGRESSIVE = 0;
    public static final int FLAG_COMBINED_YAW = 1;
    public static final int FLAG_MAGNETO = 2;

    public static final int AXIS_YAW = 0;
    public static final int AXIS_GAZ = 1;
    public static final int AXIS_PITCH = 2;
    public static final int AXIS_ROLL = 3;

    static final long TAKEOFF_TIMEOUT_MS = 5000;

    /** Bits 18, 20, 22, 24 and 28 must always be set. */
    private boolean piloted = true;
    private static final int REF_BASE = 0x11540000;
    private static final int REF_START = 1 << 9;
    private static final int REF_SELECT = 1 << 8;

    private final float[] axes = new float[4];
    private int flags;
    private boolean magnetoAllowed;
    private float heading;
    private float headingAccuracy;

    private Navdata last;
    private boolean start;
    private boolean select;
    private boolean selectFromEmergency;
    private boolean sawAirborne;
    /** Land was pressed while the drone's state was unknown. */
    private boolean landBlind;
    private long startTime;

    /** While nobody is piloting, the drone hovers and late stick or tilt values are ignored. */
    public synchronized void setPiloted(boolean on) {
        piloted = on;
        hover();
    }

    public synchronized void setAxis(int axis, float value) {
        if (piloted && axis >= 0 && axis < axes.length) {
            axes[axis] = Float.isNaN(value) ? 0 : Math.max(-1f, Math.min(1f, value));
        }
    }

    public synchronized void setFlag(int flag, boolean on) {
        flags = on && piloted ? flags | (1 << flag) : flags & ~(1 << flag);
    }

    /** Drops all stick input, which makes the drone hold its position. */
    public synchronized void hover() {
        java.util.Arrays.fill(axes, 0f);
        flags = 0;
    }

    public synchronized void setMagnetoAllowed(boolean allowed) {
        magnetoAllowed = allowed;
    }

    /** Heading in degrees (0..360) of the phone; a negative accuracy means "unusable". */
    public synchronized void setHeading(int degrees, int accuracy) {
        float h = degrees;
        if (h > 180f) {
            h -= 360f;
        }
        heading = h / 180f;
        headingAccuracy = accuracy;
        setFlag(FLAG_MAGNETO, magnetoAllowed && accuracy >= 0);
    }

    /** In an emergency this only clears the emergency; a second press is needed to take off. */
    public synchronized void takeOffOrLand(long now) {
        if (last == null) {
            landBlind = true; // no telemetry: landing is the only safe meaning of this button
            start = false;
            return;
        }
        if (last.isEmergency()) {
            pressSelect();
        } else if (start || last.has(DroneState.USER_FEEDBACK_START) || last.isAirborne()) {
            start = false;
        } else {
            start = true;
            landBlind = false;
            sawAirborne = false;
            startTime = now;
        }
    }

    public synchronized void land() {
        start = false;
        landBlind = last == null;
    }

    /** Cuts the motors, or clears an emergency that is already active. */
    public synchronized void emergency() {
        start = false;
        pressSelect();
    }

    private void pressSelect() {
        select = true;
        selectFromEmergency = last != null && last.isEmergency();
    }

    public synchronized void onNavdata(Navdata n, long now) {
        if (last == null && !landBlind && n.hasDemo && !n.isEmergency()
                && n.has(DroneState.USER_FEEDBACK_START) && n.isAirborne()) {
            start = true; // reconnected to a drone that is in the air: do not make it land
            sawAirborne = true;
        }
        if (n.isEmergency()) {
            start = false;
            hover();
        }
        if (select && n.isEmergency() != selectFromEmergency) {
            select = false;
        }
        if (start && n.hasDemo) {
            if (n.isAirborne()) {
                sawAirborne = true;
            } else if (sawAirborne || now - startTime > TAKEOFF_TIMEOUT_MS) {
                start = false; // landed by itself, or never left the ground: must not lift off later
            }
        }
        if (n.hasDemo || n.isEmergency()) {
            last = n;
            landBlind = false;
        }
    }

    /**
     * Forgets the drone after a reboot or a lost link. Without this a drone that comes back with a fresh battery
     * would receive the old start bit and take off by itself.
     */
    public synchronized void reset() {
        last = null;
        start = false;
        select = false;
        sawAirborne = false;
        hover();
    }

    public synchronized boolean isStartRequested() {
        return start;
    }

    /** Null until the drone's real state is known, so that connecting can never land a flying drone. */
    synchronized Integer refValue() {
        if (last == null && !select && !landBlind) {
            return null;
        }
        return REF_BASE | (start ? REF_START : 0) | (select ? REF_SELECT : 0);
    }

    synchronized String pcmdName(boolean magneto) {
        return magneto ? "PCMD_MAG" : "PCMD";
    }

    synchronized String pcmdArgs(boolean magneto) {
        // built by hand because this runs 40 times per second
        StringBuilder args = new StringBuilder(80).append(flags)
                .append(',').append(Float.floatToIntBits(axes[AXIS_ROLL]))
                .append(',').append(Float.floatToIntBits(axes[AXIS_PITCH]))
                .append(',').append(Float.floatToIntBits(axes[AXIS_GAZ]))
                .append(',').append(Float.floatToIntBits(axes[AXIS_YAW]));
        if (magneto) {
            args.append(',').append(Float.floatToIntBits(heading))
                    .append(',').append(Float.floatToIntBits(headingAccuracy));
        }
        return args.toString();
    }
}
