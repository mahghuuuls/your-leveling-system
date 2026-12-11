package com.mahghuuuls.yourlevelingsystem.server.data;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildSlots;
import com.mahghuuuls.yourlevelingsystem.core.respec.RespecState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Exercises the production NBT read and write of the saved data, without a world. */
class YlsSavedDataTest {

    private static YlsSavedData reload(YlsSavedData data) {
        NBTTagCompound nbt = data.writeToNBT(new NBTTagCompound());
        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        return loaded;
    }

    @Test
    void appliedBuildOfAPlayerWithoutARecordIsEmptyAndCreatesNoRecord() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        UUID player = UUID.fromString("00000000-0000-0000-0000-000000000001");
        assertSame(Allocation.empty(), data.appliedBuild(player));
        assertTrue(data.players().isEmpty());
        assertFalse(data.isDirty());
        Map<String, Integer> points = new LinkedHashMap<String, Integer>();
        points.put("strength", 3);
        data.setSlots(data.player(player), BuildSlots.empty().withApplied(0, Allocation.of(points)));
        assertEquals(3, data.appliedBuild(player).points("strength"));
    }

    @Test
    void aRecordedJoinMakesThePlayerKnownOnceAndSurvivesARoundTrip() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        UUID player = UUID.randomUUID();
        assertFalse(data.hasPlayer(player));
        data.recordJoin(player);
        data.recordJoin(player);
        assertTrue(data.hasPlayer(player));
        assertEquals(1, data.players().size());
        assertTrue(data.isDirty());

        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(data.writeToNBT(new NBTTagCompound()));
        assertTrue(loaded.hasPlayer(player));
    }

    @Test
    void roundTripKeepsClockPoolsKeysAndPlayers() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        for (int i = 0; i < 1234; i++) {
            data.advanceClock();
        }
        data.addXp(data.sharedPool(), 64700, "dragon_quest");
        data.addXp(data.sharedPool(), 5, "second_key");
        UUID player = UUID.fromString("00000000-0000-0000-0000-000000000001");
        data.addXp(data.player(player).pool(), 42, "own_key");

        YlsSavedData loaded = reload(data);

        assertEquals(1234, loaded.serverClock());
        assertEquals(64705, loaded.sharedPool().xp());
        assertEquals(Arrays.asList("dragon_quest", "second_key"), Arrays.asList(loaded.sharedPool().usedKeys().toArray()));
        assertEquals(1, loaded.players().size());
        assertEquals(42, loaded.player(player).pool().xp());
        assertTrue(loaded.player(player).pool().isKeyUsed("own_key"));
        assertFalse(loaded.player(player).pool().isKeyUsed("dragon_quest"));
    }

    @Test
    void writesTheDocumentedShapeWithoutLevelOrBudget() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        data.addXp(data.sharedPool(), 300, null);
        NBTTagCompound nbt = data.writeToNBT(new NBTTagCompound());
        assertEquals(YlsSavedData.DATA_VERSION, nbt.getInteger("dataVersion"));
        assertEquals(4, nbt.getKeySet().size(), nbt.toString());
        NBTTagCompound shared = nbt.getCompoundTag("sharedPool");
        assertEquals(2, shared.getKeySet().size(), shared.toString());
        assertEquals(300, shared.getLong("xp"));
    }

    @Test
    void changesMarkTheDataForSaving() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        assertFalse(data.isDirty());
        data.addXp(data.sharedPool(), 1, null);
        assertTrue(data.isDirty());
    }

    @Test
    void livePoolFollowsTheSharedSetting() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        UUID player = UUID.randomUUID();
        assertSame(data.sharedPool(), data.livePool(true, player));
        assertSame(data.sharedPool(), data.livePool(true, null));
        assertSame(data.player(player).pool(), data.livePool(false, player));
        assertNull(data.livePool(false, null));
    }

    @Test
    void newerDataVersionIsRefusedAndNeverSaved() {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setInteger("dataVersion", YlsSavedData.DATA_VERSION + 1);
        nbt.setLong("serverClock", 99);
        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        assertThrows(IllegalStateException.class, loaded::checkUsable);
        loaded.markDirty();
        assertFalse(loaded.isDirty());
        assertEquals(0, loaded.serverClock());
    }

    @Test
    void malformedPlayerRecordIsSkipped() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        UUID good = UUID.randomUUID();
        data.addXp(data.player(good).pool(), 7, null);
        NBTTagCompound nbt = data.writeToNBT(new NBTTagCompound());
        NBTTagCompound bad = new NBTTagCompound();
        bad.setString("uuid", "not-a-uuid");
        NBTTagList players = nbt.getTagList("players", 10);
        players.appendTag(bad);

        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        assertEquals(1, loaded.players().size());
        assertEquals(7, loaded.player(good).pool().xp());
    }

    @Test
    void appliedBuildSurvivesARoundTripAndMarksTheDataForSaving() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        UUID player = UUID.randomUUID();
        PlayerRecord record = data.player(player);
        data.writeToNBT(new NBTTagCompound());
        data.setDirty(false);
        Map<String, Integer> points = new LinkedHashMap<String, Integer>();
        points.put("strength", 3);
        points.put("luck", 1);
        data.setSlots(record, BuildSlots.empty().withApplied(0, Allocation.of(points)));
        assertTrue(data.isDirty());

        YlsSavedData loaded = reload(data);
        assertEquals(Allocation.of(points), loaded.player(player).applied());
        NBTTagCompound entry = data.writeToNBT(new NBTTagCompound()).getTagList("players", 10).getCompoundTagAt(0);
        assertEquals(3, entry.getTagList("slots", 10).getCompoundTagAt(0).getInteger("strength"));
        assertEquals(0, entry.getInteger("selectedSlot"));
        assertFalse(entry.hasKey("applied"), entry.toString());
    }

    @Test
    void versionOneFileWithoutAppliedBuildsReadsAsEmptyBuilds() {
        UUID player = UUID.randomUUID();
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setInteger("dataVersion", 1);
        nbt.setLong("serverClock", 5);
        NBTTagList players = new NBTTagList();
        NBTTagCompound entry = new NBTTagCompound();
        entry.setString("uuid", player.toString());
        NBTTagCompound pool = new NBTTagCompound();
        pool.setLong("xp", 40);
        entry.setTag("pool", pool);
        players.appendTag(entry);
        nbt.setTag("players", players);

        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        loaded.checkUsable();
        assertEquals(Allocation.empty(), loaded.player(player).applied());
        assertEquals(40, loaded.player(player).pool().xp());
    }

    private static NBTTagCompound fileWithApplied(UUID player, NBTTagCompound applied) {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setInteger("dataVersion", YlsSavedData.DATA_VERSION);
        NBTTagList players = new NBTTagList();
        NBTTagCompound entry = new NBTTagCompound();
        entry.setString("uuid", player.toString());
        NBTTagCompound pool = new NBTTagCompound();
        pool.setLong("xp", 40);
        entry.setTag("pool", pool);
        entry.setTag("applied", applied);
        players.appendTag(entry);
        nbt.setTag("players", players);
        return nbt;
    }

    @Test
    void negativeAppliedPointsAreSkippedAndTheRestIsKept() {
        UUID player = UUID.randomUUID();
        NBTTagCompound applied = new NBTTagCompound();
        applied.setInteger("strength", -2);
        applied.setInteger("luck", 3);
        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(fileWithApplied(player, applied));
        assertEquals(Allocation.of(java.util.Collections.singletonMap("luck", 3)), loaded.player(player).applied());
    }

    @Test
    void overflowingAppliedBuildIsResetAndTheRecordAndLaterRecordsAreKept() {
        UUID broken = UUID.randomUUID();
        UUID later = UUID.randomUUID();
        NBTTagCompound applied = new NBTTagCompound();
        applied.setInteger("strength", Integer.MAX_VALUE);
        applied.setInteger("luck", 1);
        NBTTagCompound nbt = fileWithApplied(broken, applied);
        NBTTagCompound laterApplied = new NBTTagCompound();
        laterApplied.setInteger("luck", 2);
        nbt.getTagList("players", 10).appendTag(fileWithApplied(later, laterApplied).getTagList("players", 10).getCompoundTagAt(0));

        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        assertEquals(2, loaded.players().size());
        assertEquals(Allocation.empty(), loaded.player(broken).applied());
        assertEquals(40, loaded.player(broken).pool().xp());
        assertEquals(Allocation.of(java.util.Collections.singletonMap("luck", 2)), loaded.player(later).applied());
    }
    @Test
    void slotsAndRespecTimersSurviveARoundTripWithTheClock() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        for (int i = 0; i < 500; i++) {
            data.advanceClock();
        }
        UUID player = UUID.fromString("00000000-0000-0000-0000-000000000002");
        PlayerRecord record = data.player(player);
        Allocation strength = Allocation.of(Collections.singletonMap("strength", 5));
        Allocation dexterity = Allocation.of(Collections.singletonMap("dexterity", 3));
        BuildSlots slots = BuildSlots.empty().withSlot(0, strength).withApplied(2, dexterity);
        data.setSlots(record, slots);
        RespecState respec = RespecState.NONE.afterRespec(500, 3600);
        data.setRespec(record, respec);

        YlsSavedData loaded = reload(data);

        assertEquals(slots, loaded.player(player).slots());
        assertEquals(2, loaded.player(player).slots().selected());
        assertEquals(dexterity, loaded.player(player).applied());
        assertEquals(respec, loaded.player(player).respec());
        // The clock is saved too, so the time left is the same after a restart.
        assertEquals(3600, loaded.player(player).respec().cooldownTicksLeft(loaded.serverClock()));
    }

    @Test
    void finishedTimersAreNotSaved() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        UUID player = UUID.randomUUID();
        data.setRespec(data.player(player), new RespecState(3));
        for (int i = 0; i < 3; i++) {
            data.advanceClock();
        }
        assertEquals(RespecState.NONE, reload(data).player(player).respec());
    }

    @Test
    void aCooldownSurvivesARoundTrip() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        UUID player = UUID.randomUUID();
        RespecState cooldown = new RespecState(9000);
        data.setRespec(data.player(player), cooldown);
        assertEquals(cooldown, reload(data).player(player).respec());
    }

    @Test
    void anOldSaveWithATrialLoadsAndKeepsItsCooldownEnd() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        UUID player = UUID.randomUUID();
        data.setRespec(data.player(player), new RespecState(9000));
        NBTTagCompound nbt = data.writeToNBT(new NBTTagCompound());
        // A save from before the trial was removed also holds a trial end and an undo build.
        NBTTagCompound respec = nbt.getTagList("players", 10).getCompoundTagAt(0).getCompoundTag("respec");
        respec.setLong("trialEnd", 5000);
        NBTTagCompound undo = new NBTTagCompound();
        undo.setInteger("strength", 3);
        respec.setTag("undo", undo);
        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        loaded.checkUsable();
        assertEquals(new RespecState(9000), loaded.player(player).respec());
        NBTTagCompound written = loaded.writeToNBT(new NBTTagCompound()).getTagList("players", 10).getCompoundTagAt(0).getCompoundTag("respec");
        assertFalse(written.hasKey("trialEnd"), written.toString());
        assertFalse(written.hasKey("undo"), written.toString());
    }

    @Test
    void noRespecTagIsWrittenWithoutTimers() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        data.player(UUID.randomUUID());
        NBTTagCompound entry = data.writeToNBT(new NBTTagCompound()).getTagList("players", 10).getCompoundTagAt(0);
        assertFalse(entry.hasKey("respec"), entry.toString());
        assertTrue(entry.hasKey("slots"), entry.toString());
    }

    @Test
    void versionTwoFileReadsItsBuildIntoSlotOneWithNoTimers() {
        UUID player = UUID.randomUUID();
        NBTTagCompound applied = new NBTTagCompound();
        applied.setInteger("strength", 2);
        NBTTagCompound nbt = fileWithApplied(player, applied);
        nbt.setInteger("dataVersion", 2);
        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        loaded.checkUsable();
        assertEquals(0, loaded.player(player).slots().selected());
        assertEquals(Allocation.empty(), loaded.player(player).slots().slot(1));
        assertSame(RespecState.NONE, loaded.player(player).respec());
        assertEquals(2, loaded.player(player).applied().points("strength"));
    }

    @Test
    void aVersionFiveFileDropsItsPresetsAndKeepsItsAppliedBuildInSlotOne() {
        UUID player = UUID.randomUUID();
        NBTTagCompound applied = new NBTTagCompound();
        applied.setInteger("strength", 4);
        NBTTagCompound nbt = fileWithApplied(player, applied);
        nbt.setInteger("dataVersion", 5);
        NBTTagList presets = new NBTTagList();
        NBTTagCompound preset = new NBTTagCompound();
        preset.setString("name", "Main");
        NBTTagCompound points = new NBTTagCompound();
        points.setInteger("luck", 1);
        preset.setTag("points", points);
        presets.appendTag(preset);
        nbt.getTagList("players", 10).getCompoundTagAt(0).setTag("presets", presets);
        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        loaded.checkUsable();
        BuildSlots slots = loaded.player(player).slots();
        assertEquals(0, slots.selected());
        assertEquals(4, slots.slot(0).points("strength"));
        assertEquals(Allocation.empty(), slots.slot(1));
        assertEquals(Allocation.empty(), slots.slot(2));
        NBTTagCompound written = loaded.writeToNBT(new NBTTagCompound()).getTagList("players", 10).getCompoundTagAt(0);
        assertFalse(written.hasKey("presets"), written.toString());
    }

    @Test
    void aSavedSlotThatDoesNotExistSelectsSlotOne() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        UUID player = UUID.randomUUID();
        data.setSlots(data.player(player), BuildSlots.empty().withApplied(1, Allocation.of(Collections.singletonMap("luck", 2))));
        NBTTagCompound nbt = data.writeToNBT(new NBTTagCompound());
        nbt.getTagList("players", 10).getCompoundTagAt(0).setInteger("selectedSlot", 7);
        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        assertEquals(0, loaded.player(player).slots().selected());
        assertEquals(2, loaded.player(player).slots().slot(1).points("luck"));
    }

    @Test
    void aShortSlotListIsPaddedAndExtraSlotsAreDropped() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        UUID player = UUID.randomUUID();
        data.setSlots(data.player(player), BuildSlots.empty().withApplied(0, Allocation.of(Collections.singletonMap("luck", 2))));
        NBTTagCompound nbt = data.writeToNBT(new NBTTagCompound());
        NBTTagCompound entry = nbt.getTagList("players", 10).getCompoundTagAt(0);
        NBTTagList slots = entry.getTagList("slots", 10);
        NBTTagList shortList = new NBTTagList();
        shortList.appendTag(slots.getCompoundTagAt(0));
        entry.setTag("slots", shortList);
        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        assertEquals(2, loaded.player(player).slots().slot(0).points("luck"));
        assertEquals(Allocation.empty(), loaded.player(player).slots().slot(2));
        NBTTagList longList = new NBTTagList();
        for (int i = 0; i < 5; i++) {
            longList.appendTag(slots.getCompoundTagAt(0).copy());
        }
        entry.setTag("slots", longList);
        YlsSavedData longLoaded = new YlsSavedData(YlsSavedData.NAME);
        longLoaded.readFromNBT(nbt);
        assertEquals(3, longLoaded.player(player).slots().asList().size());
    }

    @Test
    void aPendingResetNoticeSurvivesARoundTripAndIsNotWrittenWhenCleared() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        UUID told = UUID.randomUUID();
        UUID pending = UUID.randomUUID();
        data.setResetNotice(data.player(told), true);
        data.setResetNotice(data.player(told), false);
        data.setResetNotice(data.player(pending), true);
        NBTTagCompound nbt = data.writeToNBT(new NBTTagCompound());
        NBTTagList players = nbt.getTagList("players", 10);
        assertFalse(players.getCompoundTagAt(0).hasKey("resetNotice"));
        assertTrue(players.getCompoundTagAt(1).getBoolean("resetNotice"));
        YlsSavedData loaded = reload(data);
        assertFalse(loaded.player(told).resetNoticePending());
        assertTrue(loaded.player(pending).resetNoticePending());
    }

    @Test
    void versionThreeFileReadsWithNoResetNotice() {
        UUID player = UUID.randomUUID();
        NBTTagCompound nbt = fileWithApplied(player, new NBTTagCompound());
        nbt.setInteger("dataVersion", 3);
        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        loaded.checkUsable();
        assertFalse(loaded.player(player).resetNoticePending());
    }

    @Test
    void aFavoritesTagOfTheRemovedSheetIsIgnoredAndNotWrittenBack() {
        YlsSavedData data = new YlsSavedData(YlsSavedData.NAME);
        for (int i = 0; i < 100; i++) {
            data.advanceClock();
        }
        UUID player = UUID.randomUUID();
        PlayerRecord record = data.player(player);
        data.addXp(record.pool(), 250, null);
        BuildSlots slots = BuildSlots.empty().withSlot(0, Allocation.of(Collections.singletonMap("strength", 4)))
                .withApplied(1, Allocation.of(Collections.singletonMap("luck", 2)));
        data.setSlots(record, slots);
        RespecState respec = RespecState.NONE.afterRespec(100, 1200);
        data.setRespec(record, respec);
        NBTTagCompound nbt = data.writeToNBT(new NBTTagCompound());
        nbt.setInteger("dataVersion", 6);
        NBTTagList favorites = new NBTTagList();
        favorites.appendTag(new NBTTagString("jawms:max_mana"));
        nbt.getTagList("players", 10).getCompoundTagAt(0).setTag("favorites", favorites);

        YlsSavedData loaded = new YlsSavedData(YlsSavedData.NAME);
        loaded.readFromNBT(nbt);
        loaded.checkUsable();

        assertEquals(slots, loaded.player(player).slots());
        assertEquals(1, loaded.player(player).slots().selected());
        assertEquals(250, loaded.player(player).pool().xp());
        assertEquals(respec, loaded.player(player).respec());
        NBTTagCompound written = loaded.writeToNBT(new NBTTagCompound());
        assertFalse(written.getTagList("players", 10).getCompoundTagAt(0).hasKey("favorites"));
    }
}
