package com.mahghuuuls.yourlevelingsystem.weapon;

import com.mahghuuuls.yourlevelingsystem.api.weapon.WeaponScalingEvent;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRuleIndex;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Turns a weapon stack into its effective rule: the pack's rule for its item, with the weights
 * other mods set through {@link WeaponScalingEvent}. The damage on the server and the displays on
 * the client both use it, so they agree (ARC-012). The rule of each item is found once and cached.
 * Use one instance per side, on that side's main thread.
 */
public final class WeaponScalingResolver {

    /** Cache entry for an item that no rule matches. */
    private static final WeaponRule NO_RULE = new WeaponRule("", Collections.<String, Double>emptyMap());

    private final WeaponRuleIndex index;
    private final Consumer<WeaponScalingEvent> poster;
    private final Consumer<String> warnings;
    private final Map<Item, WeaponRule> ruleCache = new IdentityHashMap<Item, WeaponRule>();
    private final Set<String> warned = new HashSet<String>();

    /**
     * @param poster   posts the event, normally {@code MinecraftForge.EVENT_BUS::post}
     * @param warnings receives one line per listener class that fails
     */
    public WeaponScalingResolver(WeaponRuleIndex index, Consumer<WeaponScalingEvent> poster, Consumer<String> warnings) {
        this.index = index;
        this.poster = poster;
        this.warnings = warnings;
    }

    /** The pack's rule for the stack's item, or null when the stack is empty or no rule matches. */
    public WeaponRule ruleFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        WeaponRule rule = ruleCache.get(item);
        if (rule == null) {
            ResourceLocation id = item.getRegistryName();
            WeaponRule found = id == null ? null : index.resolve(id.toString());
            rule = found == null ? NO_RULE : found;
            ruleCache.put(item, rule);
        }
        return rule == NO_RULE ? null : rule;
    }

    /** The effective rule of the stack for the player (may be null), or null when it has no rule. */
    public WeaponRule resolve(ItemStack stack, EntityPlayer player) {
        WeaponRule rule = ruleFor(stack);
        return rule == null ? null : scale(rule, stack, player);
    }

    /**
     * The rule with the weights listeners set for this stack; the rule itself when no listener
     * changes them, when one throws, or when one leaves an invalid weight.
     */
    public WeaponRule scale(WeaponRule rule, ItemStack stack, EntityPlayer player) {
        Map<String, Double> ruleWeights = rule.weights();
        WeaponScalingEvent event = new WeaponScalingEvent(stack, player, ruleWeights);
        try {
            poster.accept(event);
        } catch (RuntimeException | LinkageError e) {
            warnOnce(listenerOf(e), "a weapon scaling listener (" + listenerOf(e) + ") failed for " + rule.matcher()
                    + ", so the rule's weights are used: " + e);
            return rule;
        }
        Map<String, Double> changed = event.weights();
        if (changed.equals(ruleWeights)) {
            return rule;
        }
        Map<String, Double> effective = new LinkedHashMap<String, Double>();
        for (Map.Entry<String, Double> entry : changed.entrySet()) {
            Double weight = entry.getValue();
            if (entry.getKey() == null || weight == null || weight.isNaN() || weight.isInfinite() || weight < 0) {
                warnOnce("invalid weight", "a weapon scaling listener left the weight " + weight + " for '" + entry.getKey()
                        + "' on " + rule.matcher() + ", so the rule's weights are used");
                return rule;
            }
            if (weight > 0) {
                effective.put(entry.getKey(), weight);
            }
        }
        return rule.withWeights(effective);
    }

    private void warnOnce(String key, String line) {
        if (warned.add(key)) {
            warnings.accept(line);
        }
    }

    /**
     * The class that threw: the first stack frame outside the JDK, the Forge event bus, its
     * generated handler classes and this resolver.
     */
    static String listenerOf(Throwable error) {
        for (StackTraceElement frame : error.getStackTrace()) {
            String name = frame.getClassName();
            if (name.startsWith("java.") || name.startsWith("sun.") || name.startsWith("jdk.")
                    || name.startsWith("net.minecraftforge.fml.common.eventhandler.") || name.contains("ASMEventHandler")
                    || name.equals(WeaponScalingResolver.class.getName()) || name.startsWith(WeaponScalingResolver.class.getName() + "$")) {
                continue;
            }
            return name;
        }
        return error.getClass().getName();
    }
}
