package com.parrot.freeflight.activities;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import androidx.viewpager.widget.ViewPager;
import android.view.KeyEvent;
import com.parrot.freeflight.R;
import com.parrot.freeflight.activities.base.WatchMediaActivity;
import com.parrot.freeflight.tasks.GetMediaObjectsListTask;
import com.parrot.freeflight.ui.adapters.GalleryAdapter;
import com.parrot.freeflight.ui.adapters.GalleryAdapterDelegate;
import com.parrot.freeflight.utils.ShareUtils;
import com.parrot.freeflight.vo.MediaVO;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class GalleryActivity extends WatchMediaActivity implements ViewPager.OnPageChangeListener, GalleryAdapterDelegate {
    private GalleryAdapter adapter;
    private int currentItem;
    private GetMediaObjectsListTask initMediaTask;
    private final List<MediaVO> mediaList = new ArrayList();
    public static String SELECTED_ELEMENT = "SELECTED_ELEMENT";
    public static String MEDIA_FILTER = "MEDIA_FILTER";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.gallery_screen);
        Intent intent = getIntent();
        if (savedInstanceState != null) {
            this.currentItem = savedInstanceState.getInt(SELECTED_ELEMENT, 0);
        } else if (this.currentItem == 0) {
            this.currentItem = intent.getIntExtra(SELECTED_ELEMENT, 0);
        }
        GetMediaObjectsListTask.MediaFilter mediaFilter = GetMediaObjectsListTask.MediaFilter.values()[intent.getIntExtra(MEDIA_FILTER, GetMediaObjectsListTask.MediaFilter.ALL.ordinal())];
        initMediaTask(mediaFilter, this.currentItem);
    }

    private void initMediaTask(GetMediaObjectsListTask.MediaFilter filter, final int selectedElement) {
        if (this.initMediaTask == null || (this.initMediaTask != null && this.initMediaTask.getStatus() != AsyncTask.Status.RUNNING)) {
            this.initMediaTask = new GetMediaObjectsListTask(this, filter) {
                @Override
                public void onPostExecute(List<MediaVO> result) {
                    GalleryActivity.this.onMediaScanCompleted(selectedElement, result);
                }
            };
            try {
                this.initMediaTask.execute(new Void[0]).get();
            } catch (InterruptedException e) {
                e.printStackTrace();
            } catch (ExecutionException e2) {
                e2.printStackTrace();
            }
        }
    }

    private void initView(int selectedElement) {
        setTitle((selectedElement + 1) + " " + getString(R.string.of) + " " + this.mediaList.size());
        ViewPager gallery = (ViewPager) findViewById(R.id.gallery);
        this.adapter = new GalleryAdapter(this.mediaList, this, this);
        gallery.setAdapter(this.adapter);
        gallery.setCurrentItem(selectedElement, false);
        gallery.setOnPageChangeListener(this);
        this.currentItem = selectedElement;
    }

    @Override
    public void onGalleryReady() {
        onPageSelected(this.currentItem);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (this.initMediaTask != null && this.initMediaTask.getStatus() == AsyncTask.Status.RUNNING) {
            this.initMediaTask.cancel(false);
        }
    }

    protected void onMediaScanCompleted(int selectedElement, List<MediaVO> result) {
        this.mediaList.clear();
        this.mediaList.addAll(result);
        initView(selectedElement);
        this.initMediaTask = null;
    }

    @Override
    public void onPageScrolled(int arg0, float arg1, int arg2) {
    }

    @Override
    public void onPageScrollStateChanged(int state) {
    }

    @Override
    public void onPageSelected(int position) {
        this.currentItem = position;
        setTitle((position + 1) + " " + getString(R.string.of) + " " + this.mediaList.size());
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (event.getAction() == 1) {
            switch (keyCode) {
                case 126:
                    onPlayButtonClicked();
                    return true;
                default:
                    return super.onKeyUp(keyCode, event);
            }
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override
    public void onPlayButtonClicked() {
        if (this.currentItem >= this.mediaList.size()) {
            return;
        }
        MediaVO media = this.mediaList.get(this.currentItem);
        if (media.isVideo()) {
            Intent intent = new Intent(this, (Class<?>) WatchVideoActivity.class);
            intent.putExtra(WatchMediaActivity.EXTRA_MEDIA_URI, media.getUri());
            intent.putExtra(WatchMediaActivity.EXTRA_MIME_TYPE, "video/mp4");
            intent.putExtra(WatchMediaActivity.EXTRA_TITLE, this.bar.getTitle());
            startActivity(intent);
        }
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        ViewPager gallery = (ViewPager) findViewById(R.id.gallery);
        outState.putInt(SELECTED_ELEMENT, gallery.getCurrentItem());
    }

    @Override
    protected void onShareClicked() {
        if (this.currentItem >= this.mediaList.size()) {
            return;
        }
        MediaVO media = this.mediaList.get(this.currentItem);
        if (media.isVideo()) {
            ShareUtils.share(this, media.getUri(), "video/mp4");
        } else {
            ShareUtils.share(this, media.getUri(), "image/jpeg");
        }
    }
}
