package com.mahghuuuls.yourlevelingsystem.server;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import com.mahghuuuls.yourlevelingsystem.api.GrantResult;
import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import com.mahghuuuls.yourlevelingsystem.server.progression.GrantService;
import com.mahghuuuls.yourlevelingsystem.server.stat.StatRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A test caller granting through the public API, backed by the production grant service. */
class ApiBackendTest {

    private final YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
    private final List<GrantResult> synced = new ArrayList<GrantResult>();
    private GrantService running;
    private boolean onServerThread = true;

    @BeforeEach
    void install() throws ReflectiveOperationException {
        setBackend(null);
        RuleSet rules = new RuleSet(ProgressionRules.formula(100, 50, 1.0, 50, 0, 1), false, false,
                Collections.<AttributeDefinition>emptyList(), WeaponRules.none());
        running = new GrantService(rules, data, new DebugLog(false, line -> { }), synced::add);
        YourLevelingSystemApi.install(new ApiBackend(new StatRegistry(), () -> running, () -> onServerThread));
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

    @Test
    void aKeyCountsOnceAndTheSecondCallIsARepeat() {
        UUID a = UUID.randomUUID();
        data.recordJoin(a);
        GrantResult first = YourLevelingSystemApi.grant(GrantRequest.forPlayer(a, 500, "api_quest"));
        GrantResult second = YourLevelingSystemApi.grant(GrantRequest.forPlayer(a, 500, "api_quest"));
        assertEquals(GrantResult.Outcome.COUNTED, first.outcome());
        assertEquals(a, first.destinationPlayer());
        assertEquals(500, first.counted());
        assertEquals(4, first.level());
        assertEquals(GrantResult.Outcome.IGNORED_REPEAT, second.outcome());
        assertEquals(500, second.totalXp());
        assertEquals(500, data.player(a).pool().xp());
        assertEquals(1, synced.size());
    }

    @Test
    void anInvalidRequestIsARefusedResultNotAnException() {
        GrantResult unnamed = YourLevelingSystemApi.grant(GrantRequest.unnamed(500, null));
        assertEquals(GrantResult.Outcome.REFUSED, unnamed.outcome());
        assertTrue(unnamed.refusalReason().contains("must name a player"));
        assertEquals(GrantResult.Outcome.REFUSED,
                YourLevelingSystemApi.grant(GrantRequest.forPlayer(UUID.randomUUID(), 0, null)).outcome());
        assertTrue(synced.isEmpty());
    }

    @Test
    void aCallOffTheServerThreadIsRefusedAndChangesNothing() {
        onServerThread = false;
        UUID a = UUID.randomUUID();
        IllegalStateException refused = assertThrows(IllegalStateException.class,
                () -> YourLevelingSystemApi.grant(GrantRequest.forPlayer(a, 500, "api_quest")));
        assertTrue(refused.getMessage().contains("server thread"), refused.getMessage());
        assertTrue(data.players().isEmpty());
        assertTrue(synced.isEmpty());
    }

    @Test
    void aCallWithNoServerRunningIsRefused() {
        running = null;
        IllegalStateException refused = assertThrows(IllegalStateException.class,
                () -> YourLevelingSystemApi.grant(GrantRequest.unnamed(500, null)));
        assertTrue(refused.getMessage().contains("no server"), refused.getMessage());
    }

    @Test
    void aNullRequestIsAnArgumentError() {
        assertThrows(IllegalArgumentException.class, () -> YourLevelingSystemApi.grant(null));
    }
}
