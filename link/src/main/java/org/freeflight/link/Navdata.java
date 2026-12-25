package org.freeflight.link;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** One decoded navdata packet. Immutable. */
public final class Navdata {
    private static final int HEADER = 0x55667788;
    private static final int TAG_DEMO = 0;
    private static final int TAG_HDVIDEO = 25;
    private static final int TAG_CHECKSUM = 0xFFFF;

    public final int state;
    public final int sequence;
    /** False while the drone only sends the bare state word (bootstrap). */
    public final boolean hasDemo;
    /**
     * Major control state: 2 landed, 3 flying, 4 hovering. According to Parrot's SDK 6 is taking off, 7 moving to a
     * fixed point, 8 landing and 9 flipping, but an AR.Drone 2 with firmware 2.4.8 reported 7 for the whole take-off
     * and 9 for the landing. Nothing may depend on which of the numbers from 6 up it is.
     */
    public final int controlState;
    public final int batteryPercent;
    /** Seconds of recording left on the USB key, or -1 when not reported. */
    public final int usbRemainingSeconds;

    private Navdata(int state, int sequence, boolean hasDemo, int controlState, int battery, int usbRemaining) {
        this.state = state;
        this.sequence = sequence;
        this.hasDemo = hasDemo;
        this.controlState = controlState;
        this.batteryPercent = battery;
        this.usbRemainingSeconds = usbRemaining;
    }

    /** Returns null when the packet is malformed or its checksum does not match. */
    public static Navdata parse(byte[] data, int length) {
        if (length < 16) {
            return null;
        }
        ByteBuffer b = ByteBuffer.wrap(data, 0, length).order(ByteOrder.LITTLE_ENDIAN);
        if (b.getInt(0) != HEADER) {
            return null;
        }
        int state = b.getInt(4);
        int sequence = b.getInt(8);
        boolean hasDemo = false;
        int control = 0;
        int battery = 0;
        int usbRemaining = -1;
        int pos = 16;
        while (pos + 4 <= length) {
            int tag = b.getShort(pos) & 0xFFFF;
            int size = b.getShort(pos + 2) & 0xFFFF;
            if (size < 4 || pos + size > length) {
                return null;
            }
            if (tag == TAG_CHECKSUM) {
                if (size < 8) {
                    return null;
                }
                int sum = 0;
                for (int i = 0; i < pos; i++) {
                    sum += data[i] & 0xFF;
                }
                return sum == b.getInt(pos + 4)
                        ? new Navdata(state, sequence, hasDemo, control, battery, usbRemaining) : null;
            }
            if (tag == TAG_DEMO && size >= 12) {
                hasDemo = true;
                control = b.getInt(pos + 4) >>> 16;
                battery = b.getInt(pos + 8);
            } else if (tag == TAG_HDVIDEO && size >= 32) {
                usbRemaining = b.getInt(pos + 28);
            }
            pos += size;
        }
        return null;
    }

    public boolean has(int mask) {
        return (state & mask) != 0;
    }

    public boolean isEmergency() {
        return has(DroneState.EMERGENCY);
    }

    /** Anything between lift-off and touch-down, take-off and landing manoeuvres included. */
    public boolean isAirborne() {
        return controlState == 3 || controlState == 4 || controlState >= 6;
    }
}
