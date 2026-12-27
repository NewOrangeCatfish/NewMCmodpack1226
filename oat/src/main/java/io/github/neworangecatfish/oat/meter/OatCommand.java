package io.github.neworangecatfish.oat.meter;

import java.util.List;
import java.util.Locale;

import com.mojang.brigadier.CommandDispatcher;
import io.github.neworangecatfish.oat.base.OatSwitches;
import io.github.neworangecatfish.oat.base.Switches;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** {@code /oat switches} and {@code /oat tick}. Both only read, so every player may use them. */
public final class OatCommand {
    private OatCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("oat")
                .then(Commands.literal("switches").executes(c -> say(c.getSource(), switchLines())))
                .then(Commands.literal("tick").executes(c -> say(c.getSource(), tickLines(c.getSource())))));
    }

    public static List<String> switchLines() {
        Switches s = OatSwitches.get();
        return s.keys().stream().map(k -> k + ": " + (s.enabled(k) ? "on" : "off, " + s.reasonOff(k))).toList();
    }

    private static List<String> tickLines(CommandSourceStack source) {
        ServerMeter m = ServerMeter.INSTANCE;
        ServerMeter.Counts n = ServerMeter.count(source.getServer());
        long[] gc = ServerMeter.garbage();
        return List.of("Server tick (last " + m.ticks.summary().count() + "): " + m.ticks.summary().millis(),
                String.format(Locale.ROOT, "New memory per tick: %.0f KB, memory in use: %d MB", m.allocatedKbPerTick(), ServerMeter.heapUsedMb()),
                "Memory clean-ups since start: " + gc[0] + ", " + gc[1] + " ms",
                "Loaded chunks " + n.chunks() + ", entities " + n.entities() + ", block entities " + n.blockEntities());
    }

    private static int say(CommandSourceStack source, List<String> lines) {
        lines.forEach(l -> source.sendSuccess(() -> Component.literal(l), false));
        return lines.size();
    }
}
