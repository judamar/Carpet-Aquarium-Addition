package carpet.helpers;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;

public class ItemWithMeta {
    public final Item item;
    public final int metadata;

    private final PotionType potion; //AqCM potion type lives in NBT

    public ItemWithMeta(ItemStack stack) {
        this.item = stack.getItem();
        this.metadata = item.getHasSubtypes() ? stack.getMetadata() : 0;
        this.potion = PotionUtils.getPotionFromItem(stack);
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
