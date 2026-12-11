package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.core.weapon.GradeLimits;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponBonusCurve;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRuleIndex;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The rules sync gives the client the same weapon results as the server's rules. */
class RulesSyncMessageTest {

    private static final double EPSILON = 1e-9;

    private static RuleSet rules() {
        Map<String, Double> sword = new LinkedHashMap<String, Double>();
        sword.put("strength", 1.0);
        sword.put("dexterity", 0.5);
        Map<String, Double> daggers = new LinkedHashMap<String, Double>();
        daggers.put("dexterity", 1.5);
        Map<String, Integer> swordNeeds = new LinkedHashMap<String, Integer>();
        swordNeeds.put("strength", 5);
        swordNeeds.put("dexterity", 2);
        WeaponRules weapons = new WeaponRules(new WeaponBonusCurve(2.0, true, 20.0, 1.0), new WeaponRuleIndex(Arrays.asList(
                new WeaponRule("minecraft:iron_sword", sword, swordNeeds), new WeaponRule("spartan*:dagger_*", daggers))), 0.25,
                GradeLimits.of(2.0, 1.5, 1.0, 0.5, 0.25));
        return RuleSet.builder(ProgressionRules.explicit(new long[] {100}, 2, 0, 1)).weapons(weapons)
                .attributes(Arrays.asList(new AttributeDefinition("strength", "Strength", "Hits harder", "minecraft:iron_sword", "Str"),
                        new AttributeDefinition("dexterity", "Dexterity", "")))
                .build();
    }

    @Test
    void theClientReadsTheCurveRulesNamesShortNamesAndGradeLimits() {
        RuleSet server = rules();
        ByteBuf buf = Unpooled.buffer();
        new RulesSyncMessage(server).toBytes(buf);
        RulesSyncMessage read = new RulesSyncMessage();
        read.fromBytes(buf);
        assertEquals(0, buf.readableBytes(), "bytes left over");

        WeaponRules client = read.weapons();
        assertEquals(2, client.index().size());
        assertEquals(true, client.curve().softCapEnabled());
        assertEquals(20.0, client.curve().softCapThreshold(), EPSILON);
        assertEquals(1.0, client.curve().bonusAfterSoftCap(), EPSILON);
        assertEquals(0.25, client.requirementPenalty(), EPSILON);
        assertEquals("{strength=5, dexterity=2}", client.index().resolve("minecraft:iron_sword").requirements().toString());
        assertTrue(client.index().resolve("spartanweaponry:dagger_iron").requirements().isEmpty());
        assertEquals("{strength=Str}", read.attributeShortNames().toString());
        assertEquals("S:2.0, A:1.5, B:1.0, C:0.5, D:0.25", client.gradeLimits().toString());
        assertEquals("{strength=Strength, dexterity=Dexterity}", read.attributeNames().toString());
        assertEquals("{strength=minecraft:iron_sword}", read.attributeIcons().toString());

        Map<String, Integer> points = new LinkedHashMap<String, Integer>();
        points.put("strength", 18);
        points.put("dexterity", 10);
        Allocation build = Allocation.of(points);
        for (String item : new String[] {"minecraft:iron_sword", "spartanweaponry:dagger_iron"}) {
            WeaponRule serverRule = server.weapons().index().resolve(item);
            WeaponRule clientRule = client.index().resolve(item);
            assertEquals(server.weapons().bonusPercent(serverRule, build), client.bonusPercent(clientRule, build), EPSILON, item);
            assertEquals(serverRule.weights(), clientRule.weights(), item);
        }
        assertNull(client.index().resolve("minecraft:stick"));
    }

    @Test
    void aShortNameFallsBackToTheDisplayNameThenTheId() {
        RulesSyncMessage message = new RulesSyncMessage(rules());
        assertEquals("Str", message.attributeShortName("strength"));
        assertEquals("Dexterity", message.attributeShortName("dexterity"));
        assertEquals("mana", message.attributeShortName("mana"));
    }

    @Test
    void aPacketWithInvalidGradeLimitsDecodesWithTheDefaults() {
        assertEquals("S:2.0, A:1.5, B:1.0, C:0.5, D:0.25", decodedLimits(2.0, 1.5, 1.0, 0.5, 0.25));
        assertEquals(GradeLimits.defaults().toString(), decodedLimits(1.0, 2.0, 0.5, 0.3, 0.1));
        assertEquals(GradeLimits.defaults().toString(), decodedLimits(1.0));
    }

    /** Decodes a packet with no weapon rules or attributes and the given grade limits. */
    private static String decodedLimits(double... limits) {
        ByteBuf buf = Unpooled.buffer();
        buf.writeDouble(2.0);
        buf.writeBoolean(false);
        buf.writeDouble(20.0);
        buf.writeDouble(1.0);
        buf.writeInt(0);
        buf.writeDouble(0.5);
        buf.writeInt(limits.length);
        for (double limit : limits) {
            buf.writeDouble(limit);
        }
        buf.writeInt(0);
        buf.writeInt(0);
        buf.writeInt(0);
        RulesSyncMessage read = new RulesSyncMessage();
        read.fromBytes(buf);
        assertEquals(0, buf.readableBytes());
        return read.weapons().gradeLimits().toString();
    }

    @Test
    void aRuleCountAboveTheBoundIsRefused() {
        ByteBuf buf = Unpooled.buffer();
        buf.writeDouble(2.0);
        buf.writeBoolean(false);
        buf.writeDouble(20.0);
        buf.writeDouble(1.0);
        buf.writeInt(NetworkCodec.MAX_ENTRIES + 1);
        assertThrows(IllegalArgumentException.class, () -> new RulesSyncMessage().fromBytes(buf));
    }
}
