package org.freeflight.link;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.Test;

public class DroneLinkTest extends LinkTestBase {
    @Test
    public void setsUpDrone2() throws Exception {
        open("2.4.8");
        assertEquals(2, link.droneFamily());
        assertEquals("TRUE", drone.config.get("general:navdata_demo"));
        assertEquals("105971713", drone.config.get("general:navdata_options"));
        assertEquals("129", drone.config.get("video:video_codec"));
        assertEquals("every setting must carry the session ids", 0, drone.commandsWithoutIds);
        assertEquals("ardrone2_000000", link.config("network:ssid_single_player"));
        await("battery", () -> link.navdata().batteryPercent == 77);
        await("PCMD_MAG", () -> drone.lastPcmdName.equals("PCMD_MAG"));
        assertEquals(1, connected.get());
        assertEquals("connecting must not take off", 0, drone.takeOffs);
    }

    @Test
    public void setsUpDrone1() throws Exception {
        open("1.11.5");
        assertEquals(1, link.droneFamily());
        assertEquals("32", drone.config.get("video:video_codec"));
        await("PCMD", () -> drone.lastPcmdName.equals("PCMD"));
    }

    @Test
    public void takesOffSteersAndLands() throws Exception {
        open("2.4.8");
        press();
        await("flying", () -> drone.controlState == 3 && link.navdata().isAirborne());
        link.flight().setFlag(FlightController.FLAG_PROGRESSIVE, true);
        link.flight().setAxis(FlightController.AXIS_PITCH, -0.8f);
        link.flight().setAxis(FlightController.AXIS_YAW, 5f);
        // -0.8f is -1085485875 and 1.0f is 1065353216 in the integer form the drone expects
        await("steering", () -> drone.lastPcmd.startsWith("1,0,-1085485875,0,1065353216"));
        link.flight().hover();
        await("hover", () -> drone.lastPcmd.startsWith("0,0,0,0,0"));
        press();
        await("landed", () -> drone.controlState == 2 && !drone.startBit);
        assertEquals(1, drone.takeOffs);
    }

    @Test
    public void ignoresLateStickValuesOnceThePilotHasLeft() throws Exception {
        open("2.4.8");
        press();
        await("flying", () -> link.navdata().isAirborne());
        link.flight().setFlag(FlightController.FLAG_PROGRESSIVE, true);
        link.flight().setAxis(FlightController.AXIS_PITCH, -0.8f);
        await("steering", () -> drone.lastPcmd.startsWith("1,0,-1085485875"));
        link.flight().setPiloted(false);
        link.flight().setFlag(FlightController.FLAG_PROGRESSIVE, true);
        link.flight().setAxis(FlightController.AXIS_PITCH, -0.8f);
        await("hover", () -> drone.lastPcmd.startsWith("0,0,0,0,0"));
        Thread.sleep(200);
        assertTrue("still hovering", drone.lastPcmd.startsWith("0,0,0,0,0"));
        link.flight().setPiloted(true);
        link.flight().setAxis(FlightController.AXIS_YAW, 1f);
        await("steering again", () -> drone.lastPcmd.startsWith("0,0,0,0,1065353216"));
    }

    @Test
    public void emergencyCutsAndNeedsTwoPressesToFlyAgain() throws Exception {
        open("2.4.8");
        press();
        await("flying", () -> link.navdata().isAirborne());
        link.flight().emergency();
        await("emergency", () -> link.navdata().isEmergency());
        assertEquals(10, link.alertCode());
        await("emergency bit released", () -> !drone.selectBit);
        assertTrue(drone.emergency);
        press();
        await("cleared", () -> !link.navdata().isEmergency());
        Thread.sleep(300);
        assertEquals("clearing must not take off", 1, drone.takeOffs);
        press();
        await("flying again", () -> drone.takeOffs == 2);
    }

    @Test
    public void selfLandingDoesNotLiftOffAgain() throws Exception {
        open("2.4.8");
        press();
        await("flying", () -> link.navdata().isAirborne());
        drone.controlState = 2; // low battery landing
        await("start released", () -> !link.flight().isStartRequested() && !drone.startBit);
        assertEquals(1, drone.takeOffs);
    }

    /** Firmware 2.4.8 was seen to report 7 for taking off and 9 for landing, one more than Parrot's documentation. */
    @Test
    public void understandsTheStateNumbersOfRealFirmware() throws Exception {
        open("2.4.8");
        press();
        await("flying", () -> drone.startBit && link.navdata().isAirborne());
        for (int state : new int[] {7, 4, 10, 3}) {
            drone.controlState = state;
            await("state " + state, () -> link.navdata().controlState == state);
            Thread.sleep(150);
            assertTrue("must stay in the air in state " + state, drone.startBit && link.flight().isStartRequested());
        }
        press();
        await("land command", () -> !drone.startBit);
        drone.controlState = 9;
        drone.vision = false;
        await("landing", () -> link.navdata().controlState == 9 && !link.navdata().has(DroneState.VISION));
        Thread.sleep(300);
        assertEquals("no camera warning while landing", 0, AlertCode.of(link.navdata(), false, false, false));
        assertTrue("still landing", !drone.startBit && !link.flight().isStartRequested());
        assertEquals(1, drone.takeOffs);
    }

    @Test
    public void settingsReachTheDrone() throws Exception {
        open("2.4.8");
        for (int i = 1; i <= 20; i++) {
            link.setConfig("control:altitude_max", String.valueOf(i * 1000));
        }
        link.setConfig("control:outdoor", "TRUE");
        await("settings", () -> "20000".equals(drone.config.get("control:altitude_max"))
                && "TRUE".equals(drone.config.get("control:outdoor")));
    }

    @Test
    public void flatTrimOnlyOnTheGround() throws Exception {
        open("2.4.8");
        link.flatTrim();
        await("trim", () -> drone.ftrims == 1);
        press();
        await("flying", () -> link.navdata().isAirborne());
        link.flatTrim();
        Thread.sleep(200);
        assertEquals(1, drone.ftrims);
    }

    @Test
    public void readsVideoAndJoinsSlices() throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        out.write(new byte[] {'P', 'a', 'P', 'a', 'V', 0}); // garbage before the first frame
        out.write(pave(7, 2, 0, new byte[] {1, 2}));
        out.write(pave(7, 2, 1, new byte[] {3}));
        out.write(pave(8, 1, 0, new byte[] {9}));
        PaveReader r = new PaveReader(new java.io.ByteArrayInputStream(out.toByteArray()));
        PaveReader.Frame f = r.next();
        assertEquals(3, f.data.length);
        assertEquals(640, f.displayWidth);
        assertEquals(368, f.encodedHeight);
        assertTrue(f.keyFrame);
        assertEquals(8, r.next().frameNumber);

        open("2.4.8");
        drone.video = pave(1, 1, 0, new byte[] {5});
        await("video", () -> h264.get() > 3 && link.isVideoAvailable());
    }

    @Test
    public void aSlowPhoneSkipsToTheNewestPictureOfDrone1() throws Exception {
        java.util.List<Integer> widths = new java.util.concurrent.CopyOnWriteArrayList<>();
        java.util.concurrent.CountDownLatch busy = new java.util.concurrent.CountDownLatch(1);
        onPicture = f -> {
            widths.add(f.width);
            try {
                busy.await(); // the phone is stuck with the first picture
            } catch (InterruptedException ignored) {
            }
        };
        open("1.11.5");
        drone.video = UvlcDecoderTest.load("uvlc_176x144.bin");
        await("first picture", () -> widths.size() == 1);
        Thread.sleep(500); // more small pictures pile up
        drone.video = UvlcDecoderTest.load("uvlc_320x240.bin");
        Thread.sleep(300);
        busy.countDown();
        await("next picture", () -> widths.size() > 1);
        assertEquals("the old pictures are skipped", 320, (int) widths.get(1));
    }

    static byte[] pave(int number, int slices, int slice, byte[] payload) {
        ByteBuffer b = ByteBuffer.allocate(76 + payload.length).order(ByteOrder.LITTLE_ENDIAN);
        b.put(new byte[] {'P', 'a', 'V', 'E', 3, 4}).putShort((short) 76).putInt(payload.length);
        b.putShort((short) 640).putShort((short) 368).putShort((short) 640).putShort((short) 360);
        b.putInt(number).putInt(number * 33).put((byte) 1).put((byte) 0).put((byte) 1).put((byte) 0);
        b.put(42, (byte) slices).put(43, (byte) slice);
        b.position(76);
        b.put(payload);
        return b.array();
    }

    @Test
    public void rejectsCorruptNavdata() throws Exception {
        open("2.4.8");
        byte[] good = drone.navdata();
        assertTrue(Navdata.parse(good, good.length) != null);
        good[20] ^= 1;
        assertTrue(Navdata.parse(good, good.length) == null);
        assertTrue(Navdata.parse(good, 30) == null);
    }
}
