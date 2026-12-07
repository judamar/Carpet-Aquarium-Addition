package carpet.commands;

import carpet.CarpetSettings;
import carpet.carpetclient.CarpetClientServer;
import carpet.helpers.EntityTracker;
import carpet.utils.Messenger;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

//AqCM
public class CommandEtrack extends CommandCarpetBase
{
    private static final String USAGE = "/etrack <uuid|selector> [motion|speed|accel|health|pos]... OR /etrack stop [uuid|selector]";

    @Override
    public String getName() { return "etrack"; }

    @Override
    public String getUsage(ICommandSender sender) {
        return USAGE;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (!command_enabled("commandEtrack", sender)) return;
        if (!(sender instanceof EntityPlayerMP) || !CarpetClientServer.isPlayerRegistered((EntityPlayerMP) sender))
        {
            msg(sender, Messenger.m(null, "w /etrack needs carpet client"));
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) sender;
        if (args.length == 0) throw new WrongUsageException(USAGE);

        if ("stop".equalsIgnoreCase(args[0]))
        {
            if (args.length > 2) throw new WrongUsageException(USAGE);
            if (args.length == 1)
            {
                EntityTracker.stop(player, null);
            }
            else
            {
                for (Entity entity : getEntityList(server, sender, args[1])) EntityTracker.stop(player, entity.getUniqueID());
            }
            msg(sender, Messenger.m(null, "w Stopped tracking"));
            return;
        }

        List<String> fields = new ArrayList<>();
        for (int i = 1; i < args.length; i++)
        {
            String field = args[i].toLowerCase(java.util.Locale.ROOT);
            if (!EntityTracker.FIELDS.contains(field)) throw new WrongUsageException(USAGE);
            if (!fields.contains(field)) fields.add(field);
        }
        if (fields.isEmpty()) fields = EntityTracker.FIELDS;

        int tracked = 0, skipped = 0;
        for (Entity entity : getEntityList(server, sender, args[0]))
        {
            if (EntityTracker.track(player, entity, fields)) tracked++;
            else skipped++;
        }
        msg(sender, Messenger.m(null, "w Tracking " + tracked + (tracked == 1 ? " entity" : " entities")));
        if (skipped > 0)
        {
            msg(sender, Messenger.m(null, "r Limit of " + EntityTracker.LIMIT + " tracked entities reached, skipped " + skipped));
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos pos)
    {
        if (!CarpetSettings.commandEtrack || args.length == 0) return Collections.<String>emptyList();
        List<String> options = new ArrayList<>();
        boolean stop = "stop".equalsIgnoreCase(args[0]);
        if (args.length == 1 || (args.length == 2 && stop))
        {
            if (args.length == 1) options.add("stop");
            if (sender instanceof EntityPlayerMP)
            {
                RayTraceResult result = ((EntityPlayerMP) sender).actionPack.mouseOver();
                if (result != null && result.typeOfHit == RayTraceResult.Type.ENTITY)
                {
                    options.add(result.entityHit.getUniqueID().toString());
                }
            }
        }
        else if (!stop)
        {
            options.addAll(EntityTracker.FIELDS);
            options.removeAll(Arrays.asList(args).subList(1, args.length - 1));
        }
        return getListOfStringsMatchingLastWord(args, options);
    }
}
