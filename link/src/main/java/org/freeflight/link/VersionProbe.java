package org.freeflight.link;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads version.txt from the drone's FTP server. Doubles as the "is there a drone on this network" check. */
public final class VersionProbe {
    private static final Pattern PASV = Pattern.compile("(\\d+),(\\d+),(\\d+),(\\d+),(\\d+),(\\d+)");

    private VersionProbe() {
    }

    /** Returns e.g. "2.4.8", or throws if there is no drone. */
    public static String read(String host, int port, int timeoutMs) throws IOException {
        try (Socket control = new Socket()) {
            control.connect(new InetSocketAddress(host, port), timeoutMs);
            control.setSoTimeout(timeoutMs);
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(control.getInputStream(), StandardCharsets.US_ASCII));
            expect(in, "220");
            String reply = command(control, in, "USER anonymous");
            if (reply.startsWith("3")) {
                command(control, in, "PASS ");
            }
            command(control, in, "TYPE I");
            Matcher m = PASV.matcher(command(control, in, "PASV"));
            if (!m.find()) {
                throw new IOException("FTP server refused passive mode");
            }
            int dataPort = Integer.parseInt(m.group(5)) * 256 + Integer.parseInt(m.group(6));
            try (Socket data = new Socket()) {
                data.connect(new InetSocketAddress(host, dataPort), timeoutMs);
                data.setSoTimeout(timeoutMs);
                String r = command(control, in, "RETR version.txt");
                if (!r.startsWith("1")) {
                    throw new IOException("version.txt: " + r);
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                InputStream is = data.getInputStream();
                byte[] buf = new byte[256];
                int n;
                while ((n = is.read(buf)) > 0 && out.size() < 4096) {
                    out.write(buf, 0, n);
                }
                return out.toString("US-ASCII").trim();
            }
        }
    }

    private static String command(Socket s, BufferedReader in, String cmd) throws IOException {
        s.getOutputStream().write((cmd + "\r\n").getBytes(StandardCharsets.US_ASCII));
        return expect(in, "");
    }

    private static String expect(BufferedReader in, String prefix) throws IOException {
        String line;
        do {
            line = in.readLine();
            if (line == null) {
                throw new IOException("FTP connection closed");
            }
        } while (!line.matches("\\d{3} .*|\\d{3}")); // skip multi-line replies
        if (!line.startsWith(prefix)) {
            throw new IOException("Unexpected FTP reply: " + line);
        }
        return line;
    }
}
