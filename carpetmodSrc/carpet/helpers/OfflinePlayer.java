package carpet.helpers;

import carpet.CarpetSettings;
import com.mojang.authlib.GameProfile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.InventoryEnderChest;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixer;
import net.minecraft.util.datafix.DataFixesManager;
import net.minecraft.util.datafix.FixTypes;

import javax.annotation.Nullable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

// AqCM - inventory and ender chest in the saved data of a player that is not online
public class OfflinePlayer {
    private static final DataFixer DATA_FIXER = DataFixesManager.createFixer();

    public final InventoryPlayer inventory = new InventoryPlayer(null);
    public final InventoryEnderChest enderChest = new InventoryEnderChest();
    private final MinecraftServer server;
    private final GameProfile profile;
    private final File file;
    private final NBTTagCompound data;

    private OfflinePlayer(MinecraftServer server, GameProfile profile, File file, NBTTagCompound data) {
        this.server = server;
        this.profile = profile;
        this.file = file;
        this.data = data;
        inventory.readFromNBT(data.getTagList("Inventory", 10));
        enderChest.loadInventoryFromNBT(data.getTagList("EnderItems", 10));
    }

    /** Null if the player has no saved data. Viewers of the same player share one instance, or they would overwrite each other. */
    @Nullable
    public static OfflinePlayer open(MinecraftServer server, String name) {
        GameProfile profile = server.getPlayerProfileCache().getGameProfileForUsername(name);
        if (profile == null) return null;
        File file = getFile(server, profile);
        for (EntityPlayerMP viewer : server.getPlayerList().getPlayers()) {
            if (!(viewer.openContainer instanceof PlayerInventoryView.ViewContainer)) continue;
            OfflinePlayer open = ((PlayerInventoryView.ViewContainer) viewer.openContainer).getView().offline;
            if (open != null && open.file.equals(file) && open.isOffline()) return open;
        }
        NBTTagCompound data = readData(file);
        return data == null ? null : new OfflinePlayer(server, profile, file, data);
    }

    public static boolean exists(MinecraftServer server, String name) {
        GameProfile profile = server.getPlayerProfileCache().getGameProfileForUsername(name);
        return profile != null && readData(getFile(server, profile)) != null;
    }

    @Nullable
    private static NBTTagCompound readData(File file) {
        if (!file.isFile()) return null;
        try (InputStream in = new FileInputStream(file)) {
            return DATA_FIXER.process(FixTypes.PLAYER, CompressedStreamTools.readCompressed(in));
        }
        catch (IOException e) {
            return null;
        }
    }

    private static File getFile(MinecraftServer server, GameProfile profile) {
        String uuid = (CarpetSettings.useOfflineUUIDForPlayerData ?
                EntityPlayer.getOfflineUUID(profile.getName()) : profile.getId()).toString();
        return new File(server.getWorld(0).getSaveHandler().getWorldDirectory(), "playerdata/" + uuid + ".dat");
    }

    public String getName() {
        return profile.getName();
    }

    public boolean isOffline() {
        return server.getPlayerList().getPlayerByUUID(profile.getId()) == null
                && server.getPlayerList().getPlayerByUsername(profile.getName()) == null;
    }

    /** Only replaces the inventories: the rest of the file (position, levels, the horse they logged out on) stays as it was. */
    public void save() {
        data.setTag("Inventory", inventory.writeToNBT(new NBTTagList()));
        data.setTag("EnderItems", enderChest.saveInventoryToNBT());
        data.setInteger("DataVersion", 1343); // readData ran the data fixer
        File tmp = new File(file.getPath() + ".tmp");
        try {
            CompressedStreamTools.writeCompressed(data, new FileOutputStream(tmp));
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        catch (IOException e) {
            CarpetSettings.LOG.error("Failed to save the inventory of {}", getName(), e);
        }
    }
}
