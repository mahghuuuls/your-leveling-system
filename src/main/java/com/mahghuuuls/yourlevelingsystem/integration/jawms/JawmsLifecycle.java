package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Player lifecycle for the JAWMS integration: a login, respawn or dimension change starts a new
 * JAWMS profile generation that waits for this mod's readiness; logout drops the player's state.
 * Every JAWMS call goes through the guard.
 */
public final class JawmsLifecycle {

    /** How often each player's readiness is checked for generations no event announces. */
    static final int CHECK_EVERY_TICKS = 20;

    private final PlayerTotals totals;
    private final ManaReadiness readiness;
    private final JawmsDebug debug;
    private final JawmsGuard guard;

    JawmsLifecycle(PlayerTotals totals, ManaReadiness readiness, JawmsDebug debug, JawmsGuard guard) {
        this.totals = totals;
        this.readiness = readiness;
        this.debug = debug;
        this.guard = guard;
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        started(event.player);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        started(event.player);
    }

    @SubscribeEvent
    public void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        started(event.player);
    }

    private void started(EntityPlayer player) {
        if (player instanceof EntityPlayerMP) {
            readiness.expect((EntityPlayerMP) player);
            debug.changed((EntityPlayerMP) player);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP) || guard.off()) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        if (readiness.waiting(player.getUniqueID())) {
            guard.run("the mana readiness", () -> readiness.tick(player));
        } else if (player.ticksExisted % CHECK_EVERY_TICKS == 0 && totals.known(player.getUniqueID())) {
            guard.run("the mana readiness", () -> readiness.publish(player));
        }
        debug.tick(player);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        totals.forget(event.player.getUniqueID());
        readiness.forget(event.player.getUniqueID());
        debug.forget(event.player.getUniqueID());
    }
}
