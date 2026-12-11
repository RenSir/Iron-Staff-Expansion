package github.rensir.ironstaff;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.config.ServerConfigs;
import net.minecraft.world.entity.player.Player;

public final class StaffRepeatChecks {
    private StaffRepeatChecks() {}

    public static boolean ready(Player player, AbstractSpell spell, int level, float mana,
                                boolean onCooldown, boolean hasRecast) {
        if (spell.requiresLearning() && !spell.isLearned(player)) return false;
        if (onCooldown && !(player.isCreative() && !ServerConfigs.CREATIVE_COOLDOWN.get())) return false;
        return hasRecast || mana >= spell.getManaCost(level)
                || (player.isCreative() && !ServerConfigs.CREATIVE_MANA_COST.get());
    }
}
