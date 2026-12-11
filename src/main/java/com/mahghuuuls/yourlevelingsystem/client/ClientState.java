package com.mahghuuuls.yourlevelingsystem.client;

import com.mahghuuuls.yourlevelingsystem.Tags;
import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.network.AltarViewMessage;
import com.mahghuuuls.yourlevelingsystem.network.ClientBridge;
import com.mahghuuuls.yourlevelingsystem.core.weapon.WeaponRule;
import com.mahghuuuls.yourlevelingsystem.network.PlayerStateMessage;
import com.mahghuuuls.yourlevelingsystem.network.RulesSyncMessage;
import com.mahghuuuls.yourlevelingsystem.weapon.WeaponScalingResolver;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.IdentityHashMap;

/**
 * The client's copy of the state the server sends. It displays it and never decides a rule outcome.
 * Installed as the client's {@link ClientBridge}.
 */
public final class ClientState implements ClientBridge {

    private static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    private static PlayerStateMessage playerState;
    private static long playerStateMillis;
    private static AltarViewMessage altarView;
    private static RulesSyncMessage rules;
    /** Effective weapon rules under {@link #rules}, with other mods' weights; null until rules arrive. */
    private static WeaponScalingResolver weaponResolver;
    private static long altarViewMillis;

    /** The latest player state from the server, or null before the first one arrives. */
    public static PlayerStateMessage playerState() {
        return playerState;
    }

    /** The server's display rules, or null before they arrive after joining. */
    public static RulesSyncMessage rules() {
        return rules;
    }

    /**
     * The effective weapon rule of {@code stack} for this client's player under the server's rules,
     * with the weights other mods set through the weapon scaling event; null when none matches or
     * none arrived. The same resolver the server uses for damage (ARC-012).
     */
    static WeaponRule weaponRule(ItemStack stack) {
        WeaponScalingResolver resolver = weaponResolver;
        return resolver == null ? null : resolver.resolve(stack, Minecraft.getMinecraft().player);
    }

    /** The short name of an attribute for weapon hovers; its display name when it has none. */
    static String attributeShortName(String id) {
        String name = rules == null ? null : rules.attributeShortNames().get(id);
        return name == null ? attributeName(id) : name;
    }

    /** The display name of an attribute from the server's rules; its ID when unknown. */
    static String attributeName(String id) {
        String name = rules == null ? null : rules.attributeNames().get(id);
        return name == null ? id : name;
    }

    /** The latest view of the open altar screen, or null when none has arrived since it opened. */
    public static AltarViewMessage altarView() {
        return altarView;
    }

    /**
     * A timer from the last altar view, counted down by the time since it arrived, for display only;
     * the server decides when a timer has ended. At least 0.
     */
    static long ticksLeft(long ticksAtView) {
        long elapsedTicks = (System.currentTimeMillis() - altarViewMillis) / 50;
        return Math.max(0, ticksAtView - elapsedTicks);
    }

    static void clearAltarView() {
        altarView = null;
    }

    /** Like {@link #ticksLeft}, for a timer of the last player state. */
    static long playerStateTicksLeft(long ticksAtState) {
        long elapsedTicks = (System.currentTimeMillis() - playerStateMillis) / 50;
        return Math.max(0, ticksAtState - elapsedTicks);
    }

    @Override
    public void registerClient() {
        // A resource pack change can add or remove an icon texture.
        ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager())
                .registerReloadListener(resourceManager -> AttributeIcons.clear());
        MinecraftForge.EVENT_BUS.register(new UnspentPointsHud());
        MinecraftForge.EVENT_BUS.register(new WeaponTooltip());
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** Leaving a world or server: forget its state, so the next one shows nothing until its own arrives. */
    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            playerState = null;
            altarView = null;
            rules = null;
            weaponResolver = null;
            AttributeIcons.clear();
            LOGGER.debug("Server state cleared at disconnect");
        });
    }

    @Override
    public void onRulesSync(RulesSyncMessage message) {
        rules = message;
        weaponResolver = new WeaponScalingResolver(message.weapons().index(), YourLevelingSystemApi.weaponScalingBus()::post,
                LOGGER::warn);
        AttributeIcons.clear();
        LOGGER.debug("Rules sync received: weaponRules={} attributes={} shortNames={} gradeLimits={} curve={}/{}/{}/{}",
                message.weapons().index().size(), message.attributeNames().size(), message.attributeShortNames().size(),
                message.weapons().gradeLimits(),
                message.weapons().curve().bonusPerWeightedPoint(), message.weapons().curve().softCapEnabled(),
                message.weapons().curve().softCapThreshold(), message.weapons().curve().bonusAfterSoftCap());
    }

    @Override
    public void onAltarView(AltarViewMessage message) {
        altarView = message;
        altarViewMillis = System.currentTimeMillis();
        LOGGER.debug("Altar view received: event={} result={} level={} budget={} unspent={} rows={} base={} slot={} selected={} edited={} respec={} cooldownLeft={}",
                message.event(), message.result(), message.level(), message.budget(), message.unspent(), message.rows().size(),
                message.baseKind(), message.stagedSlot() + 1, message.selectedSlot() + 1, message.edited(), message.respec(),
                message.cooldownTicksLeft());
    }

    @Override
    public Object createAltarScreen() {
        return new AltarScreen();
    }

    @Override
    public void onPlayerState(PlayerStateMessage message) {
        playerState = message;
        playerStateMillis = System.currentTimeMillis();
        LOGGER.debug("Player state received: level={} xp={} budget={} unspent={} applied={} atCap={} xpIntoLevel={} xpForNextLevel={}",
                message.level(), message.totalXp(), message.budget(), message.unspent(), message.applied(), message.atCap(),
                message.xpIntoLevel(), message.xpForNextLevel());
    }
}
