package com.mahghuuuls.yourlevelingsystem.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/**
 * Client to server: stage one more point in an attribute, or take one staged point back. Intent
 * only; the altar session on the server decides. The handler lives in the {@code altar} package.
 */
public final class AltarEditMessage implements IMessage {

    /** The order is part of the protocol: append only. */
    public enum Action {
        ADD_POINT,
        REMOVE_POINT
    }

    private Action action = Action.ADD_POINT;
    private String attributeId = "";

    /** For Forge, which decodes into an empty instance. */
    public AltarEditMessage() {
    }

    public AltarEditMessage(Action action, String attributeId) {
        this.action = action;
        this.attributeId = attributeId;
    }

    public Action action() {
        return action;
    }

    public String attributeId() {
        return attributeId;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(action.ordinal());
        ByteBufUtils.writeUTF8String(buf, attributeId);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int ordinal = buf.readByte();
        Action[] actions = Action.values();
        if (ordinal < 0 || ordinal >= actions.length) {
            throw new IllegalArgumentException("unknown altar edit action " + ordinal);
        }
        action = actions[ordinal];
        attributeId = ByteBufUtils.readUTF8String(buf);
    }
}
