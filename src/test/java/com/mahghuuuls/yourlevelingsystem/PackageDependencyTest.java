package com.mahghuuuls.yourlevelingsystem;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Enforces the package dependency rules on the main source tree by reading import lines. A green
 * build does not catch a client class used from common code until a dedicated server crashes, so
 * this test fails first.
 */
class PackageDependencyTest {

    private static final String ROOT = "com.mahghuuuls.yourlevelingsystem";
    private static final Pattern PACKAGE = Pattern.compile("^package\\s+([\\w.]+)\\s*;", Pattern.MULTILINE);
    private static final Pattern IMPORT = Pattern.compile("^import\\s+(?:static\\s+)?([\\w.]+(?:\\.\\*)?)\\s*;", Pattern.MULTILINE);
    /** Common code may subscribe to this event; it is not client-only despite its package. */
    private static final String CONFIG_CHANGED_EVENT = "net.minecraftforge.fml.client.event.ConfigChangedEvent";
    /**
     * Fully qualified names in code text, not only in imports, so an inline name is caught too. The
     * mod's own client package is left out: the sided proxy names its client class as a string.
     */
    private static final String[] CLIENT_ONLY_PACKAGES = {"net.minecraft.client.", "net.minecraftforge.client."};

    @Test
    void mainSourcesFollowTheRules() throws IOException {
        Path sources = Paths.get("src", "main", "java");
        assertTrue(Files.isDirectory(sources), "run from the project directory: " + sources.toAbsolutePath());
        List<String> problems = new ArrayList<String>();
        int files = 0;
        try (Stream<Path> paths = Files.walk(sources)) {
            for (Path file : paths.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList())) {
                files++;
                String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                Matcher pkg = PACKAGE.matcher(text);
                assertTrue(pkg.find(), "no package line in " + file);
                List<String> imports = new ArrayList<String>();
                Matcher imp = IMPORT.matcher(text);
                while (imp.find()) {
                    imports.add(imp.group(1));
                }
                for (String problem : violations(pkg.group(1), imports, text)) {
                    problems.add(file + ": " + problem);
                }
            }
        }
        assertTrue(files > 10, "too few source files found: " + files);
        assertEquals(Collections.<String>emptyList(), problems);
    }

    /** The development-only API caller stands for another mod, so it may use only the public API. */
    @Test
    void apiCallerUsesOnlyThePublicApi() throws IOException {
        Path sources = Paths.get("src", "apicaller", "java");
        assertTrue(Files.isDirectory(sources), "run from the project directory: " + sources.toAbsolutePath());
        List<String> problems = new ArrayList<String>();
        int files = 0;
        try (Stream<Path> paths = Files.walk(sources)) {
            for (Path file : paths.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList())) {
                files++;
                String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                Matcher imp = IMPORT.matcher(text);
                while (imp.find()) {
                    String imported = imp.group(1);
                    if (imported.startsWith(ROOT + ".") && !imported.startsWith(ROOT + ".api.")) {
                        problems.add(file + ": imports " + imported);
                    }
                }
                if (text.replaceAll("import [^;]+;", "").contains(ROOT + ".") ) {
                    problems.add(file + ": names a class of the mod outside an import");
                }
            }
        }
        assertTrue(files > 0, "no API caller source found");
        assertEquals(Collections.<String>emptyList(), problems);
    }

    @Test
    void forbiddenImportsAreReported() {
        assertFalse(violations(ROOT + ".core.progression", Arrays.asList("net.minecraft.item.Item"), "").isEmpty());
        assertFalse(violations(ROOT + ".core.rules", Arrays.asList(ROOT + ".Tags"), "").isEmpty());
        assertFalse(violations(ROOT + ".server.data", Arrays.asList(ROOT + ".client.ClientState"), "").isEmpty());
        assertFalse(violations(ROOT + ".network", Arrays.asList("net.minecraft.client.Minecraft"), "").isEmpty());
        assertFalse(violations(ROOT + ".network", Arrays.asList(ROOT + ".server.data.YlsSavedData"), "").isEmpty());
        assertFalse(violations(ROOT + ".server.progression", Arrays.asList(ROOT + ".altar.AltarContainer"), "").isEmpty());
        assertFalse(violations(ROOT + ".config", Arrays.asList(ROOT + ".server.data.YlsSavedData"), "").isEmpty());
        assertFalse(violations(ROOT + ".api", Arrays.asList(ROOT + ".core.rules.RuleSet"), "").isEmpty());
        assertFalse(violations(ROOT + ".integration.jass", Arrays.asList(ROOT + ".integration.jawms.JawmsStat"), "").isEmpty());
        assertFalse(violations(ROOT + ".integration", Arrays.asList(ROOT + ".server.stat.StatRegistry"), "").isEmpty());
        assertTrue(violations(ROOT + ".integration", Arrays.asList(ROOT + ".api.YourLevelingSystemApi", ROOT + ".integration.critworks.CritworksAttributes"), "").isEmpty());
        assertFalse(violations(ROOT + ".server", Collections.<String>emptyList(),
                "Object o = net.minecraft.client.Minecraft.getMinecraft();").isEmpty());
        assertFalse(violations(ROOT + ".server", Collections.<String>emptyList(),
                "Object o = net.minecraftforge.client.MinecraftForgeClient.getRenderPass();").isEmpty());

        assertTrue(violations(ROOT + ".config", Arrays.asList(CONFIG_CHANGED_EVENT, ROOT + ".Tags"), "").isEmpty());
        assertTrue(violations(ROOT + ".client", Arrays.asList("net.minecraft.client.Minecraft", ROOT + ".network.ClientBridge"), "").isEmpty());
        assertTrue(violations(ROOT + ".combat", Arrays.asList(ROOT + ".server.data.YlsSavedData"), "").isEmpty());

        assertFalse(violations(ROOT + ".weapon", Arrays.asList(ROOT + ".combat.WeaponBonusService"), "").isEmpty());
        assertFalse(violations(ROOT + ".weapon", Arrays.asList(ROOT + ".server.data.YlsSavedData"), "").isEmpty());
        assertFalse(violations(ROOT + ".weapon", Arrays.asList(ROOT + ".client.ClientState"), "").isEmpty());
        assertTrue(violations(ROOT + ".weapon", Arrays.asList(ROOT + ".api.weapon.WeaponScalingEvent", ROOT + ".core.weapon.WeaponRule"), "").isEmpty());
        assertTrue(violations(ROOT + ".combat", Arrays.asList(ROOT + ".weapon.WeaponScalingResolver"), "").isEmpty());
        assertTrue(violations(ROOT + ".client", Arrays.asList(ROOT + ".weapon.WeaponScalingResolver"), "").isEmpty());
    }

    static List<String> violations(String pkg, List<String> imports, String sourceText) {
        List<String> problems = new ArrayList<String>();
        String area = areaOf(pkg);
        boolean clientCode = area.equals("client");
        if (!clientCode) {
            for (String clientPackage : CLIENT_ONLY_PACKAGES) {
                if (sourceText.contains(clientPackage)) {
                    problems.add("names " + clientPackage + " outside the client package");
                }
            }
        }
        for (String imported : imports) {
            if (!clientCode && isClientOnly(imported)) {
                problems.add("imports client-only " + imported);
                continue;
            }
            if (!imported.startsWith(ROOT + ".")) {
                if (area.equals("core") && !imported.startsWith("java.")) {
                    problems.add("core imports non-java " + imported);
                }
                continue;
            }
            String target = imported.substring(ROOT.length() + 1);
            if (!allowed(pkg, area, target)) {
                problems.add(area + " may not import " + imported);
            }
        }
        return problems;
    }

    private static boolean isClientOnly(String imported) {
        return imported.startsWith(ROOT + ".client.")
                || imported.startsWith("net.minecraft.client.")
                || imported.startsWith("net.minecraftforge.client.")
                || (imported.startsWith("net.minecraftforge.fml.client.") && !imported.equals(CONFIG_CHANGED_EVENT));
    }

    /** The first package segment under the root, or "" for the root package. */
    private static String areaOf(String pkg) {
        if (pkg.equals(ROOT)) {
            return "";
        }
        String rest = pkg.substring(ROOT.length() + 1);
        int dot = rest.indexOf('.');
        return dot < 0 ? rest : rest.substring(0, dot);
    }

    /** {@code target} is the imported name relative to the root package. */
    private static boolean allowed(String pkg, String area, String target) {
        boolean tags = target.equals("Tags");
        switch (area) {
            case "core":
                return target.startsWith("core.");
            case "api":
                return target.startsWith("api.");
            case "config":
                return tags || startsWithAny(target, "core.", "config.");
            case "network":
                return tags || startsWithAny(target, "core.", "network.");
            case "server":
                return tags || startsWithAny(target, "core.", "config.", "api.", "network.", "weapon.", "server.");
            case "weapon":
                return startsWithAny(target, "core.", "api.", "config.", "weapon.");
            case "altar":
            case "combat":
                return tags || startsWithAny(target, "core.", "config.", "api.", "network.", "server.", "weapon.", "altar.", "combat.");
            case "integration":
                String rest = pkg.substring((ROOT + ".integration").length());
                if (rest.isEmpty()) {
                    return tags || startsWithAny(target, "api.", "integration.");
                }
                String provider = "integration." + rest.substring(1).split("\\.")[0] + ".";
                return tags || target.startsWith("api.") || target.startsWith(provider);
            case "client":
                return tags || startsWithAny(target, "core.", "network.", "api.", "weapon.", "config.", "client.");
            default:
                return true;
        }
    }

    private static boolean startsWithAny(String target, String... prefixes) {
        for (String prefix : prefixes) {
            if (target.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
