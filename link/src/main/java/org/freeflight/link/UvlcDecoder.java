package org.freeflight.link;

/**
 * Decoder for UVLC, the intra-only JPEG-like codec of the AR.Drone 1. Every UDP packet holds one whole picture.
 * The bit stream is stored as little-endian 32-bit words that are read most significant bit first.
 */
public final class UvlcDecoder {
    private static final int[] ZIGZAG = {
        0, 1, 8, 16, 9, 2, 3, 10, 17, 24, 32, 25, 18, 11, 4, 5,
        12, 19, 26, 33, 40, 48, 41, 34, 27, 20, 13, 6, 7, 14, 21, 28,
        35, 42, 49, 56, 57, 50, 43, 36, 29, 22, 15, 23, 30, 37, 44, 51,
        58, 59, 52, 45, 38, 31, 39, 46, 53, 60, 61, 54, 47, 55, 62, 63};
    private static final double[][] COS = new double[8][8];

    static {
        for (int x = 0; x < 8; x++) {
            for (int u = 0; u < 8; u++) {
                COS[x][u] = Math.cos((2 * x + 1) * u * Math.PI / 16) * (u == 0 ? Math.sqrt(0.125) : 0.5);
            }
        }
    }

    private final float[] cos = new float[64];
    private final int[] block = new int[64];
    private final float[] tmp = new float[64];
    private byte[] data;
    private int bitPos;
    private int bitEnd;

    public UvlcDecoder() {
        for (int i = 0; i < 64; i++) {
            cos[i] = (float) COS[i / 8][i % 8];
        }
    }

    /** Returns null if the packet is not a decodable picture. */
    public YuvFrame decode(byte[] packet, int length) {
        data = packet;
        bitPos = 0;
        bitEnd = (length & ~3) * 8;
        try {
            return decodePicture();
        } catch (IndexOutOfBoundsException corrupt) {
            return null;
        }
    }

    private YuvFrame decodePicture() {
        YuvFrame frame = null;
        int slices = 0;
        int quant = 0;
        for (int expected = 0; frame == null || expected < slices; expected++) {
            bitPos = (bitPos + 7) & ~7;
            int code = read(22);
            int slice = code & 0x1F;
            if ((code & ~0x1F) != 0x20 || slice != expected) {
                return null;
            }
            if (slice == 0) {
                int format = read(2);
                int resolution = read(3);
                read(3); // picture type, always intra
                quant = read(5);
                read(32); // picture number
                if (format == 0 || format == 3 || resolution == 0 || resolution > 5) {
                    return null;
                }
                int width = (format == 1 ? 88 : 160) << (resolution - 1);
                int height = (format == 1 ? 72 : 120) << (resolution - 1);
                if (width % 16 != 0) {
                    return null;
                }
                frame = new YuvFrame(width, height & ~15);
                slices = height >> 4;
            } else {
                quant = read(5);
            }
            decodeSlice(frame, slice, quant);
        }
        return frame;
    }

    private void decodeSlice(YuvFrame f, int slice, int sliceQuant) {
        int quant = sliceQuant;
        for (int mb = 0; mb < f.width / 16; mb++) {
            int x = mb * 16;
            int y = slice * 16;
            if (read(1) != 0) { // empty macroblock
                fill(f.y, f.width, x, y, 16);
                fill(f.u, f.width / 2, x / 2, y / 2, 8);
                fill(f.v, f.width / 2, x / 2, y / 2, 8);
                continue;
            }
            int desc = read(8);
            if ((desc & 0x40) != 0) {
                int d = read(2);
                quant += d < 2 ? ~d : d;
            }
            decodeBlock(f.y, f.width, x, y, (desc & 1) != 0, quant);
            decodeBlock(f.y, f.width, x + 8, y, (desc & 2) != 0, quant);
            decodeBlock(f.y, f.width, x, y + 8, (desc & 4) != 0, quant);
            decodeBlock(f.y, f.width, x + 8, y + 8, (desc & 8) != 0, quant);
            decodeBlock(f.u, f.width / 2, x / 2, y / 2, (desc & 16) != 0, quant);
            decodeBlock(f.v, f.width / 2, x / 2, y / 2, (desc & 32) != 0, quant);
        }
    }

    private static void fill(byte[] plane, int stride, int x, int y, int size) {
        for (int i = 0; i < size; i++) {
            java.util.Arrays.fill(plane, (y + i) * stride + x, (y + i) * stride + x + size, (byte) 0);
        }
    }

    private void decodeBlock(byte[] plane, int stride, int x, int y, boolean hasAc, int quant) {
        int q = quant == 31 ? 2 : quant; // 31 is the legacy "table" mode, equal to quality 2
        int dc = read(10) * (1 + q);
        if (!hasAc) {
            byte v = clamp(Math.round(dc / 8f));
            for (int i = 0; i < 8; i++) {
                int o = (y + i) * stride + x;
                java.util.Arrays.fill(plane, o, o + 8, v);
            }
            return;
        }
        java.util.Arrays.fill(block, 0);
        block[0] = dc;
        int pos = 0;
        while (true) {
            int zeros = leadingZeros();
            int run = zeros < 2 ? zeros : (1 << (zeros - 1)) + read(zeros - 1);
            zeros = leadingZeros();
            if (zeros == 1) {
                break; // end of block
            }
            int level = zeros == 0 ? 1 : (1 << (zeros - 1)) + read(zeros - 1);
            if (read(1) != 0) {
                level = -level;
            }
            pos += run + 1;
            int index = ZIGZAG[pos];
            block[index] = level * (1 + (1 + (index >> 3) + (index & 7)) * q);
        }
        idct(plane, stride, x, y);
    }

    private void idct(byte[] plane, int stride, int x, int y) {
        for (int row = 0; row < 8; row++) {
            int o = row * 8;
            for (int px = 0; px < 8; px++) {
                float s = 0;
                for (int u = 0; u < 8; u++) {
                    s += block[o + u] * cos[px * 8 + u];
                }
                tmp[o + px] = s;
            }
        }
        for (int py = 0; py < 8; py++) {
            int o = (y + py) * stride + x;
            for (int px = 0; px < 8; px++) {
                float s = 0;
                for (int v = 0; v < 8; v++) {
                    s += tmp[v * 8 + px] * cos[py * 8 + v];
                }
                plane[o + px] = clamp(Math.round(s));
            }
        }
    }

    private static byte clamp(int v) {
        return (byte) (v < 0 ? 0 : Math.min(v, 255));
    }

    private int leadingZeros() {
        int n = 0;
        while (read(1) == 0) {
            if (++n > 16) {
                throw new IndexOutOfBoundsException();
            }
        }
        return n;
    }

    private int read(int count) {
        if (bitPos + count > bitEnd) {
            throw new IndexOutOfBoundsException();
        }
        int value = 0;
        for (int i = 0; i < count; i++, bitPos++) {
            int b = data[(bitPos >> 3) ^ 3]; // little-endian words
            value = (value << 1) | ((b >> (7 - (bitPos & 7))) & 1);
        }
        return value;
    }
}
