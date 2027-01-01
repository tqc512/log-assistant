package com.logassistant.app.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A shell command plus the reason it is collected. Keeping this structured makes auditing easy. */
public final class CommandSpec {
    private final String label;
    private final List<String> arguments;
    private final boolean rootOnly;

    public CommandSpec(String label, List<String> arguments, boolean rootOnly) {
        this.label = label;
        this.arguments = Collections.unmodifiableList(new ArrayList<>(arguments));
        this.rootOnly = rootOnly;
    }

    public String getLabel() { return label; }
    public List<String> getArguments() { return arguments; }
    public boolean isRootOnly() { return rootOnly; }
    public String asCommandLine() { return String.join(" ", arguments); }
}
