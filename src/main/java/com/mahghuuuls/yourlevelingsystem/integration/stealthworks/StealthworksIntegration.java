package com.mahghuuuls.yourlevelingsystem.integration.stealthworks;

import com.mahghuuuls.stealthworks.api.StealthworksApi;
import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;

/**
 * This mod's Stealthworks stat: stealth points as one signed contribution of this mod's source.
 * Stealthworks clears it at death and logout and does not save it; every login, respawn and
 * dimension change sets it again. The live total is not readable, so the preview shows this mod's
 * contribution only. Load this class only when Stealthworks is installed.
 */
public final class StealthworksIntegration {

    public static final String STAT_ID = "stealthworks:stealth_points";
    static final ResourceLocation SOURCE = new ResourceLocation("yourlevelingsystem", "attributes");

    private StealthworksIntegration() {
    }

    /** Registers the stat. Call during initialization. */
    public static void register() {
        YourLevelingSystemApi.registerStat(new StealthStat());
    }

    private static final class StealthStat implements Stat {

        @Override
        public String id() {
            return STAT_ID;
        }

        @Override
        public String displayName() {
            return "Stealth Points";
        }

        @Override
        public StatKind kind() {
            return StatKind.SPENDABLE;
        }

        /**
         * @throws IllegalStateException when Stealthworks refuses the contribution; 0 with no
         *                               earlier contribution is not a refusal
         */
        @Override
        public void apply(EntityPlayerMP player, double total) {
            StealthworksApi.Outcome outcome = StealthworksApi.setPointContribution(player, SOURCE, StealthPoints.of(total));
            if (outcome != StealthworksApi.Outcome.APPLIED && outcome != StealthworksApi.Outcome.NO_ACTIVE_CONTRIBUTION) {
                throw new IllegalStateException("Stealthworks refused the contribution: " + outcome);
            }
        }

        @Override
        public StatPreview preview(EntityPlayerMP player, PreviewTotals totals) {
            return StatPreview.of(PreviewMode.CONTRIBUTION_ONLY, StealthPoints.of(totals.currentTotal()),
                    StealthPoints.of(totals.proposedTotal()));
        }
    }
}
