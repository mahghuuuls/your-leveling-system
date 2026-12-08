package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.PresetList;
import com.mahghuuuls.yourlevelingsystem.core.build.StagedBuild;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Each altar message reads back what it wrote, with nothing left over. */
class AltarProtocolTest {

    private static <T extends IMessage> T roundTrip(IMessage sent, T empty) {
        ByteBuf buf = Unpooled.buffer();
        sent.toBytes(buf);
        empty.fromBytes(buf);
        assertEquals(0, buf.readableBytes(), "bytes left over");
        return empty;
    }

    private static Allocation points(String id, int value) {
        return Allocation.of(Collections.singletonMap(id, value));
    }

    @Test
    void viewKeepsRowsPresetsBaseAndTimers() {
        AltarViewMessage sent = new AltarViewMessage(4, 8, 3,
                Arrays.asList(new AltarViewMessage.Row("strength", "Strength", "Hits harder", 2, 1, true),
                        new AltarViewMessage.Row("gone", "gone", "", 2, 0, false)),
                AltarViewMessage.Event.UNDONE, BuildCheck.PRESET_NOT_FOUND, StagedBuild.BaseKind.PRESET, "Archer",
                Arrays.asList(new AltarViewMessage.PresetRow("Archer", 5, BuildCheck.OK),
                        new AltarViewMessage.PresetRow("Old", 2, BuildCheck.UNKNOWN_ATTRIBUTE)),
                10, 6000L, 36000L);
        AltarViewMessage read = roundTrip(sent, new AltarViewMessage());
        assertEquals(4, read.level());
        assertEquals(8, read.budget());
        assertEquals(3, read.unspent());
        assertEquals(AltarViewMessage.Event.UNDONE, read.event());
        assertEquals(BuildCheck.PRESET_NOT_FOUND, read.result());
        assertEquals(StagedBuild.BaseKind.PRESET, read.baseKind());
        assertEquals("Archer", read.presetName());
        assertEquals(2, read.rows().size());
        assertEquals("Hits harder", read.rows().get(0).description());
        assertEquals(1, read.rows().get(0).staged());
        assertTrue(read.rows().get(0).known());
        assertFalse(read.rows().get(1).known());
        assertEquals(2, read.presets().size());
        assertEquals(5, read.presets().get(0).points());
        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, read.presets().get(1).fit());
        assertEquals(10, read.maxPresets());
        assertEquals(6000L, read.trialTicksLeft());
        assertEquals(36000L, read.cooldownTicksLeft());
    }

    @Test
    void editKeepsActionAndTarget() {
        AltarEditMessage read = roundTrip(new AltarEditMessage(AltarEditMessage.Action.STAGE_PRESET, "Archer"), new AltarEditMessage());
        assertEquals(AltarEditMessage.Action.STAGE_PRESET, read.action());
        assertEquals("Archer", read.target());
    }

    @Test
    void actionKeepsBothNames() {
        AltarActionMessage read = roundTrip(new AltarActionMessage(AltarActionMessage.Action.PRESET_RENAME, "Archer", "Ranger"),
                new AltarActionMessage());
        assertEquals(AltarActionMessage.Action.PRESET_RENAME, read.action());
        assertEquals("Archer", read.name());
        assertEquals("Ranger", read.newName());
    }

    @Test
    void playerStateKeepsPresetsAndTimers() {
        ProgressionRules rules = ProgressionRules.explicit(new long[] {100, 100, 100}, 3, 1, 1);
        PresetList presets = PresetList.empty().save("Archer", points("dexterity", 2), 10).list();
        PlayerStateMessage read = roundTrip(new PlayerStateMessage(rules.progress(150), points("strength", 1), presets, 1200L, 0L),
                new PlayerStateMessage());
        assertEquals(presets, read.presets());
        assertEquals(points("strength", 1), read.applied());
        assertEquals(1200L, read.trialTicksLeft());
        assertEquals(0L, read.cooldownTicksLeft());
    }
}
