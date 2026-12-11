package github.rensir.ironstaff.client;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

final class GoetyFocusCompat {
    private static boolean initialized;
    private static Method onHand;
    private static Method nativeFocus;
    private static ForgeConfigSpec.ConfigValue<?> show;
    private static ForgeConfigSpec.ConfigValue<?> offsetX;
    private static ForgeConfigSpec.ConfigValue<?> offsetY;

    private GoetyFocusCompat() {}

    private static void initialize() {
        if (initialized) return;
        initialized = true;
        if (!ModList.get().isLoaded("goety")) return;
        try {
            Class<?> util = Class.forName("com.Polarice3.Goety.utils.WandUtil");
            Class<?> config = Class.forName("com.Polarice3.Goety.config.MainConfig");
            nativeFocus = util.getMethod("findFocus", LivingEntity.class);
            show = (ForgeConfigSpec.ConfigValue<?>) config.getField("FocusGuiShow").get(null);
            offsetX = (ForgeConfigSpec.ConfigValue<?>) config.getField("FocusGuiHorizontal").get(null);
            offsetY = (ForgeConfigSpec.ConfigValue<?>) config.getField("FocusGuiVertical").get(null);
            onHand = util.getMethod("findFocusOnHand", LivingEntity.class, InteractionHand.class);
        } catch (ReflectiveOperationException | LinkageError exception) {
            disable(exception);
        }
    }

    private static void disable(Throwable exception) {
        onHand = null;
        nativeFocus = null;
        LogUtils.getLogger().warn("Goety held-focus HUD compatibility is unavailable", exception);
    }

    static ItemStack focus(LivingEntity player, InteractionHand hand) {
        initialize();
        if (onHand == null) return ItemStack.EMPTY;
        try {
            return (ItemStack) onHand.invoke(null, player, hand);
        } catch (ReflectiveOperationException exception) {
            disable(exception);
            return ItemStack.EMPTY;
        }
    }

    static ItemStack nativeFocus(LivingEntity player) {
        if (nativeFocus == null) return ItemStack.EMPTY;
        try {
            return (ItemStack) nativeFocus.invoke(null, player);
        } catch (ReflectiveOperationException exception) {
            disable(exception);
            return ItemStack.EMPTY;
        }
    }

    static void renderFallback(GuiGraphics graphics, ItemStack focus, int width, int height) {
        var minecraft = Minecraft.getInstance();
        if (show == null || !Boolean.TRUE.equals(show.get()) || (minecraft.screen != null
                && minecraft.screen.getClass().getName().equals("com.Polarice3.Goety.client.gui.screen.inventory.FocusRadialMenuScreen"))) return;
        int x = (width - 16) / 2 + ((Number) offsetX.get()).intValue();
        int y = height - 52 + ((Number) offsetY.get()).intValue();
        graphics.renderFakeItem(focus, x, y);
        graphics.renderItemDecorations(minecraft.font, focus, x, y);
    }
}
