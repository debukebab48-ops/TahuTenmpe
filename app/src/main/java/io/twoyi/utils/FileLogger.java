package io.twoyi.utils;

import android.content.Context;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class FileLogger {

    private static final String LOG_NAME = "twoyi_runtime.log";

    public static void init(Context context) {
        log(context, "=== TWOYI SESSION START ===");
        Thread.UncaughtExceptionHandler defaultHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            logError(context, "FATAL CRASH di thread [" + thread.getName() + "]", throwable);
            if (defaultHandler != null) {
                defaultHandler.uncaughtException(thread, throwable);
            }
        });
    }

    public static synchronized void log(Context context, String msg) {
        writeLine(context, "INFO", msg, null);
    }

    public static synchronized void logError(Context context, String msg, Throwable t) {
        writeLine(context, "ERROR", msg, t);
    }

    private static void writeLine(Context context, String level, String msg, Throwable t) {
        try {
            File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (dir == null || (!dir.exists() && !dir.mkdirs())) {
                dir = context.getExternalFilesDir(null);
            }
            File logFile = new File(dir, LOG_NAME);
            // Reset otomatis jika ukuran file lewat 2 MB biar nggak nyampah
            boolean append = !logFile.exists() || logFile.length() < 2 * 1024 * 1024;
            String time = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(new Date());

            try (PrintWriter pw = new PrintWriter(new FileWriter(logFile, append))) {
                pw.println(time + " [" + level + "] " + msg);
                if (t != null) {
                    t.printStackTrace(pw);
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
