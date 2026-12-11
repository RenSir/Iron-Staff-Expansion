package github.rensir.ironstaff.client;

import github.rensir.ironstaff.HeldSpellSelection;
import github.rensir.ironstaff.StaffRepeatChecks;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import io.redspace.ironsspellbooks.player.ClientSpellCastHelper;
import net.minecraft.client.Minecraft;

final class HeldStaffRepeater {
    private static int nextAttempt;

    private HeldStaffRepeater() {}

    static void tick() {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || minecraft.gameMode == null || minecraft.screen != null || minecraft.isPaused()
                || !player.isAlive() || player.isSpectator() || !minecraft.options.keyUse.isDown()) {
            nextAttempt = 0;
            return;
        }
        if (!ClientSpellCastHelper.shouldSuppressRightClicks() || player.isUsingItem() || ClientMagicData.isCasting()
                || player.tickCount < nextAttempt) return;
        var chosen = HeldSpellSelection.choose(player.getMainHandItem(), player.getOffhandItem(),
                hand -> GoetyFocusCompat.focus(player, hand));
        if (chosen == null || !chosen.isIron()) return;
        var data = chosen.spell();
        var spell = data.getSpell();
        int level = spell.getLevelFor(data.getLevel(), player);
        if (!StaffRepeatChecks.ready(player, spell, level, ClientMagicData.getPlayerMana(),
                ClientMagicData.getCooldowns().isOnCooldown(spell),
                ClientMagicData.getRecasts().hasRecastForSpell(spell.getSpellId()))) return;
        nextAttempt = player.tickCount + 1;
        minecraft.gameMode.useItem(player, chosen.hand());
    }
}
