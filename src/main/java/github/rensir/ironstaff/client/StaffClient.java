package github.rensir.ironstaff.client;

import github.rensir.ironstaff.StaffExpansion;
import github.rensir.ironstaff.StaffNetwork;
import github.rensir.ironstaff.StaffStorage;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.util.TooltipsUtils;
import net.minecraft.ChatFormatting;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.TickEvent;

@Mod.EventBusSubscriber(modid = StaffExpansion.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class StaffClient {
    public static final KeyMapping OPEN = new KeyMapping("key.iron_staff_expansion.open", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, "key.categories.iron_staff_expansion");

    @SubscribeEvent public static void registerKeys(RegisterKeyMappingsEvent event) { event.register(OPEN); }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(StaffExpansion.STAFF_MENU.get(), StaffScreen::new));
    }

    @Mod.EventBusSubscriber(modid = StaffExpansion.ID, value = Dist.CLIENT)
    public static final class Events {
        @SubscribeEvent public static void repeat(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) HeldStaffRepeater.tick();
        }
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void manaPosition(RenderGuiOverlayEvent.Pre event) {
            HeldSpellOverlay.captureManaPosition(event);
        }
        @SubscribeEvent public static void afterOverlay(RenderGuiOverlayEvent.Post event) {
            HeldSpellOverlay.afterOverlay(event);
        }
        @SubscribeEvent public static void overlay(RenderGuiOverlayEvent.Pre event) {
            HeldSpellOverlay.beforeOverlay(event);
        }
        @SubscribeEvent public static void key(InputEvent.Key event) { openIfPressed(); }
        @SubscribeEvent public static void mouse(InputEvent.MouseButton.Post event) { openIfPressed(); }

        private static void openIfPressed() {
            var minecraft = Minecraft.getInstance();
            while (OPEN.consumeClick()) {
                if (minecraft.player == null || minecraft.screen != null) continue;
                var player = minecraft.player;
                if (StaffStorage.isStaff(player.getMainHandItem())) {
                    StaffNetwork.CHANNEL.sendToServer(new StaffNetwork.OpenStaff(InteractionHand.MAIN_HAND));
                } else if (StaffStorage.isStaff(player.getOffhandItem())) {
                    StaffNetwork.CHANNEL.sendToServer(new StaffNetwork.OpenStaff(InteractionHand.OFF_HAND));
                }
            }
        }

        @SubscribeEvent public static void tooltip(ItemTooltipEvent event) {
            if (!StaffStorage.isStaff(event.getItemStack())) return;
            var data = StaffStorage.getSpell(event.getItemStack());
            if (!data.equals(SpellData.EMPTY) && Minecraft.getInstance().player != null) {
                var lines = TooltipsUtils.formatActiveSpellTooltip(event.getItemStack(), data,
                        CastSource.SPELLBOOK, Minecraft.getInstance().player);
                lines.add(1, Component.translatable("tooltip.irons_spellbooks.imbued_tooltip").withStyle(ChatFormatting.GRAY));
                lines.set(2, Component.literal(" ").append(lines.get(2)));
                int index = event.getFlags().isAdvanced() ? TooltipsUtils.indexOfAdvancedText(event.getToolTip(), event.getItemStack()) : -1;
                event.getToolTip().addAll(index < 0 ? event.getToolTip().size() : index, lines);
            }
            event.getToolTip().add(Component.translatable("tooltip.iron_staff_expansion.open", OPEN.getTranslatedKeyMessage()));
        }
    }
}
