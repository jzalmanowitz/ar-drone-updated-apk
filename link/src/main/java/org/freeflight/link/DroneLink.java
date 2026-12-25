package org.freeflight.link;

import java.io.IOException;
import java.net.BindException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The complete connection to an AR.Drone 1 or 2: flight commands, navdata, configuration and video.
 * It keeps retrying by itself; callers only start it, read its state and close it.
 */
public final class DroneLink {
    public interface Listener {
        /** First navdata received. */
        void onConnected();

        /** The initial setup is finished and the drone can be flown. */
        void onReady();

        /** A fresh copy of the drone's configuration is available. */
        void onConfigChanged();
    }

    public interface VideoSink {
        void onH264(PaveReader.Frame frame);

        void onYuv(YuvFrame frame);
    }

    /** Where the drone lives. Tests point this at a simulator. */
    public static class Endpoints {
        public String host = "192.168.1.1";
        public int ftp = 5551;
        public int navdata = 5554;
        public int video = 5555;
        public int at = 5556;
        public int control = 5559;
    }

    public static final int CODEC_UVLC = 32;
    public static final int CODEC_H264_360P = 129;
    public static final int CODEC_H264_720P = 131;

    private static final long COMMAND_PERIOD_MS = 25;
    private static final long LINK_LOST_MS = 1500;
    private static final long VIDEO_LOST_MS = 5000;
    /** Demo data, vision detection, games, magnetometer, HD video stream and wifi. */
    private static final int NAVDATA_OPTIONS = 0x06510001;
    /** Settings of this app are kept apart from those of other apps under these ids (8 hex digits). */
    private static final String APPLICATION_ID = "f1ee0f11";

    private final Endpoints ep;
    private final Listener listener;
    private final VideoSink sink;
    private final String userId;
    private final String sessionId;
    private final FlightController flight = new FlightController();
    private final Map<String, String> config = new ConcurrentHashMap<>();
    private final Map<String, String> pending = new LinkedHashMap<>();
    private final Object navLock = new Object();

    private volatile boolean running;
    private volatile boolean videoPaused;
    private volatile int family;
    private volatile Navdata navdata;
    private volatile long navdataTime;
    private volatile long videoTime;
    private volatile int videoFrames;
    private volatile boolean ready;
    private volatile boolean setupNeeded = true;
    private volatile boolean refreshConfig;
    private boolean multiConfig;
    private volatile AtSender at;
    private volatile DatagramSocket atSocket;
    private volatile DatagramSocket navSocket;
    private volatile java.io.Closeable videoSocket;
    private volatile Socket controlSocket;

    public DroneLink(Endpoints ep, String userId, Listener listener, VideoSink sink) {
        this.ep = ep;
        this.listener = listener;
        this.sink = sink;
        this.userId = String.format("%08x", userId.hashCode());
        this.sessionId = String.format("%08x", (int) System.nanoTime() | 1);
    }

    public synchronized void start() {
        if (running) {
            return;
        }
        running = true;
        startThread("drone-link", this::connect, Thread.NORM_PRIORITY);
    }

    /** Lands the drone first if it is still in the air. Returns at once; the rest happens in the background. */
    public void landAndClose() {
        flight.land();
        startThread("drone-close", () -> {
            long end = now() + 8000;
            while (running && !isLinkLost() && navdata.isAirborne() && now() < end) {
                pause(50);
            }
            close();
        }, Thread.NORM_PRIORITY);
    }

    public void close() {
        running = false;
        closeQuietly(atSocket);
        closeQuietly(navSocket);
        closeQuietly(videoSocket);
        closeQuietly(controlSocket);
    }

    public FlightController flight() {
        return flight;
    }

    /** 1 or 2; 0 while unknown. */
    public int droneFamily() {
        return family;
    }

    public boolean isReady() {
        return ready;
    }

    public Navdata navdata() {
        return navdata;
    }

    public int videoFrameCount() {
        return videoFrames;
    }

    public boolean isLinkLost() {
        return navdata == null || now() - navdataTime > LINK_LOST_MS;
    }

    public boolean isVideoAvailable() {
        return videoTime != 0 && now() - videoTime < VIDEO_LOST_MS;
    }

    public int alertCode() {
        boolean videoLost = ready && !videoPaused && !isVideoAvailable();
        return AlertCode.of(navdata, isLinkLost(), videoLost, flight.isStartRequested());
    }

    /** While paused the video is still received (the drone expects that) but not passed on. */
    public void setVideoPaused(boolean paused) {
        videoPaused = paused;
        if (!paused && videoTime != 0) {
            videoTime = now();
        }
    }

    /** Last known value, including changes that are still on their way to the drone. */
    public String config(String key) {
        return config.get(key);
    }

    /** Queues a configuration change. A newer value for the same key replaces an unsent one. */
    public void setConfig(String key, String value) {
        config.put(key, value);
        synchronized (pending) {
            pending.remove(key);
            pending.put(key, value);
        }
    }

    public void requestConfig() {
        refreshConfig = true;
    }

    /** Tells the drone it is lying flat. Only valid on the ground, so it is ignored in flight. */
    public void flatTrim() {
        Navdata n = navdata;
        if (n != null && !n.isAirborne()) {
            sendAt("FTRIM", "");
        }
    }

    /** Makes the drone turn around once to calibrate its magnetometer. Only works in the air. */
    public void calibrateMagnetometer() {
        if (family == 2) {
            sendAt("CALIB", "0");
        }
    }

    private void sendAt(String... commands) {
        AtSender sender = at;
        if (sender != null) {
            startThread("drone-at", () -> trySend(sender, commands), Thread.NORM_PRIORITY);
        }
    }

    private static void trySend(AtSender sender, String... commands) {
        try {
            sender.send(commands);
        } catch (IOException ignored) {
            // The link is down; navdata supervision reports that.
        }
    }

    private void connect() {
        while (running && family == 0) {
            try {
                String version = VersionProbe.read(ep.host, ep.ftp, 3000);
                family = version.startsWith("1.") ? 1 : 2;
            } catch (IOException e) {
                pause(500);
            }
        }
        if (!running) {
            return;
        }
        while (running) {
            try {
                openSockets();
                break;
            } catch (IOException e) {
                pause(500);
            }
        }
        if (!running) {
            close();
            return;
        }
        startThread("drone-commands", this::commandLoop, Thread.MAX_PRIORITY);
        startThread("drone-navdata", this::navdataLoop, Thread.NORM_PRIORITY + 1);
        startThread("drone-config", this::configLoop, Thread.NORM_PRIORITY);
        startThread("drone-video", family == 1 ? this::videoLoopUdp : this::videoLoopTcp, Thread.NORM_PRIORITY + 1);
    }

    private void openSockets() throws IOException {
        closeQuietly(atSocket);
        closeQuietly(navSocket);
        atSocket = openUdp(ep.at);
        navSocket = openUdp(ep.navdata);
        navSocket.setSoTimeout(500);
        at = new AtSender(atSocket, InetAddress.getByName(ep.host), ep.at);
    }

    /** The SDK uses the drone's port numbers on the phone side too. Fall back to any port if one is taken. */
    private DatagramSocket openUdp(int port) throws SocketException {
        if (!InetSocketAddress.createUnresolved(ep.host, port).getHostString().startsWith("127.")) {
            try {
                return new DatagramSocket(port);
            } catch (BindException taken) {
                // use an ephemeral port below
            }
        }
        return new DatagramSocket();
    }

    private void commandLoop() {
        while (running) {
            long started = now();
            Integer ref = flight.refValue();
            boolean magneto = family == 2;
            if (ref != null) {
                trySend(at, flight.pcmdName(magneto), flight.pcmdArgs(magneto), "REF", ref.toString());
            } else {
                trySend(at, "COMWDG", "");
            }
            pause(Math.max(1, COMMAND_PERIOD_MS - (now() - started)));
        }
    }

    private void navdataLoop() {
        byte[] buf = new byte[8192];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        int lastSequence = 0;
        boolean connected = false;
        boolean lost = false;
        boolean bootstrap = true;
        long reopened = 0;
        requestNavdata();
        while (running) {
            try {
                packet.setLength(buf.length);
                navSocket.receive(packet);
            } catch (IOException timeout) {
                if (running && isLinkLost()) {
                    lastSequence = 0;
                    if (!lost && navdata != null && now() - navdataTime > 3000) {
                        lost = true; // out of range or rebooted: set everything up again
                        flight.reset();
                        setupNeeded = true;
                    }
                    if (lost && now() - reopened > 2000) {
                        // Android ties sockets to one wifi connection: after a reconnection the old ones stay dead
                        reopened = now();
                        try {
                            openSockets();
                        } catch (IOException noNetwork) {
                            pause(200);
                        }
                    }
                }
                requestNavdata();
                continue;
            }
            Navdata n = Navdata.parse(buf, packet.getLength());
            if (n == null) {
                continue;
            }
            if (n.has(DroneState.COM_WATCHDOG)) {
                lastSequence = 0;
                if (!n.has(DroneState.NAVDATA_BOOTSTRAP)) {
                    trySend(at, "COMWDG", "");
                }
            }
            if (n.sequence <= lastSequence) {
                continue;
            }
            lastSequence = n.sequence;
            lost = false;
            if (n.has(DroneState.NAVDATA_BOOTSTRAP) && !bootstrap) {
                flight.reset(); // the drone has restarted
                setupNeeded = true;
            }
            bootstrap = n.has(DroneState.NAVDATA_BOOTSTRAP);
            flight.onNavdata(n, now());
            synchronized (navLock) {
                navdata = n;
                navdataTime = now();
                navLock.notifyAll();
            }
            if (!connected) {
                connected = true;
                listener.onConnected();
            }
        }
    }

    private void requestNavdata() {
        try {
            navSocket.send(new DatagramPacket(new byte[] {1, 0, 0, 0}, 4, InetAddress.getByName(ep.host), ep.navdata));
        } catch (IOException ignored) {
            pause(200);
        }
    }

    private void configLoop() {
        while (running) {
            if (isLinkLost()) {
                pause(100);
            } else if (setupNeeded) {
                if (setUpDrone()) {
                    setupNeeded = false;
                    refreshConfig = false;
                    if (!ready) {
                        ready = true;
                        listener.onReady();
                    }
                    listener.onConfigChanged();
                }
            } else {
                String key = null;
                String value = null;
                synchronized (pending) {
                    if (!pending.isEmpty()) {
                        Map.Entry<String, String> e = pending.entrySet().iterator().next();
                        key = e.getKey();
                        value = e.getValue();
                        pending.remove(key);
                    }
                }
                if (key != null) {
                    if (!sendConfig(key, value)) {
                        synchronized (pending) {
                            if (isLinkLost() && !pending.containsKey(key) && !isOneShot(key)) {
                                pending.put(key, value); // retry once the link is back
                            }
                        }
                    }
                } else if (refreshConfig) {
                    refreshConfig = false;
                    if (readConfig()) {
                        listener.onConfigChanged();
                    }
                } else {
                    pause(20);
                }
            }
        }
    }

    /** A flip must never be replayed later, after a drop-out. */
    private static boolean isOneShot(String key) {
        return key.equals("control:flight_anim");
    }

    private boolean setUpDrone() {
        multiConfig = false;
        if (!readConfig()) {
            return false;
        }
        String version = config.get("general:num_version_soft");
        if (version != null && !version.startsWith("0.") && !version.matches("1\\.[0-5](\\..*)?")) {
            multiConfig = true;
            if (!sendConfig("custom:session_id", sessionId)
                    || !sendConfig("custom:application_id", APPLICATION_ID)
                    || !sendConfig("custom:profile_id", userId)) {
                return false;
            }
        }
        boolean ok = sendConfig("general:navdata_demo", "TRUE")
                && sendConfig("general:navdata_options", Integer.toString(NAVDATA_OPTIONS));
        if (family == 2) {
            ok = ok && sendConfig("video:video_codec", Integer.toString(CODEC_H264_360P))
                    && sendConfig("video:bitrate_ctrl_mode", "1");
        } else {
            ok = ok && sendConfig("video:video_codec", Integer.toString(CODEC_UVLC));
        }
        return ok && readConfig();
    }

    private boolean sendConfig(String key, String value) {
        if (!clearAck()) {
            return false;
        }
        String arg = '"' + key + "\",\"" + value + '"';
        for (int attempt = 0; attempt < 5 && running; attempt++) {
            if (attempt > 0 && isOneShot(key)) {
                return false;
            }
            if (multiConfig) {
                trySend(at, "CONFIG_IDS", '"' + sessionId + "\",\"" + userId + "\",\"" + APPLICATION_ID + '"',
                        "CONFIG", arg);
            } else {
                trySend(at, "CONFIG", arg);
            }
            if (waitAck(true, 500)) {
                return clearAck();
            }
        }
        return false;
    }

    private boolean clearAck() {
        for (int attempt = 0; attempt < 20 && running; attempt++) {
            trySend(at, "CTRL", "5,0");
            if (waitAck(false, 150)) {
                return true;
            }
        }
        return false;
    }

    private boolean waitAck(boolean wanted, long timeout) {
        long end = now() + timeout;
        synchronized (navLock) {
            Navdata seen = navdata;
            while (running) {
                Navdata n = navdata;
                if (n != seen && n.has(DroneState.COMMAND_ACK) == wanted) {
                    return true;
                }
                long left = end - now();
                if (left <= 0) {
                    return false;
                }
                try {
                    navLock.wait(left);
                } catch (InterruptedException e) {
                    return false;
                }
            }
        }
        return false;
    }

    /** The configuration arrives on a TCP connection as "key = value" lines that end with a NUL byte. */
    private boolean readConfig() {
        try (Socket s = new Socket()) {
            controlSocket = s;
            s.connect(new InetSocketAddress(ep.host, ep.control), 2000);
            s.setSoTimeout(1500);
            for (int attempt = 0; attempt < 3 && running; attempt++) {
                if (!clearAck()) {
                    return false;
                }
                trySend(at, "CTRL", "4,0");
                StringBuilder text = new StringBuilder();
                try {
                    int c;
                    while ((c = s.getInputStream().read()) > 0) {
                        text.append((char) c);
                    }
                    if (c == 0 && text.length() > 0) {
                        applyConfig(text.toString());
                        clearAck(); // twice: the drone may raise the bit just after the last byte
                        clearAck();
                        return true;
                    }
                    if (c < 0) {
                        return false;
                    }
                } catch (IOException timeout) {
                    // ask again
                }
            }
        } catch (IOException e) {
            pause(200);
        }
        return false;
    }

    private void applyConfig(String text) {
        for (String line : text.split("\n")) {
            int eq = line.indexOf('=');
            if (eq > 0) {
                String key = line.substring(0, eq).trim();
                synchronized (pending) {
                    if (!pending.containsKey(key)) {
                        config.put(key, line.substring(eq + 1).trim());
                    }
                }
            }
        }
    }

    private void videoLoopTcp() {
        while (running) {
            try (Socket s = new Socket()) {
                videoSocket = s;
                s.connect(new InetSocketAddress(ep.host, ep.video), 2000);
                s.setSoTimeout(3000);
                PaveReader reader = new PaveReader(s.getInputStream());
                boolean complete = false; // whether the sink got every frame since the last key frame
                while (running) {
                    PaveReader.Frame f = reader.next();
                    if (f.h264) {
                        onFrame();
                        // The setup changes the video format, so earlier frames are not worth decoding.
                        complete = ready && !videoPaused && (complete || f.keyFrame);
                        if (complete) {
                            H264.makeLowDelay(f);
                            sink.onH264(f);
                        }
                    }
                }
            } catch (IOException e) {
                pause(300);
            }
        }
    }

    private void videoLoopUdp() {
        byte[] buf = new byte[65536];
        UvlcDecoder decoder = new UvlcDecoder();
        while (running) {
            try (DatagramSocket s = openUdp(ep.video)) {
                videoSocket = s;
                s.setSoTimeout(1000);
                s.setReceiveBufferSize(256 * 1024);
                InetAddress host = InetAddress.getByName(ep.host);
                DatagramPacket packet = new DatagramPacket(buf, buf.length);
                s.send(new DatagramPacket(new byte[] {1}, 1, host, ep.video));
                while (running) {
                    try {
                        packet.setLength(buf.length);
                        s.receive(packet);
                    } catch (java.net.SocketTimeoutException silence) {
                        s.send(new DatagramPacket(new byte[] {1}, 1, host, ep.video));
                        continue;
                    }
                    YuvFrame f = decoder.decode(buf, newestWaiting(s, packet));
                    if (f != null) {
                        onFrame();
                        if (ready && !videoPaused) {
                            sink.onYuv(f);
                        }
                    }
                }
            } catch (IOException e) {
                pause(300);
            }
        }
    }

    /**
     * Every picture of the first drone is complete in itself, so a phone that falls behind can skip to the latest one
     * instead of showing the pilot the past. Returns the length of the picture that is in the packet afterwards.
     */
    private static int newestWaiting(DatagramSocket s, DatagramPacket packet) throws IOException {
        int length = packet.getLength();
        s.setSoTimeout(1);
        try {
            for (int i = 0; i < 200; i++) {
                packet.setLength(packet.getData().length);
                s.receive(packet);
                length = packet.getLength();
            }
        } catch (java.net.SocketTimeoutException nothingWaiting) {
            // the packet still holds the last picture received
        } finally {
            s.setSoTimeout(1000);
        }
        return length;
    }

    private void onFrame() {
        videoTime = now();
        videoFrames++;
    }

    private static long now() {
        return System.nanoTime() / 1_000_000;
    }

    private static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void startThread(String name, Runnable body, int priority) {
        Thread t = new Thread(body, name);
        t.setDaemon(true);
        t.setPriority(priority);
        t.start();
    }

    private static void closeQuietly(java.io.Closeable c) {
        try {
            if (c != null) {
                c.close();
            }
        } catch (IOException ignored) {
            // closing anyway
        }
    }
}
