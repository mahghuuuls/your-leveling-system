package com.mahghuuuls.yourlevelingsystem.server.progression;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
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
 * <p>All handlers run on the logical server thread. Fake players are ignored.
 */
public final class VanillaXpMirror {

    /** Vanilla XP orbs despawn after this many ticks (five minutes). */
    static final int ORB_LIFETIME_TICKS = 6000;

    private final GrantService grants;
    private final double rate;
    private final Map<UUID, VanillaXpBaseline> baselines = new HashMap<UUID, VanillaXpBaseline>();

    public VanillaXpMirror(GrantService grants, double rate) {
        this.grants = grants;
        this.rate = rate;
    }

    private static boolean isRealPlayer(EntityPlayer player) {
        return player instanceof EntityPlayerMP && !(player instanceof FakePlayer);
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
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        UUID id = player.getUniqueID();
        VanillaXpBaseline baseline = baselines.get(id);
        if (baseline == null) {
            // A player this handler did not see log in: start from now.
            baselines.put(id, new VanillaXpBaseline(player.experienceTotal));
            return;
        }
        long amount = baseline.observe(player.experienceTotal, rate, player.getServer().getTickCounter());
        if (amount > 0) {
            grants.grant(GrantRequest.forPlayer(id, amount, null), GrantSource.VANILLA);
        }
    }

    /** The orbs a dying player drops are XP that was already credited; picking them up again gives nothing. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onExperienceDrop(LivingExperienceDropEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayer) || !isRealPlayer((EntityPlayer) event.getEntityLiving())) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
        VanillaXpBaseline baseline = baselines.get(player.getUniqueID());
        if (baseline != null) {
            baseline.addDeathDrop(event.getDroppedExperience(), player.getServer().getTickCounter() + ORB_LIFETIME_TICKS);
        }
    }

    /**
     * Respawn and the return from the End make a new player entity. Counting restarts from its total
     * before its first tick, so orbs it picks up on that tick are still measured against the allowance.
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
        baselines.remove(event.player.getUniqueID());
    }
}
