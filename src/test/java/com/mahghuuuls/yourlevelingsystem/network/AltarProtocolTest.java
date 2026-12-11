package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildCheck;
import com.mahghuuuls.yourlevelingsystem.core.build.BuildSlots;
import com.mahghuuuls.yourlevelingsystem.core.build.StagedBuild;
import com.mahghuuuls.yourlevelingsystem.core.progression.ProgressionRules;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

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

    private static Map<String, Integer> archer() {
        Map<String, Integer> points = new LinkedHashMap<String, Integer>();
        points.put("dexterity", 3);
        points.put("luck", 2);
        return points;
    }

    private static Allocation points(String id, int value) {
        return Allocation.of(Collections.singletonMap(id, value));
    }

    @Test
    void viewKeepsRowsSlotsBaseAndTimers() {
        AltarViewMessage sent = new AltarViewMessage(4, 8, 3,
                Arrays.asList(new AltarViewMessage.Row("strength", "Strength", "Hits harder", 2, 1, true, 5),
                        new AltarViewMessage.Row("gone", "gone", "", 2, 0, false, 0)),
                AltarViewMessage.Event.APPLIED, BuildCheck.NO_SUCH_SLOT, StagedBuild.BaseKind.SLOT, 2, 1, true, false,
                Arrays.asList(new AltarViewMessage.SlotRow(5, BuildCheck.OK), new AltarViewMessage.SlotRow(0, BuildCheck.OK),
                        new AltarViewMessage.SlotRow(2, BuildCheck.UNKNOWN_ATTRIBUTE)),
                36000L, 1,
                Arrays.asList(new AltarViewMessage.PreviewRow("jawms:max_mana", "Maximum Mana", "EXACT_TOTAL", 120.0, 135.5, true, false, "Maximum mana"),
                        new AltarViewMessage.PreviewRow("jass:max_stamina", "Maximum Stamina", "CONTRIBUTION_ONLY", 0.0, -2.0, true, true, "")));
        AltarViewMessage read = roundTrip(sent, new AltarViewMessage());
        assertEquals(4, read.level());
        assertEquals(8, read.budget());
        assertEquals(3, read.unspent());
        assertEquals(AltarViewMessage.Event.APPLIED, read.event());
        assertEquals(BuildCheck.NO_SUCH_SLOT, read.result());
        assertEquals(StagedBuild.BaseKind.SLOT, read.baseKind());
        assertEquals(2, read.stagedSlot());
        assertEquals(1, read.selectedSlot());
        assertTrue(read.edited());
        assertFalse(read.respec());
        assertEquals(2, read.rows().size());
        assertEquals("Hits harder", read.rows().get(0).description());
        assertEquals(1, read.rows().get(0).staged());
        assertTrue(read.rows().get(0).known());
        assertFalse(read.rows().get(1).known());
        assertEquals(3, read.slots().size());
        assertEquals(5, read.slots().get(0).points());
        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, read.slots().get(2).fit());
        assertEquals(36000L, read.cooldownTicksLeft());
        assertEquals(5, read.rows().get(0).current());
        assertEquals(3, read.rows().get(0).result());
        assertEquals(1, read.appliedUnspent());
        assertEquals(2, read.previews().size());
        AltarViewMessage.PreviewRow mana = read.previews().get(0);
        assertEquals("jawms:max_mana", mana.statId());
        assertEquals("Maximum Mana", mana.displayName());
        assertEquals("EXACT_TOTAL", mana.mode());
        assertEquals(120.0, mana.live());
        assertEquals(135.5, mana.proposed());
        assertTrue(mana.higherIsBetter());
        assertFalse(mana.fallback());
        assertEquals("Maximum mana", mana.valueName());
        assertEquals("CONTRIBUTION_ONLY", read.previews().get(1).mode());
        assertEquals(-2.0, read.previews().get(1).proposed());
        assertTrue(read.previews().get(1).fallback());
    }

    @Test
    void editKeepsActionAndTarget() {
        AltarEditMessage read = roundTrip(new AltarEditMessage(AltarEditMessage.Action.STAGE_SLOT, "2"), new AltarEditMessage());
        assertEquals(AltarEditMessage.Action.STAGE_SLOT, read.action());
        assertEquals("2", read.target());
    }

    @Test
    void playerStateKeepsSlotsAndTimers() {
        ProgressionRules rules = ProgressionRules.explicit(new long[] {100, 100, 100}, 3, 1, 1);
        BuildSlots slots = BuildSlots.empty().withSlot(0, points("dexterity", 2)).withApplied(2, points("strength", 1));
        PlayerStateMessage read = roundTrip(new PlayerStateMessage(rules.progress(150), slots, 1200L),
                new PlayerStateMessage());
        assertEquals(slots, read.slots());
        assertEquals(2, read.slots().selected());
        assertEquals(points("strength", 1), read.applied());
        assertEquals(1200L, read.cooldownTicksLeft());
    }

}
