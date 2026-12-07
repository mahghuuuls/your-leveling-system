package com.mahghuuuls.yourlevelingsystem.server.data;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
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
}
