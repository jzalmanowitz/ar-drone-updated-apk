package com.parrot.freeflight.utils;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;

public class TextureUtils {
    public static long roundPower2(long x) {
        int rval = 256;
        while (rval < x) {
            rval <<= 1;
        }
        return rval;
    }

    public static Bitmap makeTexture(Resources res, Bitmap bmp) {
        if (bmp == null) {
            throw new IllegalArgumentException("Bitmap can't be null");
        }
        int height = (int) roundPower2(bmp.getHeight());
        int width = (int) roundPower2(bmp.getWidth());
        Bitmap result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        canvas.drawBitmap(bmp, 0.0f, 0.0f, (Paint) null);
        return result;
    }
}
