package com.mahghuuuls.yourlevelingsystem.server.debug;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * The debug view: server log lines that let a pack author see grants and bonuses. One switch for
 * the whole session; when it is off no line is written and no message string is built.
 */
public final class DebugLog {

    private static final String PREFIX = "[debug view] ";

    private final boolean enabled;
    private final Consumer<String> sink;

    public DebugLog(boolean enabled, Consumer<String> sink) {
        this.enabled = enabled;
        this.sink = sink;
    }

    /** Check this first on frequent paths, so the arguments are not built when the view is off. */
    public boolean enabled() {
        return enabled;
    }

    /** Writes one line formatted with {@link String#format}, only when the view is on. */
    public void log(String format, Object... args) {
        if (enabled) {
            sink.accept(PREFIX + String.format(Locale.ROOT, format, args));
        }
    }
}
