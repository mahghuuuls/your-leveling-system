package com.mahghuuuls.yourlevelingsystem.network;

import com.mahghuuuls.yourlevelingsystem.core.build.Favorites;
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
    void viewKeepsRowsPresetsBaseAndTimers() {
        AltarViewMessage sent = new AltarViewMessage(4, 8, 3,
                Arrays.asList(new AltarViewMessage.Row("strength", "Strength", "Hits harder", 2, 1, true, 5),
                        new AltarViewMessage.Row("gone", "gone", "", 2, 0, false, 0)),
                AltarViewMessage.Event.UNDONE, BuildCheck.PRESET_NOT_FOUND, StagedBuild.BaseKind.PRESET, "Archer",
                Arrays.asList(new AltarViewMessage.PresetRow("Archer", 5, BuildCheck.OK, archer(),
                                Arrays.asList(new AltarViewMessage.PreviewRow("jass:crit_chance", "Crit Chance", "EXACT_TOTAL", 15.0, 20.0, true, false, ""))),
                        new AltarViewMessage.PresetRow("Old", 2, BuildCheck.UNKNOWN_ATTRIBUTE)),
                10, 6000L, 36000L, 1,
                Arrays.asList(new AltarViewMessage.PreviewRow("jawms:max_mana", "Maximum Mana", "EXACT_TOTAL", 120.0, 135.5, true, false, "Maximum mana"),
                        new AltarViewMessage.PreviewRow("jass:max_stamina", "Maximum Stamina", "CONTRIBUTION_ONLY", 0.0, -2.0, true, true, "")));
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
        assertEquals(archer(), read.presets().get(0).allocation());
        assertEquals(1, read.presets().get(0).changes().size());
        assertEquals(20.0, read.presets().get(0).changes().get(0).proposed());
        assertTrue(read.presets().get(1).allocation().isEmpty());
        assertTrue(read.presets().get(1).changes().isEmpty());
        assertEquals(5, read.presets().get(0).points());
        assertEquals(BuildCheck.UNKNOWN_ATTRIBUTE, read.presets().get(1).fit());
        assertEquals(10, read.maxPresets());
        assertEquals(6000L, read.trialTicksLeft());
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
        Favorites favorites = Favorites.of(Arrays.asList("jawms:max_mana", "jass:max_stamina"));
        PlayerStateMessage read = roundTrip(new PlayerStateMessage(rules.progress(150), points("strength", 1), presets, favorites, 1200L, 0L),
                new PlayerStateMessage());
        assertEquals(favorites, read.favorites());
        assertEquals(presets, read.presets());
        assertEquals(points("strength", 1), read.applied());
        assertEquals(1200L, read.trialTicksLeft());
        assertEquals(0L, read.cooldownTicksLeft());
    }

    @Test
    void aStatSnapshotKeepsAttributesAndStatsInOrder() {
        StatSnapshotMessage read = roundTrip(new StatSnapshotMessage(
                Arrays.asList(new StatSnapshotMessage.AttributeRow("strength", "Strength", "Hits harder", 3)),
                Arrays.asList(new StatSnapshotMessage.StatRow("jawms:max_mana", "Maximum Mana", "EXACT_TOTAL", 95.0, "", false),
                        new StatSnapshotMessage.StatRow("critworks:increased_chance", "Increased Crit Chance", "WITH_CURRENT_WEAPON", 22.0,
                                "gui.yourlevelingsystem.altar.preview.value.crit_chance", true))),
                new StatSnapshotMessage());
        assertEquals(1, read.attributes().size());
        assertEquals("Hits harder", read.attributes().get(0).description());
        assertEquals(3, read.attributes().get(0).points());
        assertEquals(2, read.stats().size());
        assertEquals("jawms:max_mana", read.stats().get(0).id());
        assertEquals(95.0, read.stats().get(0).value(), 1e-12);
        assertEquals("WITH_CURRENT_WEAPON", read.stats().get(1).mode());
        assertEquals("gui.yourlevelingsystem.altar.preview.value.crit_chance", read.stats().get(1).valueName());
        assertTrue(read.stats().get(1).fallback());
    }

    @Test
    void aFavoriteToggleKeepsItsStatAndRefusesAnOverlongId() {
        assertEquals("jass:max_stamina", roundTrip(new FavoriteToggleMessage("jass:max_stamina"), new FavoriteToggleMessage()).statId());
        StringBuilder longId = new StringBuilder();
        for (int i = 0; i <= FavoriteToggleMessage.MAX_ID_LENGTH; i++) {
            longId.append('x');
        }
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> roundTrip(new FavoriteToggleMessage(longId.toString()), new FavoriteToggleMessage()));
    }
}
