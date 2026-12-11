package com.mahghuuuls.yourlevelingsystem.integration;

import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.api.stat.Stat;
import com.mahghuuuls.yourlevelingsystem.integration.backstabworks.BackstabworksStats;
import com.mahghuuuls.yourlevelingsystem.integration.critworks.CritBonus;
import com.mahghuuuls.yourlevelingsystem.integration.critworks.CritworksAttributes;
import com.mahghuuuls.yourlevelingsystem.integration.critworks.CritworksStat;
import com.mahghuuuls.yourlevelingsystem.integration.flasks.FlaskStat;
import com.mahghuuuls.yourlevelingsystem.integration.flasks.FlaskStats;
import com.mahghuuuls.yourlevelingsystem.integration.jass.JassIntegration;
import com.mahghuuuls.yourlevelingsystem.integration.jawms.JawmsIntegration;
import com.mahghuuuls.yourlevelingsystem.integration.stealthworks.StealthworksIntegration;
import com.mahghuuuls.yourlevelingsystem.integration.wizardry.AttributeStatSpec;
import com.mahghuuuls.yourlevelingsystem.integration.wizardry.WizardryAttributes;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Registers the built-in stats of each supported mod that is installed. A provider's classes are
 * named only inside its presence check, so the mod loads without any of them. A provider version
 * that differs from the tested one gets one note, and its integration stays on.
 */
public final class IntegrationLoader {

    private IntegrationLoader() {
    }

    /**
     * Call once during initialization. {@code debugOn} is true only while a server runs with the
     * debug view on; integrations check it before they build a debug line for {@code debug}.
     */
    public static void load(ProviderStatus status, Consumer<String> notes, Consumer<String> warnings,
            BooleanSupplier debugOn, Consumer<String> debug, String[] attributeStatLines) {
        if (present("critworks", "Critworks", "1.1.0", status, notes)) {
            IntegrationGuard.register("Critworks", "critworks", status, warnings, () -> registerCritworks());
        }
        if (present("wizardryutils", "WizardryUtils", "1.3.0", status, notes)) {
            IntegrationGuard.register("WizardryUtils", "wizardryutils", status, warnings,
                    () -> register(WizardryAttributes.wizardryUtilsStats(IntegrationLoader::attributeStat)));
        }
        if (present("wizardrystatbridge", "Wizardry Stat Bridge", "1.0.0", status, notes)) {
            IntegrationGuard.register("Wizardry Stat Bridge", "wizardrystatbridge", status, warnings,
                    () -> register(WizardryAttributes.wizardryStatBridgeStats(IntegrationLoader::attributeStat, EntityAttributeStat::modifierId)));
        }
        if (present("jawms", "JAWMS", "1.5.0", status, notes)) {
            IntegrationGuard.register("JAWMS", "jawms", status, warnings, () -> JawmsIntegration.register(debugOn, debug, warnings));
        }
        if (present("jass", "JASS", "1.3.0", status, notes)) {
            IntegrationGuard.register("JASS", "jass", status, warnings, () -> JassIntegration.register());
        }
        if (present("backstabworks", "Backstabworks", "1.0.0", status, notes)) {
            IntegrationGuard.register("Backstabworks", "backstabworks", status, warnings, () -> YourLevelingSystemApi.registerStat(
                    builtIn(BackstabworksStats.BACKSTAB_DAMAGE_ID, BackstabworksStats.BACKSTAB_DAMAGE_NAME,
                            BackstabworksStats.BACKSTAB_DAMAGE_ATTRIBUTE)));
        }
        if (present("everfillingflasks", "Everfilling Flasks", "1.4.0", status, notes)) {
            IntegrationGuard.register("Everfilling Flasks", "everfillingflasks", status, warnings, () -> registerFlasks());
        }
        if (present("stealthworks", "Stealthworks", "1.0.0", status, notes)) {
            IntegrationGuard.register("Stealthworks", "stealthworks", status, warnings, () -> StealthworksIntegration.register());
        }
        registerDeclared(attributeStatLines, warnings);
    }

    /** The attributes the registered built-in stats use, each with the stat's ID. */
    private static final Map<String, String> COVERED = new HashMap<String, String>();

    /** The pack's declared attribute stats; after the built-in stats, so a covered attribute is known. */
    private static void registerDeclared(String[] lines, Consumer<String> warnings) {
        for (AttributeStatDeclarations.Declaration declaration : AttributeStatDeclarations.parse(lines, COVERED, warnings)) {
            try {
                YourLevelingSystemApi.registerStat(new EntityAttributeStat(declaration.id(), declaration.displayName(),
                        declaration.attributeName()));
            } catch (RuntimeException e) {
                warnings.accept("Config mappings.attribute_stats stat " + declaration.id() + " is skipped: " + e.getMessage());
            }
        }
    }

    /** An attribute stat of a built-in provider, recorded as covering its attribute. */
    private static EntityAttributeStat builtIn(String id, String displayName, String attributeName) {
        COVERED.put(attributeName, id);
        return new EntityAttributeStat(id, displayName, attributeName);
    }

    private static void registerFlasks() {
        for (FlaskStats.Spec spec : FlaskStats.SPECS) {
            YourLevelingSystemApi.registerStat(new FlaskStat(spec,
                    builtIn(spec.id(), spec.displayName(), spec.attributeName())));
        }
    }

    /** Names Critworks classes; reached only after the Critworks presence check. */
    private static void registerCritworks() {
        for (CritBonus bonus : CritBonus.values()) {
            YourLevelingSystemApi.registerStat(new CritworksStat(
                    builtIn(bonus.id(), bonus.displayName(), CritworksAttributes.attributeName(bonus)),
                    bonus, EntityAttributeStat::modifierId));
        }
    }

    private static void register(List<Stat> stats) {
        for (Stat stat : stats) {
            YourLevelingSystemApi.registerStat(stat);
        }
    }

    private static Stat attributeStat(AttributeStatSpec spec) {
        return builtIn(spec.id(), spec.displayName(), spec.attributeName());
    }

    /**
     * True when the mod is installed; otherwise records it as absent. {@code tested} is the version
     * the tested jar reports to Forge.
     */
    private static boolean present(String modId, String modName, String tested, ProviderStatus status, Consumer<String> notes) {
        if (!Loader.isModLoaded(modId)) {
            status.unavailable(modId, modName + " is not installed");
            return false;
        }
        ModContainer mod = Loader.instance().getIndexedModList().get(modId);
        String version = mod == null ? null : mod.getVersion();
        if (!tested.equals(version)) {
            notes.accept(modName + " " + version + " is an untested build (tested: " + tested + "); its integration stays on.");
        }
        return true;
    }
}
