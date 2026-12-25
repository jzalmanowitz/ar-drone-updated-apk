package org.freeflight.link;

/** A planar YUV 4:2:0 picture. */
public final class YuvFrame {
    public final int width;
    public final int height;
    public final byte[] y;
    public final byte[] u;
    public final byte[] v;

    public YuvFrame(int width, int height) {
        this.width = width;
        this.height = height;
        y = new byte[width * height];
        u = new byte[width * height / 4];
        v = new byte[width * height / 4];
    }
}
