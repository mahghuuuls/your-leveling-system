package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildSlots;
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

    /** What the last request did, so the screen can say it. The order is part of the protocol: append only once released (before the first release, values were removed with the respec trial and presets). */
    public enum Event {
        OPENED,
        EDITED,
        APPLIED,
        REFRESHED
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

        /** @param current points applied now, which a staged reset or slot does not change until Apply */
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

        /** Points in the staged base: the applied build, or the staged reset or slot. */
        public int base() {
            return base;
        }

        /** Points staged on top of the base. */
        public int staged() {
            return staged;
        }

        /** False for an attribute the server no longer has, named by a staged slot. */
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

    /** One build slot: the points it holds and whether it can be applied now. */
    public static final class SlotRow {

        private final int points;
        private final BuildCheck fit;

        public SlotRow(int points, BuildCheck fit) {
            this.points = points;
            this.fit = fit;
        }

        /** All points the slot holds; 0 for a slot never used. */
        public int points() {
            return points;
        }

        /** OK, or why it cannot be applied now (unknown attribute, over budget). */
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
    private int stagedSlot;
    private int selectedSlot;
    private boolean edited;
    private boolean respec;
    private List<SlotRow> slots = Collections.emptyList();
    private long cooldownTicksLeft;
    private int appliedUnspent;
    private List<PreviewRow> previews = Collections.emptyList();

    /** For Forge, which decodes into an empty instance. */
    public AltarViewMessage() {
    }

    /**
     * @param unspent           budget minus the staged result
     * @param result            the outcome of the request that caused this view
     * @param stagedSlot        the slot Apply saves into
     * @param selectedSlot      the slot that holds the applied build
     * @param edited            true when points were added by hand on top of the staged base
     * @param respec            true when Apply would lower an applied attribute
     * @param cooldownTicksLeft server ticks until the cooldown ends; 0 when none runs
     * @param appliedUnspent    budget minus the applied build
     * @param previews          the stats the staged build changes
     */
    public AltarViewMessage(int level, int budget, int unspent, List<Row> rows, Event event, BuildCheck result,
            StagedBuild.BaseKind baseKind, int stagedSlot, int selectedSlot, boolean edited, boolean respec, List<SlotRow> slots,
            long cooldownTicksLeft, int appliedUnspent, List<PreviewRow> previews) {
        this.level = level;
        this.budget = budget;
        this.unspent = unspent;
        this.rows = rows;
        this.event = event;
        this.result = result;
        this.baseKind = baseKind;
        this.stagedSlot = stagedSlot;
        this.selectedSlot = selectedSlot;
        this.edited = edited;
        this.respec = respec;
        this.slots = slots;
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

    /** What the staged build starts from: the applied build, a reset or another slot. */
    public StagedBuild.BaseKind baseKind() {
        return baseKind;
    }

    /** The slot Apply saves into and selects. */
    public int stagedSlot() {
        return stagedSlot;
    }

    /** The slot that holds the applied build. */
    public int selectedSlot() {
        return selectedSlot;
    }

    /** True when points were added by hand on top of the staged base; switching slots then asks first. */
    public boolean edited() {
        return edited;
    }

    /** True when Apply would lower an applied attribute: a respec, refused during the cooldown. */
    public boolean respec() {
        return respec;
    }

    /** Every build slot, slot 0 first. */
    public List<SlotRow> slots() {
        return slots;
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
        buf.writeByte(stagedSlot);
        buf.writeByte(selectedSlot);
        buf.writeBoolean(edited);
        buf.writeBoolean(respec);
        buf.writeInt(slots.size());
        for (SlotRow slot : slots) {
            buf.writeInt(slot.points);
            buf.writeByte(slot.fit.ordinal());
        }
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
        stagedSlot = slotIndex(buf.readByte());
        selectedSlot = slotIndex(buf.readByte());
        edited = buf.readBoolean();
        respec = buf.readBoolean();
        int slotCount = NetworkCodec.readSize(buf);
        List<SlotRow> decodedSlots = new ArrayList<SlotRow>(slotCount);
        for (int i = 0; i < slotCount; i++) {
            decodedSlots.add(new SlotRow(buf.readInt(), BuildCheck.values()[ordinal(buf.readByte(), BuildCheck.values().length)]));
        }
        slots = decodedSlots;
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

    private static int slotIndex(int index) {
        if (!BuildSlots.isSlot(index)) {
            throw new IllegalArgumentException("no build slot " + index);
        }
        return index;
    }
}
