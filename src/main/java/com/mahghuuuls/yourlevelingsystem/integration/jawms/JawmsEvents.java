package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import com.mahghuuuls.jawms.api.ManaApi;
import com.mahghuuuls.jawms.api.ManaContribution;
import com.mahghuuuls.jawms.api.ManaContributionExplanation;
import com.mahghuuuls.jawms.api.ManaProfileExplanation;
import com.mahghuuuls.jawms.api.ManaPublicState;
import com.mahghuuuls.jawms.api.ManaStateChangeEvent;
import electroblob.wizardry.constants.Element;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Player lifecycle for the JAWMS integration, and its debug-view lines: one for each change of a
 * player's maximum mana, and one with the profile JAWMS accepted after this mod's totals changed or
 * after a login, respawn or dimension change.
 */
public final class JawmsEvents {

    /** JAWMS evaluates at the end of a player tick; the profile line waits this long for it. */
    private static final int EXPLAIN_AFTER_TICKS = 2;
    private static final int EXPLAIN_GIVE_UP_TICKS = 120;

    private final PlayerTotals totals;
    private final ManaReadiness readiness;
    private final Consumer<String> debug;
    private final Map<UUID, Integer> explain = new HashMap<UUID, Integer>();

    JawmsEvents(PlayerTotals totals, ManaReadiness readiness, Consumer<String> debug) {
        this.totals = totals;
        this.readiness = readiness;
        this.debug = debug;
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            readiness.expect((EntityPlayerMP) event.player);
            changed((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            readiness.expect((EntityPlayerMP) event.player);
            changed((EntityPlayerMP) event.player);
        }
    }

    @SubscribeEvent
    public void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            readiness.expect((EntityPlayerMP) event.player);
            changed((EntityPlayerMP) event.player);
        }
    }

    /**
     * This mod's totals for the player changed, or the player has a new profile: write the
     * accepted profile once JAWMS has it.
     */
    void changed(EntityPlayerMP player) {
        explain.put(player.getUniqueID(), 0);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) {
            return;
        }
        if (readiness.hasWaiting()) {
            readiness.tick((EntityPlayerMP) event.player);
        }
        if (!explain.isEmpty()) {
            explainProfile((EntityPlayerMP) event.player);
        }
    }

    private void explainProfile(EntityPlayerMP player) {
        Integer ticks = explain.get(player.getUniqueID());
        if (ticks == null) {
            return;
        }
        if (ticks < EXPLAIN_AFTER_TICKS) {
            explain.put(player.getUniqueID(), ticks + 1);
            return;
        }
        ManaProfileExplanation profile;
        try {
            profile = ManaApi.explainManaProfile(player);
        } catch (IllegalStateException notAcceptedYet) {
            if (ticks >= EXPLAIN_GIVE_UP_TICKS) {
                explain.remove(player.getUniqueID());
            } else {
                explain.put(player.getUniqueID(), ticks + 1);
            }
            return;
        }
        explain.remove(player.getUniqueID());
        String leveling = "none";
        for (ManaContributionExplanation source : profile.getContributions()) {
            if (JawmsIntegration.PROVIDER_ID.equals(source.getSourceId())) {
                leveling = source.hasAcceptedContribution() ? describe(source.getAcceptedContribution())
                        : source.getDisposition().name().toLowerCase(Locale.ROOT);
            }
        }
        debug.accept(String.format(Locale.ROOT,
                "jawms profile player=%s tick=%d maximum=%d regeneration=%.2f efficiency=%.2f elementEfficiency=%s leveling=%s",
                player.getName(), profile.getEvaluatedWorldTick(), profile.getFinalMaximumMana(), profile.getFinalRegeneration(),
                profile.getGlobalSpellEfficiency(), profile.getElementSpellEfficiency(), leveling));
    }

    /** The non-zero parts of this mod's accepted contribution. */
    private static String describe(ManaContribution c) {
        List<String> parts = new ArrayList<String>();
        if (c.getFlatMaximumMana() != 0) {
            parts.add("maximum " + c.getFlatMaximumMana());
        }
        if (c.getMaximumManaIncrease() != 0) {
            parts.add("maximum +" + c.getMaximumManaIncrease() + "%");
        }
        if (c.getMaximumManaReduction() != 0) {
            parts.add("maximum -" + c.getMaximumManaReduction() + "%");
        }
        if (c.getFlatRegeneration() != 0) {
            parts.add("regeneration " + c.getFlatRegeneration());
        }
        if (c.getRegenerationIncrease() != 0) {
            parts.add("regeneration +" + c.getRegenerationIncrease() + "%");
        }
        if (c.getRegenerationReduction() != 0) {
            parts.add("regeneration -" + c.getRegenerationReduction() + "%");
        }
        if (c.getGlobalSpellEfficiency() != 0) {
            parts.add("efficiency " + c.getGlobalSpellEfficiency());
        }
        for (Map.Entry<Element, Double> element : c.getElementSpellEfficiency().entrySet()) {
            parts.add(element.getKey().name().toLowerCase(Locale.ROOT) + " efficiency " + element.getValue());
        }
        return parts.isEmpty() ? "empty" : "[" + String.join(", ", parts) + "]";
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        totals.forget(event.player.getUniqueID());
        readiness.forget(event.player.getUniqueID());
        explain.remove(event.player.getUniqueID());
    }

    /** Only changes of the maximum: those are the ones this mod's contribution makes. */
    @SubscribeEvent
    public void onManaChange(ManaStateChangeEvent event) {
        ManaPublicState before = event.getOldState();
        ManaPublicState after = event.getNewState();
        if (before.getMaximumMana() != after.getMaximumMana()) {
            debug.accept(String.format(Locale.ROOT, "jawms mana player=%s current=%d->%d maximum=%d->%d regeneration=%.2f cause=%s",
                    event.getPlayer().getName(), before.getCurrentMana(), after.getCurrentMana(),
                    before.getMaximumMana(), after.getMaximumMana(), after.getEffectiveRegeneration(), event.getCause()));
        }
    }
}
