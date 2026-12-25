package org.freeflight.link;

import static org.junit.Assert.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import org.junit.After;

/** Connects a DroneLink to a simulated drone. */
public abstract class LinkTestBase {
    FakeDrone drone;
    DroneLink link;
    final AtomicInteger connected = new AtomicInteger();
    final AtomicInteger ready = new AtomicInteger();
    final AtomicInteger h264 = new AtomicInteger();
    volatile java.util.function.Consumer<YuvFrame> onPicture = f -> { };

    void open(String version) throws Exception {
        drone = new FakeDrone(version, 0);
        link = new DroneLink(drone.endpoints(), "user", new DroneLink.Listener() {
            @Override
            public void onConnected() {
                connected.incrementAndGet();
            }

            @Override
            public void onReady() {
                ready.incrementAndGet();
            }

            @Override
            public void onConfigChanged() {
            }
        }, new DroneLink.VideoSink() {
            @Override
            public void onH264(PaveReader.Frame frame) {
                h264.incrementAndGet();
            }

            @Override
            public void onYuv(YuvFrame frame) {
                onPicture.accept(frame);
            }
        });
        link.start();
        await("ready", () -> ready.get() == 1);
    }

    @After
    public void tearDown() throws Exception {
        if (link != null) {
            link.close();
        }
        if (drone != null) {
            drone.close();
        }
    }

    static void await(String what, BooleanSupplier condition) throws Exception {
        long end = System.currentTimeMillis() + 15000;
        while (!condition.getAsBoolean()) {
            assertTrue("timed out waiting for: " + what, System.currentTimeMillis() < end);
            Thread.sleep(10);
        }
    }

    void press() {
        link.flight().takeOffOrLand(System.nanoTime() / 1_000_000);
    }
}
