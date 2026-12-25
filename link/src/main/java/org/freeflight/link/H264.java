package org.freeflight.link;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;

/** The little bit of H.264 syntax needed to play and record the drone's stream. */
public final class H264 {
    /** The parameter sets at the start of a key frame, each including its start code. */
    public static final class ParameterSets {
        public byte[] sps;
        public byte[] pps;
        /** Where the picture data begins. */
        int end;
    }

    private H264() {
    }

    /** Returns null if the frame does not begin with an SPS and a PPS. */
    public static ParameterSets parameterSets(byte[] data) {
        ParameterSets p = new ParameterSets();
        int start = startCode(data, 0);
        while (start == 0 || start > 0 && start == p.end) {
            int header = start + (data[start + 2] == 1 ? 3 : 4);
            if (header >= data.length) {
                break;
            }
            int type = data[header] & 0x1F;
            int next = startCode(data, header);
            if (next < 0 || type != 7 && type != 8 && type != 6 && type != 9) {
                break;
            }
            if (type == 7) {
                p.sps = Arrays.copyOfRange(data, start, next);
            } else if (type == 8) {
                p.pps = Arrays.copyOfRange(data, start, next);
            }
            p.end = next;
            start = next;
        }
        return p.sps != null && p.pps != null ? p : null;
    }

    /** Position of the next 00 00 01 or 00 00 00 01, or -1. */
    private static int startCode(byte[] d, int from) {
        for (int i = from; i + 3 < d.length; i++) {
            if (d[i] == 0 && d[i + 1] == 0 && (d[i + 2] == 1 || d[i + 2] == 0 && d[i + 3] == 1)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Declares in the stream that pictures are never reordered. Without this many decoders hold back several
     * pictures, which delays the pilot's view. It also crops the padding lines (640x368 is shown as 640x360).
     * Frames without parameter sets, or with ones that already say so, are left alone.
     */
    public static void makeLowDelay(PaveReader.Frame f) {
        ParameterSets p = f.keyFrame ? parameterSets(f.data) : null;
        if (p == null) {
            return;
        }
        byte[] sps = patchSps(p.sps, Math.max(0, f.encodedHeight - f.displayHeight));
        if (sps == null) {
            return;
        }
        byte[] out = new byte[sps.length + p.pps.length + f.data.length - p.end];
        System.arraycopy(sps, 0, out, 0, sps.length);
        System.arraycopy(p.pps, 0, out, sps.length, p.pps.length);
        System.arraycopy(f.data, p.end, out, sps.length + p.pps.length, f.data.length - p.end);
        f.data = out;
        f.spsSize = sps.length;
        f.ppsSize = p.pps.length;
    }

    static byte[] patchSps(byte[] sps, int cropBottom) {
        int header = sps[2] == 1 ? 3 : 4;
        ByteArrayOutputStream plain = new ByteArrayOutputStream();
        for (int i = header, zeros = 0; i < sps.length; i++) {
            if (zeros >= 2 && sps[i] == 3) {
                zeros = 0; // emulation prevention byte
                continue;
            }
            zeros = sps[i] == 0 ? zeros + 1 : 0;
            plain.write(sps[i]);
        }
        try {
            Bits in = new Bits(plain.toByteArray());
            Bits out = new Bits();
            out.put(in.read(8), 8);
            int profile = in.read(8);
            if (profile != 66 && profile != 77 && profile != 88) {
                return null; // the longer High profile syntax; the drone does not use it
            }
            out.put(profile, 8);
            out.put(in.read(16), 16); // constraints, level
            out.copyUe(in); // id
            out.copyUe(in); // log2_max_frame_num
            int pocType = out.copyUe(in);
            if (pocType == 0) {
                out.copyUe(in);
            } else if (pocType == 1) {
                out.put(in.read(1), 1);
                out.copyUe(in);
                out.copyUe(in);
                for (int n = out.copyUe(in); n > 0; n--) {
                    out.copyUe(in);
                }
            }
            int references = out.copyUe(in);
            out.put(in.read(1), 1); // gaps allowed
            out.copyUe(in); // width
            out.copyUe(in); // height
            int framesOnly = in.read(1);
            out.put(framesOnly, 1);
            if (framesOnly == 0) {
                out.put(in.read(1), 1);
            }
            out.put(in.read(1), 1); // direct_8x8
            if (in.read(1) == 1) {
                out.put(1, 1);
                for (int i = 0; i < 4; i++) {
                    out.copyUe(in);
                }
            } else if (cropBottom >= 2 && framesOnly == 1) {
                out.put(1, 1);
                out.putUe(0);
                out.putUe(0);
                out.putUe(0);
                out.putUe(cropBottom / 2);
            } else {
                out.put(0, 1);
            }
            if (in.read(1) == 1) {
                return null; // has a VUI of its own
            }
            out.put(1, 1);
            out.put(0, 8); // aspect, overscan, video signal, chroma, timing, 2 x HRD, pic_struct: none
            out.put(1, 1); // bitstream restriction
            out.put(1, 1);
            out.putUe(0); // max bytes per picture: no limit
            out.putUe(0); // max bits per macroblock: no limit
            out.putUe(16);
            out.putUe(16);
            out.putUe(0); // max_num_reorder_frames
            out.putUe(references); // max_dec_frame_buffering
            out.put(1, 1); // stop bit
            ByteArrayOutputStream result = new ByteArrayOutputStream();
            result.write(sps, 0, header);
            int zeros = 0;
            for (byte b : out.toBytes()) {
                if (zeros >= 2 && (b & 0xFF) <= 3) {
                    result.write(3);
                    zeros = 0;
                }
                result.write(b);
                zeros = b == 0 ? zeros + 1 : 0;
            }
            return result.toByteArray();
        } catch (IndexOutOfBoundsException corrupt) {
            return null;
        }
    }

    private static final class Bits {
        private byte[] data;
        private int position;

        Bits() {
            this(new byte[256]);
        }

        Bits(byte[] data) {
            this.data = data;
        }

        int read(int count) {
            int v = 0;
            for (int i = 0; i < count; i++, position++) {
                v = v << 1 | data[position >> 3] >> 7 - (position & 7) & 1;
            }
            return v;
        }

        void put(int value, int count) {
            for (int i = count - 1; i >= 0; i--, position++) {
                data[position >> 3] |= (value >> i & 1) << 7 - (position & 7);
            }
        }

        void putUe(int value) {
            int length = 32 - Integer.numberOfLeadingZeros(value + 1);
            put(0, length - 1);
            put(value + 1, length);
        }

        int copyUe(Bits in) {
            int zeros = 0;
            while (in.read(1) == 0) {
                zeros++;
            }
            int value = (1 << zeros) + in.read(zeros) - 1;
            putUe(value);
            return value;
        }

        byte[] toBytes() {
            return Arrays.copyOf(data, position + 7 >> 3);
        }
    }
}
