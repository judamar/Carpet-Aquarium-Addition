package carpet.helpers;

import carpet.CarpetSettings;
import carpet.carpetclient.CarpetClientMessageHandler;
import carpet.utils.Messenger;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.Vec3d;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

//AqCM live entity values for /etrack, drawn above the entity by carpet client
public class EntityTracker
{
    public static final List<String> FIELDS = Arrays.asList("motion", "speed", "accel", "health", "pos");
    public static final int LIMIT = 16;

    // player UUID -> tracked entity UUID -> state
    private static final Map<UUID, LinkedHashMap<UUID, Tracked>> players = new HashMap<>();

    private static class Tracked
    {
        List<String> fields;
        Vec3d prevMotion;
        Vec3d prevPos;
        Vec3d accel = Vec3d.ZERO;
        double speed;
        int lastTicksExisted = -1;
    }

    /** @return false if the player already tracks the maximum number of entities */
    public static boolean track(EntityPlayerMP player, Entity entity, List<String> fields)
    {
        LinkedHashMap<UUID, Tracked> map = players.computeIfAbsent(player.getUniqueID(), k -> new LinkedHashMap<>());
        Tracked t = map.get(entity.getUniqueID());
        if (t == null)
        {
            if (map.size() >= LIMIT) return false;
            t = new Tracked();
            t.prevMotion = new Vec3d(entity.motionX, entity.motionY, entity.motionZ);
            t.prevPos = new Vec3d(entity.prevPosX, entity.prevPosY, entity.prevPosZ);
            map.put(entity.getUniqueID(), t);
        }
        t.fields = fields;
        return true;
    }

    /** Stops tracking one entity, or all of them if entity is null */
    public static void stop(EntityPlayerMP player, UUID entity)
    {
        LinkedHashMap<UUID, Tracked> map = players.get(player.getUniqueID());
        if (map != null && entity != null) map.remove(entity);
        if (map == null || entity == null || map.isEmpty())
        {
            players.remove(player.getUniqueID());
            send(player, new NBTTagList());
        }
    }

    public static void playerDisconnected(EntityPlayerMP player)
    {
        players.remove(player.getUniqueID());
    }

    public static void tick(MinecraftServer server)
    {
        Iterator<Map.Entry<UUID, LinkedHashMap<UUID, Tracked>>> it = players.entrySet().iterator();
        while (it.hasNext())
        {
            Map.Entry<UUID, LinkedHashMap<UUID, Tracked>> entry = it.next();
            EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(entry.getKey());
            if (player == null)
            {
                it.remove();
                continue;
            }
            NBTTagList labels = new NBTTagList();
            if (CarpetSettings.commandEtrack)
            {
                Iterator<Map.Entry<UUID, Tracked>> entities = entry.getValue().entrySet().iterator();
                while (entities.hasNext())
                {
                    Map.Entry<UUID, Tracked> tracked = entities.next();
                    Entity entity = server.getEntityFromUuid(tracked.getKey());
                    if (entity == null || entity.isDead)
                    {
                        entities.remove();
                        Messenger.m(player, "gi etrack: " + tracked.getKey() + " is dead or unloaded, stopped tracking it");
                        continue;
                    }
                    labels.appendTag(label(entity, tracked.getValue()));
                }
            }
            else
            {
                entry.getValue().clear(); // rule turned off, don't leave frozen labels on the client
            }
            send(player, labels);
            if (entry.getValue().isEmpty()) it.remove();
        }
    }

    private static void send(EntityPlayerMP player, NBTTagList labels)
    {
        NBTTagCompound data = new NBTTagCompound();
        data.setTag("labels", labels);
        CarpetClientMessageHandler.sendEntityLabels(player, data);
    }

    private static NBTTagCompound label(Entity entity, Tracked t)
    {
        Vec3d motion = new Vec3d(entity.motionX, entity.motionY, entity.motionZ);
        // only on a new entity tick, so values hold while frozen. Own previous position, because
        // entity.prevPos already equals pos for real players when the server tick starts.
        if (entity.ticksExisted != t.lastTicksExisted)
        {
            Vec3d pos = entity.getPositionVector();
            t.speed = pos.distanceTo(t.prevPos) * 20;
            t.accel = motion.subtract(t.prevMotion);
            t.prevPos = pos;
            t.prevMotion = motion;
            t.lastTicksExisted = entity.ticksExisted;
        }

        NBTTagList lines = new NBTTagList();
        for (String field : t.fields)
        {
            String line = null;
            switch (field)
            {
                case "motion": line = vec(motion); break;
                case "speed": line = String.format(Locale.ROOT, "%.3f", t.speed); break;
                case "accel": line = vec(t.accel); break;
                case "pos": line = vec(entity.getPositionVector()); break;
                case "health":
                    if (entity instanceof EntityLivingBase)
                    {
                        EntityLivingBase living = (EntityLivingBase) entity;
                        line = String.format(Locale.ROOT, "%.3f/%.3f", living.getHealth(), living.getMaxHealth());
                    }
                    break;
            }
            if (line != null) lines.appendTag(new NBTTagString(field + ": " + line));
        }

        NBTTagCompound label = new NBTTagCompound();
        label.setInteger("id", entity.getEntityId());
        label.setTag("lines", lines);
        return label;
    }

    private static String vec(Vec3d v)
    {
        return String.format(Locale.ROOT, "%.3f %.3f %.3f", v.x, v.y, v.z);
    }
}
