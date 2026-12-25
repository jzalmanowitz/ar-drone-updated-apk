package com.parrot.freeflight.tasks;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.os.Handler;
import android.util.Log;
import android.widget.ImageView;
import com.parrot.freeflight.utils.ImageUtils;
import com.parrot.freeflight.vo.MediaVO;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MediaThumbnailExecutorManager {
    private ThumbnailWorkerTaskDelegate delegate;
    private final ExecutorService execture = Executors.newSingleThreadExecutor();
    private Handler handler = new Handler();

    public MediaThumbnailExecutorManager(Context context, ThumbnailWorkerTaskDelegate delegate) {
        this.delegate = delegate;
    }

    public final void execute(MediaVO media, ImageView imageView) {
        this.execture.execute(getThumbnailRunnable(media, imageView));
    }

    public final void stop() {
        this.execture.shutdownNow();
    }

    private Runnable getThumbnailRunnable(final MediaVO media, final ImageView imageView) {
        Runnable loadImage = new Runnable() {
            @Override
            public void run() {
                Context context = imageView.getContext();
                Bitmap bitmap = ImageUtils.load(context, media, 320, 180);
                if (bitmap != null) {
                    MediaThumbnailExecutorManager.this.handler.post(new OnThumbnailReadyMessage(imageView, media.getKey(), new BitmapDrawable(context.getResources(), bitmap)));
                } else {
                    Log.w("ThumbnailWorker", "Can't load thumbnail for file " + media.getUri());
                }
            }
        };
        return loadImage;
    }

    protected void onThumbnailReady(ImageView view, String key, BitmapDrawable thumbnail) {
        if (this.delegate != null) {
            this.delegate.onThumbnailReady(view, key, thumbnail);
        }
    }

    private final class OnThumbnailReadyMessage implements Runnable {
        public String key;
        public BitmapDrawable thumbnail;
        public ImageView view;

        public OnThumbnailReadyMessage(ImageView view, String key, BitmapDrawable thumbnail) {
            this.thumbnail = thumbnail;
            this.key = key;
            this.view = view;
        }

        @Override
        public void run() {
            MediaThumbnailExecutorManager.this.onThumbnailReady(this.view, this.key, this.thumbnail);
        }
    }
}
