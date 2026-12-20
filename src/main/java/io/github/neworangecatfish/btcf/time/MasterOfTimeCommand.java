package io.github.neworangecatfish.btcf.time;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.time.TickRateRules;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * {@code /tick}, the world speed command of Master of Time (command names from the add-on by Dravigen, CC BY 4.0; new code):
 * {@code rate <multiplier>}, {@code reset}, {@code freeze}, {@code unfreeze}, {@code step [ticks]}, {@code speedtest},
 * {@code maxspeedtest}, {@code query}. The rate is a multiplier of normal speed (10 is ten times faster). Needs permission level 2, or
 * being the owner of a single player world (so it works in survival without cheats, like the add-on).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class MasterOfTimeCommand {
    private MasterOfTimeCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        register(e.getDispatcher());
    }

    static boolean allowed(CommandSourceStack s) {
        return s.hasPermission(2) || s.getEntity() instanceof ServerPlayer p && MasterOfTime.mayControl(p);
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("tick")
                .requires(MasterOfTimeCommand::allowed)
                .executes(ctx -> query(ctx.getSource()))
                .then(Commands.literal("query").executes(ctx -> query(ctx.getSource())))
                .then(Commands.literal("rate").then(Commands.argument("multiplier", FloatArgumentType.floatArg(0.0F))
                        .executes(ctx -> rate(ctx.getSource(), FloatArgumentType.getFloat(ctx, "multiplier")))))
                .then(Commands.literal("reset").executes(ctx -> {
                    MasterOfTime.reset(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.translatable("btcf.tick.reset"), true);
                    return 1;
                }))
                .then(Commands.literal("freeze").executes(ctx -> {
                    MasterOfTime.freeze(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.translatable("btcf.tick.freeze"), true);
                    return 1;
                }))
                .then(Commands.literal("unfreeze").executes(ctx -> {
                    MasterOfTime.unfreeze(ctx.getSource().getServer());
                    ctx.getSource().sendSuccess(() -> Component.translatable("btcf.tick.unfreeze"), true);
                    return 1;
                }))
                .then(Commands.literal("step")
                        .executes(ctx -> step(ctx.getSource(), 1))
                        .then(Commands.argument("ticks", IntegerArgumentType.integer(1, 72000))
                                .executes(ctx -> step(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "ticks")))))
                .then(Commands.literal("speedtest").executes(ctx -> test(ctx.getSource(), false)))
                .then(Commands.literal("maxspeedtest").executes(ctx -> test(ctx.getSource(), true))));
    }

    private static int query(CommandSourceStack src) {
        if (MasterOfTime.frozen()) {
            src.sendSuccess(() -> Component.translatable("btcf.tick.query.frozen"), false);
        } else {
            src.sendSuccess(() -> Component.translatable("btcf.tick.query", TickRateRules.describe(MasterOfTime.rate())), false);
        }
        return 1;
    }

    private static int rate(CommandSourceStack src, float wanted) {
        if (wanted <= 0.0F) {
            src.sendFailure(Component.translatable("btcf.tick.rate.format"));
            return 0;
        }
        float applied = TickRateRules.clamp(wanted);
        MasterOfTime.setRate(src.getServer(), wanted);
        if (applied != wanted) {
            src.sendSuccess(() -> Component.translatable("btcf.tick.rate.clamped", TickRateRules.describe(applied)), true);
        } else {
            src.sendSuccess(() -> Component.translatable("btcf.tick.rate.success", TickRateRules.describe(applied)), true);
        }
        return 1;
    }

    private static int step(CommandSourceStack src, int ticks) {
        MasterOfTime.step(src.getServer(), ticks);
        src.sendSuccess(() -> Component.translatable("btcf.tick.step", ticks), true);
        return ticks;
    }

    private static int test(CommandSourceStack src, boolean max) {
        if (MasterOfTime.isTesting()) {
            src.sendFailure(Component.translatable("btcf.tick.test.running"));
            return 0;
        }
        MasterOfTime.startSpeedTest(src.getServer(), max);
        src.sendSuccess(() -> Component.translatable(max ? "btcf.tick.maxspeedtest.start" : "btcf.tick.speedtest.start"), false);
        return 1;
    }
}
