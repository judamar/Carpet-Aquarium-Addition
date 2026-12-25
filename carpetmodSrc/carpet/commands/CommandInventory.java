package carpet.commands;

import carpet.helpers.OfflinePlayer;
import carpet.helpers.PlayerInventoryView;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;

public class CommandInventory extends CommandCarpetBase {

    @Override
    public String getName() {
        return "view";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/view (inv|echest) <playername>";
    }

    /**
     * Return the required permiss on level for this command.
     */
    public int getRequiredPermissionLevel() {
        return 2;
    }

    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return sender.canUseCommand(this.getRequiredPermissionLevel(), this.getName());
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (command_enabled("commandInventory", sender)) {
            if (checkPermission(server, sender)) {
                EntityPlayerMP entityPlayer = getCommandSenderAsPlayer(sender);

                if (args.length == 2) {

                    if (!entityPlayer.getName().equalsIgnoreCase(args[1])) {

                        //AqCM - both open a view on the real inventory
                        boolean enderChest = args[0].equalsIgnoreCase("echest");
                        if (!enderChest && !args[0].equalsIgnoreCase("inv")) return;
                        EntityPlayerMP otherPlayer = server.getPlayerList().getPlayerByUsername(args[1]);

                        if (otherPlayer != null) {

                            // a respawn replaces the player object, and what is put into a dead player would be lost
                            entityPlayer.displayGUIChest(new PlayerInventoryView(otherPlayer.getName(),
                                    enderChest ? otherPlayer.getInventoryEnderChest() : otherPlayer.inventory, null,
                                    () -> server.getPlayerList().getPlayerByUUID(otherPlayer.getUniqueID()) == otherPlayer && otherPlayer.isEntityAlive()));

                        }
                        else {

                            OfflinePlayer offlinePlayer = OfflinePlayer.open(server, args[1]);

                            if (offlinePlayer != null) {
                                entityPlayer.displayGUIChest(new PlayerInventoryView(offlinePlayer.getName(),
                                        enderChest ? offlinePlayer.enderChest : offlinePlayer.inventory, offlinePlayer, offlinePlayer::isOffline));
                            }
                            else {
                                entityPlayer.sendMessage(new TextComponentString(TextFormatting.RED + "Player doesn't exist"));
                            }

                        }

                    }
                    else {

                        entityPlayer.sendMessage(new TextComponentString(TextFormatting.RED + "You can't see your own chest"));

                    }

                }
                else if (args.length == 1) {

                    entityPlayer.sendMessage(new TextComponentString(TextFormatting.RED + "Playername is missing"));

                }
                else if (args.length > 2 || args.length == 0) {

                    throw new WrongUsageException(getUsage(sender), new Object[0]);
                }
            }
        }
    }

    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
        if (args.length == 1) {

            return getListOfStringsMatchingLastWord(args, "inv", "echest");

        }
        else if (args.length == 2) {
            List<String> userNames = getListOfStringsMatchingLastWord(args, server.getPlayerProfileCache().getUsernames());
            Scoreboard scoreboard = server.getWorld(0).getScoreboard();
            userNames.removeIf(name -> !OfflinePlayer.exists(server, name)
                    || scoreboard.getPlayersTeam(name) != null && scoreboard.getPlayersTeam(name).getName().equals("Bots"));
            return userNames;
        }

        else {
            return Collections.emptyList();
        }
    }

}
