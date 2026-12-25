package org.freeflight.link;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Random;
import org.junit.Test;

/** The two pictures were produced by the encoder in Parrot's SDK from the formulas below. */
public class UvlcDecoderTest {
    private interface Picture {
        int at(int x, int y);
    }

    private static byte[] load(String name) throws Exception {
        try (InputStream in = UvlcDecoderTest.class.getResourceAsStream("/" + name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            for (int n; (n = in.read(b)) > 0; ) {
                out.write(b, 0, n);
            }
            return out.toByteArray();
        }
    }

    private static void check(String name, int width, int height, double maxError, Picture source) throws Exception {
        byte[] packet = load(name);
        YuvFrame f = new UvlcDecoder().decode(packet, packet.length);
        assertEquals(width, f.width);
        assertEquals(height, f.height);
        double sum = 0;
        for (int i = 0; i < f.y.length; i++) {
            double e = (f.y[i] & 0xFF) - source.at(i % width, i / width);
            sum += e * e;
        }
        assertTrue("mean square error " + sum / f.y.length, sum / f.y.length < maxError);
    }

    @Test
    public void decodesFrontCamera() throws Exception {
        check("uvlc_320x240.bin", 320, 240, 60, (x, y) -> (x * 3 + y * 2 + 32) & 255);
    }

    @Test
    public void decodesBottomCamera() throws Exception {
        check("uvlc_176x144.bin", 176, 144, 12,
                (x, y) -> (int) (128 + 100 * Math.sin(x * .13 + 2) * Math.cos(y * .09)));
    }

    @Test
    public void survivesCorruption() throws Exception {
        byte[] good = load("uvlc_320x240.bin");
        Random random = new Random(1);
        UvlcDecoder decoder = new UvlcDecoder();
        for (int i = 0; i < 2000; i++) {
            byte[] bad = good.clone();
            bad[random.nextInt(bad.length)] = (byte) random.nextInt();
            decoder.decode(bad, 1 + random.nextInt(bad.length));
        }
    }
}
