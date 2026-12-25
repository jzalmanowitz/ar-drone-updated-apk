package org.freeflight.link;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DropOutTest extends LinkTestBase {
    @Test
    public void shortDropOutKeepsFlying() throws Exception {
        open("2.4.8");
        press();
        await("flying", () -> link.navdata().isAirborne());
        drone.silent = true;
        Thread.sleep(5000);
        drone.silent = false;
        await("link back", () -> !link.isLinkLost());
        Thread.sleep(1000);
        assertEquals("must stay in the air", 3, drone.controlState);
        press();
        await("landed", () -> drone.controlState == 2);
    }
}
