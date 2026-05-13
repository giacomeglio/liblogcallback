package com.github.giacomeglio.liblogcallback;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Process;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.RandomAccessFile;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

public class LogSingleton {
    private static LogSingleton mInstance;

    static {
        System.loadLibrary("jnicallback");
    }

    private final int pid = Process.myPid();
    private final List<MyLog> queue = new ArrayList<>();
    private long length = 0;
    private long limit;
    private File file;
    private RandomAccessFile raf;
    private RandomAccessFile rafex;
    private File dir;
    private boolean done;
    private LogViewListener mLogViewListener;

    public static LogSingleton getInstance() {
        if (mInstance == null) {
            mInstance = new LogSingleton();
        }
        return mInstance;
    }

    public void addLogViewListener(LogViewListener listener) {
        mLogViewListener = listener;
    }

    /**
     * Initialize the singleton
     *
     * @param context The Context in which this Singleton should start
     * @param isCache Application specific cache or data directory
     * @param MB      The maximum size in MB of the daily rolling log files
     */
    public void initialize(Context context, boolean isCache, int MB) {
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(@NonNull Thread thread, @NonNull Throwable exception) {
                StringWriter stackTrace = new StringWriter();
                exception.printStackTrace(new PrintWriter(stackTrace));
                writeEx(stackTrace);
                Intent intent = new Intent(context, ExceptionActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                intent.putExtra("error", getString(stackTrace));
                context.startActivity(intent);
                Process.killProcess(pid);
                System.exit(1);
            }

            private void writeEx(StringWriter stackTrace) {
                try {
                    String string = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date()) + " " + pid + " E AndroidRuntime FATAL EXCEPTION: main" + '\n' + "Process: " + context.getPackageName() + ", PID: " + pid + '\n' + stackTrace + '\n';
                    byte[] arb = string.getBytes(StandardCharsets.UTF_8);
                    rafex.write(arb);
                } catch (IOException ignored) {
                }
            }

            @NonNull
            private String getString(StringWriter stackTrace) {
                char LINE_SEPARATOR = '\n';
                return "************ CAUSE OF ERROR ************\n\n" +
                        stackTrace +
                        "\n************ DEVICE INFORMATION ************\n" +
                        "Brand: " +
                        Build.BRAND +
                        LINE_SEPARATOR +
                        "Device: " +
                        Build.DEVICE +
                        LINE_SEPARATOR +
                        "Model: " +
                        Build.MODEL +
                        LINE_SEPARATOR +
                        "Id: " +
                        Build.ID +
                        LINE_SEPARATOR +
                        "Product: " +
                        Build.PRODUCT +
                        LINE_SEPARATOR +
                        "\n************ FIRMWARE ************\n" +
                        "SDK: " +
                        Build.VERSION.SDK +
                        LINE_SEPARATOR +
                        "Release: " +
                        Build.VERSION.RELEASE +
                        LINE_SEPARATOR +
                        "Incremental: " +
                        Build.VERSION.INCREMENTAL +
                        LINE_SEPARATOR;
            }
        });
        try {
            dir = new File(isCache ? context.getCacheDir() : context.getFilesDir(), "liblog");
            if (!dir.exists()) {
                dir.mkdir();
            }
            File[] files = dir.listFiles();
            Arrays.sort(files, Comparator.comparingLong(File::lastModified));
            List<String> children = Arrays.stream(files)
                    .filter(file -> file.getName().startsWith("log-"))
                    .map(File::getName)
                    .collect(Collectors.toList());
            String date = new SimpleDateFormat("yyyyMMdd").format(new Date());
            int n = 1;
            if (!children.isEmpty()) {
                String s = children.get(children.size() - 1);
                String d = s.substring(4, 12);
                n = date.equals(d) ? Integer.parseInt(s.substring(s.indexOf('_') + 1, s.indexOf('.'))) : 1;
            }
            String string = "log-" + date + "_";
            file = new File(dir, string + n + ".txt");
            limit = 1048576L * MB;
            if (file.length() > limit) {
                file = new File(dir, string + (n + 1) + ".txt");
            }
            raf = new RandomAccessFile(file, "rw");
            long pos = raf.length();
            length += pos;
            raf.seek(pos);
            File filex = new File(dir, "exception.txt");
            rafex = new RandomAccessFile(filex, "rw");
            rafex.seek(rafex.length());
            done = true;
        } catch (IOException ignored) {
        }
    }

    public File getDir() {
        return dir;
    }

    public List<MyLog> getQueue() {
        return queue;
    }

    private Object toBean(JSONObject jobject, Object object) throws JSONException, IllegalAccessException {
        for (Field field : object.getClass().getDeclaredFields()) {
            field.setAccessible(true);
            field.set(object, jobject.get(field.getName()));
        }
        return object;
    }

    @Keep
    private void updateLog(String[] logArray) throws JSONException, IllegalAccessException, IOException {
        if (done) {
            JSONObject jobject = new JSONObject();
            jobject.put("time", new Date().getTime());
            jobject.put("pid", pid);
            jobject.put("priority", logArray[0]);
            jobject.put("tag", logArray[1].isEmpty() ? "<no-tag>" : logArray[1]);
            jobject.put("msg", logArray[2]);
            MyLog model = (MyLog) toBean(jobject, new MyLog());
            byte[] arb = (model + "\n").getBytes(StandardCharsets.UTF_8);
            length += arb.length;
            if (length > limit) {
                length = 0;
                String s = file.getName();
                int beginIndex = s.indexOf('_') + 1;
                int endIndex = s.indexOf('.');
                int n = Integer.parseInt(s.substring(beginIndex, endIndex));
                String child = s.substring(0, beginIndex) + (n + 1) + s.substring(endIndex);
                file = new File(dir, child);
                raf = new RandomAccessFile(file, "rw");
            }
            raf.write(arb);
            queue.add(0, model);
            if (mLogViewListener != null) {
                mLogViewListener.onLogView(model);
            }
        }
    }

    @Keep
    @RequiresApi(api = Build.VERSION_CODES.R)
    public native int getMinimumPriority();

    /**
     * Set the new minimum priority for logging
     *
     * @param priorityChar May be {D - Debug}, {I - Informational}, {W - Warning}, {E - Error}, {A - Assert}, {S - Silent}
     *                     or other for Verbose logging (should not be used for a release apk).
     */
    @Keep
    @RequiresApi(api = Build.VERSION_CODES.R)
    public native void setMinimumPriority(char priorityChar);

    /**
     * Start the logger callback function
     */
    @Keep
    @RequiresApi(api = Build.VERSION_CODES.R)
    public native void startLogger();

    public interface LogViewListener {
        void onLogView(MyLog model);
    }
}
