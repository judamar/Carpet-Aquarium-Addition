package carpet.logging.logHelpers;

import carpet.carpetclient.CarpetClientMessageHandler;
import carpet.carpetclient.CarpetClientServer;
import carpet.logging.LoggerRegistry;
import carpet.utils.Messenger;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

//AqCM springs (liquid pockets) that world generation really placed. The height range and liquid
// filter come from angarn's springPlacer logger. Carpet Client draws a box on each one.
public class LiquidPocketHelper {
    private static final LiquidPocketHelper INSTANCE = new LiquidPocketHelper();
    private static final Pattern RANGE = Pattern.compile("(\\d+)-(\\d+)");

    private LiquidPocketHelper() {
    }

    public static LiquidPocketHelper getInstance() {
        return INSTANCE;
    }

    /** Option syntax: [water|lava|all][:minY-maxY] or minY-maxY. An empty option logs everything. */
    public static boolean isValidOption(String option) {
        if (option == null) return false;
        for (String part : option.toLowerCase(Locale.ROOT).split(":", -1)) {
            if (!part.isEmpty() && !part.equals("water") && !part.equals("lava") && !part.equals("all") && !RANGE.matcher(part).matches()) return false;
        }
        return true;
    }

    private static boolean matches(String option, boolean lava, int y) {
        if (option == null) return true;
        for (String part : option.toLowerCase(Locale.ROOT).split(":")) {
            if (part.equals("water") && lava) return false;
            if (part.equals("lava") && !lava) return false;
            Matcher m = RANGE.matcher(part);
            if (m.matches() && (y < Integer.parseInt(m.group(1)) || y > Integer.parseInt(m.group(2)))) return false;
        }
        return true;
    }

    /** Called where a spring replaced a block. Population can run on another thread, so hop to the main one. */
    public void onLiquidPocketPlacement(World world, BlockPos pos, Block liquid) {
        if (!LoggerRegistry.__liquidPocket) return;
        MinecraftServer server = world.getMinecraftServer();
        if (server == null) return;
        BlockPos fixed = pos.toImmutable();
        boolean lava = liquid.getDefaultState().getMaterial() == Material.LAVA;
        int dimension = world.provider.getDimensionType().getId();
        if (server.isCallingFromMinecraftThread()) log(dimension, fixed, lava);
        else server.addScheduledTask(() -> log(dimension, fixed, lava));
    }

    private void log(int dimension, BlockPos pos, boolean lava) {
        LoggerRegistry.getLogger("liquidPocket").logNoCommand((option, player) -> {
            if (!matches(option, lava, pos.getY())) return null;
            if (player instanceof EntityPlayerMP && CarpetClientServer.isPlayerRegistered((EntityPlayerMP) player)) {
                NBTTagCompound data = new NBTTagCompound();
                data.setInteger("dimension", dimension);
                data.setInteger("x", pos.getX());
                data.setInteger("y", pos.getY());
                data.setInteger("z", pos.getZ());
                data.setBoolean("lava", lava);
                CarpetClientMessageHandler.sendLiquidPockets((EntityPlayerMP) player, data);
            }
            return new ITextComponent[] {Messenger.m(null, "w Spring of ", lava ? "d lava" : "c water", "w  at ", Messenger.tp("wb", pos),
                    dimension == 0 ? "w " : "g  (dim " + dimension + ")")};
        });
    }
}
