package com.logassistant.app.data;

import com.logassistant.app.domain.CommandResult;
import com.logassistant.app.domain.CommandSpec;

import java.io.IOException;
import java.io.OutputStream;

public interface CommandExecutor {
    CommandResult execute(CommandSpec command, long timeoutMs) throws IOException, InterruptedException;
    void stream(CommandSpec command, OutputStream output, long deadlineMs) throws IOException, InterruptedException;
    boolean isAvailable();
    String getDisplayName();
}
