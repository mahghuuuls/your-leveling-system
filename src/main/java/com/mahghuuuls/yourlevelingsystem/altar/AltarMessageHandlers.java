package com.mahghuuuls.yourlevelingsystem.altar;

import com.mahghuuuls.yourlevelingsystem.network.AltarActionMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarApplyMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarEditMessage;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Server-side handlers of the altar screen's requests. Each runs on the server thread and acts only
 * on the sender's own open altar session; a request without one is ignored.
 */
public final class AltarMessageHandlers {

    private AltarMessageHandlers() {
    }

    public static final class Edit implements IMessageHandler<AltarEditMessage, IMessage> {

        @Override
        public IMessage onMessage(final AltarEditMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.openContainer instanceof AltarContainer) {
                    ((AltarContainer) player.openContainer).edit(message.action(), message.target());
                }
            });
            return null;
        }
    }

    public static final class Apply implements IMessageHandler<AltarApplyMessage, IMessage> {

        @Override
        public IMessage onMessage(AltarApplyMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.openContainer instanceof AltarContainer) {
                    ((AltarContainer) player.openContainer).apply();
                }
            });
            return null;
        }
    }

    public static final class Action implements IMessageHandler<AltarActionMessage, IMessage> {

        @Override
        public IMessage onMessage(final AltarActionMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.openContainer instanceof AltarContainer) {
                    ((AltarContainer) player.openContainer).action(message.action(), message.name(), message.newName());
                }
            });
            return null;
        }
    }
}
