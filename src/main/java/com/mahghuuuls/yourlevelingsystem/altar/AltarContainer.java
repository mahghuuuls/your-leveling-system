package com.mahghuuuls.yourlevelingsystem.altar;

import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildRules;
import com.mahghuuuls.yourlevelingsystem.core.build.StagedBuild;
import com.mahghuuuls.yourlevelingsystem.core.progression.LevelProgress;
import com.mahghuuuls.yourlevelingsystem.network.AltarEditMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarViewMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import com.mahghuuuls.yourlevelingsystem.server.build.BuildService;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One player's altar session: the staged build of one open altar screen, held on the server. Each
 * player at an altar has their own, so builds never mix. Closing the screen discards it. Minecraft
 * calls {@link #canInteractWith} every tick and closes the screen when it returns false, so
 * breaking the altar or walking away ends the session with nothing applied.
 */
public final class AltarContainer extends Container {

    /** Normal block-use reach, squared, measured to the block centre as vanilla containers do. */
    static final double REACH_SQUARED = 64.0;

    private final EntityPlayerMP player;
    private final UUID playerId;
    private final World world;
    private final BlockPos pos;
    private final BuildService builds;
    private final StagedBuild staged;
    private long lastXp;

    AltarContainer(EntityPlayerMP player, BlockPos pos, BuildService builds) {
        this.player = player;
        this.playerId = player.getUniqueID();
        this.world = player.world;
        this.pos = pos;
        this.builds = builds;
        this.staged = new StagedBuild(builds.applied(playerId));
        this.lastXp = builds.poolXp(playerId);
    }

    @Override
    public boolean canInteractWith(EntityPlayer user) {
        return user.world == world
                && user.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= REACH_SQUARED
                && world.getBlockState(pos).getBlock() == AltarRegistration.altar();
    }

    /** Sends the first view, after Forge has opened the screen. */
    void opened() {
        sendView(AltarViewMessage.Event.OPENED, BuildCheck.OK);
    }

    void edit(AltarEditMessage.Action action, String attributeId) {
        BuildCheck result;
        if (action == AltarEditMessage.Action.ADD_POINT) {
            result = staged.add(attributeId, builds.rules().attributeIds(), builds.budget(playerId));
        } else {
            result = staged.remove(attributeId);
        }
        sendView(AltarViewMessage.Event.EDITED, result);
    }

    void apply() {
        if (!canInteractWith(player)) {
            player.closeScreen();
            return;
        }
        BuildCheck result = builds.apply(playerId, player.getName(), staged.result());
        if (result == BuildCheck.OK) {
            staged.reset(builds.applied(playerId));
        }
        sendView(AltarViewMessage.Event.APPLIED, result);
    }

    /** Called every tick while the screen is open: shows the level and budget after a grant. */
    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (builds.poolXp(playerId) != lastXp) {
            sendView(AltarViewMessage.Event.REFRESHED, BuildCheck.OK);
        }
    }

    private void sendView(AltarViewMessage.Event event, BuildCheck result) {
        LevelProgress progress = builds.progress(playerId);
        lastXp = builds.poolXp(playerId);
        List<AltarViewMessage.Row> rows = new ArrayList<AltarViewMessage.Row>();
        for (AttributeDefinition attribute : builds.rules().attributes()) {
            rows.add(new AltarViewMessage.Row(attribute.id(), attribute.displayName(), attribute.description(),
                    staged.base().points(attribute.id()), staged.added(attribute.id())));
        }
        int unspent = BuildRules.unspent(progress.budget(), staged.resultTotal());
        YlsNetwork.CHANNEL.sendTo(new AltarViewMessage(progress.level(), progress.budget(), unspent, rows, event, result), player);
    }
}
