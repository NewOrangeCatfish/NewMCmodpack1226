package io.github.neworangecatfish.btcf.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.config.ConfigRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.WinScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderNameTagEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client effects of config options: {@code general.disable-end-text} (no poem or credits after the dragon),
 * {@code client.nausea-strength} (scales the nausea screen spin), {@code server.enable-hardcore-player-names} (no name tag
 * over other players). The hardcore hearts option is in {@code GuiHeartsMixin}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ConfigClientEffects {
    private ConfigClientEffects() {}

    private static float savedSpin;
    private static float savedOldSpin;
    private static boolean scaled;

    /** The server sends the win screen once; the vanilla client answers it with a respawn request, so we send that ourselves. */
    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (!ConfigRules.skipEndText(BtcfConfig.disableEndText(), event.getNewScreen() instanceof WinScreen)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.connection.send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        event.setNewScreen(new ReceivingLevelScreen());
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (event.phase == TickEvent.Phase.START) {
            scaled = false;
            if (p == null) return;
            float f = ConfigRules.nauseaFactor(BtcfConfig.nauseaStrength());
            if (f == 1.0F || p.spinningEffectIntensity <= 0.0F && p.oSpinningEffectIntensity <= 0.0F) return;
            savedSpin = p.spinningEffectIntensity;
            savedOldSpin = p.oSpinningEffectIntensity;
            p.spinningEffectIntensity = savedSpin * f;
            p.oSpinningEffectIntensity = savedOldSpin * f;
            scaled = true;
        } else if (scaled && p != null) {
            p.spinningEffectIntensity = savedSpin;
            p.oSpinningEffectIntensity = savedOldSpin;
            scaled = false;
        }
    }

    /** Nightmare Mode (NM WorldClientMixin, MIT): under Dark Stormy Night the endless thunder is all but silent. */
    @SubscribeEvent
    public static void onThunder(PlaySoundEvent event) {
        if (StatusHud.darkStormy() && event.getName().equals("entity.lightning_bolt.thunder")) {
            event.setSound(null);
        }
    }

    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        if (event.getEntity() instanceof Player && ConfigRules.hideOtherPlayerNameTags(BtcfConfig.enableHardcorePlayerNames())) {
            event.setResult(Event.Result.DENY);
        }
    }
}
