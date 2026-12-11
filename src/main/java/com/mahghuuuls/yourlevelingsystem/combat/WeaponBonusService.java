package com.mahghuuuls.yourlevelingsystem.combat;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.weapon.WeaponScalingResolver;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

/**
 * The weapon effect on hits in one server session: the effective rule of the weapon (with other
 * mods' weights) checked against the player's applied build. Use on the server thread only.
 */
public final class WeaponBonusService {

    private final WeaponRules rules;
    private final WeaponScalingResolver resolver;
    private final YlsSavedData data;

    public WeaponBonusService(WeaponRules rules, WeaponScalingResolver resolver, YlsSavedData data) {
        this.rules = rules;
        this.resolver = resolver;
        this.data = data;
    }

    /** What {@code stack} does to a hit by {@code player} now, or null when it has no rule. Staged points never count. */
    WeaponHit hitFor(ItemStack stack, EntityPlayerMP player) {
        WeaponRule rule = resolver.resolve(stack, player);
        if (rule == null) {
            return null;
        }
        Allocation applied = data.appliedBuild(player.getUniqueID());
        return new WeaponHit(rule, applied, rules.hit(rule, applied));
    }
}
