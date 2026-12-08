package com.mahghuuuls.yourlevelingsystem.core.build;

import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class PresetListTest {

    private static Allocation allocation(String id, int points) {
        return Allocation.of(Collections.singletonMap(id, points));
    }

    private static PresetList saved(PresetList list, String name, Allocation points) {
        PresetList.Change change = list.save(name, points, 10);
        assertEquals(BuildCheck.OK, change.check());
        return change.list();
    }

    @Test
    void tenPresetsCanBeSavedAndAnEleventhIsRefused() {
        PresetList list = PresetList.empty();
        for (int i = 1; i <= 10; i++) {
            list = saved(list, "Build " + i, allocation("strength", i));
        }
        PresetList.Change eleventh = list.save("Build 11", allocation("strength", 11), 10);
        assertEquals(BuildCheck.PRESET_LIMIT, eleventh.check());
        assertSame(list, eleventh.list());
        assertEquals(10, eleventh.list().size());
    }

    @Test
    void namesAreTrimmedAndUniqueIgnoringCase() {
        PresetList list = saved(PresetList.empty(), "  Archer  ", allocation("luck", 1));
        assertEquals("Archer", list.asList().get(0).name());
        assertEquals(BuildCheck.PRESET_NAME_TAKEN, list.save("archer", allocation("luck", 2), 10).check());
        assertEquals("Archer", list.find(" ARCHER ").name());
    }

    @Test
    void emptyLongOrFormattedNamesAreRefused() {
        assertEquals(BuildCheck.PRESET_NAME_INVALID, PresetList.empty().save("   ", Allocation.empty(), 10).check());
        StringBuilder longName = new StringBuilder();
        for (int i = 0; i <= PresetList.NAME_MAX_LENGTH; i++) {
            longName.append('a');
        }
        assertEquals(BuildCheck.PRESET_NAME_INVALID, PresetList.empty().save(longName.toString(), Allocation.empty(), 10).check());
        assertEquals(BuildCheck.OK, PresetList.empty().save(longName.substring(1), Allocation.empty(), 10).check());
        assertEquals(BuildCheck.PRESET_NAME_INVALID, PresetList.empty().save("§cRed", Allocation.empty(), 10).check());
        assertEquals(BuildCheck.PRESET_NAME_INVALID, PresetList.empty().save("a\nb", Allocation.empty(), 10).check());
        assertNull(PresetList.cleanName(null));
    }

    @Test
    void renameKeepsThePointsAndThePlace() {
        PresetList list = saved(saved(PresetList.empty(), "One", allocation("luck", 1)), "Two", allocation("luck", 2));
        PresetList.Change change = list.rename("one", "First");
        assertEquals(BuildCheck.OK, change.check());
        assertEquals("First", change.list().asList().get(0).name());
        assertEquals(allocation("luck", 1), change.list().asList().get(0).points());
        assertEquals(BuildCheck.PRESET_NAME_TAKEN, list.rename("One", "two").check());
        assertEquals(BuildCheck.OK, list.rename("One", "ONE").check());
        assertEquals(BuildCheck.PRESET_NOT_FOUND, list.rename("Three", "Four").check());
        assertEquals(BuildCheck.PRESET_NAME_INVALID, list.rename("One", "").check());
    }

    @Test
    void overwriteReplacesThePointsAndKeepsTheName() {
        PresetList list = saved(PresetList.empty(), "Main", allocation("luck", 1));
        PresetList.Change change = list.overwrite("main", allocation("strength", 4));
        assertEquals(BuildCheck.OK, change.check());
        assertEquals(new Preset("Main", allocation("strength", 4)), change.list().find("Main"));
        assertEquals(BuildCheck.PRESET_NOT_FOUND, list.overwrite("Other", Allocation.empty()).check());
    }

    @Test
    void deleteRemovesOnlyThatPreset() {
        PresetList list = saved(saved(PresetList.empty(), "One", allocation("luck", 1)), "Two", allocation("luck", 2));
        PresetList.Change change = list.delete("ONE");
        assertEquals(BuildCheck.OK, change.check());
        assertEquals(1, change.list().size());
        assertEquals("Two", change.list().asList().get(0).name());
        assertEquals(BuildCheck.PRESET_NOT_FOUND, change.list().delete("One").check());
    }

    @Test
    void aLimitOfZeroAllowsNoPreset() {
        assertEquals(BuildCheck.PRESET_LIMIT, PresetList.empty().save("Any", Allocation.empty(), 0).check());
    }
}
