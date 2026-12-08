package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import java.util.function.Consumer;

/**
 * Runs JAWMS calls made from this mod's event handlers, outside the guards around registration and
 * {@code Stat.apply}. The first failure, such as a JAWMS build whose API changed, turns these
 * handlers off with one warning, so the server and the rest of the mod go on. Server thread only.
 */
final class JawmsGuard {

    private final Consumer<String> warnings;
    private boolean off;

    JawmsGuard(Consumer<String> warnings) {
        this.warnings = warnings;
    }

    boolean off() {
        return off;
    }

    /** Runs {@code call} unless the handlers are off; turns them off when it fails. */
    void run(String what, Runnable call) {
        if (off) {
            return;
        }
        try {
            call.run();
        } catch (RuntimeException | LinkageError e) {
            off = true;
            warnings.accept("The JAWMS readiness and debug handlers are turned off: " + what + " failed with " + e
                    + ". JAWMS stats still apply; JAWMS may hold new mana profiles until its own deadline.");
        }
    }
}
