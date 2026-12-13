package com.mahghuuuls.yourlevelingsystem.altar;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildRules;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildSlots;
import com.mahghuuuls.yourlevelingsystem.core.build.StagedBuild;
import com.mahghuuuls.yourlevelingsystem.core.progression.LevelProgress;
import com.mahghuuuls.yourlevelingsystem.core.respec.RespecState;
import com.mahghuuuls.yourlevelingsystem.network.AltarEditMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarViewMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import com.mahghuuuls.yourlevelingsystem.server.build.BuildService;
import com.mahghuuuls.yourlevelingsystem.server.stat.PreviewLine;
import com.mahghuuuls.yourlevelingsystem.server.stat.PreviewService;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One player's altar session: the staged build of one open altar screen, held on the server. Each
 * player at an altar has their own, so builds never mix. Closing the screen discards it. Respec
 * timers live in saved data, not here, so any altar shows and enforces the same cooldown. Minecraft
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
    private final PreviewService previews;
    private final StagedBuild staged;
    private long lastXp;
    private RespecState.Phase lastPhase;

    AltarContainer(EntityPlayerMP player, BlockPos pos, BuildService builds, PreviewService previews) {
        this.player = player;
        this.playerId = player.getUniqueID();
        this.world = player.world;
        this.pos = pos;
        this.builds = builds;
        this.previews = previews;
        BuildSlots slots = builds.slots(playerId);
        this.staged = new StagedBuild(slots.applied(), slots.selected());
        this.lastXp = builds.poolXp(playerId);
        this.lastPhase = builds.respec(playerId).phase(builds.clock());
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

    void edit(AltarEditMessage.Action action, String target) {
        BuildCheck result;
        switch (action) {
            case ADD_POINT:
                result = staged.add(target, builds.rules().attributeIds(), builds.budget(playerId));
                break;
            case REMOVE_POINT:
                result = staged.remove(target);
                break;
            case STAGE_RESET:
                result = respecAllowed() ? BuildCheck.OK : BuildCheck.COOLDOWN;
                if (result == BuildCheck.OK) {
                    staged.stageReset();
                }
                break;
            case STAGE_SLOT:
                result = stageSlot(target);
                break;
            case CLEAR_STAGED:
                restart();
                result = BuildCheck.OK;
                break;
            default:
                throw new IllegalArgumentException("unhandled altar edit " + action);
        }
        sendView(AltarViewMessage.Event.EDITED, result);
    }

    /**
     * Stages a switch to another build slot, also during the cooldown: staging is only a look, and
     * Apply refuses a respec then. Choosing the selected slot drops every staged change. A slot that
     * does not fit is still staged, so the altar shows it and why; Apply refuses it.
     */
    private BuildCheck stageSlot(String target) {
        int index;
        try {
            index = Integer.parseInt(target);
        } catch (NumberFormatException e) {
            return BuildCheck.NO_SUCH_SLOT;
        }
        if (!BuildSlots.isSlot(index) || !builds.rules().buildSlotsEnabled()) {
            return BuildCheck.NO_SUCH_SLOT;
        }
        BuildSlots slots = builds.slots(playerId);
        if (index == slots.selected()) {
            restart();
            return BuildCheck.OK;
        }
        staged.stageSlot(index, slots.slot(index));
        return BuildRules.checkFit(slots.slot(index), builds.rules().attributeIds(), builds.budget(playerId));
    }

    void apply() {
        if (!inReach()) {
            return;
        }
        String kind = staged.baseKind() == StagedBuild.BaseKind.RESET ? "reset"
                : staged.baseKind() == StagedBuild.BaseKind.SLOT ? "switch" : "spend";
        BuildCheck result = builds.apply(playerId, player.getName(), staged.slot(), staged.result(), kind);
        if (result == BuildCheck.OK) {
            restart();
        }
        sendView(AltarViewMessage.Event.APPLIED, result);
    }

    private void restart() {
        BuildSlots slots = builds.slots(playerId);
        staged.restart(slots.applied(), slots.selected());
    }

    /** A request from a player out of reach closes the screen and changes nothing, as Minecraft would a tick later. */
    private boolean inReach() {
        if (canInteractWith(player)) {
            return true;
        }
        player.closeScreen();
        return false;
    }

    private boolean respecAllowed() {
        return builds.respec(playerId).respecAllowed(builds.clock());
    }

    /** Called every tick while the screen is open: shows the level and budget after a grant, and the respec state when the cooldown ends. */
    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (builds.poolXp(playerId) != lastXp || builds.respec(playerId).phase(builds.clock()) != lastPhase) {
            sendView(AltarViewMessage.Event.REFRESHED, BuildCheck.OK);
        }
    }

    private void sendView(AltarViewMessage.Event event, BuildCheck result) {
        LevelProgress progress = builds.progress(playerId);
        Set<String> known = builds.rules().attributeIds();
        long now = builds.clock();
        RespecState respec = builds.respec(playerId);
        lastXp = builds.poolXp(playerId);
        lastPhase = respec.phase(now);
        Allocation applied = builds.applied(playerId);
        List<AltarViewMessage.Row> rows = new ArrayList<AltarViewMessage.Row>();
        for (AttributeDefinition attribute : builds.rules().attributes()) {
            rows.add(new AltarViewMessage.Row(attribute.id(), attribute.displayName(), attribute.description(),
                    staged.base().points(attribute.id()), staged.added(attribute.id()), true, applied.points(attribute.id())));
        }
        for (Map.Entry<String, Integer> entry : staged.base().asMap().entrySet()) {
            if (!known.contains(entry.getKey()) && entry.getValue() > 0) {
                rows.add(new AltarViewMessage.Row(entry.getKey(), entry.getKey(), "", entry.getValue(), 0, false, applied.points(entry.getKey())));
            }
        }
        List<AltarViewMessage.PreviewRow> previewRows = previewRows(previews.preview(player, player.getName(), applied, staged.result()));
        BuildSlots slots = builds.slots(playerId);
        List<AltarViewMessage.SlotRow> slotRows = new ArrayList<AltarViewMessage.SlotRow>();
        // No slot rows when build slots are off: the client then draws no build tabs.
        for (Allocation slot : builds.rules().buildSlotsEnabled() ? slots.asList() : Collections.<Allocation>emptyList()) {
            slotRows.add(new AltarViewMessage.SlotRow(slot.total(), BuildRules.checkFit(slot, known, progress.budget())));
        }
        int unspent = BuildRules.unspent(progress.budget(), staged.resultTotal());
        YlsNetwork.CHANNEL.sendTo(new AltarViewMessage(progress.level(), progress.budget(), unspent, rows, event, result,
                staged.baseKind(), staged.slot(), slots.selected(), staged.edited(), staged.isRespec(applied), slotRows,
                respec.cooldownTicksLeft(now),
                BuildRules.unspent(progress.budget(), applied.total()), previewRows), player);
    }

    private static List<AltarViewMessage.PreviewRow> previewRows(List<PreviewLine> lines) {
        List<AltarViewMessage.PreviewRow> rows = new ArrayList<AltarViewMessage.PreviewRow>();
        for (PreviewLine line : lines) {
            rows.add(new AltarViewMessage.PreviewRow(line.statId(), line.displayName(), line.preview().mode().name(),
                    line.preview().live(), line.preview().proposed(), line.higherIsBetter(), line.fallback(),
                    line.preview().valueName()));
        }
        return rows;
    }
}
