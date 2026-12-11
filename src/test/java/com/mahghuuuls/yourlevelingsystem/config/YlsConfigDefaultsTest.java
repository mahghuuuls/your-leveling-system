package com.mahghuuuls.yourlevelingsystem.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** List settings whose default in default-values.csv is "(empty)". */
class YlsConfigDefaultsTest {

    @Test
    void declaredAttributeStatsStartEmpty() {
        assertEquals(0, new YlsConfig.Mappings().attribute_stats.length);
    }
}
