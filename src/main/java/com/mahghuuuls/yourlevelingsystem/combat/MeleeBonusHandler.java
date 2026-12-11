package com.mahghuuuls.yourlevelingsystem.combat;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.weapon.HitScaling;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Applies the weapon bonus, or the requirement penalty when the player misses a requirement of the
 * weapon, to melee hits. It runs at HIGH: after crit handlers at HIGHEST and before most damage
 * handlers at NORMAL. It only multiplies the amount; it never reads or changes crit chance or crit
 * damage.
 *
 * <p>Only a direct player hit qualifies (allow-list): vanilla melee and sweep damage, which mods
 * such as RLCombat also use for off-hand hits after they swap the hands. Thorns, fire, explosions,
 * magic, projectiles and fake players get nothing.
 */
public final class MeleeBonusHandler {

    private final WeaponBonusService weapons;
    private final DebugLog debug;

    public MeleeBonusHandler(WeaponBonusService weapons, DebugLog debug) {
        this.weapons = weapons;
        this.debug = debug;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLivingHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (!isMeleeHit(source)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) source.getTrueSource();
        ItemStack stack = player.getHeldItemMainhand();
        WeaponRule rule = weapons.ruleFor(stack, player);
        float before = event.getAmount();
        HitScaling hit = rule == null ? null : weapons.hit(player, rule);
        if (hit != null && hit.changesDamage()) {
            event.setAmount((float) (before * hit.multiplier()));
        }
        if (debug.enabled()) {
            debug.log("melee hit: player=%s target=%s item=%s rule=%s bonus=+%.2f%% damage=%.3f->%.3f%s",
                    player.getName(), event.getEntityLiving().getName(),
                    stack.isEmpty() ? "empty" : stack.getItem().getRegistryName(),
                    rule == null ? "none" : rule.matcher(), hit == null ? 0 : hit.bonusPercent(), before, event.getAmount(),
                    describe(rule, hit, rule == null ? null : weapons.applied(player)));
        }
    }

    /**
     * The debug view's weights, requirement and multiplier part of a hit line; empty without a rule.
     */
    static String describe(WeaponRule rule, HitScaling hit, Allocation applied) {
        if (rule == null) {
            return "";
        }
        String requirement = rule.requirements().isEmpty() ? "none"
                : hit.penalized() ? "missed(" + rule.missedRequirements(applied) + ")" : "met";
        return String.format(" weights=%s requirement=%s multiplier=x%.3f", rule.weights(), requirement, hit.multiplier());
    }

    /**
     * A direct hit by a real player: the vanilla player damage type, with the player as both the
     * true and the immediate source. Vanilla thorns ({@code thorns}) and player-lit explosions
     * ({@code explosion.player}) also name the player as both sources, so the type decides. The
     * flag checks reject a mod's damage that reuses the player type for a projectile, explosion,
     * fire, magic or thorns hit.
     */
    static boolean isMeleeHit(DamageSource source) {
        Entity attacker = source.getTrueSource();
        return "player".equals(source.getDamageType())
                && attacker instanceof EntityPlayerMP
                && !(attacker instanceof FakePlayer)
                && source.getImmediateSource() == attacker
                && !source.isProjectile()
                && !source.isExplosion()
                && !source.isFireDamage()
                && !source.isMagicDamage()
                && !(source instanceof EntityDamageSource && ((EntityDamageSource) source).getIsThornsDamage());
    }
}
