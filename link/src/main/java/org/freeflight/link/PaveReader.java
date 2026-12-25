package org.freeflight.link;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Splits the AR.Drone 2 TCP video stream into frames (Parrot Video Encapsulation). */
public final class PaveReader {
    private static final int MAGIC = 0x50615645; // "PaVE"
    private static final int MIN_HEADER = 48;
    private static final int MAX_PAYLOAD = 4 * 1024 * 1024;
    private static final int CODEC_H264 = 4;

    public static final class Frame {
        public byte[] data;
        public boolean h264;
        public boolean keyFrame;
        public int encodedWidth;
        public int encodedHeight;
        public int displayWidth;
        public int displayHeight;
        public int frameNumber;
        public long timestampMs;
        public int streamId;
        /** Sizes of the SPS and PPS at the start of data; zero when absent. */
        public int spsSize;
        public int ppsSize;
    }

    private final DataInputStream in;

    public PaveReader(InputStream in) {
        this.in = new DataInputStream(in);
    }

    public Frame next() throws IOException {
        Frame frame = null;
        ByteBuffer joined = null;
        while (true) {
            int word = in.readInt();
            while (word != MAGIC) { // resynchronise byte by byte
                word = (word << 8) | in.readUnsignedByte();
            }
            byte[] head = new byte[MIN_HEADER];
            in.readFully(head, 4, MIN_HEADER - 4);
            ByteBuffer b = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN);
            int headerSize = b.getShort(6) & 0xFFFF;
            int payload = b.getInt(8);
            if (headerSize < MIN_HEADER || headerSize > 1024 || payload < 0 || payload > MAX_PAYLOAD) {
                frame = null;
                continue; // corrupt header: look for the next one
            }
            in.readFully(new byte[headerSize - MIN_HEADER]);
            byte[] data = new byte[payload];
            in.readFully(data);
            int slices = b.get(42) & 0xFF;
            int slice = b.get(43) & 0xFF;
            int number = b.getInt(20);
            if (slice == 0 || frame == null || frame.frameNumber != number) {
                if (slice != 0) {
                    frame = null; // joined in the middle of a frame
                    continue;
                }
                frame = new Frame();
                frame.h264 = head[5] == CODEC_H264;
                frame.encodedWidth = b.getShort(12) & 0xFFFF;
                frame.encodedHeight = b.getShort(14) & 0xFFFF;
                frame.displayWidth = b.getShort(16) & 0xFFFF;
                frame.displayHeight = b.getShort(18) & 0xFFFF;
                frame.frameNumber = number;
                frame.timestampMs = b.getInt(24) & 0xFFFFFFFFL;
                frame.keyFrame = head[30] == 1; // 1 = IDR
                frame.streamId = b.getShort(40) & 0xFFFF;
                frame.spsSize = head[44] & 0xFF;
                frame.ppsSize = head[45] & 0xFF;
                frame.data = data;
            } else {
                joined = ByteBuffer.allocate(frame.data.length + data.length);
                joined.put(frame.data).put(data);
                frame.data = joined.array();
            }
            if (slices <= 1 || slice == slices - 1) {
                return frame;
            }
        }
    }
}
