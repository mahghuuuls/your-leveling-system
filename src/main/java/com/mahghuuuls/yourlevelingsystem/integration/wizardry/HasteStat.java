package com.mahghuuuls.yourlevelingsystem.integration.wizardry;

import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewMode;
import com.mahghuuuls.yourlevelingsystem.api.stat.PreviewTotals;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatPreview;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.UUID;
import java.util.function.Function;

/**
 * A Wizardry Stat Bridge haste stat, previewed as the time multiplier the bridge applies to a
 * spell's cooldown and charge-up. The bridge counts haste points as the base plus the operation 0
 * modifiers of the general attribute, plus those of the element's attribute for an element, never
 * below 0, and multiplies the time by {@code 100 / (100 + points)}. Lower is better.
 */
final class HasteStat implements Stat {

    static final String VALUE_NAME = "gui.yourlevelingsystem.altar.preview.value.spell_time";
    private static final double BASE_RATE = 100;
    private static final double MAX_POINTS = Integer.MAX_VALUE;

    private final Stat attribute;
    private final AttributeStatSpec own;
    private final AttributeStatSpec general;
    private final Function<String, UUID> modifierIds;

    /**
     * @param attribute   the attribute stat that sets this mod's modifier for {@code own}
     * @param own         this stat
     * @param general     the general haste stat; the same as {@code own} for the general stat itself
     * @param modifierIds the UUID of this mod's modifier for a stat ID
     */
    HasteStat(Stat attribute, AttributeStatSpec own, AttributeStatSpec general, Function<String, UUID> modifierIds) {
        this.attribute = attribute;
        this.own = own;
        this.general = general;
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
    public boolean higherIsBetter() {
        return false;
    }

    @Override
    public StatPreview preview(EntityPlayerMP player, PreviewTotals totals) {
        return previewOn(player.getAttributeMap(), totals);
    }

    /**
     * {@link #preview} on an attribute map: the time multiplier now and with this mod's general and
     * element haste set to the staged totals. It changes nothing.
     *
     * @throws IllegalStateException when the player has no such attribute
     */
    StatPreview previewOn(AbstractAttributeMap attributes, PreviewTotals totals) {
        double live = points(attributes, general, false, 0);
        double next = points(attributes, general, true, totals.proposed(general.id()));
        if (own != general) {
            live += points(attributes, own, false, 0);
            next += points(attributes, own, true, totals.proposed(own.id()));
        }
        return StatPreview.of(PreviewMode.ATTRIBUTE_MULTIPLIER, timeMultiplier(live), timeMultiplier(next)).withValueName(VALUE_NAME);
    }

    private static boolean isFinite(double amount) {
        return !Double.isNaN(amount) && !Double.isInfinite(amount);
    }

    /** The bridge's time multiplier for haste points: {@code 100 / (100 + points)}, points kept between 0 and the int maximum. */
    static double timeMultiplier(double points) {
        return BASE_RATE / (BASE_RATE + Math.max(0, Math.min(MAX_POINTS, points)));
    }

    /** Base plus operation 0 modifiers, with this mod's modifier replaced by {@code replacement} when {@code replace}. */
    private double points(AbstractAttributeMap attributes, AttributeStatSpec spec, boolean replace, double replacement) {
        IAttributeInstance attribute = attributes.getAttributeInstanceByName(spec.attributeName());
        if (attribute == null) {
            throw new IllegalStateException("the player has no attribute " + spec.attributeName());
        }
        UUID ours = modifierIds.apply(spec.id());
        double points = attribute.getBaseValue();
        for (AttributeModifier modifier : attribute.getModifiersByOperation(0)) {
            // The bridge skips an amount that is not finite, so the preview does too.
            if (!(replace && modifier.getID().equals(ours)) && isFinite(modifier.getAmount())) {
                points += modifier.getAmount();
            }
        }
        return replace ? points + replacement : points;
    }
}
