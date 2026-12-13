package com.mahghuuuls.yourlevelingsystem.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import net.minecraft.util.text.TextFormatting;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreviewTextTest {

    @Test
    void numbersHaveAtMostTwoDecimalsAndNoTrailingZeros() {
        assertEquals("12", PreviewText.number(12));
        assertEquals("12.5", PreviewText.number(12.5));
        assertEquals("0.25", PreviewText.number(0.25));
        assertEquals("1.33", PreviewText.number(4.0 / 3));
        assertEquals("0", PreviewText.number(-0.001));
        assertEquals("-3", PreviewText.number(-3));
    }

    @Test
    void aDifferenceIsWrittenWithItsSign() {
        assertEquals("+15.5", PreviewText.signed(15.5));
        assertEquals("-5", PreviewText.signed(-5));
        assertEquals("0", PreviewText.signed(0.001));
    }

    @Test
    void aLowerCostIsGreenAndAHigherCostRed() {
        assertEquals(PreviewText.GAIN, PreviewText.directionColor(-5, false));
        assertEquals(PreviewText.LOSS, PreviewText.directionColor(5, false));
    }

    @Test
    void aHigherBenefitIsGreenALowerOneRedAndNoChangeGrey() {
        assertEquals(PreviewText.GAIN, PreviewText.directionColor(2, true));
        assertEquals(PreviewText.LOSS, PreviewText.directionColor(-2, true));
        assertEquals(PreviewText.SAME, PreviewText.directionColor(0, true));
    }

    @Test
    void aFallbackLineHasNoDirectionColour() {
        assertEquals(PreviewText.SAME, PreviewText.valueColor(25, false, true));
        assertEquals(PreviewText.SAME, PreviewText.valueColor(-5, true, true));
        assertEquals(PreviewText.LOSS, PreviewText.valueColor(25, false, false));
    }

    @Test
    void aWeightAlwaysHasADecimal() {
        assertEquals("1.0", PreviewText.weight(1.0));
        assertEquals("0.5", PreviewText.weight(0.5));
        assertEquals("0.75", PreviewText.weight(0.75));
        assertEquals("2.0", PreviewText.weight(2));
    }

    @Test
    void aMissedRequirementIsRedNowAndAfterApplyWhateverTheDirection() {
        assertEquals(TextFormatting.RED, PreviewText.weaponNowColor(true));
        assertEquals(TextFormatting.WHITE, PreviewText.weaponNowColor(false));
        assertEquals(TextFormatting.RED, PreviewText.weaponAfterColor(true, 10));
    }

    @Test
    void withoutAPenaltyTheValueAfterApplyFollowsTheDirection() {
        assertEquals(TextFormatting.GREEN, PreviewText.weaponAfterColor(false, 6));
        assertEquals(TextFormatting.RED, PreviewText.weaponAfterColor(false, -2));
        assertEquals(TextFormatting.WHITE, PreviewText.weaponAfterColor(false, 0));
    }

    @Test
    void aWeaponLineShowsTheChangeWhenTheValueOrThePenaltyStateChanges() {
        assertTrue(PreviewText.weaponChanges(false, false, 4));
        assertTrue(PreviewText.weaponChanges(true, false, 0), "a full penalty removed with no damage change still shows");
        assertFalse(PreviewText.weaponChanges(true, true, 0));
    }
}
