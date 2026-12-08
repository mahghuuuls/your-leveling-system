package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import com.mahghuuuls.jawms.api.ManaApi;
import com.mahghuuuls.jawms.api.ManaContribution;
import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import electroblob.wizardry.constants.Element;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * This mod's JAWMS stats. JAWMS pulls the contribution through one contextual provider that reads
 * this mod's totals; after a total changes, JAWMS is told to drop its cached profile. A readiness
 * provider holds each new mana profile (login, respawn, End return, dimension change) until this
 * mod has set the player's totals, so saved mana is not clamped to a maximum that lacks this mod's
 * contribution. Load this class only when JAWMS is installed.
 */
public final class JawmsIntegration {

    static final ResourceLocation PROVIDER_ID = new ResourceLocation("yourlevelingsystem", "leveling");
    static final ResourceLocation READINESS_ID = new ResourceLocation("yourlevelingsystem", "leveling_ready");

    private JawmsIntegration() {
    }

    /**
     * Registers the stats and the JAWMS providers. Call during initialization. {@code debug} gets
     * debug-view lines; {@code warnings} gets problems a pack author should see.
     */
    public static void register(Consumer<String> debug, Consumer<String> warnings) {
        PlayerTotals totals = new PlayerTotals(ManaStats.COUNT);
        ManaApi.registerContextualProvider(PROVIDER_ID, player -> contribution(totals.get(player.getUniqueID())));
        ManaReadiness readiness = new ManaReadiness(ManaApi.registerReadinessProvider(READINESS_ID), totals, warnings);
        JawmsEvents events = new JawmsEvents(totals, readiness, debug);
        MinecraftForge.EVENT_BUS.register(events);
        List<String> ids = ManaStats.ids();
        List<String> names = ManaStats.displayNames();
        for (int i = 0; i < ManaStats.COUNT; i++) {
            YourLevelingSystemApi.registerStat(new JawmsStat(ids.get(i), names.get(i), i, totals, readiness, events));
        }
    }

    /** Pure: the same totals always give the same contribution. */
    static ManaContribution contribution(double[] totals) {
        ManaContribution.Builder builder = ManaContribution.builder()
                .flatMaximumMana(ManaStats.flatMaximum(totals))
                .maximumManaIncrease(ManaStats.increase(totals[ManaStats.MAX_MANA_PERCENT]))
                .maximumManaReduction(ManaStats.reduction(totals[ManaStats.MAX_MANA_PERCENT]))
                .flatRegeneration(totals[ManaStats.REGENERATION])
                .regenerationIncrease(ManaStats.increase(totals[ManaStats.REGENERATION_PERCENT]))
                .regenerationReduction(ManaStats.reduction(totals[ManaStats.REGENERATION_PERCENT]))
                .globalSpellEfficiency(ManaStats.efficiency(totals[ManaStats.SPELL_EFFICIENCY]));
        for (int i = 0; i < ManaStats.ELEMENTS.size(); i++) {
            double points = ManaStats.efficiency(totals[ManaStats.FIRST_ELEMENT_EFFICIENCY + i]);
            if (points != 0) {
                builder.elementSpellEfficiency(Element.valueOf(ManaStats.ELEMENTS.get(i).toUpperCase(Locale.ROOT)), points);
            }
        }
        return builder.build();
    }

    /** One JAWMS stat: sets its total, then lets JAWMS know. */
    private static final class JawmsStat implements Stat {

        private final String id;
        private final String displayName;
        private final int index;
        private final PlayerTotals totals;
        private final ManaReadiness readiness;
        private final JawmsEvents events;

        JawmsStat(String id, String displayName, int index, PlayerTotals totals, ManaReadiness readiness, JawmsEvents events) {
            this.id = id;
            this.displayName = displayName;
            this.index = index;
            this.totals = totals;
            this.readiness = readiness;
            this.events = events;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public String displayName() {
            return displayName;
        }

        @Override
        public StatKind kind() {
            return StatKind.SPENDABLE;
        }

        @Override
        public void apply(EntityPlayerMP player, double total) {
            if (totals.set(player.getUniqueID(), index, total)) {
                ManaApi.invalidateModifierCache(player);
                events.changed(player);
            }
            readiness.publish(player);
        }
    }
}
