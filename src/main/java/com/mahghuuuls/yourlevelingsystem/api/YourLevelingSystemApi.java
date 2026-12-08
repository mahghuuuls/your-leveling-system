package com.mahghuuuls.yourlevelingsystem.api;

import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;

/**
 * The public entry point of Your Leveling System for other mods. Call it only when the mod is
 * loaded ({@code Loader.isModLoaded("yourlevelingsystem")}), from the class that holds your
 * integration, so your mod still loads without it.
 */
public final class YourLevelingSystemApi {

    private static Backend backend;

    private YourLevelingSystemApi() {
    }

    /**
     * Registers a stat as a mapping target or a display-only stat. Call it during
     * {@code FMLInitializationEvent} or {@code FMLPostInitializationEvent}; registration closes when
     * the first server starts.
     *
     * @throws IllegalArgumentException when the ID is not {@code provider:stat} in lower case
     *         letters, digits and _, when another stat already has the ID, or when a value is missing
     * @throws IllegalStateException before Your Leveling System's pre-initialization or after
     *         registration closed
     */
    public static void registerStat(Stat stat) {
        if (backend == null) {
            throw new IllegalStateException("Your Leveling System is not ready; register stats during initialization or post-initialization");
        }
        backend.registerStat(stat);
    }

    /**
     * Installs the implementation. Your Leveling System calls this once during its own
     * pre-initialization; other mods must not.
     */
    public static void install(Backend implementation) {
        if (backend != null) {
            throw new IllegalStateException("the Your Leveling System API is already installed");
        }
        backend = implementation;
    }

    /** What Your Leveling System implements behind this class. */
    public interface Backend {

        void registerStat(Stat stat);
    }
}
