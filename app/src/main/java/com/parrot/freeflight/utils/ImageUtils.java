package com.parrot.freeflight.utils;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;

public final class ImageUtils {
    private static final String TAG = ImageUtils.class.getSimpleName();

    private ImageUtils() {
    }

    public static Bitmap decodeBitmapFromFile(String file, int width, int height) {
        if (width <= 0 || height <= 0) {
            return BitmapFactory.decodeFile(file);
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file, options);
        int h = (int) Math.ceil((float) options.outHeight / height);
        int w = (int) Math.ceil((float) options.outWidth / width);
        if (h > 1 || w > 1) {
            if (h > w) {
                options.inSampleSize = h;
            } else {
                options.inSampleSize = w;
            }
        }
        options.inJustDecodeBounds = false;
        Bitmap bit = BitmapFactory.decodeFile(file, options);
        return bit;
    }

}
