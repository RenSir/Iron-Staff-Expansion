package github.rensir.ironstaff;

import io.redspace.ironsspellbooks.api.item.IScroll;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.item.weapons.StaffItem;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public final class StaffStorage {
    private static final String KEY = "iron_staff_expansion:scroll";

    private StaffStorage() {}

    public static boolean isStaff(ItemStack stack) {
        return stack.getItem() instanceof StaffItem;
    }

    public static boolean isScroll(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof IScroll;
    }

    public static ItemStack getScroll(ItemStack staff) {
        if (!staff.hasTag() || !staff.getTag().contains(KEY, Tag.TAG_COMPOUND)) {
            return ItemStack.EMPTY;
        }
        return ItemStack.of(staff.getTag().getCompound(KEY));
    }

    public static void setScroll(ItemStack staff, ItemStack scroll) {
        if (scroll.isEmpty()) {
            staff.removeTagKey(KEY);
        } else if (isScroll(scroll)) {
            staff.getOrCreateTag().put(KEY, scroll.copyWithCount(1).save(new net.minecraft.nbt.CompoundTag()));
        } else {
            throw new IllegalArgumentException("Only spell scrolls belong in a staff");
        }
    }

    public static SpellData getSpell(ItemStack staff) {
        ItemStack scroll = getScroll(staff);
        if (!isScroll(scroll)) {
            return SpellData.EMPTY;
        }
        ISpellContainer container = ISpellContainer.get(scroll);
        return container == null || container.getMaxSpellCount() == 0 ? SpellData.EMPTY : container.getSpellAtIndex(0);
    }
}
