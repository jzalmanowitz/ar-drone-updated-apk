package com.parrot.freeflight.activities;

import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.VideoView;
import com.parrot.freeflight.R;
import com.parrot.freeflight.activities.base.WatchMediaActivity;
import com.parrot.freeflight.ui.OnPlayStateChangedListener;
import com.parrot.freeflight.ui.VideoController;
import com.parrot.freeflight.utils.AnimationUtils;

public final class WatchVideoActivity extends WatchMediaActivity implements View.OnClickListener, OnPlayStateChangedListener, MediaPlayer.OnErrorListener, MediaPlayer.OnCompletionListener {
    private static final String TAG = WatchVideoActivity.class.getSimpleName();
    private Runnable hideControlsAction;
    private VideoController vc;
    private boolean wasPlaying;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_watch_video);
        initVideoController();
        prepareVideoPlayback();
    }

    private void initVideoController() {
        VideoView videoView = (VideoView) findViewById(R.id.video_view);
        this.vc = new VideoController(findViewById(R.id.media_controller));
        this.vc.attachVideo(videoView);
        this.vc.setOnPlayStateChangedListener(this);
        this.vc.setOnErrorListener(this);
        this.vc.setOnCompletionListener(this);
        View videoHolder = findViewById(R.id.video_holder);
        videoHolder.setOnClickListener(this);
        this.hideControlsAction = new Runnable() {
            @Override
            public void run() {
                WatchVideoActivity.this.bar.hide(true);
                WatchVideoActivity.this.vc.hide();
            }
        };
    }

    private void prepareVideoPlayback() {
        Uri mediaUri = (Uri) this.extras.get(WatchMediaActivity.EXTRA_MEDIA_URI);
        this.vc.prepare(mediaUri);
    }

    @Override
    public void onPause() {
        super.onPause();
        this.wasPlaying = this.vc.isPlaying();
        pauseVideo();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (this.wasPlaying) {
            this.vc.resume();
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        showBarAndVideoController();
        if (!isVideoPlaying()) {
            playVideo();
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        hideBarAndVideoController();
        pauseVideo();
    }

    @Override
    public void onPlayStateChanged(boolean playing) {
        if (playing) {
            hideBarAndVideoControllerDelayed(3000);
            View btnPlay = findViewById(R.id.activity_watch_video_btn_play);
            AnimationUtils.makeInvisibleAnimated(btnPlay);
        } else {
            cancelHideBarAndVideoControllerDelayed();
            showBarAndVideoController();
            View btnPlay2 = findViewById(R.id.activity_watch_video_btn_play);
            AnimationUtils.makeVisibleAnimated(btnPlay2);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopVideo();
    }

    @Override
    public void onClick(View v) {
        super.onClick(v);
        if (v.getId() == R.id.video_holder) {
            onVideoClicked();
        }
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case 126:
                if (!isVideoPlaying()) {
                    playVideo();
                }
                return true;
            case 127:
                if (isVideoPlaying()) {
                    pauseVideo();
                }
                return true;
            default:
                return super.onKeyUp(keyCode, event);
        }
    }

    protected void onVideoClicked() {
        if (isVideoPlaying()) {
            pauseVideo();
        } else {
            resumeVideo();
        }
    }

    private void pauseVideo() {
        this.vc.pause();
    }

    private void resumeVideo() {
        this.vc.play();
    }

    private void stopVideo() {
        this.vc.stop();
    }

    private boolean isVideoPlaying() {
        return this.vc.isPlaying();
    }

    private void showBarAndVideoController() {
        this.vc.show();
        this.bar.show(true);
    }

    private void cancelHideBarAndVideoControllerDelayed() {
        View view = findViewById(android.R.id.content);
        Handler handler = view.getHandler();
        if (handler != null) {
            handler.removeCallbacks(this.hideControlsAction);
        }
    }

    private void hideBarAndVideoController() {
        this.vc.hide();
        this.bar.hide(true);
    }

    private void hideBarAndVideoControllerDelayed(int delay) {
        View view = findViewById(android.R.id.content);
        view.postDelayed(this.hideControlsAction, delay);
    }

    @Override
    public boolean onError(MediaPlayer mp, int what, int extra) {
        Log.w(TAG, "Error occured while trying to play video via embedded player. Trying to play video in external player");
        playVideoInExternalPlayer();
        finish();
        return true;
    }

    private void playVideo() {
        this.vc.play();
    }

    private void playVideoInExternalPlayer() {
        Intent intent = new Intent("android.intent.action.VIEW");
        Uri uri = (Uri) this.extras.get(WatchMediaActivity.EXTRA_MEDIA_URI);
        if (uri != null) {
            intent.setDataAndType(uri, "video/mp4");
            startActivity(intent);
        }
    }

    @Override
    public void onCompletion(MediaPlayer mp) {
        finish();
    }
}
