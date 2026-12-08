package com.mahghuuuls.yourlevelingsystem.server.progression;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.event.entity.player.PlayerPickupXpEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Turns newly earned vanilla XP points into keyless custom XP grants. It reads each online
 * player's vanilla XP total at the end of the player's server tick; it never changes vanilla XP.
 * The server session registers it only when {@code vanilla_xp_mirror_enabled} is true.
 *
 * <p>The orbs a dying player drops carry XP that was already credited. The mirror marks them with
 * an entity tag, which is saved with the orb, and a marked orb picked up by anyone gives no
 * custom XP.
 *
 * <p>All handlers run on the logical server thread. Fake players are ignored.
 */
public final class VanillaXpMirror {

    /** Entity tag on the XP orbs a dying player drops. */
    static final String DEATH_DROP_TAG = "yourlevelingsystem.death_drop";

    private final GrantService grants;
    private final double rate;
    private final DebugLog debug;
    private final Map<UUID, VanillaXpBaseline> baselines = new HashMap<UUID, VanillaXpBaseline>();
    /** Points of a player's death drop whose orbs are being spawned right now; 0 at all other times. */
    private int deathDropToMark;

    public VanillaXpMirror(GrantService grants, double rate, DebugLog debug) {
        this.grants = grants;
        this.rate = rate;
        this.debug = debug;
    }

    private static boolean isRealPlayer(Object entity) {
        return entity instanceof EntityPlayerMP && !(entity instanceof FakePlayer);
    }

    /** The total at login is the starting point: XP earned before this session gives nothing. */
    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (isRealPlayer(event.player)) {
            baselines.put(event.player.getUniqueID(), new VanillaXpBaseline(event.player.experienceTotal));
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !isRealPlayer(event.player)) {
            return;
        }
        EntityPlayer player = event.player;
        UUID id = player.getUniqueID();
        VanillaXpBaseline baseline = baselines.get(id);
        if (baseline == null) {
            // A player this handler did not see log in: start from now.
            baselines.put(id, new VanillaXpBaseline(player.experienceTotal));
            return;
        }
        long amount = baseline.observe(player.experienceTotal, rate);
        if (amount > 0) {
            grants.grant(GrantRequest.forPlayer(id, amount, null), GrantSource.VANILLA);
        }
    }

    /** Vanilla spawns a dying player's orbs right after this event, in the same call. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onExperienceDrop(LivingExperienceDropEvent event) {
        if (isRealPlayer(event.getEntityLiving())) {
            deathDropToMark = Math.max(0, event.getDroppedExperience());
            if (debug.enabled()) {
                debug.log("vanilla mirror death drop player=%s points=%d", event.getEntityLiving().getName(), deathDropToMark);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (deathDropToMark > 0 && event.getEntity() instanceof EntityXPOrb && !event.getWorld().isRemote) {
            EntityXPOrb orb = (EntityXPOrb) event.getEntity();
            orb.addTag(DEATH_DROP_TAG);
            deathDropToMark = Math.max(0, deathDropToMark - orb.xpValue);
        }
    }

    /** Clears a mark request left over when another mod cancelled the orbs' spawn. */
    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            deathDropToMark = 0;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPickupXp(PlayerPickupXpEvent event) {
        if (!isRealPlayer(event.getEntityPlayer()) || !event.getOrb().getTags().contains(DEATH_DROP_TAG)) {
            return;
        }
        VanillaXpBaseline baseline = baselines.get(event.getEntityPlayer().getUniqueID());
        if (baseline != null) {
            baseline.pickedUpDeathDrop(event.getOrb().xpValue);
            if (debug.enabled()) {
                debug.log("vanilla mirror death drop orb picked up player=%s points=%d", event.getEntityPlayer().getName(),
                        event.getOrb().xpValue);
            }
        }
    }

    /**
     * Respawn and the return from the End make a new player entity. Counting restarts from its total
     * before its first tick, so an orb it picks up on that tick is still measured from there.
     */
    @SubscribeEvent
    public void onPlayerClone(Clone event) {
        if (!isRealPlayer(event.getEntityPlayer())) {
            return;
        }
        VanillaXpBaseline baseline = baselines.get(event.getEntityPlayer().getUniqueID());
        if (baseline != null) {
            baseline.restartAt(event.getEntityPlayer().experienceTotal);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (isRealPlayer(event.player)) {
            baselines.remove(event.player.getUniqueID());
        }
    }
}
