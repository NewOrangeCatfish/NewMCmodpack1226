package io.github.neworangecatfish.btcf.nightmare.bloodwither;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Operator tool: {@code /bloodwither summon} calls the boss at the sender's spot (only while Nightmare Mode is on), {@code /bloodwither clear} removes it. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class BloodWitherCommand {
    private BloodWitherCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("bloodwither").requires(s -> s.hasPermission(2))
                .then(Commands.literal("summon").executes(ctx -> summon(ctx.getSource(), BloodRitual.HEIGHT))
                        .then(Commands.argument("y", IntegerArgumentType.integer(-60, 300))
                                .executes(ctx -> summon(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "y")))))
                .then(Commands.literal("clear").executes(ctx -> {
                    int n = 0;
                    for (var w : ctx.getSource().getLevel().getEntities(BloodWitherMobs.BLOOD_WITHER.get(), x -> true)) {
                        w.discard();
                        n++;
                    }
                    int removed = n;
                    ctx.getSource().sendSuccess(() -> Component.literal("Removed " + removed + " Bloodwither(s)"), true);
                    return n;
                })));
    }

    private static int summon(CommandSourceStack src, int y) {
        if (!BloodWither.allowed()) {
            src.sendFailure(Component.literal("Nightmare Mode is off (config nightmare.enabled)"));
            return 0;
        }
        var pos = src.getPosition();
        BloodWither w = BloodWither.summonFrom(src.getLevel(), (int) Math.floor(pos.x), y, (int) Math.floor(pos.z),
                net.minecraft.core.BlockPos.containing(pos));
        src.sendSuccess(() -> Component.literal(w == null ? "Could not summon" : "The Bloodwither wakes at height " + y), true);
        return w == null ? 0 : 1;
    }
}
