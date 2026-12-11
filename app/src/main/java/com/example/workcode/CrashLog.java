package com.example.workcode;

import android.content.Context;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Пишет стек исключений в crash.log, чтобы причину можно было прочитать без logcat. */
final class CrashLog {

    private static final Object LOCK = new Object();
    private static final long MAX_BYTES = 200_000L;
    private static String lastKey;

    private CrashLog() {
    }

    /** Записывает ошибку один раз на уникальный стек, чтобы не раздувать файл. */
    static void writeOnce(Context context, Throwable t) {
        String key = keyOf(t);
        synchronized (LOCK) {
            if (key.equals(lastKey)) return;
            lastKey = key;
        }
        write(context, t);
    }

    static void write(Context context, Throwable t) {
        if (context == null) return;
        synchronized (LOCK) {
            try {
                File dir = context.getExternalFilesDir(null);
                if (dir == null) dir = context.getFilesDir();
                if (dir == null) return;
                File file = new File(dir, "crash.log");
                if (file.exists() && file.length() > MAX_BYTES) {
                    //noinspection ResultOfMethodCallIgnored
                    file.delete();
                }
                StringWriter sw = new StringWriter();
                t.printStackTrace(new PrintWriter(sw));
                String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                        .format(new Date());
                try (FileWriter fw = new FileWriter(file, true)) {
                    fw.write("=== " + stamp + " ===\n");
                    fw.write(sw.toString());
                    fw.write("\n");
                }
            } catch (Throwable ignored) {
                // Лог не должен сам ронять приложение.
            }
        }
    }

    static String keyOf(Throwable t) {
        StackTraceElement[] st = t.getStackTrace();
        String where = st.length > 0 ? st[0].toString() : "?";
        return t.getClass().getName() + "@" + where;
    }
}
