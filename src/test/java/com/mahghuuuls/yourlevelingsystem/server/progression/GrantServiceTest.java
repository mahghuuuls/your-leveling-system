package com.mahghuuuls.yourlevelingsystem.server.progression;

import com.mahghuuuls.yourlevelingsystem.api.GrantRequest;
import com.mahghuuuls.yourlevelingsystem.api.GrantResult;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRules;
import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.debug.DebugLog;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs the production grant path against real saved data, with the client sync replaced by a list. */
class GrantServiceTest {

    private final List<String> debugLines = new ArrayList<String>();
    private final List<GrantResult> synced = new ArrayList<GrantResult>();
    private YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);

    private GrantService service(boolean shared, boolean debug) {
        RuleSet rules = new RuleSet(ProgressionRules.formula(100, 50, 1.0, 50, 0, 1), shared, debug,
                Collections.<AttributeDefinition>emptyList(), WeaponRules.none());
        return new GrantService(rules, data, new DebugLog(debug, debugLines::add), synced::add);
    }

    @Test
    void sharedGrantCountsOnceAndReportsTheNewState() {
        GrantResult result = service(true, false).grant(GrantRequest.unnamed(500, null));
        assertEquals(GrantResult.Outcome.COUNTED, result.outcome());
        assertTrue(result.sharedPool());
        assertNull(result.destinationPlayer());
        assertEquals(500, result.counted());
        assertEquals(500, result.totalXp());
        // 100 + 150 + 200 = 450 XP reaches level 4.
        assertEquals(4, result.level());
        assertEquals(500, data.sharedPool().xp());
        assertEquals(1, synced.size());
    }

    @Test
    void sharedGrantNamingAPlayerStillGoesToTheSharedPool() {
        GrantResult result = service(true, false).grant(GrantRequest.forPlayer(UUID.randomUUID(), 500, null));
        assertTrue(result.sharedPool());
        assertEquals(500, data.sharedPool().xp());
        assertTrue(data.players().isEmpty());
    }

    @Test
    void repeatedKeyCountsOnceAndIgnoresTheRest() {
        GrantService service = service(true, false);
        int ignored = 0;
        for (int i = 0; i < 4; i++) {
            GrantResult result = service.grant(GrantRequest.unnamed(500, "dragon_quest"));
            if (result.outcome() == GrantResult.Outcome.IGNORED_REPEAT) {
                ignored++;
                assertEquals(0, result.counted());
                assertEquals(500, result.totalXp());
            }
        }
        assertEquals(3, ignored);
        assertEquals(500, data.sharedPool().xp());
        assertEquals(1, synced.size());
    }

    @Test
    void usedKeyStaysUsedAfterASaveAndLoad() {
        service(true, false).grant(GrantRequest.unnamed(500, "dragon_quest"));
        NBTTagCompound saved = data.writeToNBT(new NBTTagCompound());
        data = new YlsSavedData(YlsSavedData.NAME);
        data.readFromNBT(saved);

        GrantResult again = service(true, false).grant(GrantRequest.unnamed(500, "dragon_quest"));
        assertEquals(GrantResult.Outcome.IGNORED_REPEAT, again.outcome());
        assertEquals(500, data.sharedPool().xp());
    }

    @Test
    void ungrantedAmountsAreRefusedAndChangeNothing() {
        GrantService service = service(true, false);
        for (long amount : new long[] {0, -5}) {
            GrantResult result = service.grant(GrantRequest.unnamed(amount, "k"));
            assertEquals(GrantResult.Outcome.REFUSED, result.outcome());
            assertTrue(result.refusalReason().contains("positive"));
        }
        assertEquals(0, data.sharedPool().xp());
        assertFalse(data.sharedPool().isKeyUsed("k"));
        assertFalse(data.isDirty());
        assertTrue(synced.isEmpty());
    }

    @Test
    void individualModeNeedsAPlayerAndChangesOnlyThatPool() {
        GrantService service = service(false, false);
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        data.recordJoin(a);
        data.recordJoin(b);
        GrantResult unnamed = service.grant(GrantRequest.unnamed(500, null));
        assertEquals(GrantResult.Outcome.REFUSED, unnamed.outcome());
        assertTrue(unnamed.refusalReason().contains("must name a player"));

        GrantResult toA = service.grant(GrantRequest.forPlayer(a, 500, "quest"));
        assertEquals(a, toA.destinationPlayer());
        assertEquals(500, data.player(a).pool().xp());
        assertEquals(0, data.player(b).pool().xp());
        assertEquals(0, data.sharedPool().xp());
        assertEquals(GrantResult.Outcome.COUNTED, service.grant(GrantRequest.forPlayer(b, 500, "quest")).outcome());
        assertEquals(GrantResult.Outcome.IGNORED_REPEAT, service.grant(GrantRequest.forPlayer(a, 500, "quest")).outcome());
    }

    @Test
    void individualKeysStayUsedPerPlayerAfterASaveAndLoad() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        data.recordJoin(a);
        data.recordJoin(b);
        service(false, false).grant(GrantRequest.forPlayer(a, 500, "quest"));
        NBTTagCompound saved = data.writeToNBT(new NBTTagCompound());
        data = new YlsSavedData(YlsSavedData.NAME);
        data.readFromNBT(saved);

        GrantService service = service(false, false);
        assertEquals(GrantResult.Outcome.IGNORED_REPEAT, service.grant(GrantRequest.forPlayer(a, 500, "quest")).outcome());
        GrantResult toB = service.grant(GrantRequest.forPlayer(b, 300, "quest"));
        assertEquals(GrantResult.Outcome.COUNTED, toB.outcome());
        assertEquals(b, toB.destinationPlayer());
        assertEquals(500, data.player(a).pool().xp());
        assertEquals(300, data.player(b).pool().xp());
        assertEquals(0, data.sharedPool().xp());
    }

    @Test
    void individualModeRefusesAPlayerWhoNeverJoinedAndCreatesNoRecord() {
        UUID stranger = UUID.randomUUID();
        GrantResult result = service(false, false).grant(GrantRequest.forPlayer(stranger, 500, "quest"));
        assertEquals(GrantResult.Outcome.REFUSED, result.outcome());
        assertTrue(result.refusalReason().contains("never joined"), result.refusalReason());
        assertFalse(data.hasPlayer(stranger));
        assertTrue(data.players().isEmpty());
        assertFalse(data.isDirty());
        assertTrue(synced.isEmpty());
    }

    @Test
    void sharedModeTakesAnyNamedPlayerToTheSharedPool() {
        UUID stranger = UUID.randomUUID();
        GrantResult result = service(true, false).grant(GrantRequest.forPlayer(stranger, 500, null));
        assertEquals(GrantResult.Outcome.COUNTED, result.outcome());
        assertTrue(result.sharedPool());
        assertFalse(data.hasPlayer(stranger));
    }

    @Test
    void debugViewWritesOneLinePerGrant() {
        GrantService service = service(true, true);
        service.grant(GrantRequest.unnamed(500, "dragon_quest"));
        service.grant(GrantRequest.unnamed(500, "dragon_quest"));
        service.grant(GrantRequest.unnamed(0, null));
        assertEquals(3, debugLines.size(), debugLines.toString());
        assertEquals("[debug view] grant amount=500 destination=shared key=dragon_quest result=counted counted=500 level=4 xp=500",
                debugLines.get(0));
        assertTrue(debugLines.get(1).contains("key=dragon_quest result=ignored"), debugLines.get(1));
        assertTrue(debugLines.get(2).contains("amount=0 destination=none key=none result=refused"), debugLines.get(2));
    }

    @Test
    void debugViewOffWritesNothing() {
        GrantService service = service(true, false);
        service.grant(GrantRequest.unnamed(500, "dragon_quest"));
        service.grant(GrantRequest.unnamed(500, "dragon_quest"));
        service.grant(GrantRequest.unnamed(-1, null));
        assertTrue(debugLines.isEmpty());
    }

    @Test
    void blankKeyMeansNoKey() {
        GrantService service = service(true, false);
        service.grant(GrantRequest.unnamed(10, "  "));
        service.grant(GrantRequest.unnamed(10, "  "));
        assertEquals(20, data.sharedPool().xp());
        assertTrue(data.sharedPool().usedKeys().isEmpty());
    }
}
