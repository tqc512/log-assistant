package com.logassistant.app;

import com.logassistant.app.domain.CaptureOptions;
import com.logassistant.app.domain.CommandBuilder;
import com.logassistant.app.domain.CommandSpec;

import org.junit.Test;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

import static org.junit.Assert.assertTrue;

public class CommandBuilderTest {
    @Test public void buildsOneCommandPerSelectedPackage() {
        CaptureOptions options = new CaptureOptions(EnumSet.of(CaptureOptions.LogType.MAIN), Arrays.asList("com.example.one", "com.example.two"), CaptureOptions.CaptureMode.HISTORY, 8_000_000, 5);
        List<CommandSpec> commands = CommandBuilder.forCapture(options, false);
        assertTrue(commands.stream().anyMatch(c -> c.getLabel().contains("com_example_one")));
        assertTrue(commands.stream().anyMatch(c -> c.getLabel().contains("com_example_two")));
    }

    @Test public void rootAddsKernelSources() {
        CaptureOptions options = new CaptureOptions(EnumSet.of(CaptureOptions.LogType.MAIN), "", false, 8_000_000, 5);
        assertTrue(CommandBuilder.forCapture(options, true).stream().anyMatch(c -> c.getLabel().equals("kernel-buffer")));
    }

    @Test public void continuousModeDoesNotDumpOnlyOnce() {
        CaptureOptions options = new CaptureOptions(EnumSet.of(CaptureOptions.LogType.MAIN), java.util.Collections.emptyList(), CaptureOptions.CaptureMode.CONTINUOUS, 8_000_000, 5);
        assertTrue(CommandBuilder.forCapture(options, false).get(0).asCommandLine().contains("-T 1"));
    }

    @Test public void historyTimestampStaysOneShellArgument() {
        CaptureOptions options = new CaptureOptions(EnumSet.of(CaptureOptions.LogType.MAIN), java.util.Collections.emptyList(), CaptureOptions.CaptureMode.HISTORY, 8_000_000, 5, 60, "最近 1 小时");
        assertTrue(CommandBuilder.forCapture(options, false).get(0).asCommandLine().matches(".*-T '\\d{2}-\\d{2} \\d{2}:.*'.*"));
    }
}
