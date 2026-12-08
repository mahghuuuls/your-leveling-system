package com.mahghuuuls.yourlevelingsystem.server.progression;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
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
 * <p>All handlers run on the logical server thread.
 */
public final class VanillaXpMirror {

    private final GrantService grants;
    private final double rate;
    private final Map<UUID, VanillaXpBaseline> baselines = new HashMap<UUID, VanillaXpBaseline>();

    public VanillaXpMirror(GrantService grants, double rate) {
        this.grants = grants;
        this.rate = rate;
    }

    /** The total at login is the starting point: XP earned before this session gives nothing. */
    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            baselines.put(event.player.getUniqueID(), new VanillaXpBaseline(event.player.experienceTotal));
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) {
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

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        baselines.remove(event.player.getUniqueID());
    }
}
