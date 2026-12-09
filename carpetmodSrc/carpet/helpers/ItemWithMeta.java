package carpet.helpers;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ItemWithMeta {
    //AqCM chat colors by dye metadata, as Messenger codes
    public static final String DYE_STYLES = "wdmcylmfgqptnerf";
    // readable chat colors (no black or dark blue) and their codes
    private static final String STYLES = "wymrcltfgdpnqe";
    private static final int[] RGB = {0xFFFFFF, 0xFFFF55, 0xFF55FF, 0xFF5555, 0x55FFFF, 0x55FF55, 0x5555FF,
            0x555555, 0xAAAAAA, 0xFFAA00, 0xAA00AA, 0xAA0000, 0x00AAAA, 0x00AA00};
    // code + registry name fragments; the first match wins
    private static final String[] NAME_COLORS = {
            "m potion experience_bottle chorus", "y gold glowstone blaze nether_star totem wheat bread hay",
            "c diamond prismarine_crystals snowball ice elytra", "l emerald slime experience",
            "r redstone apple beef melon tnt repeater comparator", "n spider nether_wart netherbrick beetroot porkchop mutton",
            "q ender prismarine lead", "p shulker dragon", "d stick wooden bow carrot pumpkin magma brick boat door sign",
            "f gunpowder coal flint charcoal skull", "g iron stone string chainmail bucket minecart rail shears anvil compass",
            "t lapis water", "e seeds cactus", "y potato egg honey cake cookie clock", "d leather rabbit fish book",
            "r lava", "w sugar bone paper feather quartz ghast glass milk", "n rotten_flesh meat"
    };

    public final Item item;
    public final int metadata;

    private final PotionType potion; //AqCM potion type lives in NBT

    public ItemWithMeta(ItemStack stack) {
        this.item = stack.getItem();
        this.metadata = item.getHasSubtypes() ? stack.getMetadata() : 0;
        this.potion = PotionUtils.getPotionFromItem(stack);
    }

    public String getStyle(World world) {
        // dyes and banners count colors the opposite way to beds
        if (item == Items.DYE || item == Items.BANNER) {
            return String.valueOf(DYE_STYLES.charAt(EnumDyeColor.byDyeDamage(metadata).getMetadata()));
        }
        if (item == Items.BED) {
            return String.valueOf(DYE_STYLES.charAt(EnumDyeColor.byMetadata(metadata).getMetadata()));
        }
        Block block = Block.getBlockFromItem(item);
        if (block != Blocks.AIR) {
            IBlockState state;
            try {
                state = block.getStateFromMeta(item.getMetadata(metadata));
            } catch (IllegalArgumentException e) {
                state = block.getDefaultState(); // pistons report an invalid item meta
            }
            int rgb = state.getMapColor(world, BlockPos.ORIGIN).colorValue;
            if (rgb != 0) return nearestStyle(rgb);
        }
        String id = Item.REGISTRY.getNameForObject(item).getPath();
        for (String entry : NAME_COLORS) {
            String[] words = entry.split(" ");
            for (int i = 1; i < words.length; i++) {
                if (id.contains(words[i])) return words[0];
            }
        }
        return "w";
    }

    private static String nearestStyle(int rgb) {
        int best = 0, bestDistance = Integer.MAX_VALUE;
        for (int i = 0; i < RGB.length; i++) {
            int r = (rgb >> 16) - (RGB[i] >> 16), g = (rgb >> 8 & 255) - (RGB[i] >> 8 & 255), b = (rgb & 255) - (RGB[i] & 255);
            int distance = r * r + g * g + b * b;
            if (distance < bestDistance) {
                best = i;
                bestDistance = distance;
            }
        }
        return String.valueOf(STYLES.charAt(best));
    }

    public String getDisplayName() {
        String name = PotionUtils.addPotionToItemStack(new ItemStack(item, 1, metadata), potion).getDisplayName();
        // level II and extended potions share the vanilla name
        String id = PotionType.REGISTRY.getNameForObject(potion).getPath();
        return id.startsWith("strong_") ? name + " II" : id.startsWith("long_") ? name + " (long)" : name;
    }

    @Override
    public int hashCode() {
        return ((item.hashCode() << 4) | metadata) * 31 + potion.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        return obj != null && obj.getClass() == ItemWithMeta.class
                && ((ItemWithMeta) obj).item == this.item
                && ((ItemWithMeta) obj).metadata == this.metadata
                && ((ItemWithMeta) obj).potion == this.potion;
    }
}
