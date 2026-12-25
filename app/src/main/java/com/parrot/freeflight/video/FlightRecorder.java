package com.parrot.freeflight.video;

import android.media.Image;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.util.Log;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import org.freeflight.link.H264;
import org.freeflight.link.PaveReader;
import org.freeflight.link.YuvFrame;

/**
 * Writes the live video to an MP4 file. The H.264 stream of the AR.Drone 2 is stored as it is; the pictures of
 * the AR.Drone 1 are encoded first.
 */
final class FlightRecorder {
    private static final String TAG = "FlightRecorder";

    private final File file;
    private MediaMuxer muxer;
    private MediaCodec encoder;
    private int track = -1;
    private int width;
    private int height;
    private int samples;
    private long firstTime;
    private long lastTime = -1;
    private boolean closed;

    FlightRecorder(File file) {
        this.file = file;
    }

    synchronized void add(PaveReader.Frame f) throws IOException {
        if (closed) {
            return;
        }
        if (muxer == null) {
            H264.ParameterSets sets = f.keyFrame ? H264.parameterSets(f.data) : null;
            if (sets == null) {
                return; // a file has to begin with a key frame
            }
            width = f.encodedWidth;
            height = f.encodedHeight;
            MediaFormat format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC,
                    f.displayWidth, f.displayHeight);
            format.setByteBuffer("csd-0", ByteBuffer.wrap(sets.sps));
            format.setByteBuffer("csd-1", ByteBuffer.wrap(sets.pps));
            startMuxer(format);
        }
        if (f.encodedWidth != width || f.encodedHeight != height) {
            return;
        }
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        info.set(0, f.data.length, nextTime(), f.keyFrame ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0);
        muxer.writeSampleData(track, ByteBuffer.wrap(f.data), info);
        samples++;
    }

    synchronized void add(YuvFrame f) throws IOException {
        if (closed) {
            return;
        }
        if (encoder == null) {
            width = f.width;
            height = f.height;
            MediaFormat format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height);
            format.setInteger(MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
            format.setInteger(MediaFormat.KEY_BIT_RATE, 1_500_000);
            format.setInteger(MediaFormat.KEY_FRAME_RATE, 15);
            format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
            MediaCodec c = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
            try {
                c.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
                c.start();
            } catch (RuntimeException e) {
                c.release();
                throw e;
            }
            encoder = c;
        }
        if (f.width != width || f.height != height) {
            return; // the bottom camera has another size; an MP4 file cannot change it midway
        }
        int index = encoder.dequeueInputBuffer(10_000);
        if (index >= 0) {
            Image image = encoder.getInputImage(index);
            if (image == null) {
                throw new IOException("The encoder does not accept YUV images");
            }
            copy(f.y, width, height, image.getPlanes()[0]);
            copy(f.u, width / 2, height / 2, image.getPlanes()[1]);
            copy(f.v, width / 2, height / 2, image.getPlanes()[2]);
            encoder.queueInputBuffer(index, 0, width * height * 3 / 2, nextTime(), 0);
        }
        drain(false);
    }

    private static void copy(byte[] from, int width, int height, Image.Plane to) {
        ByteBuffer b = to.getBuffer();
        int start = b.position();
        for (int row = 0; row < height; row++) {
            int out = start + row * to.getRowStride();
            for (int x = 0; x < width; x++) {
                b.put(out + x * to.getPixelStride(), from[row * width + x]);
            }
        }
    }

    private void drain(boolean toTheEnd) throws IOException {
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        int idle = 0;
        while (idle < 100) {
            int index = encoder.dequeueOutputBuffer(info, toTheEnd ? 10_000 : 0);
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                startMuxer(encoder.getOutputFormat());
            } else if (index >= 0) {
                boolean config = (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0;
                if (!config && info.size > 0 && track >= 0) {
                    muxer.writeSampleData(track, encoder.getOutputBuffer(index), info);
                    samples++;
                }
                encoder.releaseOutputBuffer(index, false);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    return;
                }
            } else if (index == MediaCodec.INFO_TRY_AGAIN_LATER) {
                if (!toTheEnd) {
                    return;
                }
                idle++;
            }
        }
    }

    private void startMuxer(MediaFormat format) throws IOException {
        muxer = new MediaMuxer(file.getPath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        track = muxer.addTrack(format);
        muxer.start();
    }

    private long nextTime() {
        long now = System.nanoTime() / 1000;
        if (lastTime < 0) {
            firstTime = now;
        }
        lastTime = Math.max(lastTime + 1000, now - firstTime);
        return lastTime;
    }

    /** Finishes the file. Returns null if nothing usable was recorded. */
    synchronized File finish() {
        boolean ok = !closed;
        closed = true;
        try {
            if (encoder != null) {
                int index = encoder.dequeueInputBuffer(100_000);
                if (index >= 0) {
                    encoder.queueInputBuffer(index, 0, 0, nextTime(), MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                    drain(true);
                }
            }
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "The last pictures are missing from the recording", e);
        }
        try {
            if (muxer != null && samples > 0) {
                muxer.stop();
            } else {
                ok = false;
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "The recording could not be finished", e);
            ok = false;
        }
        if (muxer != null) {
            muxer.release();
        }
        if (encoder != null) {
            encoder.release();
        }
        return ok ? file : null;
    }
}
