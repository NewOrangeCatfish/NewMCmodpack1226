package io.github.neworangecatfish.btcf.time.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * The five Master of Time keys. The add-on used R, G, V, F and N; F is already the off-hand swap here, so the freeze key is H,
 * and G opens the guide book, so the speed-up key is B.
 * Rebindable in the controls screen under "Better Than Catfish: Master of Time".
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MasterOfTimeKeyMappings {
    private MasterOfTimeKeyMappings() {}

    private static final String CATEGORY = "key.categories.btcf.master_of_time";

    public static final KeyMapping RESET = key("reset", GLFW.GLFW_KEY_R);
    public static final KeyMapping UP = key("up", GLFW.GLFW_KEY_B);
    public static final KeyMapping DOWN = key("down", GLFW.GLFW_KEY_V);
    public static final KeyMapping FREEZE = key("freeze", GLFW.GLFW_KEY_H);
    public static final KeyMapping STEP = key("step", GLFW.GLFW_KEY_N);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.btcf.master_of_time." + name, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent e) {
        e.register(RESET);
        e.register(UP);
        e.register(DOWN);
        e.register(FREEZE);
        e.register(STEP);
    }
}
