package com.schoolhazri.app;

import android.content.Context;
import android.os.Build;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Error report: app ke andar koi bhi masla (crash ya chhota error) ek file mein likha jata hai.
 * Setting > Error report mein dekh sakte ho, copy ya share kar sakte ho.
 */
public final class ErrorLog {

    private static final String FILE = "error_log.txt";
    private static final String MARK = "=== ";
    private static final int MAX_BYTES = 150 * 1024;
    private static final int KEEP_BYTES = 80 * 1024;
    private static final int MAX_TRACE_LINES = 30;

    /** Jo screen abhi khuli hai (BaseActivity set karti hai) */
    static volatile String screen = "-";

    private static Context appContext;

    private ErrorLog() {
    }

    /** App ke shuru mein ek baar */
    static void init(Context app) {
        appContext = app.getApplicationContext();
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, e) -> {
            try {
                write(appContext, "CRASH", e);
                Prefs.setCrashFlag(appContext, true);
            } catch (Throwable ignored) {
            }
            if (previous != null) {
                previous.uncaughtException(thread, e);
            }
        });
    }

    private static File file(Context c) {
        return new File(c.getApplicationContext().getFilesDir(), FILE);
    }

    /** Chhota (pakda hua) error likhne ke liye. where = kaun sa kaam (jaise "Backup"). */
    public static void log(Context c, String where, Throwable e) {
        try {
            write(c, where, e);
        } catch (Throwable ignored) {
        }
    }

    private static synchronized void write(Context c, String where, Throwable e) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append(MARK)
                .append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date()))
                .append(" ===\n");
        sb.append("Kaam: ").append(where).append("   |   Screen: ").append(screen).append("\n");
        sb.append("App 3.0   |   Android ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")   |   ")
                .append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n");
        if (e != null) {
            StringWriter sw = new StringWriter();
            e.printStackTrace(new PrintWriter(sw));
            String[] lines = sw.toString().split("\n");
            for (int i = 0; i < lines.length && i < MAX_TRACE_LINES; i++) {
                sb.append(lines[i]).append("\n");
            }
            if (lines.length > MAX_TRACE_LINES) {
                sb.append("... (").append(lines.length - MAX_TRACE_LINES).append(" lines more)\n");
            }
        }
        sb.append("\n");

        File f = file(c);
        FileOutputStream out = new FileOutputStream(f, true);
        try {
            out.write(sb.toString().getBytes("UTF-8"));
        } finally {
            out.close();
        }
        trim(f);
    }

    /** File bohot bari ho jaye to sirf pichla hissa rakhta hai. */
    private static void trim(File f) throws IOException {
        if (f.length() <= MAX_BYTES) {
            return;
        }
        String all = readAll(f);
        int cut = all.length() - KEEP_BYTES;
        if (cut < 0) {
            return;
        }
        int next = all.indexOf(MARK, cut);
        String keep = next >= 0 ? all.substring(next) : all.substring(cut);
        FileOutputStream out = new FileOutputStream(f, false);
        try {
            out.write(keep.getBytes("UTF-8"));
        } finally {
            out.close();
        }
    }

    private static String readAll(File f) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return bos.toString("UTF-8");
        } finally {
            in.close();
        }
    }

    public static synchronized String read(Context c) {
        File f = file(c);
        if (!f.exists()) {
            return "";
        }
        try {
            return readAll(f);
        } catch (IOException e) {
            return "";
        }
    }

    public static int count(Context c) {
        int n = 0;
        for (String line : read(c).split("\n")) {
            if (line.startsWith(MARK)) {
                n++;
            }
        }
        return n;
    }

    public static synchronized void clear(Context c) {
        //noinspection ResultOfMethodCallIgnored
        file(c).delete();
        Prefs.setCrashFlag(c, false);
    }
}
