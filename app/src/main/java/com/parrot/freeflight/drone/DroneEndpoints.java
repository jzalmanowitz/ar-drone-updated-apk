package com.parrot.freeflight.drone;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Build;
import org.freeflight.link.DroneLink;

/** The address of the drone; a debug build in the emulator talks to the simulator on the development computer. */
final class DroneEndpoints {
    private DroneEndpoints() {
    }

    static DroneLink.Endpoints get(Context context) {
        DroneLink.Endpoints ep = new DroneLink.Endpoints();
        boolean debug = (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (debug && (Build.HARDWARE.equals("ranchu") || Build.HARDWARE.equals("goldfish"))) {
            ep.host = "10.0.2.2";
        }
        return ep;
    }
}
