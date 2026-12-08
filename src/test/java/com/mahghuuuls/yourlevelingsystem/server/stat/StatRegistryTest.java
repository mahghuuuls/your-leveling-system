package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatMapping;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatRegistryTest {

    private final StatRegistry registry = new StatRegistry();
    private final List<String> warnings = new ArrayList<String>();

    @Test
    void badIdsAndDuplicatesAreRefused() {
        registry.registerStat(new FakeStat("test:power", StatKind.SPENDABLE));
        assertThrows(IllegalArgumentException.class, () -> registry.registerStat(new FakeStat("test:power", StatKind.DISPLAY_ONLY)));
        assertThrows(IllegalArgumentException.class, () -> registry.registerStat(new FakeStat("Test:Power", StatKind.SPENDABLE)));
        assertThrows(IllegalArgumentException.class, () -> registry.registerStat(new FakeStat("power", StatKind.SPENDABLE)));
        assertThrows(IllegalArgumentException.class, () -> registry.registerStat(new FakeStat("test:power:x", StatKind.SPENDABLE)));
        assertThrows(IllegalArgumentException.class, () -> registry.registerStat(new FakeStat("test:other", null)));
        assertThrows(IllegalArgumentException.class, () -> registry.registerStat(null));
        assertEquals(1, registry.all().size());
    }

    @Test
    void registrationClosesAtServerStart() {
        registry.close();
        assertThrows(IllegalStateException.class, () -> registry.registerStat(new FakeStat("test:power", StatKind.SPENDABLE)));
    }

    @Test
    void onlyMappingsToSpendableStatsStayActiveAndEachOtherLineIsQuotedWithItsReason() {
        registry.registerStat(new FakeStat("test:power", StatKind.SPENDABLE));
        registry.registerStat(new FakeStat("test:shown", StatKind.DISPLAY_ONLY));
        registry.markProviderUnavailable("jawms", "JAWMS is not installed");
        List<StatMapping> active = registry.activeMappings(Arrays.asList(
                new StatMapping("intellect", "test:power", 1),
                new StatMapping("intellect", "test:shown", 1, "intellect=test:shown:1"),
                new StatMapping("intellect", "jawms:max_mana", 2),
                new StatMapping("luck", "jawms:max_mana", 1),
                new StatMapping("luck", "nomod:thing", 1)), warnings::add);
        assertEquals(1, active.size());
        assertEquals("test:power", active.get(0).statId());
        assertEquals(4, warnings.size(), warnings.toString());
        assertEquals("Config mappings.mappings line 'intellect=test:shown:1' is skipped: the stat test:shown is display-only.", warnings.get(0));
        assertEquals("Config mappings.mappings line 'intellect = jawms:max_mana : 2.0' is skipped: JAWMS is not installed, so the stat jawms:max_mana is not available.", warnings.get(1));
        assertTrue(warnings.get(2).contains("'luck = jawms:max_mana : 1.0'"), warnings.get(2));
        assertTrue(warnings.get(3).contains("no installed mod provides the stat nomod:thing"), warnings.get(3));
    }

    @Test
    void removingAProviderRemovesOnlyItsStats() {
        registry.registerStat(new FakeStat("critworks:a", StatKind.SPENDABLE));
        registry.registerStat(new FakeStat("critworks:b", StatKind.SPENDABLE));
        registry.registerStat(new FakeStat("critworksplus:c", StatKind.SPENDABLE));
        registry.removeProvider("critworks");
        assertNull(registry.get("critworks:a"));
        assertEquals(1, registry.spendable().size());
        assertEquals("critworksplus:c", registry.spendable().get(0).id());
    }
}
