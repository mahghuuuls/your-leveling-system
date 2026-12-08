package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.StagedBuild;
import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Server to client: what the open altar screen shows, as the server holds it. */
public final class AltarViewMessage implements IMessage {

    /** What the last request did, so the screen can say it. The order is part of the protocol: append only. */
    public enum Event {
        OPENED,
        EDITED,
        APPLIED,
        REFRESHED,
        UNDONE,
        PRESETS_CHANGED
    }

    /** One attribute line. */
    public static final class Row {

        private final String id;
        private final String displayName;
        private final String description;
        private final int applied;
        private final int staged;
        private final boolean known;

        public Row(String id, String displayName, String description, int applied, int staged, boolean known) {
            this.id = id;
            this.displayName = displayName;
            this.description = description;
            this.applied = applied;
            this.staged = staged;
            this.known = known;
        }

        public String id() {
            return id;
        }

        public String displayName() {
            return displayName;
        }

        public String description() {
            return description;
        }

        /** Points in the staged base: the applied build, or the staged reset or preset. */
        public int applied() {
            return applied;
        }

        /** Points staged on top of the base. */
        public int staged() {
            return staged;
        }

        /** False for an attribute the server no longer has, named by a staged preset. */
        public boolean known() {
            return known;
        }
    }

    /** One saved preset and whether it can be loaded now. */
    public static final class PresetRow {

        private final String name;
        private final int points;
        private final BuildCheck fit;

        public PresetRow(String name, int points, BuildCheck fit) {
            this.name = name;
            this.points = points;
            this.fit = fit;
        }

        public String name() {
            return name;
        }

        /** All points the preset uses. */
        public int points() {
            return points;
        }

        /** OK, or why it cannot be loaded now (unknown attribute, over budget). */
        public BuildCheck fit() {
            return fit;
        }
    }

    private int level;
    private int budget;
    private int unspent;
    private List<Row> rows = Collections.emptyList();
    private Event event = Event.OPENED;
    private BuildCheck result = BuildCheck.OK;
    private StagedBuild.BaseKind baseKind = StagedBuild.BaseKind.APPLIED;
    private String presetName = "";
    private List<PresetRow> presets = Collections.emptyList();
    private int maxPresets;
    private long trialTicksLeft;
    private long cooldownTicksLeft;

    /** For Forge, which decodes into an empty instance. */
    public AltarViewMessage() {
    }

    /**
     * @param unspent           budget minus the staged result
     * @param result            the outcome of the request that caused this view
     * @param trialTicksLeft    server ticks until the trial ends; 0 when none runs
     * @param cooldownTicksLeft server ticks until the cooldown ends; 0 when none runs
     */
    public AltarViewMessage(int level, int budget, int unspent, List<Row> rows, Event event, BuildCheck result,
            StagedBuild.BaseKind baseKind, String presetName, List<PresetRow> presets, int maxPresets,
            long trialTicksLeft, long cooldownTicksLeft) {
        this.level = level;
        this.budget = budget;
        this.unspent = unspent;
        this.rows = rows;
        this.event = event;
        this.result = result;
        this.baseKind = baseKind;
        this.presetName = presetName;
        this.presets = presets;
        this.maxPresets = maxPresets;
        this.trialTicksLeft = trialTicksLeft;
        this.cooldownTicksLeft = cooldownTicksLeft;
    }

    public int level() {
        return level;
    }

    public int budget() {
        return budget;
    }

    /** Points left after the staged build. */
    public int unspent() {
        return unspent;
    }

    public List<Row> rows() {
        return rows;
    }

    public Event event() {
        return event;
    }

    public BuildCheck result() {
        return result;
    }

    /** What the staged build starts from; anything but APPLIED makes Apply a respec. */
    public StagedBuild.BaseKind baseKind() {
        return baseKind;
    }

    /** The staged preset's name; empty unless a preset load is staged. */
    public String presetName() {
        return presetName;
    }

    public List<PresetRow> presets() {
        return presets;
    }

    public int maxPresets() {
        return maxPresets;
    }

    /** Server ticks until the trial ends when this view was sent; 0 when none runs. Undo is possible while it is above 0. */
    public long trialTicksLeft() {
        return trialTicksLeft;
    }

    /** Server ticks until the cooldown ends when this view was sent; 0 when none runs. */
    public long cooldownTicksLeft() {
        return cooldownTicksLeft;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(level);
        buf.writeInt(budget);
        buf.writeInt(unspent);
        buf.writeByte(event.ordinal());
        buf.writeByte(result.ordinal());
        buf.writeInt(rows.size());
        for (Row row : rows) {
            ByteBufUtils.writeUTF8String(buf, row.id);
            ByteBufUtils.writeUTF8String(buf, row.displayName);
            ByteBufUtils.writeUTF8String(buf, row.description);
            buf.writeInt(row.applied);
            buf.writeInt(row.staged);
            buf.writeBoolean(row.known);
        }
        buf.writeByte(baseKind.ordinal());
        ByteBufUtils.writeUTF8String(buf, presetName);
        buf.writeInt(presets.size());
        for (PresetRow preset : presets) {
            ByteBufUtils.writeUTF8String(buf, preset.name);
            buf.writeInt(preset.points);
            buf.writeByte(preset.fit.ordinal());
        }
        buf.writeInt(maxPresets);
        buf.writeLong(trialTicksLeft);
        buf.writeLong(cooldownTicksLeft);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        level = buf.readInt();
        budget = buf.readInt();
        unspent = buf.readInt();
        event = Event.values()[ordinal(buf.readByte(), Event.values().length)];
        result = BuildCheck.values()[ordinal(buf.readByte(), BuildCheck.values().length)];
        int size = NetworkCodec.readSize(buf);
        List<Row> decodedRows = new ArrayList<Row>(size);
        for (int i = 0; i < size; i++) {
            decodedRows.add(new Row(ByteBufUtils.readUTF8String(buf), ByteBufUtils.readUTF8String(buf),
                    ByteBufUtils.readUTF8String(buf), buf.readInt(), buf.readInt(), buf.readBoolean()));
        }
        rows = decodedRows;
        baseKind = StagedBuild.BaseKind.values()[ordinal(buf.readByte(), StagedBuild.BaseKind.values().length)];
        presetName = ByteBufUtils.readUTF8String(buf);
        int presetCount = NetworkCodec.readSize(buf);
        List<PresetRow> decodedPresets = new ArrayList<PresetRow>(presetCount);
        for (int i = 0; i < presetCount; i++) {
            decodedPresets.add(new PresetRow(ByteBufUtils.readUTF8String(buf), buf.readInt(),
                    BuildCheck.values()[ordinal(buf.readByte(), BuildCheck.values().length)]));
        }
        presets = decodedPresets;
        maxPresets = buf.readInt();
        trialTicksLeft = buf.readLong();
        cooldownTicksLeft = buf.readLong();
    }

    private static int ordinal(int value, int count) {
        if (value < 0 || value >= count) {
            throw new IllegalArgumentException("value out of range: " + value);
        }
        return value;
    }

    public static final class Handler implements IMessageHandler<AltarViewMessage, IMessage> {

        @Override
        public IMessage onMessage(final AltarViewMessage message, MessageContext ctx) {
            FMLCommonHandler.instance().getWorldThread(ctx.netHandler)
                    .addScheduledTask(() -> YlsNetwork.clientBridge.onAltarView(message));
            return null;
        }
    }
}
