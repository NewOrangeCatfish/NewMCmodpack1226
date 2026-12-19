package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * BTW's "Borderless Fullscreen" video option: a button on the video settings screen that removes the window border and
 * stretches the window over its monitor, and back. Not saved between runs. Unlike real fullscreen it keeps alt-tab
 * quick. Needs a playtest (GLFW calls, not run headless).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BorderlessFullscreen {
    private BorderlessFullscreen() {}

    private static boolean on;
    private static int[] saved; // x, y, width, height before going borderless

    static Component label() {
        return Component.translatable("options.borderlessFullscreen").append(": ")
                .append(Component.translatable(on ? "options.on" : "options.off"));
    }

    /** Switch borderless mode; returns the new state. Does nothing while real fullscreen is on. */
    public static boolean toggle(Minecraft mc) {
        long handle = mc.getWindow().getWindow();
        if (mc.getWindow().isFullscreen()) {
            return on;
        }
        if (!on) {
            int[] x = new int[1], y = new int[1], w = new int[1], h = new int[1];
            GLFW.glfwGetWindowPos(handle, x, y);
            GLFW.glfwGetWindowSize(handle, w, h);
            long monitor = GLFW.glfwGetPrimaryMonitor();
            var mode = monitor == 0L ? null : GLFW.glfwGetVideoMode(monitor);
            if (mode == null) {
                return false;
            }
            int[] mx = new int[1], my = new int[1];
            GLFW.glfwGetMonitorPos(monitor, mx, my);
            saved = new int[] {x[0], y[0], w[0], h[0]};
            GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
            GLFW.glfwSetWindowPos(handle, mx[0], my[0]);
            GLFW.glfwSetWindowSize(handle, mode.width(), mode.height());
            on = true;
        } else {
            GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
            if (saved != null) {
                GLFW.glfwSetWindowSize(handle, saved[2], saved[3]);
                GLFW.glfwSetWindowPos(handle, saved[0], saved[1]);
            }
            on = false;
        }
        return on;
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof VideoSettingsScreen screen)) {
            return;
        }
        Button button = Button.builder(label(), b -> {
            toggle(Minecraft.getInstance());
            b.setMessage(label());
        }).bounds(8, screen.height - 28, 170, 20).build();
        button.active = !Minecraft.getInstance().getWindow().isFullscreen();
        event.addListener(button);
    }
}
