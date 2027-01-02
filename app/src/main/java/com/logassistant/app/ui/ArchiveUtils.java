package com.logassistant.app.ui;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ArchiveUtils {
    private ArchiveUtils() {}

    public static File zip(File directory, File destination) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(destination)))) {
            add(directory, directory, zip);
        }
        return destination;
    }

    private static void add(File root, File file, ZipOutputStream zip) throws IOException {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                Arrays.sort(children, new Comparator<File>() {
                    @Override public int compare(File left, File right) {
                        return left.getName().compareTo(right.getName());
                    }
                });
                for (File child : children) add(root, child, zip);
            }
            return;
        }
        String relative = root.toURI().relativize(file.toURI()).getPath();
        zip.putNextEntry(new ZipEntry(relative));
        try (BufferedInputStream input = new BufferedInputStream(new FileInputStream(file))) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) >= 0) zip.write(buffer, 0, read);
        }
        zip.closeEntry();
    }
}
