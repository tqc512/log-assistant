package com.logassistant.app.data;

import android.content.Context;
import android.os.Environment;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;

/** Lightweight index of completed and in-progress capture directories. */
public final class CaptureHistory {
    private CaptureHistory() { }

    public static List<Entry> list(Context context) {
        File documents = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (documents == null) return new ArrayList<>();
        File root = new File(documents, "captures");
        File[] directories = root.listFiles(File::isDirectory);
        if (directories == null || directories.length == 0) return new ArrayList<>();
        Arrays.sort(directories, new Comparator<File>() {
            @Override public int compare(File left, File right) {
                long rightTime = captureTime(right);
                long leftTime = captureTime(left);
                int byCaptureTime = Long.compare(rightTime, leftTime);
                return byCaptureTime != 0 ? byCaptureTime : Long.compare(right.lastModified(), left.lastModified());
            }
        });
        List<Entry> result = new ArrayList<>();
        for (File directory : directories) result.add(new Entry(directory, bytes(directory), new File(directory, "COMPLETE.txt").isFile()));
        return result;
    }

    public static long totalBytes(Context context) {
        long total = 0L;
        for (Entry entry : list(context)) total += entry.getBytes();
        return total;
    }

    public static int deleteCompleted(Context context) {
        int deleted = 0;
        for (Entry entry : list(context)) {
            if (!entry.isComplete()) continue;
            if (deleteRecursively(entry.getDirectory())) deleted++;
        }
        return deleted;
    }

    private static boolean deleteRecursively(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) deleteRecursively(child);
        }
        return file.delete();
    }

    private static long bytes(File directory) {
        File[] files = directory.listFiles();
        long total = 0;
        if (files != null) for (File file : files) total += file.isDirectory() ? bytes(file) : file.length();
        return total;
    }

    /** Keeps a renamed file inside its original capture position instead of moving the whole run. */
    private static long captureTime(File directory) {
        String name = directory.getName();
        if (name.length() >= 15) {
            try {
                SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US);
                format.setLenient(false);
                return format.parse(name.substring(0, 15)).getTime();
            } catch (ParseException ignored) { }
        }
        return directory.lastModified();
    }

    public static final class Entry {
        private final File directory;
        private final long bytes;
        private final boolean complete;

        Entry(File directory, long bytes, boolean complete) {
            this.directory = directory;
            this.bytes = bytes;
            this.complete = complete;
        }

        public File getDirectory() { return directory; }
        public long getBytes() { return bytes; }
        public boolean isComplete() { return complete; }
        public long getCapturedAt() { return captureTime(directory); }
    }
}
