package github.rensir.ironstaff;

import io.redspace.ironsspellbooks.api.spells.SpellData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.function.Function;

public final class HeldSpellSelection {
    private HeldSpellSelection() {}

    public record Selection(InteractionHand hand, SpellData spell, ItemStack focus) {
        public boolean isIron() { return !spell.equals(SpellData.EMPTY); }
    }

    public static Selection choose(ItemStack main, ItemStack off, Function<InteractionHand, ItemStack> focusLookup) {
        for (var hand : InteractionHand.values()) {
            ItemStack stack = hand == InteractionHand.MAIN_HAND ? main : off;
            if (StaffStorage.isStaff(stack)) {
                SpellData spell = StaffStorage.getSpell(stack);
                if (!spell.equals(SpellData.EMPTY)) return new Selection(hand, spell, ItemStack.EMPTY);
            }
            ItemStack focus = focusLookup.apply(hand);
            if (!focus.isEmpty()) return new Selection(hand, SpellData.EMPTY, focus);
        }
        return null;
    }
}
