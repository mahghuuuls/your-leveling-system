package com.mahghuuuls.yourlevelingsystem.weapon;

import com.mahghuuuls.yourlevelingsystem.api.weapon.WeaponScalingEvent;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRuleIndex;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Weights other mods set through the weapon scaling event, and the fallback when a listener fails. */
class WeaponScalingResolverTest {

    private final List<String> warnings = new ArrayList<String>();

    private static WeaponRule sword() {
        Map<String, Double> weights = new LinkedHashMap<String, Double>();
        weights.put("strength", 1.0);
        weights.put("dexterity", 0.5);
        return new WeaponRule("minecraft:iron_sword", weights, Collections.singletonMap("strength", 5));
    }

    private WeaponScalingResolver resolver(Consumer<WeaponScalingEvent> listener) {
        return new WeaponScalingResolver(WeaponRuleIndex.empty(), listener, warnings::add);
    }

    @Test
    void withoutAChangeTheRuleItselfIsUsed() {
        WeaponRule rule = sword();
        assertSame(rule, resolver(event -> { }).scale(rule, null, null));
    }

    @Test
    void aListenerThatAddsHalfAStrengthWeightGivesOnePointFive() {
        WeaponRule scaled = resolver(event -> event.weights().merge("strength", 0.5, Double::sum)).scale(sword(), null, null);
        assertEquals(1.5, scaled.weight("strength"), 1e-9);
        assertEquals(0.5, scaled.weight("dexterity"), 1e-9);
        assertEquals("{strength=5}", scaled.requirements().toString(), "the event never changes requirements");
        assertTrue(warnings.isEmpty());
    }

    @Test
    void theEventShowsTheRuleWeightsAndAWeightOfZeroIsDropped() {
        List<Map<String, Double>> seen = new ArrayList<Map<String, Double>>();
        WeaponRule scaled = resolver(event -> {
            seen.add(event.getRuleWeights());
            event.weights().put("dexterity", 0.0);
        }).scale(sword(), null, null);
        assertEquals("{strength=1.0, dexterity=0.5}", seen.get(0).toString());
        assertEquals("{strength=1.0}", scaled.weights().toString());
    }

    @Test
    void aThrowingListenerIsWarnedOnceAndTheRuleWeightsApply() {
        WeaponRule rule = sword();
        WeaponScalingResolver resolver = resolver(event -> {
            throw new IllegalStateException("broken listener");
        });
        assertSame(rule, resolver.scale(rule, null, null));
        assertSame(rule, resolver.scale(rule, null, null));
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).contains("WeaponScalingResolverTest") && warnings.get(0).contains("broken listener"), warnings.get(0));
    }

    @Test
    void everyInvalidWeightFallsBackToTheRuleWeights() {
        WeaponRule rule = sword();
        for (double bad : new double[] {-1.0, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertSame(rule, resolver(event -> event.weights().put("strength", bad)).scale(rule, null, null), "weight " + bad);
        }
    }

    @Test
    void invalidWeightsAreWarnedOnceForAllListeners() {
        WeaponRule rule = sword();
        double[] bad = {-1.0};
        WeaponScalingResolver resolver = resolver(event -> event.weights().put("strength", bad[0]));
        resolver.scale(rule, null, null);
        bad[0] = Double.NaN;
        assertSame(rule, resolver.scale(rule, null, null));
        assertEquals(1, warnings.size(), warnings.toString());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void aValueThatIsNotADoubleFallsBackToTheRuleWeights() {
        WeaponRule rule = sword();
        assertSame(rule, resolver(event -> ((Map) event.weights()).put("strength", "1.5")).scale(rule, null, null));
        assertEquals(1, warnings.size(), warnings.toString());
    }

    @Test
    void anAssertionErrorInAListenerFallsBackToTheRuleWeights() {
        WeaponRule rule = sword();
        assertSame(rule, resolver(event -> {
            throw new AssertionError("listener assertion");
        }).scale(rule, null, null));
        assertEquals(1, warnings.size(), warnings.toString());
    }

    @Test
    void aCheckedExceptionWrappedByTheBusIsNamedAfterItsCause() {
        WeaponRule rule = sword();
        assertSame(rule, resolver(event -> {
            throw new RuntimeException(new java.io.IOException("listener io"));
        }).scale(rule, null, null));
        assertTrue(warnings.get(0).contains("IOException: listener io"), warnings.get(0));
    }

    @Test
    void theListenerIsTheFrameBeforeTheGeneratedHandler() {
        Throwable error = new IllegalStateException("x");
        error.setStackTrace(new StackTraceElement[] {
                new StackTraceElement("net.minecraft.nbt.NBTTagCompound", "getBoolean", "NBTTagCompound.java", 1),
                new StackTraceElement("com.example.reforge.ReforgeListener", "onScaling", "ReforgeListener.java", 2),
                new StackTraceElement("net.minecraftforge.fml.common.eventhandler.ASMEventHandler_12_ReforgeListener_onScaling",
                        "invoke", ".dynamic", -1),
                new StackTraceElement("net.minecraftforge.fml.common.eventhandler.EventBus", "post", "EventBus.java", 3)});
        assertEquals("com.example.reforge.ReforgeListener", WeaponScalingResolver.listenerOf(error));
    }
}
