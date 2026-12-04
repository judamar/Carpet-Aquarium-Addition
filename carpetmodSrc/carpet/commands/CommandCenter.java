package carpet.commands;

import carpet.CarpetSettings;
import carpet.carpetclient.CarpetClientMessageHandler;
import carpet.carpetclient.CarpetClientServer;
import carpet.utils.Messenger;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.NumberInvalidException;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class CommandCenter extends CommandCarpetBase
{
    private static final String USAGE = "/center <X1> <Z1> <X2> <Z2> [X3 Z3] [X4 Z4] OR /center clear";
    private static final double RANGE = 128; //AqCM

    @Override
    public String getName() { return "center"; }

    @Override
    public String getUsage(ICommandSender sender) {
        return USAGE;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (!command_enabled("commandCenter", sender)) return;
        EntityPlayerMP client = sender instanceof EntityPlayerMP && CarpetClientServer.isPlayerRegistered((EntityPlayerMP) sender)
                ? (EntityPlayerMP) sender : null;
        if (args.length == 1 && "clear".equalsIgnoreCase(args[0]))
        {
            if (client == null)
            {
                msg(sender, Messenger.m(null, "w Nothing to clear, renders need carpet client"));
                return;
            }
            NBTTagCompound data = new NBTTagCompound();
            data.setBoolean("clear", true);
            CarpetClientMessageHandler.sendCenterMarkers(client, data);
            msg(sender, Messenger.m(null, "w Center render cleared"));
            return;
        }
        if (args.length != 4 && args.length != 6 && args.length != 8) throw new WrongUsageException(USAGE);

        double[][] points = new double[args.length / 2][2];
        BlockPos origin = sender.getPosition();
        try
        {
            for (int i = 0; i < args.length; i++)
            {
                points[i / 2][i % 2] = parseDouble(i % 2 == 0 ? origin.getX() : origin.getZ(), args[i], false);
            }
        }
        catch (NumberInvalidException e)
        {
            throw new WrongUsageException(USAGE);
        }

        double[] circle = smallestEnclosingCircle(points);
        double x = circle[0], z = circle[1], radius = circle[2];
        double minX = points[0][0], maxX = minX, minZ = points[0][1], maxZ = minZ;
        for (double[] p : points)
        {
            minX = Math.min(minX, p[0]);
            maxX = Math.max(maxX, p[0]);
            minZ = Math.min(minZ, p[1]);
            maxZ = Math.max(maxZ, p[1]);
        }

        msg(sender, Messenger.m(null, "g --------------------------------"));
        msg(sender, Messenger.m(null, "w  \u25b8 Perimeter Center: ", "y " + fmt(x) + " / " + fmt(z)));
        msg(sender, Messenger.m(null, "w  \u25b8 Perimeter Size: ", "y " + fmt(maxX - minX) + "x" + fmt(maxZ - minZ)));
        for (double[] p : points)
        {
            msg(sender, Messenger.m(null, "w  \u25b8 Distance to " + fmt(p[0]) + " / " + fmt(p[1]) + ": ",
                    "y " + fmt(Math.hypot(p[0] - x, p[1] - z))));
        }
        msg(sender, Messenger.m(null, "w  \u25b8 Max Radius: ", "y " + fmt(radius)));
        if (radius <= RANGE)
        {
            msg(sender, Messenger.m(null, "w  \u25b8 All points within 128 blocks if your Y is within ",
                    "y \u00b1" + fmt(Math.floor(Math.sqrt(RANGE * RANGE - radius * radius) * 10) / 10), "w  of them"));
        }
        else
        {
            msg(sender, Messenger.m(null, "r  \u25b8 Warning: some points are farther than 128 blocks from the center"));
        }

        if (client != null)
        {
            NBTTagCompound data = new NBTTagCompound();
            data.setInteger("dimension", client.dimension);
            data.setDouble("centerX", x);
            data.setDouble("centerZ", z);
            NBTTagList list = new NBTTagList();
            for (double[] p : points)
            {
                NBTTagCompound point = new NBTTagCompound();
                point.setDouble("x", p[0]);
                point.setDouble("z", p[1]);
                list.appendTag(point);
            }
            data.setTag("points", list);
            CarpetClientMessageHandler.sendCenterMarkers(client, data);
            msg(sender, Messenger.m(null,
                    "w Render sent to carpet client ",
                    "t [Clear render]",
                    "^g Removes the rendered markers",
                    "!/center clear"
            ));
        }
        else
        {
            msg(sender, Messenger.m(null,
                    "t [Click here to summon the beam]",
                    "^g Summons a vertical particle beam",
                    "!/particle endRod " + fmt(x) + " ~ " + fmt(z) + " 0 15 0 0.01 1000 force"
            ));
        }
        msg(sender, Messenger.m(null, "g -------------------------------- "));
    }

    private static String fmt(double value)
    {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    /**
     * Smallest circle containing all {x, z} points (at least 2), returned as {x, z, radius}.
     * Brute force over every pair as diameter and every triple's circumcircle, fine for a handful of points.
     */
    static double[] smallestEnclosingCircle(double[][] points) //AqCM
    {
        List<double[]> candidates = new ArrayList<>();
        for (int i = 0; i < points.length; i++)
        {
            for (int j = i + 1; j < points.length; j++)
            {
                double[] a = points[i], b = points[j];
                candidates.add(new double[] {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2});
                for (int k = j + 1; k < points.length; k++)
                {
                    // relative to a, to keep precision far from the origin
                    double bx = b[0] - a[0], bz = b[1] - a[1], cx = points[k][0] - a[0], cz = points[k][1] - a[1];
                    double d = 2 * (bx * cz - bz * cx);
                    if (d == 0) continue; // collinear, the pairs cover it
                    double b2 = bx * bx + bz * bz, c2 = cx * cx + cz * cz;
                    candidates.add(new double[] {a[0] + (cz * b2 - bz * c2) / d, a[1] + (bx * c2 - cx * b2) / d});
                }
            }
        }
        // each candidate's radius is its farthest point, so every candidate contains all points
        double[] best = null;
        for (double[] c : candidates)
        {
            double radius = 0;
            for (double[] p : points) radius = Math.max(radius, Math.hypot(p[0] - c[0], p[1] - c[1]));
            if (best == null || radius < best[2] - 1e-9) best = new double[] {c[0], c[1], radius};
        }
        return best;
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos pos)
    {
        if (!CarpetSettings.commandCenter || args.length == 0 || args.length > 8)
        {
            return Collections.<String>emptyList();
        }
        List<String> options = new ArrayList<>(getTabCompletionCoordinateXZ(args, (args.length - 1) / 2 * 2, pos));
        if (args.length == 1) options.add("clear");
        return getListOfStringsMatchingLastWord(args, options);
    }
}
