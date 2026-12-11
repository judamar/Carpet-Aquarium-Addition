package carpet.commands;

import carpet.CarpetSettings;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;

//AqCM original idea and code by Kahzerx (github.com/Kahzerx/CarpetLastHope, LGPL-3.0), rewritten here.
// End gateway ring calculator. The ring where gateways spawn is 768 to 1280 blocks from the origin.
public class CommandGateway extends CommandCarpetBase
{
    private static final int MIN_RADIUS = 768;
    private static final int MAX_RADIUS = 1280;

    @Override
    public String getName() { return "gateway"; }

    @Override
    public String getUsage(ICommandSender sender) { return "/gateway <X> <Z>"; }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException
    {
        if (!command_enabled("commandGateway", sender)) return;
        if (args.length != 2) throw new WrongUsageException(getUsage(sender));
        double x;
        double z;
        try
        {
            x = Double.parseDouble(args[0]);
            z = Double.parseDouble(args[1]);
        }
        catch (NumberFormatException nfe)
        {
            throw new WrongUsageException("<X> <Z> must be a number");
        }
        double length = Math.sqrt(x * x + z * z);
        if (length == 0 || Double.isNaN(length) || Double.isInfinite(length)) throw new WrongUsageException("<X> <Z> must give a direction, not 0 0");
        double dirX = x / length;
        double dirZ = z / length;

        BlockPos min = along(dirX, dirZ, MIN_RADIUS);
        BlockPos max = along(dirX, dirZ, MAX_RADIUS);
        sender.sendMessage(new TextComponentString("You have to build between " + min.getX() + "/" + min.getZ() + " and " + max.getX() + "/" + max.getZ()));

        StringBuilder chunks = new StringBuilder();
        int lastX = Integer.MIN_VALUE;
        int lastZ = Integer.MIN_VALUE;
        for (int r = MIN_RADIUS; r <= MAX_RADIUS; r++)
        {
            BlockPos pos = along(dirX, dirZ, r);
            int chunkX = pos.getX() >> 4;
            int chunkZ = pos.getZ() >> 4;
            if (chunkX == lastX && chunkZ == lastZ) continue;
            lastX = chunkX;
            lastZ = chunkZ;
            if (chunks.length() > 0) chunks.append(", ");
            chunks.append('[').append(chunkX).append(", ").append(chunkZ).append(']');
        }
        sender.sendMessage(new TextComponentString("Chunk Array: " + chunks));
    }

    private static BlockPos along(double dirX, double dirZ, int radius)
    {
        return new BlockPos(Math.floor(dirX * radius), 0, Math.floor(dirZ * radius));
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos pos)
    {
        if (!CarpetSettings.commandGateway || args.length == 0 || args.length > 2) return Collections.emptyList();
        return getTabCompletionCoordinateXZ(args, 0, pos);
    }
}
