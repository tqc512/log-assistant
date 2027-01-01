package com.logassistant.app.domain;

public final class CommandResult {
    private final int exitCode;
    private final String stdout;
    private final String stderr;
    private final long durationMs;

    public CommandResult(int exitCode, String stdout, String stderr, long durationMs) {
        this.exitCode = exitCode;
        this.stdout = stdout == null ? "" : stdout;
        this.stderr = stderr == null ? "" : stderr;
        this.durationMs = durationMs;
    }

    public int getExitCode() { return exitCode; }
    public String getStdout() { return stdout; }
    public String getStderr() { return stderr; }
    public long getDurationMs() { return durationMs; }
    public boolean isSuccess() { return exitCode == 0; }
}
