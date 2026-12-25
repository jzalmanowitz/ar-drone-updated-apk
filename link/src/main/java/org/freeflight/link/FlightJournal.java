package org.freeflight.link;

import java.util.function.Consumer;

/** Describes in words what changes in the drone's state, for a log that explains a flight afterwards. */
public final class FlightJournal {
    /** From 6 up as a real AR.Drone 2 uses them, which is not what the SDK says: see Navdata.controlState. */
    private static final String[] CONTROL_STATES = {"default", "starting up", "landed", "flying", "hovering", "test",
            "taking off (6)", "taking off (7)", "landing (8)", "landing (9)", "flipping (10)"};
    private static final String[] ALERTS = {"none", "no connection to the drone", "waiting for the drone to start",
            "EMERGENCY: propeller blocked or crash (cut-out)", "EMERGENCY: motor problem", "EMERGENCY: camera",
            "EMERGENCY: sensor board watchdog", "EMERGENCY: sensor board version", "EMERGENCY: tilted too far",
            "EMERGENCY: battery too low", "EMERGENCY: stopped by the pilot", "EMERGENCY: ultrasound",
            "EMERGENCY: unknown", "no video", "battery low", "ultrasound", "vision"};

    private final Consumer<String> out;
    private int control = -1;
    private int alert = -1;
    private int battery = -1;
    private boolean start;
    private boolean leftGround;

    public FlightJournal(Consumer<String> out) {
        this.out = out;
    }

    /** Call this regularly; it only writes when something has changed. */
    public synchronized void update(Navdata n, int alertCode, boolean startRequested) {
        String level = n == null || !n.hasDemo ? "" : ", battery " + n.batteryPercent + " %";
        if (alertCode != alert) {
            alert = alertCode;
            String name = alertCode >= 0 && alertCode < ALERTS.length ? ALERTS[alertCode] : "code " + alertCode;
            out.accept("Alert: " + name + level + (n == null ? "" : ", state " + Integer.toHexString(n.state)));
        }
        if (n != null && n.hasDemo) {
            if (n.controlState != control) {
                control = n.controlState;
                out.accept("Drone: " + (control < CONTROL_STATES.length ? CONTROL_STATES[control] : "state " + control)
                        + level);
            }
            // the reading wobbles by one percent under load
            if (battery < 0 || Math.abs(n.batteryPercent - battery) > 1) {
                battery = n.batteryPercent;
                out.accept("Battery: " + battery + " %");
            }
            leftGround |= n.isAirborne();
        }
        if (startRequested && !start) {
            leftGround = n != null && n.isAirborne();
        } else if (!startRequested && start && !leftGround) {
            out.accept("The drone did not take off; the request has ended" + level);
        }
        start = startRequested;
    }
}
