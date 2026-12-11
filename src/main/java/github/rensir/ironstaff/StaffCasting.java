package github.rensir.ironstaff;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class StaffCasting {
    private StaffCasting() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        var staff = event.getItemStack();
        if (!StaffStorage.isStaff(staff) || StaffStorage.getScroll(staff).isEmpty()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
        if (event.getLevel().isClientSide()) {
            return;
        }
        var player = event.getEntity();
        if (MagicData.getPlayerMagicData(player).isCasting()) {
            return;
        }
        SpellData data = StaffStorage.getSpell(staff);
        if (data.equals(SpellData.EMPTY)) {
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        var slot = event.getHand() == InteractionHand.MAIN_HAND ? SpellSelectionManager.MAINHAND : SpellSelectionManager.OFFHAND;
        boolean started = data.getSpell().attemptInitiateCast(staff, data.getSpell().getLevelFor(data.getLevel(), player),
                event.getLevel(), player, CastSource.SPELLBOOK, true, slot);
        event.setCancellationResult(started ? InteractionResult.CONSUME : InteractionResult.FAIL);
    }
}
