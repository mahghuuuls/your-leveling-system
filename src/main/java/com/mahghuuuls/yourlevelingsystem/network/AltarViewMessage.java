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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
        private final int base;
        private final int staged;
        private final boolean known;
        private final int current;

        /** @param current points applied now, which a staged reset or preset does not change until Apply */
        public Row(String id, String displayName, String description, int base, int staged, boolean known, int current) {
            this.id = id;
            this.displayName = displayName;
            this.description = description;
            this.base = base;
            this.staged = staged;
            this.known = known;
            this.current = current;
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
        public int base() {
            return base;
        }

        /** Points staged on top of the base. */
        public int staged() {
            return staged;
        }

        /** False for an attribute the server no longer has, named by a staged preset. */
        public boolean known() {
            return known;
        }

        /** Points applied now. */
        public int current() {
            return current;
        }

        /** Points after Apply: the base plus the staged points. */
        public int result() {
            return base + staged;
        }
    }

    /** One stat whose value the staged build changes. */
    public static final class PreviewRow {

        private final String statId;
        private final String displayName;
        private final String mode;
        private final double live;
        private final double proposed;
        private final boolean higherIsBetter;
        private final boolean fallback;
        private final String valueName;

        /** @param mode the name of the stat API's preview mode, for example EXACT_TOTAL */
        public PreviewRow(String statId, String displayName, String mode, double live, double proposed,
                boolean higherIsBetter, boolean fallback, String valueName) {
            this.statId = statId;
            this.displayName = displayName;
            this.mode = mode;
            this.live = live;
            this.proposed = proposed;
            this.higherIsBetter = higherIsBetter;
            this.fallback = fallback;
            this.valueName = valueName;
        }

        public String statId() {
            return statId;
        }

        public String displayName() {
            return displayName;
        }

        /** The name of the stat API's preview mode, for example EXACT_TOTAL. */
        public String mode() {
            return mode;
        }

        public double live() {
            return live;
        }

        public double proposed() {
            return proposed;
        }

        public boolean higherIsBetter() {
            return higherIsBetter;
        }

        /** True when the stat's own preview failed and the values are this mod's contribution. */
        public boolean fallback() {
            return fallback;
        }

        /** The value shown, when it is not the stat itself (for example "Crit chance %"); empty otherwise. */
        public String valueName() {
            return valueName;
        }
    }

    /** One saved preset, whether it can be loaded now, its points and what it would change. */
    public static final class PresetRow {

        private final String name;
        private final int points;
        private final BuildCheck fit;
        private final Map<String, Integer> allocation;
        private final List<PreviewRow> changes;

        public PresetRow(String name, int points, BuildCheck fit) {
            this(name, points, fit, Collections.<String, Integer>emptyMap(), Collections.<PreviewRow>emptyList());
        }

        /**
         * @param allocation the preset's points per attribute id, in the preset's order
         * @param changes    the stats that would change from the applied build to this preset
         */
        public PresetRow(String name, int points, BuildCheck fit, Map<String, Integer> allocation, List<PreviewRow> changes) {
            this.name = name;
            this.points = points;
            this.fit = fit;
            this.allocation = Collections.unmodifiableMap(new LinkedHashMap<String, Integer>(allocation));
            this.changes = Collections.unmodifiableList(new ArrayList<PreviewRow>(changes));
        }

        /** The preset's points per attribute id. */
        public Map<String, Integer> allocation() {
            return allocation;
        }

        /** The stats that would change if the preset replaced the applied build. */
        public List<PreviewRow> changes() {
            return changes;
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
    private int appliedUnspent;
    private List<PreviewRow> previews = Collections.emptyList();

    /** For Forge, which decodes into an empty instance. */
    public AltarViewMessage() {
    }

    /**
     * @param unspent           budget minus the staged result
     * @param result            the outcome of the request that caused this view
     * @param trialTicksLeft    server ticks until the trial ends; 0 when none runs
     * @param cooldownTicksLeft server ticks until the cooldown ends; 0 when none runs
     * @param appliedUnspent    budget minus the applied build
     * @param previews          the stats the staged build changes
     */
    public AltarViewMessage(int level, int budget, int unspent, List<Row> rows, Event event, BuildCheck result,
            StagedBuild.BaseKind baseKind, String presetName, List<PresetRow> presets, int maxPresets,
            long trialTicksLeft, long cooldownTicksLeft, int appliedUnspent, List<PreviewRow> previews) {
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
        this.appliedUnspent = appliedUnspent;
        this.previews = previews;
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

    /** Points unspent now, before Apply. */
    public int appliedUnspent() {
        return appliedUnspent;
    }

    public List<PreviewRow> previews() {
        return previews;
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
            buf.writeInt(row.base);
            buf.writeInt(row.staged);
            buf.writeBoolean(row.known);
            buf.writeInt(row.current);
        }
        buf.writeByte(baseKind.ordinal());
        ByteBufUtils.writeUTF8String(buf, presetName);
        buf.writeInt(presets.size());
        for (PresetRow preset : presets) {
            ByteBufUtils.writeUTF8String(buf, preset.name);
            buf.writeInt(preset.points);
            buf.writeByte(preset.fit.ordinal());
            buf.writeInt(preset.allocation.size());
            for (Map.Entry<String, Integer> entry : preset.allocation.entrySet()) {
                ByteBufUtils.writeUTF8String(buf, entry.getKey());
                buf.writeInt(entry.getValue());
            }
            writePreviews(buf, preset.changes);
        }
        buf.writeInt(maxPresets);
        buf.writeLong(trialTicksLeft);
        buf.writeLong(cooldownTicksLeft);
        buf.writeInt(appliedUnspent);
        writePreviews(buf, previews);
    }

    private static void writePreviews(ByteBuf buf, List<PreviewRow> previews) {
        buf.writeInt(previews.size());
        for (PreviewRow preview : previews) {
            ByteBufUtils.writeUTF8String(buf, preview.statId);
            ByteBufUtils.writeUTF8String(buf, preview.displayName);
            ByteBufUtils.writeUTF8String(buf, preview.mode);
            buf.writeDouble(preview.live);
            buf.writeDouble(preview.proposed);
            buf.writeBoolean(preview.higherIsBetter);
            buf.writeBoolean(preview.fallback);
            ByteBufUtils.writeUTF8String(buf, preview.valueName);
        }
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
                    ByteBufUtils.readUTF8String(buf), buf.readInt(), buf.readInt(), buf.readBoolean(), buf.readInt()));
        }
        rows = decodedRows;
        baseKind = StagedBuild.BaseKind.values()[ordinal(buf.readByte(), StagedBuild.BaseKind.values().length)];
        presetName = ByteBufUtils.readUTF8String(buf);
        int presetCount = NetworkCodec.readSize(buf);
        List<PresetRow> decodedPresets = new ArrayList<PresetRow>(presetCount);
        for (int i = 0; i < presetCount; i++) {
            String name = ByteBufUtils.readUTF8String(buf);
            int points = buf.readInt();
            BuildCheck fit = BuildCheck.values()[ordinal(buf.readByte(), BuildCheck.values().length)];
            int allocationCount = NetworkCodec.readSize(buf);
            Map<String, Integer> allocation = new LinkedHashMap<String, Integer>();
            for (int j = 0; j < allocationCount; j++) {
                allocation.put(ByteBufUtils.readUTF8String(buf), buf.readInt());
            }
            decodedPresets.add(new PresetRow(name, points, fit, allocation, readPreviews(buf)));
        }
        presets = decodedPresets;
        maxPresets = buf.readInt();
        trialTicksLeft = buf.readLong();
        cooldownTicksLeft = buf.readLong();
        appliedUnspent = buf.readInt();
        previews = readPreviews(buf);
    }

    private static List<PreviewRow> readPreviews(ByteBuf buf) {
        int previewCount = NetworkCodec.readSize(buf);
        List<PreviewRow> decodedPreviews = new ArrayList<PreviewRow>(previewCount);
        for (int i = 0; i < previewCount; i++) {
            decodedPreviews.add(new PreviewRow(ByteBufUtils.readUTF8String(buf), ByteBufUtils.readUTF8String(buf),
                    ByteBufUtils.readUTF8String(buf), buf.readDouble(), buf.readDouble(),
                    buf.readBoolean(), buf.readBoolean(), ByteBufUtils.readUTF8String(buf)));
        }
        return decodedPreviews;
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
