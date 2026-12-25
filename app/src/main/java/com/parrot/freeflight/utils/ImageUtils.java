package com.parrot.freeflight.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.util.Log;
import com.parrot.freeflight.vo.MediaVO;
import java.io.IOException;
import java.io.InputStream;

public final class ImageUtils {
    private static final String TAG = "ImageUtils";
    private static final int DEFAULT_SIZE = 1280;

    private ImageUtils() {
    }

    /** Loads a picture, or the first frame of a video, at about the given size. Returns null if it cannot be read. */
    public static Bitmap load(Context context, MediaVO media, int width, int height) {
        try {
            return media.isVideo() ? firstFrame(context, media.getUri())
                    : decode(context, media.getUri(), width > 0 ? width : DEFAULT_SIZE, height > 0 ? height : DEFAULT_SIZE);
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "Cannot load " + media.getUri(), e);
            return null;
        }
    }

    private static Bitmap firstFrame(Context context, Uri uri) throws IOException {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, uri);
            return retriever.getFrameAtTime(0);
        } finally {
            retriever.release();
        }
    }

    private static Bitmap decode(Context context, Uri uri, int width, int height) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, options);
        }
        options.inSampleSize = Math.max(1, Math.min(options.outWidth / width, options.outHeight / height));
        options.inJustDecodeBounds = false;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(in, null, options);
        }
    }
}
