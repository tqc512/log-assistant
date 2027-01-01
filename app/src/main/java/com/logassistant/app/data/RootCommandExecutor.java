package com.logassistant.app.data;

import com.logassistant.app.domain.CommandResult;
import com.logassistant.app.domain.CommandSpec;

/** Root transport. The app never assumes root: capability is probed and shown to the user. */
public final class RootCommandExecutor extends ShellCommandExecutor {
    private Boolean granted;

    public RootCommandExecutor() { super(true); }

    public synchronized boolean hasRoot() {
        if (granted != null) return granted;
        try {
            CommandResult result = execute(new CommandSpec("root-check", java.util.Arrays.asList("id"), true), 3000);
            granted = result.isSuccess() && result.getStdout().contains("uid=0");
        } catch (Exception ignored) {
            granted = false;
        }
        return granted;
    }
}
