package carpet.helpers;

import carpet.CarpetSettings;
import carpet.utils.Messenger;
import net.minecraft.block.BlockPortal;
import net.minecraft.command.server.CommandSummon;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.village.VillageSiege;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

//AqCM
public class SpawnLog
{
    // Class literals survive reobfuscation, method names would not. Entity covers dimension changes.
    private static final Map<String, String> SOURCES = new LinkedHashMap<>();
    static
    {
        SOURCES.put(WorldEntitySpawner.class.getName(), "natural");
        SOURCES.put(MobSpawnerBaseLogic.class.getName(), "spawner");
        SOURCES.put(EntityZombie.class.getName(), "zombie(reinforcement/conversion)");
        SOURCES.put(VillageSiege.class.getName(), "siege");
        SOURCES.put(BlockPortal.class.getName(), "portal");
        SOURCES.put(EntitySlime.class.getName(), "slime-split");
        SOURCES.put(ItemMonsterPlacer.class.getName(), "spawn-egg");
        SOURCES.put(CommandSummon.class.getName(), "summon");
        SOURCES.put(Entity.class.getName(), "dimension-change");
    }

    // shortcut: summary stops adding new positions here (the file keeps everything), raise if a farm needs more
    private static final int MAX_KEYS = 10000;
    private static final int SHOWN = 20;

    private static PrintWriter out;
    private static File file;
    private static String mobFilter;
    private static BlockPos min, max;
    private static int dimension;
    private static int total;
    private static final Map<String, Integer> counts = new HashMap<>();
    private static final Map<String, BlockPos> positions = new HashMap<>();

    public static boolean isActive() { return out != null; }

    /** box is null (whole server) or two corners in the given dimension; mob is null for any mob. */
    public static String start(File worldDir, String mob, BlockPos a, BlockPos b, int dim) throws IOException
    {
        file = new File(worldDir, "spawnlog-" + new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date()) + ".txt");
        out = new PrintWriter(new FileWriter(file, true), true);
        mobFilter = mob;
        min = a == null ? null : new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        max = a == null ? null : new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        dimension = dim;
        total = 0;
        counts.clear();
        positions.clear();
        out.println("# mob=" + (mob == null ? "any" : mob) + " box=" + (min == null ? "all" : "dim " + dim + " " + coords(min) + " to " + coords(max)));
        out.println("# time gametick dim mob x y z source");
        return file.getName();
    }

    public static void stop()
    {
        if (out == null) return;
        out.println("# total " + total);
        out.close();
        out = null;
    }

    public static void log(World world, Entity entity)
    {
        if (out == null || !CarpetSettings.commandSpawnlog || !(entity instanceof EntityLiving)) return;
        ResourceLocation id = EntityList.getKey(entity);
        if (id == null || (mobFilter != null && !mobFilter.equals(id.toString()))) return;
        String mob = id.getPath();
        int dim = world.provider.getDimensionType().getId();
        BlockPos pos = new BlockPos(entity);
        if (min != null && (dim != dimension
                || pos.getX() < min.getX() || pos.getX() > max.getX()
                || pos.getY() < min.getY() || pos.getY() > max.getY()
                || pos.getZ() < min.getZ() || pos.getZ() > max.getZ())) return;

        // the chicken of a chicken jockey is created by EntityZombie too
        String source = source();
        if (entity instanceof EntityChicken && source.startsWith("zombie")) source = "chicken-jockey";
        out.println(new SimpleDateFormat("HH:mm:ss").format(new Date()) + " " + world.getTotalWorldTime() + " " + dim
                + " " + mob + " " + coords(pos) + " " + source);
        total++;
        String key = mob + " " + dim + " " + coords(pos) + " " + source;
        if (counts.containsKey(key) || counts.size() < MAX_KEYS)
        {
            counts.merge(key, 1, Integer::sum);
            positions.put(key, pos);
        }
    }

    private static String source()
    {
        for (StackTraceElement frame : new Throwable().getStackTrace())
        {
            String source = SOURCES.get(frame.getClassName());
            if (source != null) return source;
        }
        return "other";
    }

    private static String coords(BlockPos pos) { return pos.getX() + " " + pos.getY() + " " + pos.getZ(); }

    public static List<ITextComponent> report()
    {
        List<ITextComponent> report = new ArrayList<>();
        report.add(Messenger.s(null, total + " spawns, " + (out == null ? "stopped" : "recording") + ", file: " + file.getName()));
        List<Map.Entry<String, Integer>> sorted = new ArrayList<>(counts.entrySet());
        sorted.sort(Map.Entry.<String, Integer>comparingByValue().reversed());
        for (Map.Entry<String, Integer> entry : sorted.subList(0, Math.min(SHOWN, sorted.size())))
        {
            String[] key = entry.getKey().split(" ");
            report.add(Messenger.m(null, "w " + key[0] + " ", Messenger.tp("wb", positions.get(entry.getKey())),
                    "w  x" + entry.getValue() + " " + key[5] + (key[1].equals("0") ? "" : " (dim " + key[1] + ")")));
        }
        if (sorted.size() > SHOWN) report.add(Messenger.s(null, "... " + (sorted.size() - SHOWN) + " more positions in the file"));
        return report;
    }

    public static boolean hasSession() { return file != null; }
}
