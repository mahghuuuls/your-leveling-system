package com.mahghuuuls.yourlevelingsystem.combat;

import com.mahghuuuls.yourlevelingsystem.core.weapon.HitScaling;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Gives a shot or thrown projectile the bonus of its launching weapon and the build at release, or
 * the requirement penalty when the player misses a requirement of the weapon at release.
 *
 * <p>A bow, crossbow, thrown weapon or trident fires when its player stops using it. The handler
 * reads the bonus from the used stack in the stop event, before the item runs: a thrown weapon
 * that uses up its last throw empties the stack before its projectile enters the world. The
 * projectiles that enter the world while the weapon fires, with that stack still the shooter's
 * active stack, take this bonus into their {@link ProjectileSnapshot} (see {@link ReleaseRecord});
 * a multishot crossbow gives each bolt the same one. At impact only the snapshot counts, so a
 * weapon or build change in flight changes nothing. With the debug view on, every hit by an
 * arrow-based projectile is logged, with {@code rule=none} when it carries no bonus.
 */
public final class ProjectileBonusHandler {

    private final WeaponBonusService weapons;
    private final DebugLog debug;

    /** The release in progress; projectiles that enter the world from inside it take its bonus. */
    private final ReleaseRecord release = new ReleaseRecord();

    public ProjectileBonusHandler(WeaponBonusService weapons, DebugLog debug) {
        this.weapons = weapons;
        this.debug = debug;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onUseItemStop(LivingEntityUseItemEvent.Stop event) {
        if (!(event.getEntityLiving() instanceof EntityPlayerMP) || event.getEntityLiving() instanceof FakePlayer) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
        ItemStack stack = event.getItem();
        WeaponRule rule = weapons.ruleFor(stack, player);
        HitScaling hit = rule == null ? null : weapons.hit(player, rule);
        if (hit == null || !hit.changesDamage()) {
            release.clear();
            return;
        }
        release.start(stack, player.world.getTotalWorldTime(), hit, player.getName(),
                String.valueOf(stack.getItem().getRegistryName()), rule.matcher());
        if (debug.enabled() && hit.penalized()) {
            debug.log("projectile release penalty: player=%s item=%s rule=%s requirement=missed(%s) multiplier=x%.3f",
                    player.getName(), stack.getItem().getRegistryName(), rule.matcher(),
                    rule.missedRequirements(weapons.applied(player)), hit.multiplier());
        }
    }

    @SubscribeEvent
    public void onJoinWorld(EntityJoinWorldEvent event) {
        Entity entity = event.getEntity();
        if (event.getWorld().isRemote || !(entity instanceof EntityArrow)) {
            return;
        }
        Entity shooter = ((EntityArrow) entity).shootingEntity;
        if (!(shooter instanceof EntityLivingBase)
                || !release.matches(((EntityLivingBase) shooter).getActiveItemStack(), event.getWorld().getTotalWorldTime())) {
            return;
        }
        ProjectileSnapshot snapshot = ProjectileSnapshots.of(entity);
        HitScaling hit = release.hit();
        if (snapshot == null || !snapshot.capture(hit.bonusPercent(), hit.multiplier(), hit.penalized(),
                release.player(), release.item(), release.rule())) {
            return;
        }
        if (debug.enabled()) {
            debug.log("projectile release: player=%s projectile=%s uuid=%s item=%s rule=%s bonus=+%.2f%% multiplier=x%.3f penalized=%s",
                    snapshot.player(), EntityList.getKey(entity), entity.getUniqueID(),
                    snapshot.item(), snapshot.rule(), snapshot.percent(), snapshot.multiplier(), snapshot.penalized());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onLivingHurt(LivingHurtEvent event) {
        DamageSource source = event.getSource();
        if (!isProjectileHit(source)) {
            return;
        }
        Entity projectile = source.getImmediateSource();
        ProjectileSnapshot snapshot = ProjectileSnapshots.of(projectile);
        if (snapshot == null) {
            return;
        }
        float before = event.getAmount();
        if (snapshot.captured()) {
            event.setAmount((float) (before * snapshot.multiplier()));
        }
        if (debug.enabled()) {
            debug.log("projectile hit: player=%s target=%s projectile=%s uuid=%s item=%s rule=%s bonus=+%.2f%% damage=%.3f->%.3f multiplier=x%.3f penalized=%s",
                    snapshot.captured() ? snapshot.player() : "none", event.getEntityLiving().getName(),
                    EntityList.getKey(projectile), projectile.getUniqueID(),
                    snapshot.captured() ? snapshot.item() : "none", snapshot.captured() ? snapshot.rule() : "none",
                    snapshot.percent(), before, event.getAmount(), snapshot.multiplier(), snapshot.penalized());
        }
    }

    /**
     * A projectile hit by an arrow-based entity. In vanilla, Spartan Weaponry and Ice and Fire an
     * explosion or fire source never names the arrow; the explosion, fire and magic checks keep it
     * so for other mods that build such a source with the arrow in it.
     */
    static boolean isProjectileHit(DamageSource source) {
        return source.isProjectile()
                && source.getImmediateSource() instanceof EntityArrow
                && !source.isExplosion()
                && !source.isFireDamage()
                && !source.isMagicDamage();
    }
}
