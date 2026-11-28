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
            String time = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(new Date());
            java.io.StringWriter sw = new java.io.StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            pw.println(time + " [" + level + "] " + msg);
            if (t != null) {
                t.printStackTrace(pw);
            }
            pw.flush();
            String entry = sw.toString();

            // 1. Pastikan folder Android/data/io.twoyi/files/ terbuat agar native_init.log bisa masuk
            File extDir = context.getExternalFilesDir(null);
            if (extDir != null) {
                if (!extDir.exists()) extDir.mkdirs();
                File internalMirror = new File(extDir, LOG_NAME);
                try (FileWriter fw = new FileWriter(internalMirror, true)) {
                    fw.write(entry);
                }
            }

            // 2. Tulis ke /sdcard/Download/twoyi_runtime.log via MediaStore (tembus Android 16 tanpa izin)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                android.content.ContentResolver resolver = context.getContentResolver();
                android.net.Uri collection = android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI;
                android.net.Uri fileUri = null;

                try (android.database.Cursor c = resolver.query(
                        collection,
                        new String[]{android.provider.MediaStore.Downloads._ID},
                        android.provider.MediaStore.Downloads.DISPLAY_NAME + "=?",
                        new String[]{LOG_NAME},
                        null)) {
                    if (c != null && c.moveToFirst()) {
                        long id = c.getLong(0);
                        fileUri = android.content.ContentUris.withAppendedId(collection, id);
                    }
                }

                if (fileUri == null) {
                    android.content.ContentValues values = new android.content.ContentValues();
                    values.put(android.provider.MediaStore.Downloads.DISPLAY_NAME, LOG_NAME);
                    values.put(android.provider.MediaStore.Downloads.MIME_TYPE, "text/plain");
                    values.put(android.provider.MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    fileUri = resolver.insert(collection, values);
                }

                if (fileUri != null) {
                    try (java.io.OutputStream os = resolver.openOutputStream(fileUri, "wa")) {
                        if (os != null) {
                            os.write(entry.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
