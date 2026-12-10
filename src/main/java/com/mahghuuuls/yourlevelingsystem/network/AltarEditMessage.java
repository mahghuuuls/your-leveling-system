package com.mahghuuuls.yourlevelingsystem.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/**
 * Client to server: change the staged build of the open altar screen: one more point in an
 * attribute, one staged point back, a staged reset, a staged preset load, or back to the applied
 * build. Intent only; the altar session on the server decides. The handler lives in the
 * {@code altar} package.
 */
public final class AltarEditMessage implements IMessage {

    /** The order is part of the protocol: append only once released (before the first release, values were removed with the respec trial). */
    public enum Action {
        /** Target: the attribute ID. */
        ADD_POINT,
        /** Target: the attribute ID. */
        REMOVE_POINT,
        /** No target. */
        STAGE_RESET,
        /** Target: the preset name. */
        STAGE_PRESET,
        /** No target: drop every staged change. */
        CLEAR_STAGED
    }

    private Action action = Action.ADD_POINT;
    private String target = "";

    /** For Forge, which decodes into an empty instance. */
    public AltarEditMessage() {
    }

    public AltarEditMessage(Action action, String target) {
        this.action = action;
        this.target = target;
    }

    public Action action() {
        return action;
    }

    /** The attribute ID or preset name the action names; empty when it names none. */
    public String target() {
        return target;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(action.ordinal());
        ByteBufUtils.writeUTF8String(buf, target);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int ordinal = buf.readByte();
        Action[] actions = Action.values();
        if (ordinal < 0 || ordinal >= actions.length) {
            throw new IllegalArgumentException("unknown altar edit action " + ordinal);
        }
        action = actions[ordinal];
        target = ByteBufUtils.readUTF8String(buf);
    }
}
