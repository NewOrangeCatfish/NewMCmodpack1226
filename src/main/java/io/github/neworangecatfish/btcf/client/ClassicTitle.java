package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Classic title screen: the old Minecraft and Better Than Wolves look. Two parts:
 * <ul>
 *   <li>{@link #drawBackground}: tiled dirt (the game's own options background tile, darkened like the 1.5 era menus),
 *       drawn by {@code mixin/TitleScreenMixin} instead of the rotating panorama. No texture is shipped: the tile is read
 *       from the player's own Minecraft at run time.</li>
 *   <li>{@link #switchOffIceAndFireMenu}: Ice and Fire CE draws a bestiary book over the title screen (a mixin of its own,
 *       gated by its client config {@code client.customMainMenu}). When that mod is present, the flag is turned off by
 *       reflection each time the title screen opens, so the playtest pack needs no config edit. Ice and Fire stays
 *       installed for the End fight. Nothing here compiles against Ice and Fire.</li>
 * </ul>
 * Both follow the client config {@code classic-title-screen} (default on). Drawing is not run headless (needs a playtest).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClassicTitle {
    private ClassicTitle() {}

    private static final Logger LOG = LoggerFactory.getLogger("btcf/classic-title");
    private static final ResourceLocation DIRT_TILE = new ResourceLocation("minecraft", "textures/gui/options_background.png");
    private static final String IAF_MOD = "iceandfire";
    private static final String IAF_CONFIG = "com.iafenvoy.iceandfire.config.IafClientConfig";
    private static boolean warned;

    /** Tiles the dirt picture over the whole screen, 32 px per tile, at quarter brightness (the 1.5 menu look). */
    public static void drawBackground(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        graphics.setColor(0.25F, 0.25F, 0.25F, 1.0F);
        graphics.blit(DIRT_TILE, 0, 0, 0, 0.0F, 0.0F, w, h, 32, 32);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onTitleInit(ScreenEvent.Init.Pre event) {
        Screen screen = event.getScreen();
        if (screen instanceof TitleScreen && BtcfConfig.classicTitleScreen()) {
            switchOffIceAndFireMenu();
        }
    }

    /** One log line per title screen: tools/client_shots/boot_check.py waits for it to know the client started. */
    @SubscribeEvent
    public static void onTitleReady(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof TitleScreen) {
            LOG.info("btcf: title screen reached");
        }
    }

    /** Sets Ice and Fire's {@code customMainMenu} entry to false. Safe to call without that mod; failures are logged once. */
    static void switchOffIceAndFireMenu() {
        if (!ModList.get().isLoaded(IAF_MOD)) {
            return;
        }
        try {
            Class<?> cfg = Class.forName(IAF_CONFIG);
            Object instance = cfg.getField("INSTANCE").get(null);
            Field entryField = cfg.getField("customMainMenu");
            Object entry = entryField.get(instance);
            Method set = entry.getClass().getMethod("setValue", Object.class);
            set.invoke(entry, Boolean.FALSE);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!warned) {
                warned = true;
                LOG.warn("Could not switch off the Ice and Fire main menu (set client.customMainMenu to false in config/iceandfire/iaf-client.json): {}", e.toString());
            }
        }
    }
}
