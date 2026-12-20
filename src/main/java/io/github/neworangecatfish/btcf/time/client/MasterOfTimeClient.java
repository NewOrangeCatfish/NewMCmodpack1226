package io.github.neworangecatfish.btcf.time.client;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.time.TickRateRules;
import io.github.neworangecatfish.btcf.net.BtcfNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client side of Master of Time (idea from the BTW add-on by Dravigen, CC BY 4.0; new code): remembers the world speed the server
 * announced, lets {@code TimerMixin} speed the player up with it, reads the keys and offers the client command {@code /tickkeys}
 * (key speeds and whether the player is affected). Never launched here (no client), needs a playtest.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MasterOfTimeClient {
    private MasterOfTimeClient() {}

    private static volatile float rate = 1.0F;
    private static volatile boolean frozen;

    public static void apply(float newRate, boolean isFrozen) {
        rate = TickRateRules.clamp(newRate);
        frozen = isFrozen;
    }

    public static boolean frozen() {
        return frozen;
    }

    public static float rate() {
        return rate;
    }

    /** How much faster than normal the player's own game runs: the world speed when the player is affected, never while frozen. */
    public static float playerFactor() {
        if (frozen || !BtcfConfig.motPlayerAffected()) {
            return 1.0F;
        }
        return rate;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        apply(1.0F, false);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            return;
        }
        while (MasterOfTimeKeyMappings.RESET.consumeClick()) {
            BtcfNetwork.CHANNEL.sendToServer(new BtcfNetwork.TimeKey(BtcfNetwork.TimeKey.RESET, 1.0F));
        }
        while (MasterOfTimeKeyMappings.UP.consumeClick()) {
            BtcfNetwork.CHANNEL.sendToServer(new BtcfNetwork.TimeKey(BtcfNetwork.TimeKey.RATE, BtcfConfig.motUpSpeed()));
        }
        while (MasterOfTimeKeyMappings.DOWN.consumeClick()) {
            BtcfNetwork.CHANNEL.sendToServer(new BtcfNetwork.TimeKey(BtcfNetwork.TimeKey.RATE, BtcfConfig.motDownSpeed()));
        }
        while (MasterOfTimeKeyMappings.FREEZE.consumeClick()) {
            BtcfNetwork.CHANNEL.sendToServer(new BtcfNetwork.TimeKey(frozen ? BtcfNetwork.TimeKey.UNFREEZE : BtcfNetwork.TimeKey.FREEZE, 0.0F));
        }
        while (MasterOfTimeKeyMappings.STEP.consumeClick()) {
            BtcfNetwork.CHANNEL.sendToServer(new BtcfNetwork.TimeKey(BtcfNetwork.TimeKey.STEP, 0.0F));
        }
    }

    @SubscribeEvent
    public static void commands(RegisterClientCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("tickkeys")
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.translatable("btcf.tickkeys.current",
                            TickRateRules.describe(BtcfConfig.motUpSpeed()), TickRateRules.describe(BtcfConfig.motDownSpeed()),
                            Component.translatable(BtcfConfig.motPlayerAffected() ? "btcf.tickkeys.affected" : "btcf.tickkeys.unaffected")), false);
                    return 1;
                })
                .then(Commands.literal("up").then(Commands.argument("speed", FloatArgumentType.floatArg()).executes(ctx -> {
                    float v = TickRateRules.upKeyValue(FloatArgumentType.getFloat(ctx, "speed"));
                    if (v == 0.0F) {
                        ctx.getSource().sendFailure(Component.translatable("btcf.tickkeys.up.error"));
                        return 0;
                    }
                    BtcfConfig.setMotUpSpeed(v);
                    ctx.getSource().sendSuccess(() -> Component.translatable("btcf.tickkeys.set", "G", TickRateRules.describe(v)), false);
                    return 1;
                })))
                .then(Commands.literal("down").then(Commands.argument("speed", FloatArgumentType.floatArg()).executes(ctx -> {
                    float v = TickRateRules.downKeyValue(FloatArgumentType.getFloat(ctx, "speed"));
                    if (v == 0.0F) {
                        ctx.getSource().sendFailure(Component.translatable("btcf.tickkeys.down.error"));
                        return 0;
                    }
                    BtcfConfig.setMotDownSpeed(v);
                    ctx.getSource().sendSuccess(() -> Component.translatable("btcf.tickkeys.set", "V", TickRateRules.describe(v)), false);
                    return 1;
                })))
                .then(Commands.literal("affected").then(Commands.argument("value", BoolArgumentType.bool()).executes(ctx -> {
                    boolean v = BoolArgumentType.getBool(ctx, "value");
                    BtcfConfig.setMotPlayerAffected(v);
                    ctx.getSource().sendSuccess(() -> Component.translatable(v ? "btcf.tickkeys.affected" : "btcf.tickkeys.unaffected"), false);
                    return 1;
                }))));
    }
}
