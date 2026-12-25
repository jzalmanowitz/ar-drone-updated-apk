package com.parrot.freeflight.activities.base;

import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import com.parrot.freeflight.R;
import com.parrot.freeflight.ui.ActionBar;
import com.parrot.freeflight.utils.ShareUtils;
import com.parrot.freeflight.utils.SystemUtils;

public abstract class WatchMediaActivity extends ParrotActivity implements View.OnClickListener {
    public static final String EXTRA_MEDIA_URI = "parrot.freeflight.media.uri";
    public static final String EXTRA_MIME_TYPE = "parrot.freeflight.media.mimetype";
    public static final String EXTRA_TITLE = "parrot.freeflight.title";
    private static final String TAG = WatchMediaActivity.class.getSimpleName();
    public ActionBar bar;
    public Bundle extras;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.extras = getIntent().getExtras();
        if (this.extras == null && savedInstanceState != null && savedInstanceState.containsKey(EXTRA_MEDIA_URI)) {
            this.extras = new Bundle(savedInstanceState);
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        initHeader();
    }

    protected void initHeader() {
        View headerView = findViewById(R.id.navigation_bar);
        String title = this.extras.getString(EXTRA_TITLE);
        this.bar = new ActionBar(this, headerView);
        this.bar.initBackButton();
        this.bar.changeBackground(ActionBar.Background.ACCENT_HALF_TRANSP);
        if (!SystemUtils.isNook()) {
            this.bar.initShareButton(this);
        }
        if (title != null) {
            this.bar.setTitle(title);
        }
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putAll(this.extras);
    }

    public void onClick(View v) {
        if (v.getId() == R.id.btnShare) {
            onShareClicked();
        }
    }

    public void setTitle(String title) {
        this.bar.setTitle(title);
    }

    protected void onShareClicked() {
        Uri uri = (Uri) this.extras.get(EXTRA_MEDIA_URI);
        String mimeType = this.extras.getString(EXTRA_MIME_TYPE);
        if (uri != null && mimeType != null) {
            ShareUtils.share(this, uri, mimeType);
        } else {
            Log.w(TAG, "Can't share media, unknown mimetype");
        }
    }
}
