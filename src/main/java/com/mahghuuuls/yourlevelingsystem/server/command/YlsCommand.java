package com.mahghuuuls.yourlevelingsystem.server.command;

import com.mahghuuuls.yourlevelingsystem.server.data.YlsSavedData;
import com.mahghuuuls.yourlevelingsystem.server.progression.GrantService;
import net.minecraft.command.ICommandSender;
import net.minecraftforge.server.command.CommandTreeBase;

/** The {@code /yls} command tree. Operators (level 2), the console and command-running scripts may use it. */
public final class YlsCommand extends CommandTreeBase {

    public YlsCommand(GrantService grants, YlsSavedData data) {
        addSubcommand(new GrantCommand(grants, data));
    }

    @Override
    public String getName() {
        return "yls";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return GrantCommand.USAGE;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }
}
