package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.core.weapon.GradeLimits;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponBonusCurve;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRuleIndex;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Server to client at login: the display parts of the server's rules that the client computes
 * with: the bonus curve, the weapon rules with their requirements, the requirement penalty and the
 * grade limits, and the attributes' display names, short names and icons. The rules never change
 * while the server runs.
 */
public final class RulesSyncMessage implements IMessage {

    private WeaponRules weapons = WeaponRules.none();
    private Map<String, String> attributeNames = Collections.emptyMap();
    private Map<String, String> attributeIcons = Collections.emptyMap();
    private Map<String, String> attributeShortNames = Collections.emptyMap();

    /** For Forge, which decodes into an empty instance. */
    public RulesSyncMessage() {
    }

    public RulesSyncMessage(RuleSet rules) {
        this.weapons = rules.weapons();
        Map<String, String> names = new LinkedHashMap<String, String>();
        Map<String, String> icons = new LinkedHashMap<String, String>();
        Map<String, String> shortNames = new LinkedHashMap<String, String>();
        for (AttributeDefinition attribute : rules.attributes()) {
            names.put(attribute.id(), attribute.displayName());
            if (!attribute.icon().isEmpty()) {
                icons.put(attribute.id(), attribute.icon());
            }
            if (!attribute.shortName().isEmpty()) {
                shortNames.put(attribute.id(), attribute.shortName());
            }
        }
        this.attributeNames = Collections.unmodifiableMap(names);
        this.attributeIcons = Collections.unmodifiableMap(icons);
        this.attributeShortNames = Collections.unmodifiableMap(shortNames);
    }

    /** The server's weapon rules and curve. */
    public WeaponRules weapons() {
        return weapons;
    }

    /** Attribute ID to display name, in config order. */
    public Map<String, String> attributeNames() {
        return attributeNames;
    }

    /** Attribute ID to icon (an item ID with optional {@code @metadata}, or a texture ending in .png), for attributes that have one. */
    public Map<String, String> attributeIcons() {
        return attributeIcons;
    }

    /** The short name of an attribute for weapon hovers; its display name when it has none; the ID when neither is known. */
    public String attributeShortName(String id) {
        String shortName = attributeShortNames.get(id);
        if (shortName != null) {
            return shortName;
        }
        String name = attributeNames.get(id);
        return name == null ? id : name;
    }

    /** Attribute ID to short name, for attributes that have one. */
    public Map<String, String> attributeShortNames() {
        return attributeShortNames;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        WeaponBonusCurve curve = weapons.curve();
        buf.writeDouble(curve.bonusPerWeightedPoint());
        buf.writeBoolean(curve.softCapEnabled());
        buf.writeDouble(curve.softCapThreshold());
        buf.writeDouble(curve.bonusAfterSoftCap());
        List<WeaponRule> rules = weapons.index().rules();
        buf.writeInt(rules.size());
        for (WeaponRule rule : rules) {
            ByteBufUtils.writeUTF8String(buf, rule.matcher());
            Map<String, Double> weights = rule.weights();
            buf.writeInt(weights.size());
            for (Map.Entry<String, Double> entry : weights.entrySet()) {
                ByteBufUtils.writeUTF8String(buf, entry.getKey());
                buf.writeDouble(entry.getValue());
            }
            Map<String, Integer> requirements = rule.requirements();
            buf.writeInt(requirements.size());
            for (Map.Entry<String, Integer> entry : requirements.entrySet()) {
                ByteBufUtils.writeUTF8String(buf, entry.getKey());
                buf.writeInt(entry.getValue());
            }
        }
        buf.writeDouble(weapons.requirementPenalty());
        double[] limits = weapons.gradeLimits().values();
        buf.writeInt(limits.length);
        for (double limit : limits) {
            buf.writeDouble(limit);
        }
        buf.writeInt(attributeNames.size());
        for (Map.Entry<String, String> entry : attributeNames.entrySet()) {
            ByteBufUtils.writeUTF8String(buf, entry.getKey());
            ByteBufUtils.writeUTF8String(buf, entry.getValue());
        }
        writeMap(buf, attributeIcons);
        writeMap(buf, attributeShortNames);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        WeaponBonusCurve curve = new WeaponBonusCurve(nonNegative(buf.readDouble()), buf.readBoolean(),
                nonNegative(buf.readDouble()), nonNegative(buf.readDouble()));
        int ruleCount = NetworkCodec.readSize(buf);
        List<WeaponRule> rules = new ArrayList<WeaponRule>(ruleCount);
        for (int i = 0; i < ruleCount; i++) {
            String matcher = ByteBufUtils.readUTF8String(buf);
            int weightCount = NetworkCodec.readSize(buf);
            Map<String, Double> weights = new LinkedHashMap<String, Double>();
            for (int j = 0; j < weightCount; j++) {
                weights.put(ByteBufUtils.readUTF8String(buf), nonNegative(buf.readDouble()));
            }
            int requirementCount = NetworkCodec.readSize(buf);
            Map<String, Integer> requirements = new LinkedHashMap<String, Integer>();
            for (int j = 0; j < requirementCount; j++) {
                requirements.put(ByteBufUtils.readUTF8String(buf), Math.max(1, buf.readInt()));
            }
            rules.add(new WeaponRule(matcher, weights, requirements));
        }
        double penalty = nonNegative(buf.readDouble());
        double[] limits = new double[NetworkCodec.readSize(buf)];
        for (int i = 0; i < limits.length; i++) {
            limits[i] = buf.readDouble();
        }
        weapons = new WeaponRules(curve, new WeaponRuleIndex(rules), penalty, gradeLimitsOrDefaults(limits));

        int attributeCount = NetworkCodec.readSize(buf);
        Map<String, String> names = new LinkedHashMap<String, String>();
        for (int i = 0; i < attributeCount; i++) {
            names.put(ByteBufUtils.readUTF8String(buf), ByteBufUtils.readUTF8String(buf));
        }
        attributeNames = Collections.unmodifiableMap(names);
        attributeIcons = readMap(buf);
        attributeShortNames = readMap(buf);
    }

    /** The sent limits; the defaults when they are not valid limits, so a bad packet changes no hover. */
    static GradeLimits gradeLimitsOrDefaults(double[] limits) {
        try {
            return GradeLimits.of(limits);
        } catch (IllegalArgumentException e) {
            return GradeLimits.defaults();
        }
    }

    private static void writeMap(ByteBuf buf, Map<String, String> map) {
        buf.writeInt(map.size());
        for (Map.Entry<String, String> entry : map.entrySet()) {
            ByteBufUtils.writeUTF8String(buf, entry.getKey());
            ByteBufUtils.writeUTF8String(buf, entry.getValue());
        }
    }

    private static Map<String, String> readMap(ByteBuf buf) {
        int count = NetworkCodec.readSize(buf);
        Map<String, String> map = new LinkedHashMap<String, String>();
        for (int i = 0; i < count; i++) {
            map.put(ByteBufUtils.readUTF8String(buf), ByteBufUtils.readUTF8String(buf));
        }
        return Collections.unmodifiableMap(map);
    }

    /** A number from the wire, with NaN and negatives read as 0, so a bad packet cannot give a negative bonus. */
    private static double nonNegative(double value) {
        return value > 0 ? value : 0;
    }

    public static final class Handler implements IMessageHandler<RulesSyncMessage, IMessage> {

        @Override
        public IMessage onMessage(final RulesSyncMessage message, MessageContext ctx) {
            FMLCommonHandler.instance().getWorldThread(ctx.netHandler)
                    .addScheduledTask(() -> YlsNetwork.clientBridge.onRulesSync(message));
            return null;
        }
    }
}
