package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.Tags;
import com.mahghuuuls.yourlevelingsystem.config.RuleSetLoader;
import com.mahghuuuls.yourlevelingsystem.config.YlsConfig;
import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.weapon.GradeLimits;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import com.mahghuuuls.yourlevelingsystem.network.RulesSyncMessage;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Adds a configured weapon's scaling to its hover: each attribute of its effective rule by short
 * name with a grade from S to E (or its weight, with {@code weapon_scaling_show_weights}), then its
 * requirements, an unmet one in red. The exact bonus is shown only at the altar. Display only; the
 * server decides the damage.
 */
final class WeaponTooltip {

    private static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);
    /** Entries per hover line, so a weapon with many attributes stays narrow. */
    static final int ENTRIES_PER_LINE = 4;

    private boolean showWeights;

    WeaponTooltip() {
        reload();
    }

    private void reload() {
        showWeights = RuleSetLoader.loadWeaponScalingShowWeights(YlsConfig.client, LOGGER::warn);
        LOGGER.debug("Weapon hover shows {}", showWeights ? "weights" : "grades");
    }

    /** After the config file syncs on a change made in the in-game config screen. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (Tags.MOD_ID.equals(event.getModID())) {
            reload();
        }
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        RulesSyncMessage rules = ClientState.rules();
        PlayerStateMessage state = ClientState.playerState();
        WeaponRule rule = ClientState.weaponRule(event.getItemStack());
        if (rules == null || state == null || rule == null) {
            return;
        }
        List<String> lines = event.getToolTip();
        lines.addAll(scalingLines(rule, rules.weapons().gradeLimits(), showWeights));
        lines.addAll(requirementLines(rule, state.applied()));
    }

    /** {@code Scaling: Str B, Dex D}, a few entries per line; nothing when the rule has no weights. */
    static List<String> scalingLines(WeaponRule rule, GradeLimits limits, boolean showWeights) {
        List<String> entries = new ArrayList<String>();
        for (Map.Entry<String, Double> weight : rule.weights().entrySet()) {
            String value = showWeights ? PreviewText.weight(weight.getValue()) : limits.grade(weight.getValue()).name();
            entries.add(TextFormatting.WHITE + ClientState.attributeShortName(weight.getKey()) + " " + value);
        }
        return wrap(I18n.format("tooltip.yourlevelingsystem.weapon.scaling"), entries);
    }

    /** {@code Requires: Str 5, Dex 2}, an unmet requirement in red; nothing when the rule has none. */
    static List<String> requirementLines(WeaponRule rule, Allocation applied) {
        List<String> entries = new ArrayList<String>();
        for (Map.Entry<String, Integer> requirement : rule.requirements().entrySet()) {
            boolean met = rule.meets(requirement.getKey(), applied);
            entries.add((met ? TextFormatting.WHITE : TextFormatting.RED) + ClientState.attributeShortName(requirement.getKey())
                    + " " + requirement.getValue());
        }
        return wrap(I18n.format("tooltip.yourlevelingsystem.weapon.requires"), entries);
    }

    /** The label and the entries, {@link #ENTRIES_PER_LINE} per line, the later lines indented. */
    static List<String> wrap(String label, List<String> entries) {
        List<String> lines = new ArrayList<String>();
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < entries.size(); i++) {
            if (i % ENTRIES_PER_LINE == 0) {
                if (i > 0) {
                    lines.add(line.toString());
                    line.setLength(0);
                }
                line.append(TextFormatting.GRAY).append(i == 0 ? label + " " : "  ");
            } else {
                line.append(TextFormatting.GRAY).append(", ");
            }
            line.append(entries.get(i));
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }
}
