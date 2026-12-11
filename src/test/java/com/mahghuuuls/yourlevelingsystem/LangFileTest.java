package com.mahghuuuls.yourlevelingsystem;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every % in the language file is %%, %s, %d or a numbered or precise form of them (%2$s, %.1f):
 * the forms this file uses. Anything else, a trailing % or "5% damage" included, fails, because
 * Minecraft's I18n would show "Format error" for most of them.
 */
class LangFileTest {

    private static final String FORMAT = "%(%|(\\d+\\$)?(\\.\\d+)?[sdf])";

    @Test
    void everyPercentSignIsAFormatOrAnEscapedPercent() throws IOException {
        List<String> lines = Files.readAllLines(Paths.get("src/main/resources/assets/yourlevelingsystem/lang/en_us.lang"),
                StandardCharsets.UTF_8);
        int values = 0;
        for (String line : lines) {
            int eq = line.indexOf('=');
            if (line.startsWith("#") || eq < 0) {
                continue;
            }
            values++;
            String rest = line.substring(eq + 1).replaceAll(FORMAT, "");
            assertEquals(-1, rest.indexOf('%'), line);
        }
        assertTrue(values > 50);
    }

    @Test
    void theCheckFindsABarePercentSign() {
        assertTrue("Change from base, %".replaceAll(FORMAT, "").indexOf('%') >= 0);
        assertEquals(-1, "Change from base, %%".replaceAll(FORMAT, "").indexOf('%'));
        assertEquals(-1, "Damage: +%s%% (%2$s) %.1f".replaceAll(FORMAT, "").indexOf('%'));
        assertTrue("Deals 5% damage".replaceAll(FORMAT, "").indexOf('%') >= 0);
        assertTrue("5% faster".replaceAll(FORMAT, "").indexOf('%') >= 0);
    }
}
