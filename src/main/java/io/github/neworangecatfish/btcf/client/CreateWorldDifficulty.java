package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.core.difficulty.WorldCreationChoice;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW difficulty choice on the create-world screen: a button at the bottom left cycles Standard, Relaxed, Hostile and
 * Classic, and its tooltip shows the three description lines. The pick is handed to the new world's data through
 * {@link WorldCreationChoice}. Not seen in a client (needs a playtest).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CreateWorldDifficulty {
    private CreateWorldDifficulty() {}

    private static DifficultyMode picked() {
        DifficultyModes modes = DifficultyModes.get();
        String id = WorldCreationChoice.peek(System.nanoTime());
        return id == null ? modes.defaultMode() : modes.byIdOrDefault(id);
    }

    static Component label(DifficultyMode m) {
        return Component.translatable("selectWorld.difficulty").append(": ")
                .append(Component.translatable("difficulty.btw." + m.path() + ".name"));
    }

    static Component description(DifficultyMode m) {
        String base = "difficulty.btw." + m.path() + ".description";
        return Component.translatable(base).append("\n").append(Component.translatable(base + "2")).append("\n")
                .append(Component.translatable(base + "3"));
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof CreateWorldScreen screen) || screen.width < 620) {
            return;
        }
        List<DifficultyMode> choices = WorldCreationChoice.selectable(DifficultyModes.get());
        Button button = Button.builder(label(picked()), b -> {
            DifficultyMode next = WorldCreationChoice.next(choices, picked());
            WorldCreationChoice.set(next, System.nanoTime());
            b.setMessage(label(next));
            b.setTooltip(Tooltip.create(description(next)));
        }).bounds(8, screen.height - 28, 170, 20).tooltip(Tooltip.create(description(picked()))).build();
        event.addListener(button);
    }
}
