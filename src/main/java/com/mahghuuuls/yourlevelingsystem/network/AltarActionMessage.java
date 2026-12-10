package com.mahghuuuls.yourlevelingsystem.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;

/**
 * Client to server: an altar action that is not staged: a change to the player's
 * presets. Intent only; the build service on the server decides. The handler lives in the
 * {@code altar} package.
 */
public final class AltarActionMessage implements IMessage {

    /** The order is part of the protocol: append only once released (before the first release, values were removed with the respec trial). */
    public enum Action {
        /** Name: the new preset's name; it stores the applied build. */
        PRESET_SAVE,
        /** Name: the preset; new name: its new name. */
        PRESET_RENAME,
        /** Name: the preset; it gets the applied build. */
        PRESET_OVERWRITE,
        /** Name: the preset. */
        PRESET_DELETE
    }

    private Action action = Action.PRESET_SAVE;
    private String name = "";
    private String newName = "";

    /** For Forge, which decodes into an empty instance. */
    public AltarActionMessage() {
    }

    public AltarActionMessage(Action action, String name, String newName) {
        this.action = action;
        this.name = name;
        this.newName = newName;
    }

    public Action action() {
        return action;
    }

    public String name() {
        return name;
    }

    public String newName() {
        return newName;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(action.ordinal());
        ByteBufUtils.writeUTF8String(buf, name);
        ByteBufUtils.writeUTF8String(buf, newName);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int ordinal = buf.readByte();
        Action[] actions = Action.values();
        if (ordinal < 0 || ordinal >= actions.length) {
            throw new IllegalArgumentException("unknown altar action " + ordinal);
        }
        action = actions[ordinal];
        name = ByteBufUtils.readUTF8String(buf);
        newName = ByteBufUtils.readUTF8String(buf);
    }
}
