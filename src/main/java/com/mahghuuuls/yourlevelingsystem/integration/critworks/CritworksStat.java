package com.mahghuuuls.yourlevelingsystem.integration.critworks;

import com.mahghuuuls.critworks.api.CritStat;
import com.mahghuuuls.critworks.api.CritStats;
import com.mahghuuuls.critworks.api.CritworksApi;
import com.mahghuuuls.critworks.api.WeaponBonus;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumHand;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * A Critworks bonus stat: set as an attribute modifier, previewed as the final crit chance or
 * damage multiplier of the weapon in the main hand, with this mod's four bonuses replaced by the
 * staged ones. Load this class only when Critworks is installed.
 */
public final class CritworksStat implements Stat {

    private final Stat attribute;
    private final Function<String, UUID> modifierIds;

    /**
     * @param attribute   the attribute stat that sets this mod's modifier
     * @param modifierIds the UUID of this mod's modifier for a stat ID
     */
    public CritworksStat(Stat attribute, Function<String, UUID> modifierIds) {
        this.attribute = attribute;
        this.modifierIds = modifierIds;
    }

    @Override
    public String id() {
        return attribute.id();
    }

    @Override
    public String displayName() {
        return attribute.displayName();
    }

    @Override
    public StatKind kind() {
        return StatKind.SPENDABLE;
    }

    @Override
    public void apply(EntityPlayerMP player, double total) {
        attribute.apply(player, total);
    }

    @Override
    public StatPreview preview(EntityPlayerMP player, PreviewTotals totals) {
        CritStats stats = CritworksApi.resolve(player, player.getHeldItemMainhand(), EnumHand.MAIN_HAND);
        if (!stats.isEligible()) {
            // No crit values without a weapon that can crit: only the contribution is known.
            return StatPreview.of(PreviewMode.CONTRIBUTION_ONLY, totals.currentTotal(), totals.proposedTotal());
        }
        Map<CritStat, Double> bonus = new EnumMap<CritStat, Double>(CritStat.class);
        for (CritStat stat : CritStat.values()) {
            bonus.put(stat, 0.0);
        }
        for (WeaponBonus weaponBonus : stats.getBonuses()) {
            bonus.put(weaponBonus.getStat(), bonus.get(weaponBonus.getStat()) + weaponBonus.getAmount());
        }
        // Critworks counts this mod's modifier among the bonuses: take out what is set now, put in the staged total.
        for (Map.Entry<String, String> entry : CritworksAttributes.attributeNames().entrySet()) {
            CritStat stat = statOf(entry.getKey());
            bonus.put(stat, bonus.get(stat) - modifierNow(player, modifierIds.apply(entry.getKey()), entry.getValue()) + totals.proposed(entry.getKey()));
        }
        if (chanceStat()) {
            double proposed = CritPreview.chance(stats.getBaseChance(), bonus.get(CritStat.INCREASED_CHANCE), bonus.get(CritStat.ADDITIONAL_CHANCE));
            return StatPreview.of(PreviewMode.WITH_CURRENT_WEAPON, stats.getFinalChance(), proposed).withValueName("Crit chance %");
        }
        double proposed = CritPreview.multiplier(stats.getBaseDamage(), bonus.get(CritStat.INCREASED_DAMAGE),
                bonus.get(CritStat.ADDITIONAL_DAMAGE), stats.getDamageCap());
        return StatPreview.of(PreviewMode.WITH_CURRENT_WEAPON, stats.getFinalMultiplier(), proposed).withValueName("Crit damage multiplier");
    }

    private boolean chanceStat() {
        return id().endsWith("_chance");
    }

    private static CritStat statOf(String statId) {
        switch (statId) {
            case "critworks:increased_chance":
                return CritStat.INCREASED_CHANCE;
            case "critworks:additional_chance":
                return CritStat.ADDITIONAL_CHANCE;
            case "critworks:increased_damage":
                return CritStat.INCREASED_DAMAGE;
            case "critworks:additional_damage":
                return CritStat.ADDITIONAL_DAMAGE;
            default:
                throw new IllegalArgumentException("not a Critworks stat: " + statId);
        }
    }

    /** This mod's modifier on the attribute now, 0 when there is none. */
    private static double modifierNow(EntityPlayerMP player, UUID modifierId, String attributeName) {
        IAttributeInstance instance = player.getAttributeMap().getAttributeInstanceByName(attributeName);
        AttributeModifier modifier = instance == null ? null : instance.getModifier(modifierId);
        return modifier == null ? 0 : modifier.getAmount();
    }
}
