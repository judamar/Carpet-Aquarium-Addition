package carpet.helpers;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IInteractionObject;

import javax.annotation.Nullable;
import java.util.function.BooleanSupplier;

// AqCM - chest GUI on the real inventory or ender chest of a player, for /view. Nothing is copied, so nothing can get out of date
public class PlayerInventoryView extends InventoryBasic implements IInteractionObject {
    private static final ItemStack UNUSED = new ItemStack(Blocks.STAINED_GLASS_PANE, 1, 7).setStackDisplayName("Unused slot");

    /** Set if the player is offline: their file is saved after every change. */
    @Nullable public final OfflinePlayer offline;
    private final IInventory target;
    private final BooleanSupplier usable;
    private boolean changed;

    public PlayerInventoryView(String title, IInventory target, @Nullable OfflinePlayer offline, BooleanSupplier usable) {
        super(title, true, target instanceof InventoryPlayer ? 45 : target.getSizeInventory());
        this.target = target;
        this.offline = offline;
        this.usable = usable;
    }

    /** GUI slot to inventory slot. For a player inventory: armor, offhand, 4 unused slots (-1), main inventory, hotbar. */
    private int targetSlot(int index) {
        if (!(target instanceof InventoryPlayer)) return index;
        return index < 4 ? index + 36 : index == 4 ? 40 : index < 9 ? -1 : index < 36 ? index : index - 36;
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        int slot = targetSlot(index);
        return slot < 0 ? UNUSED : target.getStackInSlot(slot);
    }

    @Override
    public ItemStack decrStackSize(int index, int count) {
        int slot = targetSlot(index);
        return slot < 0 ? ItemStack.EMPTY : target.decrStackSize(slot, count);
    }

    @Override
    public ItemStack removeStackFromSlot(int index) {
        int slot = targetSlot(index);
        return slot < 0 ? ItemStack.EMPTY : target.removeStackFromSlot(slot);
    }

    @Override
    public void setInventorySlotContents(int index, ItemStack stack) {
        int slot = targetSlot(index);
        if (slot >= 0) target.setInventorySlotContents(slot, stack);
    }

    @Override
    public void markDirty() {
        target.markDirty();
        changed = true;
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer viewer) {
        return usable.getAsBoolean();
    }

    @Override
    public String getGuiID() {
        return "minecraft:container";
    }

    @Override
    public Container createContainer(InventoryPlayer viewerInventory, EntityPlayer viewer) {
        return new ViewContainer(viewerInventory, viewer);
    }

    public class ViewContainer extends ContainerChest {
        private ViewContainer(InventoryPlayer viewerInventory, EntityPlayer viewer) {
            super(viewerInventory, PlayerInventoryView.this, viewer);
            for (int i = 0; i < getSizeInventory(); i++) {
                if (targetSlot(i) >= 0) continue;
                Slot blocked = new Slot(PlayerInventoryView.this, i, 0, 0) {
                    @Override
                    public boolean isItemValid(ItemStack stack) {
                        return false;
                    }

                    @Override
                    public boolean canTakeStack(EntityPlayer player) {
                        return false;
                    }
                };
                blocked.slotNumber = i;
                inventorySlots.set(i, blocked);
            }
        }

        public PlayerInventoryView getView() {
            return PlayerInventoryView.this;
        }

        @Override
        public ItemStack slotClick(int slotId, int dragType, ClickType type, EntityPlayer viewer) {
            // the GUI only closes on the next tick of the viewer, a click can still arrive before that
            if (!canInteractWith(viewer)) return ItemStack.EMPTY;
            try {
                return super.slotClick(slotId, dragType, type, viewer);
            } finally {
                if (changed && offline != null) offline.save();
                changed = false;
            }
        }
    }
}
