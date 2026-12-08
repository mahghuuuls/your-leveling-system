package com.mahghuuuls.yourlevelingsystem.core.stat;

import com.mahghuuuls.yourlevelingsystem.core.build.Allocation;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ContributionTotalsTest {

    private static Allocation build(Object... idsAndPoints) {
        Map<String, Integer> points = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < idsAndPoints.length; i += 2) {
            points.put((String) idsAndPoints[i], (Integer) idsAndPoints[i + 1]);
        }
        return Allocation.of(points);
    }

    @Test
    void fourPointsAtOnePerPointGiveFour() {
        Map<String, Double> totals = ContributionTotals.of(build("intellect", 4),
                Collections.singletonList(new StatMapping("intellect", "critworks:additional_chance", 1)),
                Collections.singletonList("critworks:additional_chance"));
        assertEquals(4.0, totals.get("critworks:additional_chance"));
    }

    @Test
    void everyStatGetsAValueAndMappingsToOneStatAddUp() {
        Map<String, Double> totals = ContributionTotals.of(build("intellect", 3, "luck", 2),
                Arrays.asList(
                        new StatMapping("intellect", "a:x", 2),
                        new StatMapping("luck", "a:x", -0.5),
                        new StatMapping("luck", "a:unknown", 7)),
                Arrays.asList("a:x", "a:y"));
        assertEquals(2, totals.size());
        assertEquals(5.0, totals.get("a:x"));
        assertEquals(0.0, totals.get("a:y"));
    }

    @Test
    void anEmptyBuildGivesZeroForEveryStat() {
        Map<String, Double> totals = ContributionTotals.of(Allocation.empty(),
                Collections.singletonList(new StatMapping("intellect", "a:x", 1)), Arrays.asList("a:x", "a:y"));
        assertEquals(0.0, totals.get("a:x"));
        assertEquals(0.0, totals.get("a:y"));
    }
}
