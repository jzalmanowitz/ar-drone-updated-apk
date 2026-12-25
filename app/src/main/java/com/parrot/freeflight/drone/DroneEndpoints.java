package com.parrot.freeflight.drone;

import android.os.Build;
import org.freeflight.link.DroneLink;

/** The address of the drone; in the Android emulator, the app talks to the simulator on the development computer. */
final class DroneEndpoints {
    private DroneEndpoints() {
    }

    static DroneLink.Endpoints get() {
        DroneLink.Endpoints ep = new DroneLink.Endpoints();
        if (Build.HARDWARE.equals("ranchu") || Build.HARDWARE.equals("goldfish")) {
            ep.host = "10.0.2.2";
        }
        return ep;
    }
}
