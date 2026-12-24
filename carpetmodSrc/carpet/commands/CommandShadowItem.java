package carpet.commands;

import carpet.CarpetSettings;
import carpet.helpers.ShadowItems;
import carpet.utils.Messenger;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;

//AqCM
public class CommandShadowItem extends CommandCarpetBase
{
    @Override
    public String getName() { return "shadowitem"; }

    @Override
    public String getUsage(ICommandSender sender) { return "/shadowitem unlink"; }

    // unlinking duplicates the items
    @Override
    public int getRequiredPermissionLevel() { return 2; }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException
    {
        if (!command_enabled("commandShadowItem", sender)) return;
        if (args.length != 1 || !"unlink".equalsIgnoreCase(args[0])) throw new WrongUsageException(getUsage(sender));
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        if (!ShadowItems.unlink(player.inventory, player.inventory.currentItem)) throw new CommandException("The item in your main hand is not a shadow item");
        msg(sender, Messenger.m(null, "w Shadow item unlinked, the stack in your hand is now a normal item"));
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos pos)
    {
        if (!CarpetSettings.commandShadowItem || args.length != 1) return Collections.emptyList();
        return getListOfStringsMatchingLastWord(args, "unlink");
    }
}
