package com.parrot.freeflight.video;

import android.graphics.Rect;
import android.media.Image;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaFormat;
import android.os.Build;
import android.util.Log;
import java.io.IOException;
import java.nio.ByteBuffer;
import org.freeflight.link.H264;
import org.freeflight.link.PaveReader;

/** Decodes the AR.Drone 2 video with the phone's own decoder, always showing the newest picture. */
final class H264Decoder {
    private static final String TAG = "H264Decoder";
    private static final String AVC = MediaFormat.MIMETYPE_VIDEO_AVC;

    private final VideoFrames frames;
    private final VideoFrames.Plane[] planes = {
        new VideoFrames.Plane(), new VideoFrames.Plane(), new VideoFrames.Plane()};
    private MediaCodec codec;
    private Thread output;
    /** The decoder whose output is wanted; the thread of a replaced one sees the change and ends. */
    private volatile MediaCodec active;
    private volatile boolean failed;
    private volatile int decoded;
    private int queued;
    private int failures;
    private int width;
    private int height;

    H264Decoder(VideoFrames frames) {
        this.frames = frames;
    }

    /** Called on the network thread for every frame. */
    synchronized void decode(PaveReader.Frame f) {
        if (codec != null && queued - decoded > 60) {
            Log.w(TAG, "The decoder accepts data but returns no pictures");
            failed = true;
        }
        if (codec != null && (failed || f.keyFrame && (f.encodedWidth != width || f.encodedHeight != height))) {
            release();
        }
        if (codec == null) {
            H264.ParameterSets sets = f.keyFrame ? H264.parameterSets(f.data) : null;
            if (sets == null || !configure(f, sets)) {
                return;
            }
        }
        try {
            int index = codec.dequeueInputBuffer(100_000);
            if (index < 0) {
                // The following frames refer to this one, so start again with the next key frame.
                Log.w(TAG, "The decoder is too slow");
                failed = true;
                return;
            }
            ByteBuffer in = codec.getInputBuffer(index);
            in.clear();
            in.put(f.data);
            codec.queueInputBuffer(index, 0, f.data.length, System.nanoTime() / 1000, 0);
            queued++;
        } catch (RuntimeException e) {
            Log.w(TAG, "Decoder input failed", e);
            failed = true;
        }
    }

    private boolean configure(PaveReader.Frame f, H264.ParameterSets sets) {
        width = f.encodedWidth;
        height = f.encodedHeight;
        MediaFormat format = MediaFormat.createVideoFormat(AVC, width, height);
        format.setByteBuffer("csd-0", ByteBuffer.wrap(sets.sps));
        format.setByteBuffer("csd-1", ByteBuffer.wrap(sets.pps));
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 1024 * 1024);
        format.setInteger(MediaFormat.KEY_PRIORITY, 0);
        if (Build.VERSION.SDK_INT >= 30) {
            format.setInteger(MediaFormat.KEY_LOW_LATENCY, 1);
        }
        MediaCodec c = null;
        try {
            c = create();
            c.configure(format, null, null, 0);
            c.start();
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "Cannot start the decoder", e);
            failures++;
            if (c != null) {
                c.release();
            }
            return false;
        }
        Log.i(TAG, "Decoding " + width + "x" + height + " with " + c.getName());
        codec = c;
        failed = false;
        queued = 0;
        decoded = 0;
        final MediaCodec started = c;
        active = c;
        output = new Thread(() -> outputLoop(started), "drone-video-out");
        output.start();
        return true;
    }

    /** After repeated failures of the default decoder, tries Android's software decoder. */
    private MediaCodec create() throws IOException {
        if (failures >= 2 && failures % 2 == 0) {
            for (MediaCodecInfo info : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
                String name = info.getName().toLowerCase(java.util.Locale.US);
                if (!info.isEncoder() && (name.startsWith("omx.google.") || name.startsWith("c2.android."))) {
                    for (String type : info.getSupportedTypes()) {
                        if (type.equalsIgnoreCase(AVC)) {
                            return MediaCodec.createByCodecName(info.getName());
                        }
                    }
                }
            }
        }
        return MediaCodec.createDecoderByType(AVC);
    }

    private void outputLoop(MediaCodec c) {
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        try {
            while (active == c) {
                int index = c.dequeueOutputBuffer(info, 20_000);
                if (index < 0) {
                    continue;
                }
                decoded++;
                int newer;
                while ((newer = c.dequeueOutputBuffer(info, 0)) != MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (newer >= 0) {
                        c.releaseOutputBuffer(index, false);
                        decoded++;
                        index = newer;
                    }
                }
                Image image = c.getOutputImage(index);
                if (image != null) {
                    show(image);
                    image.close();
                    failures = 0;
                }
                c.releaseOutputBuffer(index, false);
            }
        } catch (RuntimeException e) {
            if (active == c) {
                Log.w(TAG, "Decoder output failed", e);
                failures++;
                failed = true;
            }
        }
    }

    private void show(Image image) {
        Rect crop = image.getCropRect();
        for (int i = 0; i < 3; i++) {
            Image.Plane source = image.getPlanes()[i];
            VideoFrames.Plane plane = planes[i];
            ByteBuffer b = source.getBuffer();
            int size = b.remaining();
            if (plane.data.length < size) {
                plane.data = new byte[size];
            }
            b.get(plane.data, 0, size);
            int shift = i == 0 ? 0 : 1;
            plane.rowStride = source.getRowStride();
            plane.pixelStride = source.getPixelStride();
            plane.offset = (crop.top >> shift) * plane.rowStride + (crop.left >> shift) * plane.pixelStride;
        }
        frames.put(planes[0], planes[1], planes[2], crop.width() & ~1, crop.height() & ~1, false);
    }

    synchronized void release() {
        active = null;
        if (output != null) {
            try {
                output.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            output = null;
        }
        if (codec != null) {
            try {
                codec.stop();
            } catch (RuntimeException ignored) {
                // it may already be in the error state
            }
            codec.release();
            codec = null;
        }
    }
}
