package com.mahghuuuls.yourlevelingsystem.integration;

import java.util.function.Consumer;

/**
 * Runs one provider's registration so that a failure, such as a provider build whose API changed,
 * turns off only that provider: its stats are forgotten and mappings to them get a warning that
 * names the reason. A failure when a stat is set later is caught where stats are set.
 */
final class IntegrationGuard {

    private IntegrationGuard() {
    }

    /** Returns true when {@code registration} completed. */
    static boolean register(String modName, String provider, ProviderStatus status, Consumer<String> warnings, Runnable registration) {
        try {
            registration.run();
            return true;
        } catch (RuntimeException | LinkageError e) {
            status.failed(provider, "the " + modName + " integration is turned off");
            warnings.accept("The " + modName + " integration is turned off: registering its stats failed with " + e
                    + ". The game goes on without it.");
            return false;
        }
    }
}
