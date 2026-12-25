package com.parrot.freeflight.tasks;

import android.view.View;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.AsyncTask;
import android.widget.ImageView;
import android.widget.ProgressBar;
import com.parrot.freeflight.utils.ImageUtils;
import com.parrot.freeflight.vo.MediaVO;

public class LoadMediaThumbTask extends AsyncTask<Void, Void, Drawable> {
    private final ImageView imageView;
    private final MediaVO media;
    private ProgressBar progressBar;
    private Resources res;

    public LoadMediaThumbTask(MediaVO media, ImageView imageView, ProgressBar progress) {
        this.media = media;
        this.imageView = imageView;
        this.progressBar = progress;
        this.res = imageView.getContext().getResources();
    }

    @Override
    public Drawable doInBackground(Void... params) {
        Bitmap bitmap = ImageUtils.load(this.imageView.getContext(), this.media, this.imageView.getWidth(),
                this.imageView.getHeight());
        if (bitmap == null) {
            return null;
        }
        Drawable drawable = new BitmapDrawable(this.res, bitmap);
        return drawable;
    }

    @Override
    public void onPostExecute(Drawable result) {
        if (this.progressBar != null) {
            this.progressBar.setVisibility(View.GONE);
        }
        this.imageView.setImageDrawable(result);
    }
}
