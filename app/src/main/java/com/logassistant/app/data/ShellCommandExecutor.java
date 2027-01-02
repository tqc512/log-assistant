package com.logassistant.app.data;

import com.logassistant.app.domain.CommandResult;
import com.logassistant.app.domain.CommandSpec;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Executes through the local Android shell. It is the fallback transport for ADB mode. */
public class ShellCommandExecutor implements CommandExecutor {
    private final boolean root;

    public ShellCommandExecutor(boolean root) { this.root = root; }

    @Override public CommandResult execute(CommandSpec command, long timeoutMs) throws IOException, InterruptedException {
        long start = System.currentTimeMillis();
        Process process = startProcess(command);
        StringBuilder stdout = new StringBuilder();
        StringBuilder stderr = new StringBuilder();
        Thread out = drain(process.getInputStream(), stdout);
        Thread err = drain(process.getErrorStream(), stderr);
        boolean finished = waitForProcess(process, timeoutMs);
        if (!finished) {
            process.destroy();
            out.join(500);
            err.join(500);
            return new CommandResult(124, stdout.toString(), "命令超时\n" + stderr, System.currentTimeMillis() - start);
        }
        out.join(1000);
        err.join(1000);
        return new CommandResult(process.exitValue(), stdout.toString(), stderr.toString(), System.currentTimeMillis() - start);
    }

    @Override public void stream(CommandSpec command, OutputStream output, long deadlineMs) throws IOException, InterruptedException {
        Process process = startProcess(command);
        Thread stderr = drain(process.getErrorStream(), new StringBuilder());
        byte[] buffer = new byte[8192];
        try (InputStream input = process.getInputStream()) {
            int read;
            while ((read = input.read(buffer)) >= 0) {
                output.write(buffer, 0, read);
                output.flush();
                if (System.currentTimeMillis() >= deadlineMs) break;
            }
        } finally {
            process.destroy();
            waitForProcess(process, 2000L);
            stderr.join(500);
        }
    }

    protected Process startProcess(CommandSpec command) throws IOException {
        String line = command.asCommandLine();
        if (root) {
            return new ProcessBuilder("su", "-c", line).redirectErrorStream(false).start();
        }
        return new ProcessBuilder("sh", "-c", line).redirectErrorStream(false).start();
    }

    private static Thread drain(InputStream input, StringBuilder destination) {
        Thread thread = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) destination.append(line).append('\n');
            } catch (IOException ignored) { }
        }, "log-assistant-drain");
        thread.start();
        return thread;
    }

    private static boolean waitForProcess(Process process, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + Math.max(0L, timeoutMs);
        while (true) {
            try {
                process.exitValue();
                return true;
            } catch (IllegalThreadStateException ignored) {
                if (System.currentTimeMillis() >= deadline) return false;
                Thread.sleep(Math.min(50L, Math.max(1L, deadline - System.currentTimeMillis())));
            }
        }
    }

    @Override public boolean isAvailable() { return true; }
    @Override public String getDisplayName() { return root ? "Root shell" : "本地 shell（未授权 ADB）"; }
}
