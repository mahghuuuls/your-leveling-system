package com.mahghuuuls.yourlevelingsystem;

import com.mahghuuuls.yourlevelingsystem.altar.AltarTileEntity;
import net.minecraftforge.fml.common.registry.GameRegistry;
import com.mahghuuuls.yourlevelingsystem.altar.AltarGuiHandler;
import com.mahghuuuls.yourlevelingsystem.altar.AltarMessageHandlers;
import com.mahghuuuls.yourlevelingsystem.api.YourLevelingSystemApi;
import com.mahghuuuls.yourlevelingsystem.combat.MeleeBonusHandler;
import com.mahghuuuls.yourlevelingsystem.combat.ProjectileBonusHandler;
import com.mahghuuuls.yourlevelingsystem.combat.ProjectileSnapshots;
import com.mahghuuuls.yourlevelingsystem.combat.WeaponBonusService;
import com.mahghuuuls.yourlevelingsystem.config.YlsConfig;
import com.mahghuuuls.yourlevelingsystem.weapon.WeaponScalingResolver;
import com.mahghuuuls.yourlevelingsystem.config.RuleSetLoader;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.integration.IntegrationLoader;
import com.mahghuuuls.yourlevelingsystem.integration.ProviderStatus;
import com.mahghuuuls.yourlevelingsystem.network.AltarApplyMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarEditMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import com.mahghuuuls.yourlevelingsystem.server.ApiBackend;
import com.mahghuuuls.yourlevelingsystem.server.ServerSession;
import com.mahghuuuls.yourlevelingsystem.server.command.YlsCommand;
import com.mahghuuuls.yourlevelingsystem.server.stat.StatRegistry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Lifecycle wiring only. */
@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION, dependencies = "after:critworks@[1.1.0,);after:jawms@[1.5.0,);after:jass@[1.3.0,);after:stealthworks@[1.0.0,)")
public class YourLevelingSystemMod {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    private static final StatRegistry STATS = new StatRegistry();

    private static ServerSession session;
    private static MeleeBonusHandler meleeBonus;
    private static ProjectileBonusHandler projectileBonus;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        YourLevelingSystemApi.install(new ApiBackend(STATS, () -> {
            ServerSession running = session;
            return running == null ? null : running.grants();
        }, () -> {
            MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
            return server != null && server.isCallingFromMinecraftThread();
        }));
        YlsNetwork.registerMessages();
        ProjectileSnapshots.register(MinecraftForge.EVENT_BUS);
        YlsNetwork.CHANNEL.registerMessage(AltarMessageHandlers.Edit.class, AltarEditMessage.class, YlsNetwork.ALTAR_EDIT, Side.SERVER);
        YlsNetwork.CHANNEL.registerMessage(AltarMessageHandlers.Apply.class, AltarApplyMessage.class, YlsNetwork.ALTAR_APPLY, Side.SERVER);
        // Before the client registers: the client finds the altar book renderer's class by this name.
        GameRegistry.registerTileEntity(AltarTileEntity.class, new ResourceLocation(Tags.MOD_ID, AltarTileEntity.NAME));
        YlsNetwork.clientBridge.registerClient();
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new AltarGuiHandler(() -> session));
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        IntegrationLoader.load(new ProviderStatus() {
            @Override
            public void unavailable(String provider, String reason) {
                STATS.markProviderUnavailable(provider, reason);
            }

            @Override
            public void failed(String provider, String reason) {
                STATS.removeProvider(provider);
                STATS.markProviderUnavailable(provider, reason);
            }
        }, LOGGER::info, LOGGER::warn, () -> {
            ServerSession running = session;
            return running != null && running.debug().enabled();
        }, line -> {
            ServerSession running = session;
            if (running != null) {
                running.debug().log("%s", line);
            }
        });
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        IntegrationLoader.loadDeclared(YlsConfig.mappings.attribute_stats, LOGGER::warn);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        RuleSet rules = RuleSetLoader.loadServerSettings(id -> ForgeRegistries.ITEMS.containsKey(new ResourceLocation(id)), LOGGER::warn);
        STATS.close();
        session = ServerSession.start(event.getServer(), rules, STATS, LOGGER);
        WeaponScalingResolver resolver = new WeaponScalingResolver(rules.weapons().index(), YourLevelingSystemApi.weaponScalingBus()::post, LOGGER::warn);
        WeaponBonusService weapons = new WeaponBonusService(rules.weapons(), resolver, session.data());
        meleeBonus = new MeleeBonusHandler(weapons, session.debug());
        projectileBonus = new ProjectileBonusHandler(weapons, session.debug());
        MinecraftForge.EVENT_BUS.register(meleeBonus);
        MinecraftForge.EVENT_BUS.register(projectileBonus);
        event.registerServerCommand(new YlsCommand(session.grants(), session.data()));
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        if (meleeBonus != null) {
            MinecraftForge.EVENT_BUS.unregister(meleeBonus);
            meleeBonus = null;
        }
        if (projectileBonus != null) {
            MinecraftForge.EVENT_BUS.unregister(projectileBonus);
            projectileBonus = null;
        }
        if (session != null) {
            session.stop();
            session = null;
        }
    }
}
