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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Debug-view lines for JAWMS: one for each change of a player's maximum mana, and one with the
 * profile JAWMS accepted after this mod's totals changed or a new profile started. While the debug
 * view is off it asks JAWMS nothing and builds no strings.
 */
public final class JawmsDebug {

    /** JAWMS evaluates at the end of a player tick; the profile line waits this long for it. */
    private static final int EXPLAIN_AFTER_TICKS = 2;
    private static final int EXPLAIN_GIVE_UP_TICKS = 120;

    private final BooleanSupplier enabled;
    private final Consumer<String> lines;
    private final JawmsGuard guard;
    private final Map<UUID, Integer> explain = new HashMap<UUID, Integer>();

    JawmsDebug(BooleanSupplier enabled, Consumer<String> lines, JawmsGuard guard) {
        this.enabled = enabled;
        this.lines = lines;
        this.guard = guard;
    }

    /** This mod's totals for the player changed, or a new profile started. */
    void changed(EntityPlayerMP player) {
        if (enabled.getAsBoolean()) {
            explain.put(player.getUniqueID(), 0);
        }
    }

    void tick(EntityPlayerMP player) {
        if (!explain.isEmpty() && explain.containsKey(player.getUniqueID())) {
            guard.run("the debug profile line", () -> explainProfile(player));
        }
    }

    void forget(UUID player) {
        explain.remove(player);
    }

    private void explainProfile(EntityPlayerMP player) {
        UUID id = player.getUniqueID();
        int ticks = explain.get(id);
        if (!enabled.getAsBoolean()) {
            explain.remove(id);
            return;
        }
        if (ticks < EXPLAIN_AFTER_TICKS) {
            explain.put(id, ticks + 1);
            return;
        }
        ManaProfileExplanation profile;
        try {
            profile = ManaApi.explainManaProfile(player);
        } catch (IllegalStateException notAcceptedYet) {
            if (ticks >= EXPLAIN_GIVE_UP_TICKS) {
                explain.remove(id);
            } else {
                explain.put(id, ticks + 1);
            }
            return;
        }
        explain.remove(id);
        String leveling = "none";
        for (ManaContributionExplanation source : profile.getContributions()) {
            if (JawmsIntegration.PROVIDER_ID.equals(source.getSourceId())) {
                leveling = source.hasAcceptedContribution() ? describe(source.getAcceptedContribution())
                        : source.getDisposition().name().toLowerCase(Locale.ROOT);
            }
        }
        lines.accept(String.format(Locale.ROOT,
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

    /** Only changes of the maximum: those are the ones this mod's contribution makes. */
    @SubscribeEvent
    public void onManaChange(ManaStateChangeEvent event) {
        if (guard.off() || !enabled.getAsBoolean()) {
            return;
        }
        guard.run("the debug mana line", () -> {
            ManaPublicState before = event.getOldState();
            ManaPublicState after = event.getNewState();
            if (before.getMaximumMana() != after.getMaximumMana()) {
                lines.accept(String.format(Locale.ROOT, "jawms mana player=%s current=%d->%d maximum=%d->%d regeneration=%.2f cause=%s",
                        event.getPlayer().getName(), before.getCurrentMana(), after.getCurrentMana(),
                        before.getMaximumMana(), after.getMaximumMana(), after.getEffectiveRegeneration(), event.getCause()));
            }
        });
    }
}
