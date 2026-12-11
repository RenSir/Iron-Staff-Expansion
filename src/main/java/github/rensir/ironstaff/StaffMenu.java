package github.rensir.ironstaff;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class StaffMenu extends AbstractContainerMenu {
    private final Inventory inventory;
    private final int staffIndex;
    private final ItemStack staff;
    private final SimpleContainer scroll;

    public StaffMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readVarInt());
    }

    public StaffMenu(int id, Inventory inventory, int staffIndex) {
        super(StaffExpansion.STAFF_MENU.get(), id);
        if (staffIndex < 0 || (staffIndex > 8 && staffIndex != 40)) {
            throw new IllegalArgumentException("Invalid held staff index");
        }
        this.inventory = inventory;
        this.staffIndex = staffIndex;
        this.staff = inventory.getItem(staffIndex);
        this.scroll = new SimpleContainer(1) {
            @Override
            public void setChanged() {
                super.setChanged();
                if (!inventory.player.level().isClientSide && inventory.getItem(staffIndex) == staff) {
                    StaffStorage.setScroll(staff, getItem(0));
                    inventory.setChanged();
                }
            }
        };
        scroll.setItem(0, StaffStorage.getScroll(staff));
        addSlot(new Slot(scroll, 0, 80, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return StaffStorage.isScroll(stack); }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addInventorySlot(col + row * 9 + 9, 8 + col * 18, 84 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            addInventorySlot(col, 8 + col * 18, 142);
        }
    }

    private void addInventorySlot(int index, int x, int y) {
        boolean locked = index == staffIndex;
        addSlot(new Slot(inventory, index, x, y) {
            @Override public boolean mayPickup(Player player) { return !locked; }
            @Override public boolean mayPlace(ItemStack stack) { return !locked; }
        });
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().isClientSide || (player.isAlive() && !player.isSpectator()
                && inventory.getItem(staffIndex) == staff && StaffStorage.isStaff(staff)
                && (staffIndex == 40 || inventory.selected == staffIndex));
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (!stillValid(player) || (type == ClickType.SWAP && button == staffIndex)) {
            return;
        }
        if (slot >= 0 && slot < slots.size() && slots.get(slot).container == inventory
                && slots.get(slot).getContainerSlot() == staffIndex) {
            return;
        }
        super.clicked(slot, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack source = slot.getItem();
        ItemStack original = source.copy();
        boolean moved;
        if (index == 0) {
            moved = moveItemStackTo(source, 1, 37, true);
        } else if (StaffStorage.isScroll(source)) {
            moved = moveItemStackTo(source, 0, 1, false);
        } else if (index < 28) {
            moved = moveItemStackTo(source, 28, 37, false);
        } else {
            moved = moveItemStackTo(source, 1, 28, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (source.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, source);
        return original;
    }
}
