package io.github.neworangecatfish.btcf.endfight;

import com.mojang.brigadier.CommandDispatcher;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.endfight.Element;
import io.github.neworangecatfish.btcf.core.endfight.EndFightMachine;
import io.github.neworangecatfish.btcf.core.endfight.EndFightPhase;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Operator tools for the Elemental Trial (docs/END_FIGHT.md): {@code /endfight status|skip|reset}. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class EndFightCommand {
    private EndFightCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        register(e.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("endfight").requires(s -> s.hasPermission(2))
                .then(Commands.literal("status").executes(ctx -> {
                    EndFightData data = EndFightData.get(ctx.getSource().getServer());
                    EndFightMachine m = data.machine();
                    String s = "End fight: phase " + m.phase() + ", kills " + Element.count(m.killedMask()) + "/3"
                            + ", players " + data.fighterCount() + " (dragons " + EndFightController.toughness(data.fighterCount()) + "x)"
                            + ", trial " + (EndFightController.available() ? "on" : "off (config endfight.elemental-trial, or Ice and Fire missing)");
                    ctx.getSource().sendSuccess(() -> Component.literal(s), false);
                    return 1;
                }))
                .then(Commands.literal("skip").executes(ctx -> {
                    var server = ctx.getSource().getServer();
                    EndFightData data = EndFightData.get(server);
                    removeTrialDragons(server.getLevel(Level.END), data);
                    data.setMachine(EndFightMachine.restore(EndFightPhase.EMPEROR, Element.ALL, 0, 0));
                    data.setDirty();
                    ServerLevel end = server.getLevel(Level.END);
                    String done = "";
                    if (end != null) {
                        int towers = EndFightController.placeAllTowers(end);
                        boolean dragon = EndFightGate.releaseEmperor(end);
                        done = " Dragon " + (dragon ? "released" : "NOT created (check the log)") + ", " + towers + " new crystal towers.";
                    }
                    String msg = "Trial skipped: the Ender Dragon is released." + done;
                    ctx.getSource().sendSuccess(() -> Component.literal(msg), true);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    var server = ctx.getSource().getServer();
                    EndFightData data = EndFightData.get(server);
                    removeTrialDragons(server.getLevel(Level.END), data);
                    data.setMachine(new EndFightMachine());
                    data.setDirty();
                    ctx.getSource().sendSuccess(() -> Component.literal("Trial reset: it starts again when a player is in the End."), true);
                    return 1;
                })));
    }

    private static void removeTrialDragons(ServerLevel end, EndFightData data) {
        if (end != null) {
            for (Entity e : end.getAllEntities()) {
                if (EndFightController.elementOf(e) != null) {
                    e.discard();
                }
            }
        }
        data.dragons().clear();
        EndFightController.clearBars();
        EndFightController.resetAttacks();
    }
}
