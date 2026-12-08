package com.mahghuuuls.yourlevelingsystem.combat;

import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The weapon bonus of one server session. The rule of each item is found once and cached, so a hit
 * costs two map lookups and no pattern scan. Use on the server thread only.
 */
public final class WeaponBonusService {

    /** Cache entry for an item that no rule matches. */
    private static final WeaponRule NO_RULE = new WeaponRule("", Collections.<String, Double>emptyMap());

    private final WeaponRules rules;
    private final YlsSavedData data;
    private final Map<Item, WeaponRule> ruleCache = new IdentityHashMap<Item, WeaponRule>();

    public WeaponBonusService(WeaponRules rules, YlsSavedData data) {
        this.rules = rules;
        this.data = data;
    }

    /** The rule of the held {@code stack}, or null when it is empty or no rule matches its item. */
    public WeaponRule ruleFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        WeaponRule rule = ruleCache.get(item);
        if (rule == null) {
            ResourceLocation id = item.getRegistryName();
            WeaponRule found = id == null ? null : rules.index().resolve(id.toString());
            rule = found == null ? NO_RULE : found;
            ruleCache.put(item, rule);
        }
        return rule == NO_RULE ? null : rule;
    }

    /** Damage bonus in percent of a weapon with {@code rule} for the player's applied build. */
    public double bonusPercent(UUID player, WeaponRule rule) {
        return rules.bonusPercent(rule, data.appliedBuild(player));
    }
}
