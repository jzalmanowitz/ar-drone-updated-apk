package com.parrot.freeflight.video;

import android.graphics.Bitmap;

/** Holds the newest decoded picture for the screen and for photos. */
public final class VideoFrames {
    private Bitmap bitmap;
    private int[] pixels = new int[0];
    private int generation;
    private long time;

    public interface Reader {
        void read(Bitmap newest);
    }

    /**
     * Converts a planar or semi-planar YUV picture (BT.601) and makes it the newest one.
     *
     * @param fullRange true for the AR.Drone 1, whose brightness uses 0..255 instead of 16..235
     */
    void put(Plane y, Plane u, Plane v, int width, int height, boolean fullRange) {
        int[] out = pixels.length == width * height ? pixels : new int[width * height];
        pixels = out;
        int lumaScale = fullRange ? 256 : 298;
        int lumaOffset = fullRange ? 0 : 16;
        int rv = fullRange ? 359 : 409;
        int gu = fullRange ? 88 : 100;
        int gv = fullRange ? 183 : 208;
        int bu = fullRange ? 454 : 516;
        int i = 0;
        for (int row = 0; row < height; row++) {
            int yp = y.offset + row * y.rowStride;
            int up = u.offset + (row >> 1) * u.rowStride;
            int vp = v.offset + (row >> 1) * v.rowStride;
            int r = 0;
            int g = 0;
            int b = 0;
            for (int x = 0; x < width; x++) {
                if ((x & 1) == 0) {
                    int cb = (u.data[up] & 0xFF) - 128;
                    int cr = (v.data[vp] & 0xFF) - 128;
                    up += u.pixelStride;
                    vp += v.pixelStride;
                    r = rv * cr + 128;
                    g = 128 - gu * cb - gv * cr;
                    b = bu * cb + 128;
                }
                int luma = ((y.data[yp] & 0xFF) - lumaOffset) * lumaScale;
                yp += y.pixelStride;
                out[i++] = 0xFF000000 | clamp(luma + r) << 16 | clamp(luma + g) << 8 | clamp(luma + b);
            }
        }
        synchronized (this) {
            if (bitmap == null || bitmap.getWidth() != width || bitmap.getHeight() != height) {
                bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            }
            bitmap.setPixels(out, 0, width, 0, 0, width, height);
            generation++;
            time = System.nanoTime();
        }
    }

    private static int clamp(int v) {
        v >>= 8;
        return v < 0 ? 0 : v > 255 ? 255 : v;
    }

    /** Calls the reader if there is a picture newer than the given generation. Returns the new generation. */
    public synchronized int readNewer(int seen, Reader reader) {
        if (bitmap != null && generation != seen) {
            reader.read(bitmap);
        }
        return generation;
    }

    /** A copy of the newest picture, or null if none arrived within the last second. */
    public synchronized Bitmap copyNewest() {
        if (bitmap == null || System.nanoTime() - time > 1_000_000_000L) {
            return null;
        }
        return bitmap.copy(Bitmap.Config.ARGB_8888, false);
    }

    static final class Plane {
        byte[] data = new byte[0];
        int offset;
        int rowStride;
        int pixelStride;

        Plane() {
        }

        Plane(byte[] data, int rowStride) {
            this.data = data;
            this.rowStride = rowStride;
            this.pixelStride = 1;
        }
    }
}
