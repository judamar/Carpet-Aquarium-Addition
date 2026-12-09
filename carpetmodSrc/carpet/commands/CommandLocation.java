package carpet.commands;

import carpet.CarpetSettings;
import carpet.utils.Waypoint;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.DimensionType;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

//AqCM original idea and code by Kahzerx (github.com/Kahzerx/CarpetLastHope, LGPL-3.0), rewritten here.
// Shows where a player is, plus the waypoint zones they are in, and makes them glow for 5 seconds.
public class CommandLocation extends CommandCarpetBase
{
    @Override
    public String getName() { return "location"; }

    @Override
    public String getUsage(ICommandSender sender) { return "/location [player]"; }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException
    {
        if (!command_enabled("commandLocation", sender)) return;
        EntityPlayerMP target = args.length > 0 ? getPlayer(server, sender, args[0]) : getCommandSenderAsPlayer(sender);
        BlockPos pos = target.getPosition();

        List<String> zones = new ArrayList<>();
        for (Waypoint w : target.getServerWorld().waypoints.values()) if (w.inRange(target)) zones.add(w.name);
        String zoneText = zones.isEmpty() ? "" : " " + TextFormatting.GRAY + "[" + String.join(", ", zones) + "]";

        sender.sendMessage(new TextComponentString(dimensionName(target.world.provider.getDimensionType()) + " " + TextFormatting.WHITE + target.getName()
                + " is at " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + zoneText));
        target.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 100, 0, false, false));
        if (target != sender)
        {
            target.sendMessage(new TextComponentString(TextFormatting.GRAY + sender.getName() + " located you"));
        }
    }

    private static String dimensionName(DimensionType dimension)
    {
        switch (dimension)
        {
            case OVERWORLD: return TextFormatting.GREEN + "[Overworld]";
            case NETHER: return TextFormatting.RED + "[Nether]";
            case THE_END: return TextFormatting.DARK_PURPLE + "[End]";
        }
        return dimension.getName();
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos)
    {
        if (!CarpetSettings.commandLocation || args.length != 1) return Collections.emptyList();
        return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
    }
}
