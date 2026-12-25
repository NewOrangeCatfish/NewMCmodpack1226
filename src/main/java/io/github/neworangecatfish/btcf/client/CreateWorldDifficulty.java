package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.core.difficulty.WorldCreationChoice;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW difficulty choice on the create-world screen: a button under "Allow Cheats" on the Game tab cycles Standard,
 * Relaxed, Hostile and Classic, and its tooltip shows the three description lines. The pick is handed to the new world's
 * data through {@link WorldCreationChoice}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CreateWorldDifficulty {
    private CreateWorldDifficulty() {}

    private static Screen owner;
    private static Button button;

    private static DifficultyMode picked() {
        DifficultyModes modes = DifficultyModes.get();
        String id = WorldCreationChoice.peek(System.nanoTime());
        return id == null ? modes.defaultMode() : modes.byIdOrDefault(id);
    }

    static Component label(DifficultyMode m) {
        return Component.translatable("selectWorld.btcf.difficulty").append(": ")
                .append(Component.translatable("difficulty.btw." + m.path() + ".name"));
    }

    static Component description(DifficultyMode m) {
        String base = "difficulty.btw." + m.path() + ".description";
        return Component.translatable(base).append("\n").append(Component.translatable(base + "2")).append("\n")
                .append(Component.translatable(base + "3"));
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof CreateWorldScreen screen)) {
            return;
        }
        List<DifficultyMode> choices = WorldCreationChoice.selectable(DifficultyModes.get());
        owner = screen;
        button = Button.builder(label(picked()), b -> {
            DifficultyMode next = WorldCreationChoice.next(choices, picked());
            WorldCreationChoice.set(next, System.nanoTime());
            b.setMessage(label(next));
            b.setTooltip(Tooltip.create(description(next)));
        }).bounds(0, 0, 210, 20).tooltip(Tooltip.create(description(picked()))).build();
        button.visible = false;
        event.addListener(button);
    }

    /** Sits under the cheats switch, and hides on the tabs that do not show it. */
    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Pre event) {
        if (event.getScreen() != owner) {
            return;
        }
        AbstractWidget cheats = find(event.getScreen(), "selectWorld.allowCommands");
        button.visible = cheats != null;
        if (cheats != null) {
            button.setX(cheats.getX());
            button.setY(cheats.getY() + cheats.getHeight() + 8);
            button.setWidth(cheats.getWidth());
        }
    }

    @SubscribeEvent
    public static void onClose(ScreenEvent.Closing event) {
        if (event.getScreen() == owner) {
            owner = null;
            button = null;
        }
    }

    /** The widget showing the option named by this translation key, such as "Allow Cheats: ON". */
    private static AbstractWidget find(Screen screen, String key) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget widget && widget.getMessage().getContents() instanceof TranslatableContents shown
                    && shown.getArgs().length > 0 && shown.getArgs()[0] instanceof Component name
                    && name.getContents() instanceof TranslatableContents option && option.getKey().equals(key)) {
                return widget;
            }
        }
        return null;
    }
}
