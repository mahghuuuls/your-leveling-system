package com.mahghuuuls.yourlevelingsystem.api.weapon;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.eventhandler.Event;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lets another mod change the attribute weights of one weapon stack, for example from its NBT.
 *
 * <p>Your Leveling System posts this event on its own bus,
 * {@link com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi#weaponScalingBus()}, not on
 * {@code MinecraftForge.EVENT_BUS}; register your listener there. It is posted each time the mod needs
 * the weights of a stack that has a weapon rule: for every melee hit and every projectile release
 * on the server, and for the weapon hover and the altar's stat preview on the client. A listener
 * must therefore run on both sides and give the same answer on both, or the hover and the preview
 * can differ from the damage. Keep it cheap: it runs on every hit with a ruled weapon.
 *
 * <p>Change {@link #weights()}: put, replace or remove entries. Keys are attribute IDs from the
 * pack's config; an ID the pack does not have does nothing. Values are weights of at least 0; a
 * weight of 0 or a removed entry means the attribute adds nothing. The weapon's requirements cannot
 * be changed here. Applied points count as {@code points x weight}, summed into the weapon's
 * weighted points, as for a rule written in the config.
 *
 * <p>If a listener throws, the rule's own weights are used for that stack and one warning is logged
 * per listener class. If a listener leaves a weight that is negative, not a number, infinite or
 * not a {@code Double}, the rule's own weights are used for that stack and one warning is logged
 * for all such weights, since the event cannot tell which listener set it.
 *
 * <p>Not cancelable. Runs on the server thread or the client thread, never on another thread.
 */
public class WeaponScalingEvent extends Event {

    private final ItemStack stack;
    private final EntityPlayer player;
    private final Map<String, Double> ruleWeights;
    private final Map<String, Double> weights;

    /** Posted by Your Leveling System; other mods only listen. */
    public WeaponScalingEvent(ItemStack stack, EntityPlayer player, Map<String, Double> ruleWeights) {
        this.stack = stack;
        this.player = player;
        this.ruleWeights = Collections.unmodifiableMap(new LinkedHashMap<String, Double>(ruleWeights));
        this.weights = new LinkedHashMap<String, Double>(ruleWeights);
    }

    /** The weapon stack. Do not change it. */
    public ItemStack getStack() {
        return stack;
    }

    /** The player who holds or used the weapon; may be null when no player is known. */
    public EntityPlayer getPlayer() {
        return player;
    }

    /** The weights the pack's rule gives this weapon, attribute ID to weight. Read only. */
    public Map<String, Double> getRuleWeights() {
        return ruleWeights;
    }

    /** The weights that will be used, attribute ID to weight; starts as a copy of the rule's. Change it. */
    public Map<String, Double> weights() {
        return weights;
    }
}
