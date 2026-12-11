package github.rensir.ironstaff.client;

import com.mojang.logging.LogUtils;
import io.redspace.ironsspellbooks.config.ClientConfigs;
import io.redspace.ironsspellbooks.gui.overlays.ManaBarOverlay;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import java.lang.reflect.Method;

final class NativeManaBarPosition {
    private static final Method POSITION = resolve();
    private static boolean failed;

    private NativeManaBarPosition() {}

    private static Method resolve() {
        try {
            Method method = ManaBarOverlay.class.getDeclaredMethod("getBarY", ManaBarOverlay.Anchor.class, int.class, ForgeGui.class);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            LogUtils.getLogger().warn("Native mana HUD position is unavailable; using status bar height", exception);
            return null;
        }
    }

    static int read(ForgeGui gui, int height) {
        if (POSITION == null || failed) return height - Math.max(gui.leftHeight, gui.rightHeight);
        int rightHeight = gui.rightHeight;
        try {
            return (int) POSITION.invoke(null, ClientConfigs.MANA_BAR_ANCHOR.get(), height, gui)
                    - ClientConfigs.MANA_BAR_Y_OFFSET.get();
        } catch (ReflectiveOperationException | RuntimeException exception) {
            failed = true;
            LogUtils.getLogger().warn("Native mana HUD position lookup failed; using status bar height", exception);
            return height - Math.max(gui.leftHeight, rightHeight);
        } finally {
            gui.rightHeight = rightHeight;
        }
    }
}
