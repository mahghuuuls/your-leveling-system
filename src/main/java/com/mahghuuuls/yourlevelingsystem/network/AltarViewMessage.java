package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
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
        REFRESHED
    }

    /** One attribute line. */
    public static final class Row {

        private final String id;
        private final String displayName;
        private final String description;
        private final int applied;
        private final int staged;

        public Row(String id, String displayName, String description, int applied, int staged) {
            this.id = id;
            this.displayName = displayName;
            this.description = description;
            this.applied = applied;
            this.staged = staged;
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

        /** Points in the applied build. */
        public int applied() {
            return applied;
        }

        /** Points staged on top of the applied ones. */
        public int staged() {
            return staged;
        }
    }

    private int level;
    private int budget;
    private int unspent;
    private List<Row> rows = Collections.emptyList();
    private Event event = Event.OPENED;
    private BuildCheck result = BuildCheck.OK;

    /** For Forge, which decodes into an empty instance. */
    public AltarViewMessage() {
    }

    /**
     * @param unspent budget minus the staged result
     * @param result  the outcome of the request that caused this view
     */
    public AltarViewMessage(int level, int budget, int unspent, List<Row> rows, Event event, BuildCheck result) {
        this.level = level;
        this.budget = budget;
        this.unspent = unspent;
        this.rows = rows;
        this.event = event;
        this.result = result;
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
        List<Row> decoded = new ArrayList<Row>(size);
        for (int i = 0; i < size; i++) {
            decoded.add(new Row(ByteBufUtils.readUTF8String(buf), ByteBufUtils.readUTF8String(buf),
                    ByteBufUtils.readUTF8String(buf), buf.readInt(), buf.readInt()));
        }
        rows = decoded;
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
