package com.mahghuuuls.yourlevelingsystem.altar;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.AttributeDefinition;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildRules;
import com.mahghuuuls.yourlevelingsystem.core.build.Preset;
import com.mahghuuuls.yourlevelingsystem.core.build.StagedBuild;
import com.mahghuuuls.yourlevelingsystem.core.progression.LevelProgress;
import com.mahghuuuls.yourlevelingsystem.core.respec.RespecState;
import com.mahghuuuls.yourlevelingsystem.network.AltarActionMessage;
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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One player's altar session: the staged build of one open altar screen, held on the server. Each
 * player at an altar has their own, so builds never mix. Closing the screen discards it. Respec
 * timers live in saved data, not here, so any altar shows and enforces the same trial and cooldown. Minecraft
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
        this.staged = new StagedBuild(builds.applied(playerId));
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
            case STAGE_PRESET:
                result = stagePreset(target);
                break;
            case CLEAR_STAGED:
                staged.restart(builds.applied(playerId));
                result = BuildCheck.OK;
                break;
            default:
                throw new IllegalArgumentException("unhandled altar edit " + action);
        }
        sendView(AltarViewMessage.Event.EDITED, result);
    }

    /**
     * Stages a preset load, also during the cooldown. A preset that does not fit is still staged, so
     * the altar shows it and why; Apply refuses it, and refuses any respec during the cooldown.
     */
    private BuildCheck stagePreset(String name) {
        Preset preset = builds.preset(playerId, name);
        if (preset == null) {
            return BuildCheck.PRESET_NOT_FOUND;
        }
        // Staging is only a review, so it is allowed during the cooldown; Apply refuses the respec then.
        staged.stagePreset(preset);
        return BuildRules.checkFit(preset.points(), builds.rules().attributeIds(), builds.budget(playerId));
    }

    void apply() {
        if (!inReach()) {
            return;
        }
        BuildCheck result;
        if (staged.isRespec()) {
            String kind = staged.baseKind() == StagedBuild.BaseKind.RESET ? "reset" : "preset '" + staged.presetName() + "'";
            result = builds.applyRespec(playerId, player.getName(), staged.result(), kind);
        } else {
            result = builds.apply(playerId, player.getName(), staged.result());
        }
        if (result == BuildCheck.OK) {
            staged.restart(builds.applied(playerId));
        }
        sendView(AltarViewMessage.Event.APPLIED, result);
    }

    /** Undo and preset changes: direct actions, not staged. */
    void action(AltarActionMessage.Action action, String name, String newName) {
        if (!inReach()) {
            return;
        }
        String playerName = player.getName();
        BuildCheck result;
        switch (action) {
            case UNDO:
                result = builds.undo(playerId, playerName);
                if (result == BuildCheck.OK) {
                    staged.restart(builds.applied(playerId));
                }
                sendView(AltarViewMessage.Event.UNDONE, result);
                return;
            case PRESET_SAVE:
                result = builds.savePreset(playerId, playerName, name);
                break;
            case PRESET_RENAME:
                result = builds.renamePreset(playerId, playerName, name, newName);
                break;
            case PRESET_OVERWRITE:
                result = builds.overwritePreset(playerId, playerName, name);
                break;
            case PRESET_DELETE:
                result = builds.deletePreset(playerId, playerName, name);
                break;
            default:
                throw new IllegalArgumentException("unhandled altar action " + action);
        }
        dropStalePreset();
        sendView(AltarViewMessage.Event.PRESETS_CHANGED, result);
    }

    /** A staged preset load that no longer matches a saved preset is dropped, so Apply never commits a stale one. */
    private void dropStalePreset() {
        if (staged.baseKind() != StagedBuild.BaseKind.PRESET) {
            return;
        }
        Preset current = builds.preset(playerId, staged.presetName());
        if (current == null || !current.name().equals(staged.presetName()) || !current.points().equals(staged.base())) {
            staged.restart(builds.applied(playerId));
        }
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

    /** Called every tick while the screen is open: shows the level and budget after a grant, and the timers when one ends. */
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
        List<AltarViewMessage.PresetRow> presets = new ArrayList<AltarViewMessage.PresetRow>();
        for (Preset preset : builds.presets(playerId).asList()) {
            // What the preset would change from the applied build, so the presets page can show it
            // before anything is staged.
            presets.add(new AltarViewMessage.PresetRow(preset.name(), preset.points().total(),
                    BuildRules.checkFit(preset.points(), known, progress.budget()), preset.points().asMap(),
                    previewRows(previews.preview(player, player.getName(), applied, preset.points()))));
        }
        int unspent = BuildRules.unspent(progress.budget(), staged.resultTotal());
        YlsNetwork.CHANNEL.sendTo(new AltarViewMessage(progress.level(), progress.budget(), unspent, rows, event, result,
                staged.baseKind(), staged.presetName(), presets, builds.rules().maxPresetsPerPlayer(),
                respec.trialTicksLeft(now), respec.cooldownTicksLeft(now),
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
