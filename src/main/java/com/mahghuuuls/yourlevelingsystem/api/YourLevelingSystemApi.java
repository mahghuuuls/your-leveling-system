package com.mahghuuuls.yourlevelingsystem.api;

import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.weapon.WeaponScalingEvent;
import net.minecraftforge.fml.common.eventhandler.EventBus;

/**
 * The public entry point of Your Leveling System for other mods. Call it only when the mod is
 * loaded ({@code Loader.isModLoaded("yourlevelingsystem")}), from the class that holds your
 * integration, so your mod still loads without it.
 */
public final class YourLevelingSystemApi {

    private static Backend backend;

    /**
     * Its exception handler logs nothing: Your Leveling System catches a listener's failure after
     * the post and logs one warning per listener class itself.
     */
    private static final EventBus WEAPON_SCALING_BUS = new EventBus((bus, event, listeners, index, error) -> {
    });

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
     * Grants custom XP with the same rules as the {@code /yls grant} command: the destination
     * pool, a positive amount and an optional grant key (see {@link GrantRequest}). An invalid
     * request is not an exception: the result is {@link GrantResult.Outcome#REFUSED} with a reason,
     * and nothing changes. A counted grant is saved and sent to the clients that show that pool.
     *
     * <p>Call it on the logical server thread while a server runs, from
     * {@code FMLServerStartedEvent} until the server stops, for example from a server-side event
     * handler or a command. During {@code FMLServerStartingEvent} it may not be ready yet. From
     * another thread, schedule the call on the server first ({@code server.addScheduledTask}).
     *
     * @return what the grant did and the destination pool's level and XP afterwards
     * @throws IllegalArgumentException when {@code request} is null
     * @throws IllegalStateException before Your Leveling System's pre-initialization, when no
     *         server runs, or when called from a thread other than the logical server thread
     */
    public static GrantResult grant(GrantRequest request) {
        if (backend == null) {
            throw new IllegalStateException("Your Leveling System is not ready");
        }
        return backend.grant(request);
    }

    /**
     * Installs the implementation. Your Leveling System calls this once during its own
     * pre-initialization; other mods must not.
     */
    /**
     * The event bus that {@link WeaponScalingEvent} is posted on. Register a listener object with
     * {@code @SubscribeEvent} methods here, not on {@code MinecraftForge.EVENT_BUS}, on both sides,
     * for example during pre-initialization:
     * {@code YourLevelingSystemApi.weaponScalingBus().register(new MyListener());}.
     * Available at any time, also before Your Leveling System has initialized.
     */
    public static EventBus weaponScalingBus() {
        return WEAPON_SCALING_BUS;
    }

    public static void install(Backend implementation) {
        if (backend != null) {
            throw new IllegalStateException("the Your Leveling System API is already installed");
        }
        backend = implementation;
    }

    /** What Your Leveling System implements behind this class. */
    public interface Backend {

        void registerStat(Stat stat);

        GrantResult grant(GrantRequest request);
    }
}
