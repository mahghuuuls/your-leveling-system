package com.mahghuuuls.yourlevelingsystem.core.rules;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Compares {@link Defaults} with the documented default table copied to test resources. */
class DefaultsTest {

    private static Map<String, String> readTable() throws Exception {
        Map<String, String> table = new LinkedHashMap<String, String>();
        InputStream in = DefaultsTest.class.getResourceAsStream("/default-values.csv");
        assertNotNull(in, "default-values.csv missing from test resources");
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        try {
            String header = reader.readLine();
            assertTrue(header.startsWith("key,default,"), "unexpected header: " + header);
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                int comma = line.indexOf(',');
                String rest = line.substring(comma + 1);
                String value;
                if (rest.startsWith("\"")) {
                    value = rest.substring(1, rest.indexOf('"', 1));
                } else {
                    value = rest.substring(0, rest.indexOf(','));
                }
                if (!isList(rest)) {
                    table.put(line.substring(0, comma).trim(), value.trim());
                }
            }
        } finally {
            reader.close();
        }
        return table;
    }

    /** A list setting's row (unit {@code list}): its default is checked in the config tests. */
    private static boolean isList(String rest) {
        String afterDefault = rest.startsWith("\"") ? rest.substring(rest.indexOf('"', 1) + 2) : rest.substring(rest.indexOf(',') + 1);
        return afterDefault.startsWith("list,");
    }

    @Test
    void everyDocumentedDefaultMatches() throws Exception {
        Map<String, String> table = readTable();
        assertFalse(table.isEmpty());
        for (Map.Entry<String, String> row : table.entrySet()) {
            Field field = Defaults.class.getField(row.getKey().toUpperCase(Locale.ROOT));
            Object value = field.get(null);
            if (value instanceof String) {
                assertEquals(row.getValue(), value, row.getKey());
            } else if (value instanceof Boolean) {
                assertEquals(Boolean.parseBoolean(row.getValue()), value, row.getKey());
                assertTrue(row.getValue().equals("true") || row.getValue().equals("false"), row.getKey());
            } else {
                assertEquals(0, new BigDecimal(row.getValue()).compareTo(new BigDecimal(String.valueOf(value))),
                        row.getKey() + ": table " + row.getValue() + ", code " + value);
            }
        }
    }

    @Test
    void everyCodeDefaultIsDocumented() throws Exception {
        Map<String, String> table = readTable();
        for (Field field : Defaults.class.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && Modifier.isPublic(field.getModifiers())) {
                assertTrue(table.containsKey(field.getName().toLowerCase(Locale.ROOT)),
                        field.getName() + " has no row in default-values.csv");
            }
        }
    }
}
