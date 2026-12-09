package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.core.weapon.GainTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
    void aFullGainIsGreenAReducedOneYellowAndBothGreyWithColoursOff() {
        assertEquals(PreviewText.GAIN, PreviewText.tierColor(GainTier.FULL, true));
        assertEquals(PreviewText.REDUCED, PreviewText.tierColor(GainTier.REDUCED, true));
        assertEquals(PreviewText.SAME, PreviewText.tierColor(GainTier.FULL, false));
        assertEquals(PreviewText.SAME, PreviewText.tierColor(GainTier.REDUCED, false));
    }
}
