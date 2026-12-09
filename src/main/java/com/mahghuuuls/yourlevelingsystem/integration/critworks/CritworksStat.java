package com.mahghuuuls.yourlevelingsystem.integration.critworks;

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

    static final String CHANCE_NAME = "gui.yourlevelingsystem.altar.preview.value.crit_chance";
    static final String DAMAGE_NAME = "gui.yourlevelingsystem.altar.preview.value.crit_damage";

    private final Stat attribute;
    private final CritBonus bonus;
    private final Function<String, UUID> modifierIds;

    /**
     * @param attribute   the attribute stat that sets this mod's modifier for {@code bonus}
     * @param bonus       the bonus this stat changes
     * @param modifierIds the UUID of this mod's modifier for a stat ID
     */
    public CritworksStat(Stat attribute, CritBonus bonus, Function<String, UUID> modifierIds) {
        this.attribute = attribute;
        this.bonus = bonus;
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
        Map<CritBonus, Double> counted = new EnumMap<CritBonus, Double>(CritBonus.class);
        for (WeaponBonus weaponBonus : stats.getBonuses()) {
            CritBonus counts = CritworksAttributes.bonusOf(weaponBonus.getStat());
            if (counts != null) {
                Double sum = counted.get(counts);
                counted.put(counts, (sum == null ? 0 : sum) + weaponBonus.getAmount());
            }
        }
        Map<CritBonus, Double> oursNow = new EnumMap<CritBonus, Double>(CritBonus.class);
        Map<CritBonus, Double> proposed = new EnumMap<CritBonus, Double>(CritBonus.class);
        for (CritBonus each : CritBonus.values()) {
            oursNow.put(each, modifierNow(player, modifierIds.apply(each.id()), CritworksAttributes.attributeName(each)));
            proposed.put(each, totals.proposed(each.id()));
        }
        double next = CritPreview.finalValue(bonus, stats.getBaseChance(), stats.getBaseDamage(), stats.getDamageCap(),
                CritPreview.replaced(counted, oursNow, proposed));
        double live = bonus.chance() ? stats.getFinalChance() : stats.getFinalMultiplier();
        return StatPreview.of(PreviewMode.WITH_CURRENT_WEAPON, live, next).withValueName(bonus.chance() ? CHANCE_NAME : DAMAGE_NAME);
    }

    /** This mod's modifier on the attribute now, 0 when there is none. */
    private static double modifierNow(EntityPlayerMP player, UUID modifierId, String attributeName) {
        IAttributeInstance instance = player.getAttributeMap().getAttributeInstanceByName(attributeName);
        AttributeModifier modifier = instance == null ? null : instance.getModifier(modifierId);
        return modifier == null ? 0 : modifier.getAmount();
    }
}
