package github.rensir.ironstaff.client;

import github.rensir.ironstaff.StaffExpansion;
import github.rensir.ironstaff.StaffMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class StaffScreen extends AbstractContainerScreen<StaffMenu> {
    private static final ResourceLocation TEXTURE = StaffExpansion.location("textures/gui/wand.png");
    private static final ResourceLocation SCROLL_HINT = StaffExpansion.location("textures/gui/scroll_slot.png");

    public StaffScreen(StaffMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelX = 9;
        inventoryLabelY = 72;
    }

    @Override protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        graphics.fill(leftPos + 55, topPos + 16, leftPos + 122, topPos + 70, 0xffc6c6c6);
        graphics.fill(leftPos + 60, topPos + 70, leftPos + 122, topPos + 82, 0xffc6c6c6);
        graphics.blit(TEXTURE, leftPos + 79, topPos + 34, 7, 83, 18, 18);
        if (!menu.getSlot(0).hasItem()) {
            graphics.flush();
            boolean wasBlending = org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_BLEND);
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
            graphics.blit(SCROLL_HINT, leftPos + 80, topPos + 35, 0, 0, 16, 16, 16, 16);
            graphics.flush();
            if (!wasBlending) com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        String label = font.plainSubstrByWidth(title.getString(), 110);
        graphics.drawString(font, label, (imageWidth - font.width(label)) / 2, 5, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (mouseX >= leftPos + 31 && mouseX < leftPos + 146 && mouseY >= topPos + 4 && mouseY < topPos + 16
                && font.width(title) > 110) {
            graphics.renderTooltip(font, title, mouseX, mouseY);
        }
    }
}
