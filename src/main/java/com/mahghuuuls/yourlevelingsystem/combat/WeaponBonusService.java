package com.mahghuuuls.yourlevelingsystem.combat;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.weapon.HitScaling;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.weapon.WeaponScalingResolver;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

/**
 * The weapon effect on hits in one server session: the effective rule of the weapon (with other
 * mods' weights) and what it does to a hit with the player's applied build. Use on the server
 * thread only.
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

    /** The effective rule of {@code stack} for {@code player}, or null when it has no rule. */
    public WeaponRule ruleFor(ItemStack stack, EntityPlayerMP player) {
        return resolver.resolve(stack, player);
    }

    /** What a weapon with the effective {@code rule} does to a hit by {@code player} now. */
    public HitScaling hit(EntityPlayerMP player, WeaponRule rule) {
        return rules.hit(rule, applied(player));
    }

    /** The player's applied build; staged points never count. */
    public Allocation applied(EntityPlayerMP player) {
        return data.appliedBuild(player.getUniqueID());
    }
}
