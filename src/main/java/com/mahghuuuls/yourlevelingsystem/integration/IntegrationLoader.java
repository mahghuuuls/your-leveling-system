package com.mahghuuuls.yourlevelingsystem.integration;

import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.integration.critworks.CritworksAttributes;
import com.mahghuuuls.yourlevelingsystem.integration.critworks.CritworksStat;
import com.mahghuuuls.yourlevelingsystem.integration.jass.JassIntegration;
import com.mahghuuuls.yourlevelingsystem.integration.jawms.JawmsIntegration;
import com.mahghuuuls.yourlevelingsystem.integration.wizardry.AttributeStatSpec;
import com.mahghuuuls.yourlevelingsystem.integration.wizardry.WizardryAttributes;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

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
            BooleanSupplier debugOn, Consumer<String> debug) {
        if (present("critworks", "Critworks", "1.1.0", status, notes)) {
            IntegrationGuard.register("Critworks", "critworks", status, warnings, () -> registerCritworks());
        }
        if (present("wizardryutils", "WizardryUtils", "1.3.0", status, notes)) {
            IntegrationGuard.register("WizardryUtils", "wizardryutils", status, warnings,
                    () -> registerAttributes(WizardryAttributes.wizardryUtils()));
        }
        if (present("wizardrystatbridge", "Wizardry Stat Bridge", "1.0.0", status, notes)) {
            IntegrationGuard.register("Wizardry Stat Bridge", "wizardrystatbridge", status, warnings,
                    () -> registerAttributes(WizardryAttributes.wizardryStatBridge()));
        }
        if (present("jawms", "JAWMS", "1.5.0", status, notes)) {
            IntegrationGuard.register("JAWMS", "jawms", status, warnings, () -> JawmsIntegration.register(debugOn, debug, warnings));
        }
        if (present("jass", "JASS", "1.3.0", status, notes)) {
            IntegrationGuard.register("JASS", "jass", status, warnings, () -> JassIntegration.register());
        }
    }

    /** Names Critworks classes; reached only after the Critworks presence check. */
    private static void registerCritworks() {
        for (Map.Entry<String, String> stat : CritworksAttributes.attributeNames().entrySet()) {
            YourLevelingSystemApi.registerStat(new CritworksStat(
                    new EntityAttributeStat(stat.getKey(), CritworksAttributes.displayName(stat.getKey()), stat.getValue()),
                    EntityAttributeStat::modifierId));
        }
    }

    private static void registerAttributes(List<AttributeStatSpec> specs) {
        for (AttributeStatSpec spec : specs) {
            YourLevelingSystemApi.registerStat(new EntityAttributeStat(spec.id(), spec.displayName(), spec.attributeName(),
                    EntityAttributeStat.Reading.valueOf(spec.reading().name())));
        }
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
