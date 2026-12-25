package org.freeflight.link;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** An AR.Drone good enough to talk to: FTP version file, AT commands, navdata, configuration and video. */
public final class FakeDrone implements AutoCloseable {
    private static final Pattern AT = Pattern.compile("AT\\*(\\w+)=(\\d+),?([^\\r]*)\\r");
    private static final Pattern CONFIG = Pattern.compile("\"([^\"]*)\",\"([^\"]*)\"");

    final Map<String, String> config = Collections.synchronizedMap(new TreeMap<>());
    final DatagramSocket atSocket;
    final DatagramSocket navSocket;
    final ServerSocket ftp;
    final ServerSocket control;
    final ServerSocket videoTcp;
    final DatagramSocket videoUdp;
    final String version;
    volatile boolean open = true;
    volatile boolean silent;
    volatile boolean bootstrap = true;
    volatile boolean ack;
    volatile boolean emergency;
    volatile boolean startBit;
    volatile boolean selectBit;
    volatile int controlState = 2;
    volatile boolean vision = true;
    volatile int battery = 77;
    volatile int lastAtSequence;
    volatile int takeOffs;
    volatile String lastPcmd = "";
    volatile String lastPcmdName = "";
    volatile String lastIds;
    volatile int ftrims;
    volatile byte[] video;
    volatile Socket controlClient;
    volatile SocketAddress navClient;
    volatile int commandsWithoutIds;
    private int navSequence;

    public FakeDrone(String version, int basePort) throws IOException {
        this.version = version;
        InetAddress lo = InetAddress.getByName("0.0.0.0");
        ftp = new ServerSocket(basePort == 0 ? 0 : basePort + 1, 5, lo);
        atSocket = new DatagramSocket(basePort == 0 ? 0 : basePort + 6);
        navSocket = new DatagramSocket(basePort == 0 ? 0 : basePort + 4);
        control = new ServerSocket(basePort == 0 ? 0 : basePort + 9, 5, lo);
        videoTcp = new ServerSocket(basePort == 0 ? 0 : basePort + 5, 5, lo);
        videoUdp = new DatagramSocket(videoTcp.getLocalPort());
        config.put("general:num_version_soft", version);
        config.put("general:num_version_mb", "33");
        config.put("control:altitude_max", "3000");
        config.put("control:euler_angle_max", "2.0943952e-01");
        config.put("network:ssid_single_player", "ardrone2_000000");
        run(this::ftpLoop);
        run(this::atLoop);
        run(this::navRequestLoop);
        run(this::navLoop);
        run(this::controlLoop);
        run(version.startsWith("1.") ? this::videoUdpLoop : this::videoTcpLoop);
    }

    DroneLink.Endpoints endpoints() {
        DroneLink.Endpoints e = new DroneLink.Endpoints();
        e.host = "127.0.0.1";
        e.ftp = ftp.getLocalPort();
        e.at = atSocket.getLocalPort();
        e.navdata = navSocket.getLocalPort();
        e.control = control.getLocalPort();
        e.video = videoTcp.getLocalPort();
        return e;
    }

    /** Like swapping the battery. */
    void reboot() {
        bootstrap = true;
        emergency = false;
        startBit = false;
        selectBit = false;
        controlState = 2;
        lastAtSequence = 0;
        navSequence = 0;
        ack = false;
        lastIds = null;
    }

    private interface Body {
        void run() throws Exception;
    }

    private void run(Body body) {
        Thread t = new Thread(() -> {
            while (open) {
                try {
                    body.run();
                } catch (Exception e) {
                    if (open && !(e instanceof IOException)) {
                        e.printStackTrace();
                    }
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    private void ftpLoop() throws IOException {
        try (Socket s = ftp.accept(); ServerSocket data = new ServerSocket(0)) {
            OutputStream out = s.getOutputStream();
            out.write("220 Operation successful\r\n".getBytes());
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith("PASV")) {
                    int p = data.getLocalPort();
                    String ip = s.getLocalAddress().getHostAddress().replace('.', ',');
                    out.write(("227 PASV ok (" + ip + "," + p / 256 + "," + p % 256 + ")\r\n").getBytes());
                } else if (line.startsWith("RETR version.txt")) {
                    out.write("150 Opening\r\n".getBytes());
                    try (Socket d = data.accept()) {
                        d.getOutputStream().write((version + "\n").getBytes());
                    }
                    out.write("226 Done\r\n".getBytes());
                } else {
                    out.write("230 Operation successful\r\n".getBytes());
                }
            }
        }
    }

    private void atLoop() throws IOException {
        byte[] buf = new byte[2048];
        DatagramPacket p = new DatagramPacket(buf, buf.length);
        atSocket.receive(p);
        if (silent) {
            return;
        }
        Matcher m = AT.matcher(new String(buf, 0, p.getLength(), StandardCharsets.US_ASCII));
        while (m.find()) {
            int seq = Integer.parseInt(m.group(2));
            if (seq == 1) {
                lastAtSequence = 0;
            }
            if (seq <= lastAtSequence) {
                continue;
            }
            lastAtSequence = seq;
            onCommand(m.group(1), m.group(3));
        }
    }

    private void onCommand(String name, String args) throws IOException {
        switch (name) {
            case "REF":
                onRef(Integer.parseInt(args));
                break;
            case "PCMD":
            case "PCMD_MAG":
                lastPcmdName = name;
                lastPcmd = args;
                break;
            case "FTRIM":
                ftrims++;
                break;
            case "CONFIG_IDS":
                lastIds = args;
                break;
            case "CONFIG":
                Matcher c = CONFIG.matcher(args);
                if (c.matches()) {
                    if (lastIds == null) {
                        commandsWithoutIds++;
                    }
                    lastIds = null;
                    config.put(c.group(1), c.group(2));
                    ack = true;
                    if (c.group(1).equals("general:navdata_demo")) {
                        bootstrap = false;
                    }
                }
                break;
            case "CTRL":
                if (args.startsWith("5")) {
                    ack = false;
                } else if (args.startsWith("4") && controlClient != null) {
                    StringBuilder sb = new StringBuilder();
                    synchronized (config) {
                        config.forEach((k, v) -> sb.append(k).append(" = ").append(v).append('\n'));
                    }
                    controlClient.getOutputStream().write((sb + "\0").getBytes(StandardCharsets.US_ASCII));
                    ack = true;
                }
                break;
            default:
                break;
        }
    }

    private void onRef(int ref) {
        if ((ref & 0x11540000) != 0x11540000) {
            throw new IllegalStateException("REF without its fixed bits: " + ref);
        }
        boolean select = (ref & 0x100) != 0;
        boolean start = (ref & 0x200) != 0;
        if (select && !selectBit) {
            emergency = !emergency;
            controlState = 2;
        }
        selectBit = select;
        if (!emergency) {
            if (start && !startBit) {
                takeOffs++;
                controlState = 3;
            } else if (!start && startBit) {
                controlState = 2;
            }
        }
        startBit = start && !emergency;
    }

    private void navRequestLoop() throws IOException {
        DatagramPacket p = new DatagramPacket(new byte[64], 64);
        navSocket.receive(p);
        navClient = p.getSocketAddress();
    }

    private void navLoop() throws Exception {
        Thread.sleep(bootstrap ? 5 : 40);
        if (navClient == null || silent) {
            return;
        }
        byte[] b = navdata();
        navSocket.send(new DatagramPacket(b, b.length, navClient));
    }

    byte[] navdata() {
        int state = (vision ? DroneState.VISION : 0) | DroneState.CAMERA_READY | DroneState.PIC_VERSION_OK | DroneState.VIDEO_THREAD_ON;
        state |= bootstrap ? DroneState.NAVDATA_BOOTSTRAP : 0;
        state |= ack ? DroneState.COMMAND_ACK : 0;
        state |= startBit ? DroneState.USER_FEEDBACK_START : 0;
        state |= emergency ? DroneState.EMERGENCY | DroneState.USER_EMERGENCY_LANDING : 0;
        ByteBuffer b = ByteBuffer.allocate(512).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0x55667788).putInt(state).putInt(++navSequence).putInt(1);
        if (!bootstrap) {
            b.putShort((short) 0).putShort((short) 148).putInt(controlState << 16).putInt(battery);
            b.position(16 + 148);
        }
        int sum = 0;
        for (int i = 0; i < b.position(); i++) {
            sum += b.get(i) & 0xFF;
        }
        b.putShort((short) 0xFFFF).putShort((short) 8).putInt(sum);
        return java.util.Arrays.copyOf(b.array(), b.position());
    }

    private void controlLoop() throws IOException {
        Socket s = control.accept();
        controlClient = s;
    }

    private void videoTcpLoop() throws Exception {
        try (Socket s = videoTcp.accept()) {
            while (open) {
                byte[] v = video;
                if (v == null) {
                    Thread.sleep(20);
                } else {
                    streamPave(s.getOutputStream(), v);
                }
            }
        }
    }

    /** Replays a recording of PaVE frames at 30 frames per second. */
    private void streamPave(OutputStream out, byte[] v) throws Exception {
        ByteBuffer b = ByteBuffer.wrap(v).order(ByteOrder.LITTLE_ENDIAN);
        int pos = 0;
        while (open && pos + 64 <= v.length) {
            int size = (b.getShort(pos + 6) & 0xFFFF) + b.getInt(pos + 8);
            if (!silent) {
                out.write(v, pos, size);
                out.flush();
            }
            pos += size;
            Thread.sleep(33);
        }
    }

    private void videoUdpLoop() throws Exception {
        DatagramPacket p = new DatagramPacket(new byte[64], 64);
        videoUdp.receive(p);
        while (open) {
            byte[] v = video;
            if (v != null && !silent) {
                videoUdp.send(new DatagramPacket(v, v.length, p.getSocketAddress()));
            }
            Thread.sleep(66);
        }
    }

    @Override
    public void close() throws IOException {
        open = false;
        ftp.close();
        atSocket.close();
        navSocket.close();
        control.close();
        videoTcp.close();
        videoUdp.close();
    }

    /** Runs on the real port numbers, for trying the app without a drone. Usage: version [video file] */
    public static void main(String[] args) throws Exception {
        FakeDrone d = new FakeDrone(args.length > 0 ? args[0] : "2.4.8", 5550);
        if (args.length > 1) {
            d.video = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[1]));
        }
        String before = "";
        while (true) {
            Thread.sleep(200);
            String now = "state=" + d.controlState + " start=" + d.startBit + " emergency=" + d.emergency
                    + " takeOffs=" + d.takeOffs + " " + d.lastPcmdName + "=" + d.lastPcmd + " config=" + d.config;
            if (!now.equals(before)) {
                System.out.println(now);
                before = now;
            }
        }
    }
}
