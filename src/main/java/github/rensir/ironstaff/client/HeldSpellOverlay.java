package github.rensir.ironstaff.client;

import github.rensir.ironstaff.HeldSpellSelection;
import io.redspace.ironsspellbooks.gui.overlays.SpellBarOverlay;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import com.mojang.blaze3d.systems.RenderSystem;

public final class HeldSpellOverlay {
    private static LocalPlayer lastPlayer;
    private static int lastTick = Integer.MIN_VALUE;
    private static HeldSpellSelection.Selection selected;
    private static int manaBarY;

    private HeldSpellOverlay() {}

    private static HeldSpellSelection.Selection selection() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            lastPlayer = null;
            selected = null;
            return null;
        }
        if (player != lastPlayer || player.tickCount != lastTick) {
            lastPlayer = player;
            lastTick = player.tickCount;
            selected = HeldSpellSelection.choose(player.getMainHandItem(), player.getOffhandItem(),
                    hand -> GoetyFocusCompat.focus(player, hand));
        }
        return selected;
    }

    private static boolean visible() {
        var minecraft = Minecraft.getInstance();
        return minecraft.player != null && !minecraft.options.hideGui && !minecraft.player.isSpectator();
    }

    public static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        if (!visible()) return;
        var chosen = selection();
        if (chosen == null || !chosen.isIron()) return;
        int x = width / 2 - 11;
        int y = Math.max(0, manaBarY - 22 - 2);
        var spell = chosen.spell().getSpell();
        graphics.flush();
        boolean wasBlending = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1, 1, 1, 1);
        graphics.blit(SpellBarOverlay.TEXTURE, x, y, 66, 84, 22, 22);
        graphics.blit(spell.getSpellIconResource(), x + 3, y + 3, 0, 0, 16, 16, 16, 16);
        float cooldown = Mth.clamp(ClientMagicData.getCooldownPercent(spell), 0, 1);
        if (cooldown > 0) {
            int pixels = Math.min(16, Mth.ceil(16 * cooldown));
            graphics.blit(SpellBarOverlay.TEXTURE, x + 3, y + 19 - pixels, 47, 87, 16, pixels);
        }
        graphics.blit(SpellBarOverlay.TEXTURE, x, y, 0, 84, 22, 22);
        graphics.flush();
        if (!wasBlending) RenderSystem.disableBlend();
    }

    public static void captureManaPosition(RenderGuiOverlayEvent.Pre event) {
        if (!visible() || !event.getOverlay().id().toString().equals("irons_spellbooks:mana_overlay")) return;
        var gui = (ForgeGui) Minecraft.getInstance().gui;
        manaBarY = NativeManaBarPosition.read(gui, event.getWindow().getGuiScaledHeight());
    }

    public static void afterOverlay(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().toString().equals("irons_spellbooks:mana_overlay")) return;
        render((ForgeGui) Minecraft.getInstance().gui, event.getGuiGraphics(), event.getPartialTick(),
                event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight());
    }

    public static void beforeOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!visible() || !event.getOverlay().id().toString().equals("goety:current_focus_hud")) return;
        var chosen = selection();
        if (chosen == null) return;
        if (chosen.isIron()) {
            event.setCanceled(true);
        } else if (!ItemStack.isSameItemSameTags(chosen.focus(), GoetyFocusCompat.nativeFocus(Minecraft.getInstance().player))) {
            event.setCanceled(true);
            GoetyFocusCompat.renderFallback(event.getGuiGraphics(), chosen.focus(), event.getWindow().getGuiScaledWidth(),
                    event.getWindow().getGuiScaledHeight());
        }
    }
}
