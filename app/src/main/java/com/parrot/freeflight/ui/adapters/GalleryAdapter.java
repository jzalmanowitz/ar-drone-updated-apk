package com.parrot.freeflight.ui.adapters;

import android.content.Context;
import android.os.AsyncTask;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import com.parrot.freeflight.R;
import com.parrot.freeflight.tasks.LoadMediaThumbTask;
import com.parrot.freeflight.vo.MediaVO;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class GalleryAdapter extends PagerAdapter {
    private static final String TAG = GalleryAdapter.class.getSimpleName();
    private final Context context;
    private LoadMediaThumbTask currentTask;
    private GalleryAdapterDelegate delegate;
    private final LayoutInflater inflater;
    private final List<MediaVO> mediaList;
    private boolean sync;

    public GalleryAdapter(List<MediaVO> mediaList, Context theContext, GalleryAdapterDelegate delegate) {
        this(mediaList, theContext, delegate, false);
    }

    public GalleryAdapter(List<MediaVO> mediaList, Context theContext, GalleryAdapterDelegate delegate, boolean syncThumbLoad) {
        this.sync = syncThumbLoad;
        this.mediaList = mediaList;
        this.context = theContext;
        this.delegate = delegate;
        this.inflater = LayoutInflater.from(this.context);
    }

    @Override
    public void destroyItem(View collection, int position, Object view) {
        ((ViewPager) collection).removeView((RelativeLayout) view);
    }

    @Override
    public int getCount() {
        return this.mediaList.size();
    }

    @Override
    public Object instantiateItem(View collection, int position) {
        RelativeLayout root;
        try {
            MediaVO imgDetail = this.mediaList.get(position);
            if (imgDetail.isVideo()) {
                root = addVideo(imgDetail, position);
            } else {
                root = addImage(imgDetail);
            }
            ((ViewPager) collection).addView(root, 0);
            return root;
        } finally {
            this.delegate.onGalleryReady();
        }
    }

    @Override
    public boolean isViewFromObject(View view, Object object) {
        return view == ((RelativeLayout) object);
    }

    private RelativeLayout addImage(MediaVO imgDetail) {
        RelativeLayout root = (RelativeLayout) this.inflater.inflate(R.layout.item_video, (ViewGroup) null);
        root.setPadding(0, 0, 0, 0);
        root.setDrawingCacheEnabled(true);
        root.setWillNotDraw(true);
        ImageView image = (ImageView) root.findViewById(R.id.image);
        image.setDrawingCacheEnabled(true);
        ImageView imageIndicatorView = (ImageView) root.findViewById(R.id.btn_play);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ProgressBar progressBar = (ProgressBar) root.findViewById(R.id.progressBar);
        progressBar.setVisibility(View.VISIBLE);
        imageIndicatorView.setVisibility(View.INVISIBLE);
        if (this.currentTask != null && this.currentTask.getStatus() == AsyncTask.Status.RUNNING) {
            this.currentTask.cancel(true);
        }
        try {
            if (this.sync) {
                new LoadMediaThumbTask(imgDetail, image, progressBar).execute(new Void[0]).get();
            } else {
                new LoadMediaThumbTask(imgDetail, image, progressBar).execute(new Void[0]);
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        } catch (ExecutionException e2) {
            e2.printStackTrace();
        }
        return root;
    }

    private RelativeLayout addVideo(MediaVO media, int position) {
        final RelativeLayout root = (RelativeLayout) this.inflater.inflate(R.layout.item_video, (ViewGroup) null);
        root.setPadding(0, 0, 0, 0);
        root.setDrawingCacheEnabled(true);
        root.setWillNotDraw(true);
        ImageView image = (ImageView) root.findViewById(R.id.image);
        image.setDrawingCacheEnabled(true);
        ImageView btnPlay = (ImageView) root.findViewById(R.id.btn_play);
        btnPlay.setDrawingCacheEnabled(true);
        ProgressBar progressBar = (ProgressBar) root.findViewById(R.id.progressBar);
        progressBar.setVisibility(View.GONE);
        root.setTag(media);
        image.setClickable(true);
        image.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                GalleryAdapter.this.onPlayButtonClicked(root);
            }
        });
        try {
            if (this.sync) {
                new LoadMediaThumbTask(media, image, null).execute(new Void[0]).get();
            } else {
                new LoadMediaThumbTask(media, image, null).execute(new Void[0]);
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        } catch (ExecutionException e2) {
            e2.printStackTrace();
        }
        return root;
    }

    protected void onPlayButtonClicked(ViewGroup root) {
        if (this.delegate != null) {
            this.delegate.onPlayButtonClicked();
        } else {
            Log.w(TAG, "Play button clicked but delegate not set");
        }
    }
}
