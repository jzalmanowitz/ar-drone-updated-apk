package com.parrot.freeflight.ui;

import android.annotation.SuppressLint;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Message;
import android.util.Log;
import android.view.View;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;
import com.parrot.freeflight.R;
import com.parrot.freeflight.utils.AnimationUtils;
import java.util.Formatter;
import java.util.Locale;

public class VideoController implements View.OnClickListener, MediaPlayer.OnCompletionListener, SeekBar.OnSeekBarChangeListener, MediaPlayer.OnPreparedListener {
    protected static final int MSG_UPDATE_PROGRESS = 1;
    private static final int UPDATE_TIME = 1000;
    private ImageButton cboxPlayPause;
    private int lastMsec;
    private MediaPlayer.OnCompletionListener onCompletionListener;
    private MediaPlayer.OnPreparedListener onOprepareListener;
    private OnPlayStateChangedListener onPlayStateChangedListener;
    private boolean prepared;
    private boolean prevPlaying;
    private SeekBar seekBar;
    private boolean seeking;
    private TextView textCurrentTime;
    private TextView textTotalTime;
    private VideoView video;
    private View view;

    @SuppressLint({"HandlerLeak"})
    private final Handler handler = new Handler() {
        @Override
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case 1:
                    int progress = VideoController.this.updateProgress();
                    boolean videoIsPlaying = false;
                    try {
                        videoIsPlaying = VideoController.this.video != null && VideoController.this.video.isPlaying();
                        if (videoIsPlaying != VideoController.this.prevPlaying) {
                            VideoController.this.updatePlayButtonImage();
                        }
                        VideoController.this.prevPlaying = videoIsPlaying;
                    } catch (IllegalStateException e) {
                        e.printStackTrace();
                    }
                    if (VideoController.this.video != null && !VideoController.this.seeking && videoIsPlaying) {
                        Message msg2 = obtainMessage(1);
                        sendMessageDelayed(msg2, 1000 - (progress % VideoController.UPDATE_TIME));
                        return;
                    }
                    return;
                default:
                    return;
            }
        }
    };
    private final StringBuilder mFormatBuilder = new StringBuilder();
    private final Formatter mFormatter = new Formatter(this.mFormatBuilder, Locale.getDefault());

    public VideoController(View view) {
        this.view = view;
        initView();
    }

    public void attachVideo(VideoView video) {
        this.video = video;
        if (video != null) {
            video.setClickable(true);
            this.video.setOnCompletionListener(this);
            this.video.setOnPreparedListener(this);
            this.video.setOnClickListener(this);
        }
        this.lastMsec = 0;
    }

    @SuppressLint({"NewApi"})
    public void show() {
        if (!isVisible()) {
            updateProgress();
            updatePlayButtonImage();
            AnimationUtils.makeVisibleAnimated(this.view);
        }
        this.handler.sendEmptyMessageDelayed(1, 500L);
    }

    @SuppressLint({"NewApi"})
    public void hide() {
        if (isVisible()) {
            this.handler.removeMessages(1);
            AnimationUtils.makeInvisibleAnimated(this.view);
        }
    }

    public boolean isVisible() {
        return this.view.getVisibility() == View.VISIBLE;
    }

    public void start(Uri uri) {
        if (this.video == null) {
            Log.w("VideoController", "Can not start video playback. Video view not found");
        }
        this.video.setVideoURI(uri);
        play();
    }

    public void stop() {
        if (this.video != null) {
            if (this.video.isPlaying()) {
                this.video.stopPlayback();
            }
            updatePlayButtonImage();
            updateProgress();
            notifyOnPlayStateChanged(false);
        }
    }

    private void notifyOnPlayStateChanged(boolean playing) {
        if (this.onPlayStateChangedListener != null) {
            this.onPlayStateChangedListener.onPlayStateChanged(playing);
        }
    }

    public void play() {
        if (this.video != null && !this.video.isPlaying()) {
            if (this.video != null) {
                this.video.start();
            }
            this.handler.sendEmptyMessageDelayed(1, 500L);
            notifyOnPlayStateChanged(true);
            updatePlayButtonImage();
            updateProgress();
        }
    }

    public void pause() {
        if (this.video != null && this.video.isPlaying()) {
            this.video.pause();
            notifyOnPlayStateChanged(false);
            if (isVisible()) {
                this.handler.removeMessages(1);
            }
            updatePlayButtonImage();
            updateProgress();
        }
    }

    public boolean isPlaying() {
        if (this.video != null) {
            return this.video.isPlaying();
        }
        return false;
    }

    public View getView() {
        return this.view;
    }

    @Override
    public void onCompletion(MediaPlayer mp) {
        updateProgress();
        updatePlayButtonImage();
        notifyOnPlayStateChanged(false);
        notifyOnCompletion(mp);
    }

    public int updateProgress() {
        if (this.video == null) {
            return 0;
        }
        int currentPositionMilis = this.video.getCurrentPosition();
        int duration = this.video.getDuration();
        this.seekBar.setMax(duration);
        this.seekBar.setProgress(currentPositionMilis);
        this.textCurrentTime.setText(stringForTime(currentPositionMilis));
        this.textTotalTime.setText(stringForTime(duration));
        this.lastMsec = currentPositionMilis;
        return currentPositionMilis;
    }

    protected void updatePlayButtonImage() {
        if (this.video != null) {
            if (this.video.isPlaying()) {
                this.cboxPlayPause.setImageResource(R.drawable.btn_pause);
            } else {
                this.cboxPlayPause.setImageResource(R.drawable.btn_play);
            }
        }
    }

    private void notifyOnCompletion(MediaPlayer mp) {
        if (this.onCompletionListener != null) {
            this.onCompletionListener.onCompletion(mp);
        }
    }

    @Override
    public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
        if (fromUser && this.video != null) {
            this.video.seekTo(progress);
        }
    }

    @Override
    public void onStartTrackingTouch(SeekBar seekBar) {
        this.seeking = true;
        this.handler.removeMessages(1);
    }

    @Override
    public void onStopTrackingTouch(SeekBar seekBar) {
        this.seeking = false;
        updateProgress();
        updatePlayButtonImage();
        show();
        this.handler.sendEmptyMessage(1);
    }

    private void initView() {
        this.cboxPlayPause = (ImageButton) this.view.findViewById(R.id.cboxPlayPause);
        this.cboxPlayPause.setOnClickListener(this);
        this.seekBar = (SeekBar) this.view.findViewById(R.id.barProgress);
        this.textCurrentTime = (TextView) this.view.findViewById(R.id.textCurrentTime);
        this.textTotalTime = (TextView) this.view.findViewById(R.id.textTotalTime);
        this.seekBar.setOnSeekBarChangeListener(this);
    }

    private String stringForTime(int timeMs) {
        int totalSeconds = timeMs / UPDATE_TIME;
        int seconds = totalSeconds % 60;
        int minutes = (totalSeconds / 60) % 60;
        int hours = totalSeconds / 3600;
        this.mFormatBuilder.setLength(0);
        return hours > 0 ? this.mFormatter.format("%d:%02d:%02d", Integer.valueOf(hours), Integer.valueOf(minutes), Integer.valueOf(seconds)).toString() : this.mFormatter.format("%02d:%02d", Integer.valueOf(minutes), Integer.valueOf(seconds)).toString();
    }

    public void resume() {
        if (this.video != null) {
            this.video.seekTo(this.lastMsec);
            play();
        }
    }

    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.video_view:
            case R.id.cboxPlayPause:
                if (isPlaying()) {
                    pause();
                    return;
                } else {
                    play();
                    return;
                }
            default:
                return;
        }
    }

    @Override
    public void onPrepared(MediaPlayer mp) {
        updatePlayButtonImage();
        this.prepared = true;
        this.handler.removeMessages(1);
        this.handler.sendEmptyMessage(1);
        if (this.onOprepareListener != null) {
            this.onOprepareListener.onPrepared(mp);
        }
    }

    public void setOnPrepareListener(MediaPlayer.OnPreparedListener listener) {
        this.onOprepareListener = listener;
    }

    public void setOnPlayStateChangedListener(OnPlayStateChangedListener listener) {
        this.onPlayStateChangedListener = listener;
    }

    public void setOnCompletionListener(MediaPlayer.OnCompletionListener listener) {
        this.onCompletionListener = listener;
    }

    public void setOnErrorListener(MediaPlayer.OnErrorListener listener) {
        this.video.setOnErrorListener(listener);
    }

    public void prepare(Uri uri) {
        this.video.setVideoURI(uri);
        updateProgress();
        updatePlayButtonImage();
        if (isVisible()) {
            this.handler.sendEmptyMessageDelayed(1, 500L);
        }
        this.video.pause();
    }

    public boolean isPrepared() {
        return this.prepared;
    }

    public void prepareAndSeek(Uri uri, int seecTo) {
        prepare(uri);
        this.video.seekTo(seecTo);
    }
}
