package org.freeflight.link;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;

/** Sends numbered AT commands. The drone ignores anything older than the last number it has seen. */
final class AtSender {
    private final DatagramSocket socket;
    private final InetAddress host;
    private final int port;
    private int sequence;

    AtSender(DatagramSocket socket, InetAddress host, int port) {
        this.socket = socket;
        this.host = host;
        this.port = port;
    }

    /** Arguments alternate name, args ("" for none). All commands share one datagram, so they arrive together. */
    synchronized void send(String... nameAndArgs) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < nameAndArgs.length; i += 2) {
            sb.append("AT*").append(nameAndArgs[i]).append('=').append(++sequence);
            if (!nameAndArgs[i + 1].isEmpty()) {
                sb.append(',').append(nameAndArgs[i + 1]);
            }
            sb.append('\r');
        }
        byte[] data = sb.toString().getBytes(StandardCharsets.US_ASCII);
        socket.send(new DatagramPacket(data, data.length, host, port));
    }
}
