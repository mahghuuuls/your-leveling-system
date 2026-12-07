package com.mahghuuuls.yourlevelingsystem.altar;

import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import com.mahghuuuls.yourlevelingsystem.server.build.BuildService;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

import java.util.function.Supplier;

/**
 * Opens the altar session on the server and the altar screen on the client. The client screen
 * comes through the client bridge, so this common class names no client class.
 */
public final class AltarGuiHandler implements IGuiHandler {

    public static final int ALTAR_SCREEN = 0;

    private final Supplier<BuildService> builds;

    /**
     * @param builds gives the running server's build service, or null when no server runs; Forge
     *               needs the handler before any server starts
     */
    public AltarGuiHandler(Supplier<BuildService> builds) {
        this.builds = builds;
    }

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        BuildService service = builds.get();
        BlockPos pos = new BlockPos(x, y, z);
        if (id != ALTAR_SCREEN || service == null || !(player instanceof EntityPlayerMP)
                || world.getBlockState(pos).getBlock() != AltarRegistration.altar()) {
            return null;
        }
        return new AltarContainer((EntityPlayerMP) player, pos, service);
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return id == ALTAR_SCREEN ? YlsNetwork.clientBridge.createAltarScreen() : null;
    }
}
