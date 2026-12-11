package carpet.commands;

import carpet.CarpetSettings;
import carpet.helpers.SpawnLog;
import carpet.utils.Messenger;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.EntityList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

//AqCM
public class CommandSpawnlog extends CommandCarpetBase
{
    private static final String USAGE = "/spawnlog start [mob] [x1 y1 z1 x2 y2 z2] OR /spawnlog [stop]";

    @Override
    public String getName() { return "spawnlog"; }

    @Override
    public String getUsage(ICommandSender sender) { return USAGE; }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException
    {
        if (!command_enabled("commandSpawnlog", sender)) return;
        if (args.length == 0 || (args.length == 1 && "stop".equalsIgnoreCase(args[0])))
        {
            if (!SpawnLog.hasSession()) throw new WrongUsageException(USAGE);
            if (args.length == 1) SpawnLog.stop();
            msg(sender, SpawnLog.report());
            return;
        }
        if (!"start".equalsIgnoreCase(args[0])) throw new WrongUsageException(USAGE);
        // start | start mob | start box | start mob box
        if (args.length != 1 && args.length != 2 && args.length != 7 && args.length != 8) throw new WrongUsageException(USAGE);
        if (SpawnLog.isActive()) throw new CommandException("Already recording, use /spawnlog stop first");

        String mob = null;
        if (args.length == 2 || args.length == 8)
        {
            ResourceLocation id = new ResourceLocation(args[1]);
            if (!EntityList.getEntityNameList().contains(id)) throw new CommandException("Unknown mob: " + args[1]);
            mob = id.toString();
        }
        BlockPos a = null, b = null;
        if (args.length >= 7)
        {
            a = parseBlockPos(sender, args, args.length - 6, false);
            b = parseBlockPos(sender, args, args.length - 3, false);
        }
        try
        {
            String name = SpawnLog.start(server.getWorld(0).getSaveHandler().getWorldDirectory(), mob, a, b,
                    sender.getEntityWorld().provider.getDimensionType().getId());
            msg(sender, Messenger.m(null, "w Recording spawns to " + name + " in the world folder"));
        }
        catch (IOException e)
        {
            throw new CommandException("Could not create the log file: " + e.getMessage());
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos pos)
    {
        if (!CarpetSettings.commandSpawnlog || args.length == 0) return Collections.<String>emptyList();
        if (args.length == 1) return getListOfStringsMatchingLastWord(args, "start", "stop");
        if (!"start".equalsIgnoreCase(args[0])) return Collections.<String>emptyList();
        // second argument is either a mob or the first coordinate
        boolean mob = args.length > 2 && !args[1].matches("~?-?[0-9.]*");
        if (args.length == 2)
        {
            List<String> options = new ArrayList<>(getTabCompletionCoordinate(args, 1, pos));
            options.addAll(getListOfStringsMatchingLastWord(args, EntityList.getEntityNameList()));
            return options;
        }
        int first = mob ? 2 : 1;
        if (args.length <= first + 3) return getTabCompletionCoordinate(args, first, pos);
        if (args.length <= first + 6) return getTabCompletionCoordinate(args, first + 3, pos);
        return Collections.<String>emptyList();
    }
}
