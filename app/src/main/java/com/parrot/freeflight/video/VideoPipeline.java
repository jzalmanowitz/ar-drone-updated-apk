package com.parrot.freeflight.video;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;
import com.parrot.freeflight.utils.ARDroneMediaGallery;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.freeflight.link.DroneLink;
import org.freeflight.link.PaveReader;
import org.freeflight.link.YuvFrame;

/** Everything that happens with the drone's video: display, photos and recordings. */
public final class VideoPipeline implements DroneLink.VideoSink {
    private static final String TAG = "VideoPipeline";
    /** The buttons are re-enabled by a state that is polled every 100 ms, so it must last longer than that. */
    private static final long MIN_BUSY_MS = 400;

    public interface MediaListener {
        void onMediaSaved(String name);
    }

    private final Context context;
    private final VideoFrames frames;
    private final H264Decoder decoder;
    private final MediaListener listener;
    private volatile FlightRecorder recorder;
    private volatile boolean savingPhoto;
    private volatile boolean savingVideo;

    public VideoPipeline(Context context, VideoFrames frames, MediaListener listener) {
        this.context = context.getApplicationContext();
        this.frames = frames;
        this.decoder = new H264Decoder(frames);
        this.listener = listener;
    }

    @Override
    public void onH264(PaveReader.Frame frame) {
        FlightRecorder r = recorder;
        if (r != null) {
            try {
                r.add(frame);
            } catch (IOException | RuntimeException e) {
                recordingFailed(e);
            }
        }
        decoder.decode(frame);
    }

    @Override
    public void onYuv(YuvFrame f) {
        frames.put(new VideoFrames.Plane(f.y, f.width), new VideoFrames.Plane(f.u, f.width / 2),
                new VideoFrames.Plane(f.v, f.width / 2), f.width, f.height, true);
        FlightRecorder r = recorder;
        if (r != null) {
            try {
                r.add(f);
            } catch (IOException | RuntimeException e) {
                recordingFailed(e);
            }
        }
    }

    private void recordingFailed(Exception e) {
        Log.e(TAG, "Recording failed", e);
        stopRecording(); // keeps what has been recorded so far
    }

    public boolean isRecording() {
        return recorder != null;
    }

    public boolean isPhotoPossible() {
        return !savingPhoto;
    }

    public boolean isRecordingPossible() {
        return !savingVideo;
    }

    public synchronized void toggleRecording() {
        if (recorder != null) {
            stopRecording();
        } else if (!savingVideo) {
            recorder = new FlightRecorder(new File(context.getCacheDir(), "recording.mp4"));
        }
    }

    public synchronized void stopRecording() {
        final FlightRecorder r = recorder;
        if (r == null) {
            return;
        }
        recorder = null;
        savingVideo = true;
        final String name = "video_" + timestamp() + ".mp4";
        new Thread(() -> {
            File file = r.finish();
            if (file != null) {
                save(file, name, true);
            }
            savingVideo = false;
        }, "drone-save-video").start();
    }

    public synchronized void takePhoto() {
        if (savingPhoto) {
            return;
        }
        savingPhoto = true;
        final String name = "picture_" + timestamp() + ".jpg";
        new Thread(() -> {
            long started = System.currentTimeMillis();
            Bitmap picture = frames.copyNewest();
            if (picture == null) {
                Log.w(TAG, "No photo: there is no live video");
            } else {
                File file = new File(context.getCacheDir(), "photo.jpg");
                try (OutputStream out = new FileOutputStream(file)) {
                    picture.compress(Bitmap.CompressFormat.JPEG, 95, out);
                } catch (IOException e) {
                    Log.e(TAG, "Cannot write the photo", e);
                }
                picture.recycle();
                save(file, name, false);
            }
            try {
                Thread.sleep(Math.max(0, MIN_BUSY_MS - (System.currentTimeMillis() - started)));
            } catch (InterruptedException ignored) {
                // nothing depends on the exact time
            }
            savingPhoto = false;
        }, "drone-save-photo").start();
    }

    private void save(File file, String name, boolean video) {
        try {
            new ARDroneMediaGallery(context).insertMedia(file, name, video);
            listener.onMediaSaved(name);
        } catch (IOException | RuntimeException e) {
            Log.e(TAG, "Cannot save " + name, e);
        } finally {
            file.delete();
        }
    }

    private static String timestamp() {
        return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
    }

    public void close() {
        stopRecording();
        decoder.release();
    }
}
