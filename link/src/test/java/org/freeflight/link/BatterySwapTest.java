package org.freeflight.link;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

public class BatterySwapTest extends LinkTestBase {
    @Test
    public void batterySwapDoesNotTakeOffByItself() throws Exception {
        open("2.4.8");
        press();
        await("flying", () -> link.navdata().isAirborne());
        drone.silent = true;
        await("link lost", () -> link.alertCode() == AlertCode.NAVDATA_CONNECTION);
        Thread.sleep(4000);
        drone.reboot();
        drone.silent = false;
        await("set up again", () -> !drone.bootstrap && link.navdata().hasDemo && !link.isLinkLost());
        Thread.sleep(1000);
        assertEquals(1, drone.takeOffs);
        assertFalse(drone.startBit);
    }
}
