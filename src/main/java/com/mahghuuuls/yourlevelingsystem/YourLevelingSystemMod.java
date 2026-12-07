package com.mahghuuuls.yourlevelingsystem;

import com.mahghuuuls.yourlevelingsystem.config.RuleSetLoader;
import com.mahghuuuls.yourlevelingsystem.core.rules.RuleSet;
import com.mahghuuuls.yourlevelingsystem.network.YlsNetwork;
import com.mahghuuuls.yourlevelingsystem.server.ServerSession;
import com.mahghuuuls.yourlevelingsystem.server.command.YlsCommand;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Lifecycle wiring only. */
@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION)
public class YourLevelingSystemMod {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    private static ServerSession session;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        YlsNetwork.registerMessages();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        RuleSet rules = RuleSetLoader.loadServerSettings(LOGGER::warn);
        session = ServerSession.start(event.getServer(), rules, LOGGER);
        event.registerServerCommand(new YlsCommand(session.grants()));
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        if (session != null) {
            session.stop();
            session = null;
        }
    }
}
