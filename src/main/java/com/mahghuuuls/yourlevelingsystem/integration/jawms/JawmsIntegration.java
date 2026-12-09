package com.mahghuuuls.yourlevelingsystem.integration.jawms;

import com.mahghuuuls.jawms.api.ManaApi;
import com.mahghuuuls.jawms.api.ManaContribution;
import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import electroblob.wizardry.constants.Element;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * This mod's JAWMS stats. JAWMS pulls the contribution through one contextual provider that reads
 * this mod's totals; after a total changes, JAWMS is told to drop its cached profile. A readiness
 * provider holds each new mana profile (login, respawn, End return, dimension change) until this
 * mod has set the player's totals, so saved mana is not clamped to a maximum that lacks this mod's
 * contribution. JAWMS calls from event handlers go through {@link JawmsGuard}. Load this class only
 * when JAWMS is installed.
 */
public final class JawmsIntegration {

    static final ResourceLocation PROVIDER_ID = new ResourceLocation("yourlevelingsystem", "leveling");
    static final ResourceLocation READINESS_ID = new ResourceLocation("yourlevelingsystem", "leveling_ready");

    private JawmsIntegration() {
    }

    /**
     * Registers the stats, then the JAWMS providers and event handlers, so a failed stat
     * registration leaves nothing registered with JAWMS. Call during initialization.
     * {@code debugOn} tells whether the debug view is on, {@code debug} gets its lines;
     * {@code warnings} gets problems a pack author should see.
     */
    public static void register(BooleanSupplier debugOn, Consumer<String> debug, Consumer<String> warnings) {
        PlayerTotals totals = new PlayerTotals(ManaStats.COUNT);
        JawmsGuard guard = new JawmsGuard(warnings);
        ManaReadiness readiness = new ManaReadiness(totals, warnings);
        JawmsDebug lines = new JawmsDebug(debugOn, debug, guard);
        List<String> ids = ManaStats.ids();
        List<String> names = ManaStats.displayNames();
        for (int i = 0; i < ManaStats.COUNT; i++) {
            YourLevelingSystemApi.registerStat(new JawmsStat(ids.get(i), names.get(i), i, totals, readiness, lines));
        }
        ManaApi.registerContextualProvider(PROVIDER_ID, player -> contribution(totals.get(player.getUniqueID())));
        readiness.attach(ManaApi.registerReadinessProvider(READINESS_ID));
        MinecraftForge.EVENT_BUS.register(new JawmsLifecycle(totals, readiness, lines, guard));
        MinecraftForge.EVENT_BUS.register(lines);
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

    /**
     * One JAWMS stat: sets its total, then lets JAWMS know. A refresh that changes several stats
     * drops JAWMS's cache once per changed stat; JAWMS evaluates the profile once, at the end of
     * the player tick.
     */
    private static final class JawmsStat implements Stat {

        private final String id;
        private final String displayName;
        private final int index;
        private final PlayerTotals totals;
        private final ManaReadiness readiness;
        private final JawmsDebug events;

        JawmsStat(String id, String displayName, int index, PlayerTotals totals, ManaReadiness readiness, JawmsDebug events) {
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

        @Override
        public StatPreview preview(EntityPlayerMP player, PreviewTotals previewTotals) {
            return ManaProfilePreview.preview(player, index, previewTotals);
        }
    }
}
