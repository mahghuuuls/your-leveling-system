package com.mahghuuuls.yourlevelingsystem.server.stat;

import com.mahghuuuls.yourlevelingsystem.network.FavoriteToggleMessage;
import com.mahghuuuls.yourlevelingsystem.network.SheetOpenMessage;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.function.Supplier;

/**
 * The character sheet's requests: each runs on the server thread for the sender only and calls
 * {@link SheetService}. A request with no running session is ignored.
 */
public final class SheetMessageHandlers {

    private SheetMessageHandlers() {
    }

    public static final class Open implements IMessageHandler<SheetOpenMessage, IMessage> {

        private final Supplier<SheetService> sheets;

        public Open(Supplier<SheetService> sheets) {
            this.sheets = sheets;
        }

        @Override
        public IMessage onMessage(SheetOpenMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                SheetService running = sheets.get();
                if (running != null) {
                    running.open(player.getUniqueID(), player.getName());
                }
            });
            return null;
        }
    }

    public static final class Toggle implements IMessageHandler<FavoriteToggleMessage, IMessage> {

        private final Supplier<SheetService> sheets;

        public Toggle(Supplier<SheetService> sheets) {
            this.sheets = sheets;
        }

        @Override
        public IMessage onMessage(final FavoriteToggleMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                SheetService running = sheets.get();
                if (running != null) {
                    running.toggleFavorite(player.getUniqueID(), player.getName(), message.statId());
                }
            });
            return null;
        }
    }
}
