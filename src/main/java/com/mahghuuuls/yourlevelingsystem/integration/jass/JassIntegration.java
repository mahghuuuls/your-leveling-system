package com.mahghuuuls.yourlevelingsystem.integration.jass;

import com.mahghuuuls.jass.api.JassApi;
import com.mahghuuuls.jass.api.StaminaContribution;
import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

/**
 * This mod's JASS stats. JASS pulls the contribution through one contextual provider that reads
 * this mod's totals; after a total changes, JASS is told to rebuild the player's profile. JASS
 * raises a maximum without filling the pool and limits the pool when a maximum falls. Load this
 * class only when JASS is installed.
 */
public final class JassIntegration {

    static final ResourceLocation PROVIDER_ID = new ResourceLocation("yourlevelingsystem", "leveling");

    private JassIntegration() {
    }

    /** Registers the stats and the JASS provider. Call during initialization. */
    public static void register() {
        String api = JassApi.API_VERSION;
        if (!StaminaStats.supportedApi(api)) {
            throw new IllegalStateException("JASS API " + api + " is not supported (this build uses API 1)");
        }
        PlayerTotals totals = new PlayerTotals(StaminaStats.COUNT);
        JassApi.registerContextualProvider(PROVIDER_ID, player -> contribution(totals.get(player.getUniqueID())));
        MinecraftForge.EVENT_BUS.register(new Logout(totals));
        for (int i = 0; i < StaminaStats.COUNT; i++) {
            YourLevelingSystemApi.registerStat(new JassStat(StaminaStats.IDS.get(i), StaminaStats.DISPLAY_NAMES.get(i), i, totals));
        }
    }

    /** Pure: the same totals always give the same contribution. */
    static StaminaContribution contribution(double[] totals) {
        return StaminaContribution.builder()
                .flatMaximum(totals[StaminaStats.MAX_STAMINA])
                .maximumIncrease(StaminaStats.fraction(totals[StaminaStats.MAX_STAMINA_PERCENT]))
                .flatRegeneration(totals[StaminaStats.REGENERATION])
                .regenerationIncrease(StaminaStats.fraction(totals[StaminaStats.REGENERATION_PERCENT]))
                .build();
    }

    private static final class JassStat implements Stat {

        private final String id;
        private final String displayName;
        private final int index;
        private final PlayerTotals totals;

        JassStat(String id, String displayName, int index, PlayerTotals totals) {
            this.id = id;
            this.displayName = displayName;
            this.index = index;
            this.totals = totals;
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
                JassApi.markModifierCacheDirty(player);
            }
        }
    }

    /** Totals of a player who left are dropped; the next login sets them again. */
    public static final class Logout {

        private final PlayerTotals totals;

        Logout(PlayerTotals totals) {
            this.totals = totals;
        }

        @SubscribeEvent
        public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
            totals.forget(event.player.getUniqueID());
        }
    }
}
