package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.spawn.RespawnKind;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW's death screen says "Respawn Randomly" when the difficulty mode casts the player out to a random place, and
 * "Respawn Nearby" when other players' recent spawn lets them be put next to them. The server sends which one when the
 * player dies ({@link RespawnKind}); this swaps the vanilla "Respawn" button label. Needs a playtest.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DeathScreenLabels {
    private DeathScreenLabels() {}

    private static volatile RespawnKind kind = RespawnKind.NORMAL;

    public static void setKind(RespawnKind k) {
        kind = k;
    }

    static String keyFor(RespawnKind k) {
        return switch (k) {
            case RANDOM -> "deathScreen.respawnRandomly";
            case NEARBY -> "deathScreen.respawnNearby";
            case NORMAL -> "deathScreen.respawn";
        };
    }

    private static boolean isRespawnButton(AbstractWidget w) {
        if (w.getMessage().getContents() instanceof TranslatableContents t) {
            String k = t.getKey();
            return k.equals("deathScreen.respawn") || k.equals("deathScreen.respawnRandomly") || k.equals("deathScreen.respawnNearby");
        }
        return false;
    }

    private static void relabel(DeathScreen screen) {
        Component label = Component.translatable(keyFor(kind));
        for (var child : screen.children()) {
            if (child instanceof AbstractWidget w && isRespawnButton(w)) {
                w.setMessage(label);
            }
        }
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof DeathScreen s) {
            relabel(s);
        }
    }

    /** The label packet can arrive after the screen opened, so check again while it is drawn. */
    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof DeathScreen s) {
            relabel(s);
        }
    }
}
