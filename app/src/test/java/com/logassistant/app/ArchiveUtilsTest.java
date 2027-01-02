package com.logassistant.app;

import com.logassistant.app.ui.ArchiveUtils;

import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.Assert.assertEquals;

public class ArchiveUtilsTest {
    @Test public void writesFilesInStableNameOrder() throws Exception {
        File root = Files.createTempDirectory("log-assistant-archive").toFile();
        File destination = new File(root, "out.zip");
        write(new File(root, "z.txt"), "z");
        write(new File(root, "a.txt"), "a");
        ArchiveUtils.zip(root, destination);
        List<String> names = new ArrayList<>();
        try (ZipInputStream input = new ZipInputStream(Files.newInputStream(destination.toPath()))) {
            ZipEntry entry;
            while ((entry = input.getNextEntry()) != null) if (!entry.isDirectory() && !entry.getName().equals("out.zip")) names.add(entry.getName());
        }
        assertEquals("a.txt", names.get(0));
        assertEquals("z.txt", names.get(1));
    }

    private static void write(File file, String value) throws Exception {
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(value.getBytes(StandardCharsets.UTF_8));
        }
    }
}
