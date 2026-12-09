package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import com.mahghuuuls.yourlevelingsystem.network.RulesSyncMessage;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.List;
import java.util.Map;

/**
 * Adds a configured weapon's bonus to its tooltip: the total and the part from each scaling
 * attribute, for the player's applied build. Display only; the server decides the damage.
 */
final class WeaponTooltip {

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        RulesSyncMessage rules = ClientState.rules();
        PlayerStateMessage state = ClientState.playerState();
        WeaponRule rule = ClientState.weaponRule(event.getItemStack());
        if (rules == null || state == null || rule == null) {
            return;
        }
        WeaponRules weapons = rules.weapons();
        List<String> lines = event.getToolTip();
        lines.add(TextFormatting.DARK_GREEN + I18n.format("tooltip.yourlevelingsystem.weapon.total",
                PreviewText.number(weapons.bonusPercent(rule, state.applied()))));
        for (Map.Entry<String, Double> share : weapons.shares(rule, state.applied()).entrySet()) {
            lines.add(TextFormatting.GRAY + I18n.format("tooltip.yourlevelingsystem.weapon.part",
                    PreviewText.number(share.getValue()), ClientState.attributeName(share.getKey())));
        }
    }
}
