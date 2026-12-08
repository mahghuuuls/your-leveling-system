package com.mahghuuuls.yourlevelingsystem;

import com.mahghuuuls.yourlevelingsystem.altar.AltarGuiHandler;
import com.mahghuuuls.yourlevelingsystem.altar.AltarMessageHandlers;
import com.mahghuuuls.yourlevelingsystem.combat.MeleeBonusHandler;
import com.mahghuuuls.yourlevelingsystem.combat.WeaponBonusService;
import com.mahghuuuls.yourlevelingsystem.config.RuleSetLoader;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.network.AltarApplyMessage;
import com.mahghuuuls.yourlevelingsystem.network.AltarEditMessage;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import com.mahghuuuls.yourlevelingsystem.server.ServerSession;
import com.mahghuuuls.yourlevelingsystem.server.command.YlsCommand;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Lifecycle wiring only. */
@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION)
public class YourLevelingSystemMod {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    private static ServerSession session;
    private static MeleeBonusHandler meleeBonus;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        YlsNetwork.registerMessages();
        YlsNetwork.CHANNEL.registerMessage(AltarMessageHandlers.Edit.class, AltarEditMessage.class, YlsNetwork.ALTAR_EDIT, Side.SERVER);
        YlsNetwork.CHANNEL.registerMessage(AltarMessageHandlers.Apply.class, AltarApplyMessage.class, YlsNetwork.ALTAR_APPLY, Side.SERVER);
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new AltarGuiHandler(() -> session == null ? null : session.builds()));
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        RuleSet rules = RuleSetLoader.loadServerSettings(LOGGER::warn);
        session = ServerSession.start(event.getServer(), rules, LOGGER);
        meleeBonus = new MeleeBonusHandler(new WeaponBonusService(rules.weapons(), session.data()), session.debug());
        MinecraftForge.EVENT_BUS.register(meleeBonus);
        event.registerServerCommand(new YlsCommand(session.grants()));
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        if (meleeBonus != null) {
            MinecraftForge.EVENT_BUS.unregister(meleeBonus);
            meleeBonus = null;
        }
        if (session != null) {
            session.stop();
            session = null;
        }
    }
}
