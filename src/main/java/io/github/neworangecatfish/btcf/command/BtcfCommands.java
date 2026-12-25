package io.github.neworangecatfish.btcf.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** /difficulty (replaces vanilla's), /loc, /global and /g, and local chat. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class BtcfCommands {

    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        register(e.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        // Replace vanilla's /difficulty: dropping the node from the root's child map lets addChild put ours in.
        d.getRoot().getChildren().removeIf(n -> n.getName().equals("difficulty"));
        d.register(Commands.literal("difficulty")
                .requires(s -> s.hasPermission(2))
                .executes(BtcfCommands::showDifficulty)
                .then(Commands.literal("lock").executes(BtcfCommands::lockDifficulty))
                .then(Commands.argument("mode", StringArgumentType.greedyString())
                        .suggests((ctx, b) -> {
                            for (String s : suggestions()) {
                                if (s.startsWith(b.getRemaining().toLowerCase())) {
                                    b.suggest(s);
                                }
                            }
                            return b.buildFuture();
                        })
                        .executes(ctx -> setDifficulty(ctx, StringArgumentType.getString(ctx, "mode")))));

        d.register(Commands.literal("loc").executes(ctx -> {
            var p = ctx.getSource().getPosition();
            ctx.getSource().sendSuccess(() -> Component.translatable("command.serverLoc.current")
                    .append(String.format(": %d, %d, %d", (int) Math.floor(p.x), (int) Math.floor(p.y), (int) Math.floor(p.z))), false);
            return 1;
        }));

        for (String name : new String[] {"global", "g"}) {
            d.register(Commands.literal(name)
                    .requires(s -> BtcfConfig.enableLocalChat())
                    .then(Commands.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
                        var src = ctx.getSource();
                        var who = src.getDisplayName();
                        String msg = StringArgumentType.getString(ctx, "message");
                        src.getServer().getPlayerList().broadcastSystemMessage(
                                Component.translatable("chat.type.global", who, msg), false);
                        return 1;
                    })));
        }
    }

    private static List<String> suggestions() {
        List<String> out = new ArrayList<>();
        for (DifficultyMode m : DifficultyModes.get().all()) {
            out.add(m.path());
        }
        out.addAll(List.of("peaceful", "easy", "normal", "hard"));
        return out;
    }

    public static Component modeName(DifficultyMode m) {
        return Component.translatable("difficulty.btw." + m.path() + ".name");
    }

    private static int showDifficulty(CommandContext<CommandSourceStack> ctx) {
        DifficultyMode m = DifficultyData.current(ctx.getSource().getServer());
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.difficulty.current").append(" ").append(modeName(m)), false);
        return 1;
    }

    /** BTW's difficulty lock is the world's lock flag (the lock button and this command set the same one). */
    public static boolean isLocked(net.minecraft.server.MinecraftServer server) {
        return server.getWorldData().isDifficultyLocked();
    }

    private static int lockDifficulty(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack src = ctx.getSource();
        src.getServer().setDifficultyLocked(true);
        src.sendSuccess(() -> Component.translatable("commands.difficulty.locked"), true);
        return 1;
    }

    private static int setDifficulty(CommandContext<CommandSourceStack> ctx, String text) {
        CommandSourceStack src = ctx.getSource();
        if (isLocked(src.getServer())) {
            src.sendFailure(Component.translatable("commands.difficulty.is_locked"));
            return 0;
        }
        // Vanilla names still work: they set the vanilla world difficulty (peaceful, easy, normal, hard).
        Difficulty vanilla = Difficulty.byName(text.toLowerCase());
        if (vanilla != null && DifficultyModes.get().find(text) == null) {
            src.getServer().setDifficulty(vanilla, true);
            src.sendSuccess(() -> Component.translatable("commands.difficulty.success", vanilla.getDisplayName()), true);
            return 1;
        }
        DifficultyMode target = DifficultyModes.get().find(text);
        if (target == null) {
            src.sendFailure(Component.translatable("commands.difficulty.unknown"));
            src.sendFailure(Component.translatable("commands.difficulty.usage"));
            return 0;
        }
        DifficultyMode current = DifficultyData.current(src.getServer());
        if (current.getBool(DifficultyMode.IS_RESTRICTED) || target.getBool(DifficultyMode.IS_RESTRICTED)) {
            src.sendFailure(Component.translatable("commands.difficulty.restricted"));
            return 0;
        }
        DifficultyData.get(src.getServer()).set(target);
        src.sendSuccess(() -> Component.translatable("commands.difficulty.set").append(" ").append(modeName(target)), true);
        return 1;
    }

    // ---- local chat ----

    /** Players that hear a local chat message: same dimension and within {@code range} blocks (the sender always does). */
    public static List<ServerPlayer> localRecipients(ServerPlayer sender, List<ServerPlayer> all, double range) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : all) {
            if (p == sender || (p.level() == sender.level() && p.distanceToSqr(sender) <= range * range)) {
                out.add(p);
            }
        }
        return out;
    }

    @SubscribeEvent
    public static void chat(ServerChatEvent e) {
        if (!BtcfConfig.enableLocalChat()) {
            return;
        }
        e.setCanceled(true);
        ServerPlayer sender = e.getPlayer();
        Component line = Component.translatable("chat.type.local", sender.getDisplayName(), e.getRawText());
        for (ServerPlayer p : localRecipients(sender, sender.getServer().getPlayerList().getPlayers(), BtcfConfig.localChatRange())) {
            p.sendSystemMessage(line);
        }
        sender.getServer().sendSystemMessage(line);
    }

    private BtcfCommands() {}
}
