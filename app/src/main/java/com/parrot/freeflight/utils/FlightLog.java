package com.parrot.freeflight.utils;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Notes what the pilot and the drone did, in logcat and in Android/data/org.freeflight.revived/files/flightlog.txt.
 * It stays on the phone.
 */
public final class FlightLog {
    private static final String TAG = "FlightLog";
    private static final long MAX_BYTES = 1_000_000;
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor();
    private static volatile File file;

    private FlightLog() {
    }

    public static void open(Context context) {
        File dir = context.getExternalFilesDir(null);
        file = new File(dir != null ? dir : context.getFilesDir(), "flightlog.txt");
    }

    /** Never blocks the caller, which may be the thread that flies the drone. */
    public static void write(String event) {
        Log.i(TAG, event);
        final File f = file;
        final long time = System.currentTimeMillis();
        if (f == null) {
            return;
        }
        WRITER.execute(() -> {
            if (f.length() > MAX_BYTES) {
                f.renameTo(new File(f.getParentFile(), "flightlog-old.txt"));
            }
            String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(new Date(time));
            try (FileWriter out = new FileWriter(f, true)) {
                out.write(stamp + "  " + event + "\n");
            } catch (IOException e) {
                Log.w(TAG, "Cannot write the flight log", e);
            }
        });
    }
}
