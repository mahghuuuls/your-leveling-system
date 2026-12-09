package com.mahghuuuls.yourlevelingsystem.server.data;

import com.mahghuuuls.yourlevelingsystem.Tags;
import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.Favorites;
import com.mahghuuuls.yourlevelingsystem.core.build.Preset;
import com.mahghuuuls.yourlevelingsystem.core.build.PresetList;
import com.mahghuuuls.yourlevelingsystem.core.respec.RespecState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The mod's only persistent state, saved once per world as {@code data/yourlevelingsystem.dat}:
 * the server clock, the shared pool and one record per player UUID. Only this package knows the NBT
 * shape; every change goes through a method here so the data is marked for saving.
 *
 * <p>Level and point budget are not stored. They follow from XP and the current settings.
 */
public final class YlsSavedData extends WorldSavedData {

    public static final String NAME = Tags.MOD_ID;
    /** Bump on any change to the NBT shape, and read older versions in {@link #readFromNBT}. */
    static final int DATA_VERSION = 5;

    private static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    private long serverClock;
    private final ProgressionPool sharedPool = new ProgressionPool();
    private final Map<UUID, PlayerRecord> players = new LinkedHashMap<UUID, PlayerRecord>();
    /** Set when the file was written by a newer build; such data must not be used or overwritten. */
    private int newerDataVersion;

    public YlsSavedData(String name) {
        super(name);
    }

    /**
     * Loads or creates the data in overworld map storage, which all dimensions share.
     *
     * @throws IllegalStateException when the file was written by a newer build of the mod
     */
    public static YlsSavedData get(MinecraftServer server) {
        World overworld = server.getWorld(0);
        MapStorage storage = overworld.getMapStorage();
        YlsSavedData data = (YlsSavedData) storage.getOrLoadData(YlsSavedData.class, NAME);
        if (data == null) {
            data = new YlsSavedData(NAME);
            storage.setData(NAME, data);
        }
        data.checkUsable();
        return data;
    }

    void checkUsable() {
        if (newerDataVersion != 0) {
            throw new IllegalStateException("data/" + NAME + ".dat was written by a newer version of " + Tags.MOD_NAME
                    + " (data version " + newerDataVersion + ", this build reads up to " + DATA_VERSION
                    + "). Stopping so the file is not overwritten. Install the newer mod version or restore a backup.");
        }
    }

    /** Server running time in ticks, counted while the server runs and saved with the world. */
    public long serverClock() {
        return serverClock;
    }

    public void advanceClock() {
        serverClock++;
        markDirty();
    }

    public ProgressionPool sharedPool() {
        return sharedPool;
    }

    /** The player's record, created when the player has none yet. */
    public PlayerRecord player(UUID uuid) {
        PlayerRecord record = players.get(uuid);
        if (record == null) {
            record = new PlayerRecord(uuid);
            players.put(uuid, record);
            markDirty();
        }
        return record;
    }

    /**
     * Records that the player joined, so grants can name them while offline. The login handler
     * calls this at every join; it creates the record at the first one.
     */
    public void recordJoin(UUID uuid) {
        player(uuid);
    }

    /** True when the player has a record: they joined since this mod was installed. Creates no record. */
    public boolean hasPlayer(UUID uuid) {
        return players.containsKey(uuid);
    }

    /** The player's applied build; empty when the player has no record. Creates no record. */
    public Allocation appliedBuild(UUID uuid) {
        PlayerRecord record = players.get(uuid);
        return record == null ? Allocation.empty() : record.applied();
    }

    /**
     * The pool that grants change and players see: the shared pool when shared progression is on,
     * otherwise the named player's own pool. Returns null when shared progression is off and no
     * player is named. Both kinds persist, so switching the setting loses nothing.
     */
    public ProgressionPool livePool(boolean sharedProgression, UUID player) {
        if (sharedProgression) {
            return sharedPool;
        }
        return player == null ? null : player(player).pool();
    }

    public Collection<PlayerRecord> players() {
        return Collections.unmodifiableCollection(players.values());
    }

    /**
     * Adds XP to {@code pool} and records {@code key} as used when it is not null. Returns the XP
     * actually added; it is less than {@code amount} only when the pool reaches {@code Long.MAX_VALUE}.
     * Only the grant service calls this, so every XP change goes through the grant rules and the
     * debug view.
     */
    public long addXp(ProgressionPool pool, long amount, String key) {
        long added = pool.add(amount, key);
        markDirty();
        return added;
    }

    /** Replaces the player's applied build. Only the build service calls this. */
    public void setApplied(PlayerRecord record, Allocation allocation) {
        record.applied(allocation);
        markDirty();
    }

    /** Replaces the player's presets. Only the build service calls this. */
    public void setPresets(PlayerRecord record, PresetList presets) {
        record.presets(presets);
        markDirty();
    }

    /** Replaces the player's favorite stats. Only the build service calls this. */
    public void setFavorites(PlayerRecord record, Favorites favorites) {
        record.favorites(favorites);
        markDirty();
    }

    /** Replaces the player's respec timers. Only the build service calls this. */
    public void setRespec(PlayerRecord record, RespecState state) {
        record.respec(state);
        markDirty();
    }

    /**
     * Sets whether the player is still to be told that a config change reset their build. Only the
     * build service calls this.
     */
    public void setResetNotice(PlayerRecord record, boolean pending) {
        record.resetNoticePending(pending);
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        int version = nbt.getInteger("dataVersion");
        if (version > DATA_VERSION) {
            newerDataVersion = version;
            return;
        }
        serverClock = nbt.getLong("serverClock");
        readPool(nbt.getCompoundTag("sharedPool"), sharedPool);
        players.clear();
        NBTTagList list = nbt.getTagList("players", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            UUID uuid;
            try {
                uuid = UUID.fromString(entry.getString("uuid"));
            } catch (IllegalArgumentException e) {
                LOGGER.error("Skipping a saved player record with an invalid UUID '{}' in data/{}.dat", entry.getString("uuid"), NAME);
                continue;
            }
            PlayerRecord record = new PlayerRecord(uuid);
            readPool(entry.getCompoundTag("pool"), record.pool());
            // Version 1 had no applied build; a missing tag reads as an empty build.
            try {
                record.applied(readAllocation(entry.getCompoundTag("applied"), uuid));
            } catch (ArithmeticException e) {
                // Keep the pool and its used grant keys; only the corrupt build is dropped, so its points become unspent.
                LOGGER.error("Resetting the applied build of player {} in data/{}.dat: its points add up past the largest whole number", uuid, NAME);
            }
            // Versions 1 and 2 had no presets and no respec timers; missing tags read as none.
            record.presets(readPresets(entry.getTagList("presets", Constants.NBT.TAG_COMPOUND), uuid));
            // Versions 1 to 4 had no favorites; a missing tag reads as none.
            record.favorites(readFavorites(entry.getTagList("favorites", Constants.NBT.TAG_STRING)));
            if (entry.hasKey("respec", Constants.NBT.TAG_COMPOUND)) {
                record.respec(readRespec(entry.getCompoundTag("respec"), uuid));
            }
            // Versions 1 to 3 had no reset notice; a missing tag reads as none.
            record.resetNoticePending(entry.getBoolean("resetNotice"));
            players.put(uuid, record);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        nbt.setInteger("dataVersion", DATA_VERSION);
        nbt.setLong("serverClock", serverClock);
        nbt.setTag("sharedPool", writePool(sharedPool));
        NBTTagList list = new NBTTagList();
        for (PlayerRecord record : players.values()) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString("uuid", record.uuid().toString());
            entry.setTag("pool", writePool(record.pool()));
            entry.setTag("applied", writeAllocation(record.applied()));
            entry.setTag("presets", writePresets(record.presets()));
            if (record.favorites().size() > 0) {
                entry.setTag("favorites", writeFavorites(record.favorites()));
            }
            // Finished timers are not kept.
            RespecState respec = record.respec().settled(serverClock);
            if (!respec.equals(RespecState.NONE)) {
                entry.setTag("respec", writeRespec(respec));
            }
            if (record.resetNoticePending()) {
                entry.setBoolean("resetNotice", true);
            }
            list.appendTag(entry);
        }
        nbt.setTag("players", list);
        return nbt;
    }

    @Override
    public boolean isDirty() {
        // Never save over a file this build could not read.
        return newerDataVersion == 0 && super.isDirty();
    }

    private static void readPool(NBTTagCompound nbt, ProgressionPool pool) {
        NBTTagList keys = nbt.getTagList("usedKeys", Constants.NBT.TAG_STRING);
        List<String> keyList = new ArrayList<String>();
        for (int i = 0; i < keys.tagCount(); i++) {
            keyList.add(keys.getStringTagAt(i));
        }
        pool.load(nbt.getLong("xp"), keyList);
    }

    private static Allocation readAllocation(NBTTagCompound nbt, UUID player) {
        Map<String, Integer> points = new HashMap<String, Integer>();
        for (String id : nbt.getKeySet()) {
            int value = nbt.getInteger(id);
            if (value < 0) {
                LOGGER.error("Skipping negative points {} for attribute '{}' of player {} in data/{}.dat", value, id, player, NAME);
                continue;
            }
            points.put(id, value);
        }
        return Allocation.of(points);
    }

    private static PresetList readPresets(NBTTagList list, UUID player) {
        PresetList presets = PresetList.empty();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            String name = entry.getString("name");
            Allocation points;
            try {
                points = readAllocation(entry.getCompoundTag("points"), player);
            } catch (ArithmeticException e) {
                LOGGER.error("Skipping preset '{}' of player {} in data/{}.dat: its points add up past the largest whole number", name, player, NAME);
                continue;
            }
            // No limit here: presets saved under a higher limit are kept.
            PresetList.Change change = presets.save(name, points, Integer.MAX_VALUE);
            if (change.check() != BuildCheck.OK) {
                LOGGER.error("Skipping preset '{}' of player {} in data/{}.dat: {}", name, player, NAME, change.check());
                continue;
            }
            presets = change.list();
        }
        return presets;
    }

    private static Favorites readFavorites(NBTTagList list) {
        List<String> ids = new ArrayList<String>(list.tagCount());
        for (int i = 0; i < list.tagCount(); i++) {
            ids.add(list.getStringTagAt(i));
        }
        return Favorites.of(ids);
    }

    private static NBTTagList writeFavorites(Favorites favorites) {
        NBTTagList list = new NBTTagList();
        for (String id : favorites.asList()) {
            list.appendTag(new NBTTagString(id));
        }
        return list;
    }

    private static NBTTagList writePresets(PresetList presets) {
        NBTTagList list = new NBTTagList();
        for (Preset preset : presets.asList()) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setString("name", preset.name());
            entry.setTag("points", writeAllocation(preset.points()));
            list.appendTag(entry);
        }
        return list;
    }

    private static RespecState readRespec(NBTTagCompound nbt, UUID player) {
        Allocation undo = null;
        if (nbt.hasKey("undo", Constants.NBT.TAG_COMPOUND)) {
            try {
                undo = readAllocation(nbt.getCompoundTag("undo"), player);
            } catch (ArithmeticException e) {
                LOGGER.error("Dropping the undo build of player {} in data/{}.dat: its points add up past the largest whole number", player, NAME);
            }
        }
        return new RespecState(nbt.getLong("trialEnd"), undo, nbt.getLong("cooldownEnd"));
    }

    private static NBTTagCompound writeRespec(RespecState state) {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setLong("trialEnd", state.trialEnd());
        if (state.undo() != null) {
            nbt.setTag("undo", writeAllocation(state.undo()));
        }
        nbt.setLong("cooldownEnd", state.cooldownEnd());
        return nbt;
    }

    private static NBTTagCompound writeAllocation(Allocation allocation) {
        NBTTagCompound nbt = new NBTTagCompound();
        for (Map.Entry<String, Integer> entry : allocation.asMap().entrySet()) {
            nbt.setInteger(entry.getKey(), entry.getValue());
        }
        return nbt;
    }

    private static NBTTagCompound writePool(ProgressionPool pool) {
        NBTTagCompound nbt = new NBTTagCompound();
        nbt.setLong("xp", pool.xp());
        NBTTagList keys = new NBTTagList();
        for (String key : pool.usedKeys()) {
            keys.appendTag(new NBTTagString(key));
        }
        nbt.setTag("usedKeys", keys);
        return nbt;
    }
}
