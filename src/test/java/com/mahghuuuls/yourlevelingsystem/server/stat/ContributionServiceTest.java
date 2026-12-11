package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.api.stat.StatKind;
import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildSlots;
import com.mahghuuuls.yourlevelingsystem.core.stat.StatMapping;
import com.mahghuuuls.yourlevelingsystem.server.ApiBackend;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A test provider registers a spendable and a display-only stat through the public API; the
 * service runs against real saved data. The player entity is null: the fake stats do not use it.
 */
class ContributionServiceTest {

    private static final UUID ALEX = UUID.fromString("00000000-0000-0000-0000-00000000000a");

    private final StatRegistry registry = new StatRegistry();
    private final YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
    private final List<String> warnings = new ArrayList<String>();
    private final List<String> debugLines = new ArrayList<String>();
    private final FakeStat power = new FakeStat("testprovider:power", StatKind.SPENDABLE);
    private final FakeStat unmapped = new FakeStat("testprovider:unmapped", StatKind.SPENDABLE);
    private final FakeStat shown = new FakeStat("testprovider:shown", StatKind.DISPLAY_ONLY);

    @BeforeEach
    void installTheRegistryAndRegisterTheTestProvider() throws ReflectiveOperationException {
        setBackend(null);
        YourLevelingSystemApi.install(new ApiBackend(registry, () -> null, () -> false));
        YourLevelingSystemApi.registerStat(power);
        YourLevelingSystemApi.registerStat(unmapped);
        YourLevelingSystemApi.registerStat(shown);
        registry.close();
    }

    @AfterEach
    void uninstall() throws ReflectiveOperationException {
        setBackend(null);
    }

    private static void setBackend(Object backend) throws ReflectiveOperationException {
        Field field = YourLevelingSystemApi.class.getDeclaredField("backend");
        field.setAccessible(true);
        field.set(null, backend);
    }

    private ContributionService service(StatMapping... mappings) {
        List<StatMapping> active = registry.activeMappings(Arrays.asList(mappings), warnings::add);
        return new ContributionService(data, active, registry.spendable(), new DebugLog(true, debugLines::add), warnings::add);
    }

    private void applyBuild(int intellect) {
        data.setSlots(data.player(ALEX), BuildSlots.empty().withApplied(0, Allocation.of(Collections.singletonMap("intellect", intellect))));
    }

    @Test
    void theApiRefusesRegistrationAfterTheServerStarts() {
        assertThrows(IllegalStateException.class,
                () -> YourLevelingSystemApi.registerStat(new FakeStat("testprovider:late", StatKind.SPENDABLE)));
    }

    @Test
    void withoutAMappingTheProviderOnlyEverReceivesZero() {
        ContributionService service = service();
        applyBuild(4);
        service.refresh(null, ALEX, "Alex", "build");
        assertEquals(Collections.singletonList(0.0), power.received);
        assertEquals(Collections.singletonList(0.0), unmapped.received);
        assertTrue(shown.received.isEmpty());
    }

    @Test
    void refreshSetsEverySpendableStatToItsWholeTotalWithZeroIncluded() {
        ContributionService service = service(new StatMapping("intellect", "testprovider:power", 1));
        applyBuild(4);
        service.refresh(null, ALEX, "Alex", "build");
        assertEquals(4.0, power.current());
        assertEquals(Collections.singletonList(0.0), unmapped.received);

        service.refresh(null, ALEX, "Alex", "build");
        assertEquals(Arrays.asList(4.0, 4.0), power.received, "the same build twice sets the same total, never 8");

        applyBuild(0);
        service.refresh(null, ALEX, "Alex", "build");
        assertEquals(0.0, power.current(), "a refund removes the contribution");
        assertTrue(shown.received.isEmpty(), "display-only stats are never set");
    }

    @Test
    void theDebugViewWritesALinePerChangedStatAndOnePerRefresh() {
        ContributionService service = service(new StatMapping("intellect", "testprovider:power", 1.5));
        applyBuild(2);
        service.refresh(null, ALEX, "Alex", "login");
        service.refresh(null, ALEX, "Alex", "respawn");
        assertEquals(Arrays.asList(
                "[debug view] contribution set player=Alex totals={testprovider:power=3.0, testprovider:unmapped=0.0}",
                "[debug view] contribution refresh player=Alex reason=login stats=2 nonzero=1",
                "[debug view] contribution refresh player=Alex reason=respawn stats=2 nonzero=1"), debugLines);
        applyBuild(0);
        service.refresh(null, ALEX, "Alex", "build");
        assertEquals("[debug view] contribution player=Alex stat=testprovider:power total=0.0 previous=3.0", debugLines.get(3));
    }

    @Test
    void aFailingStatIsTurnedOffWithOneWarningAndTheOthersGoOn() {
        ContributionService service = service(
                new StatMapping("intellect", "testprovider:power", 1),
                new StatMapping("intellect", "testprovider:unmapped", 2));
        power.failure = new IllegalStateException("the player has no attribute test.Power");
        applyBuild(1);
        service.refresh(null, ALEX, "Alex", "login");
        service.refresh(null, ALEX, "Alex", "build");
        assertEquals(1, warnings.size(), warnings.toString());
        assertTrue(warnings.get(0).startsWith("Stat testprovider:power is turned off until the server restarts"), warnings.get(0));
        assertTrue(warnings.get(0).contains("'intellect = testprovider:power : 1.0'"), warnings.get(0));
        assertEquals(Arrays.asList(2.0, 2.0), unmapped.received);
        assertEquals(Collections.singleton("testprovider:power"), service.disabled());
    }
}
