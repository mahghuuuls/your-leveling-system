package com.mahghuuuls.yourlevelingsystem.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Server to client: what the character sheet shows besides the player state: each attribute with
 * its applied points, and each stat the server can show with its value under the applied build.
 * Staged altar edits never reach it. Display only.
 */
public final class StatSnapshotMessage implements IMessage {

    /** One attribute and the player's applied points in it. */
    public static final class AttributeRow {
        private final String id;
        private final String displayName;
        private final String description;
        private final int points;

        public AttributeRow(String id, String displayName, String description, int points) {
            this.id = id;
            this.displayName = displayName;
            this.description = description;
            this.points = points;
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

        public int points() {
            return points;
        }
    }

    /** One stat and its value under the applied build. */
    public static final class StatRow {
        private final String id;
        private final String displayName;
        private final String mode;
        private final double value;
        private final String valueName;
        private final boolean fallback;

        /**
         * @param mode      the name of the stat API's preview mode, for example EXACT_TOTAL
         * @param valueName what the value is when it is not the stat itself, a translation key or plain text; empty when it is
         * @param fallback  true when the stat's own reading failed and the value is this mod's contribution
         */
        public StatRow(String id, String displayName, String mode, double value, String valueName, boolean fallback) {
            this.id = id;
            this.displayName = displayName;
            this.mode = mode;
            this.value = value;
            this.valueName = valueName;
            this.fallback = fallback;
        }

        public String id() {
            return id;
        }

        public String displayName() {
            return displayName;
        }

        public String mode() {
            return mode;
        }

        public double value() {
            return value;
        }

        public String valueName() {
            return valueName;
        }

        public boolean fallback() {
            return fallback;
        }
    }

    private List<AttributeRow> attributes = Collections.emptyList();
    private List<StatRow> stats = Collections.emptyList();

    /** For Forge, which decodes into an empty instance. */
    public StatSnapshotMessage() {
    }

    public StatSnapshotMessage(List<AttributeRow> attributes, List<StatRow> stats) {
        this.attributes = Collections.unmodifiableList(new ArrayList<AttributeRow>(attributes));
        this.stats = Collections.unmodifiableList(new ArrayList<StatRow>(stats));
    }

    /** In the config's order. */
    public List<AttributeRow> attributes() {
        return attributes;
    }

    /** In registration order. */
    public List<StatRow> stats() {
        return stats;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(attributes.size());
        for (AttributeRow row : attributes) {
            ByteBufUtils.writeUTF8String(buf, row.id);
            ByteBufUtils.writeUTF8String(buf, row.displayName);
            ByteBufUtils.writeUTF8String(buf, row.description);
            buf.writeInt(row.points);
        }
        buf.writeInt(stats.size());
        for (StatRow row : stats) {
            ByteBufUtils.writeUTF8String(buf, row.id);
            ByteBufUtils.writeUTF8String(buf, row.displayName);
            ByteBufUtils.writeUTF8String(buf, row.mode);
            buf.writeDouble(row.value);
            ByteBufUtils.writeUTF8String(buf, row.valueName);
            buf.writeBoolean(row.fallback);
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int attributeCount = NetworkCodec.readSize(buf);
        List<AttributeRow> readAttributes = new ArrayList<AttributeRow>(attributeCount);
        for (int i = 0; i < attributeCount; i++) {
            readAttributes.add(new AttributeRow(ByteBufUtils.readUTF8String(buf), ByteBufUtils.readUTF8String(buf),
                    ByteBufUtils.readUTF8String(buf), buf.readInt()));
        }
        int statCount = NetworkCodec.readSize(buf);
        List<StatRow> readStats = new ArrayList<StatRow>(statCount);
        for (int i = 0; i < statCount; i++) {
            readStats.add(new StatRow(ByteBufUtils.readUTF8String(buf), ByteBufUtils.readUTF8String(buf),
                    ByteBufUtils.readUTF8String(buf), buf.readDouble(), ByteBufUtils.readUTF8String(buf), buf.readBoolean()));
        }
        attributes = Collections.unmodifiableList(readAttributes);
        stats = Collections.unmodifiableList(readStats);
    }

    public static final class Handler implements IMessageHandler<StatSnapshotMessage, IMessage> {

        @Override
        public IMessage onMessage(final StatSnapshotMessage message, MessageContext ctx) {
            FMLCommonHandler.instance().getWorldThread(ctx.netHandler)
                    .addScheduledTask(() -> YlsNetwork.clientBridge.onStatSnapshot(message));
            return null;
        }
    }
}
