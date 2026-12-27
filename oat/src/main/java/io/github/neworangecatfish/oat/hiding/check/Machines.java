package io.github.neworangecatfish.oat.hiding.check;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The measuring run's Create base, a tall Create tank, a Tinkers smeltery and a Mekanism dynamic tank, all working: first
 * every block entity's drawing is measured against its box, then the picture comparison with a wall in the way.
 */
final class Machines {
    private static final int Y = -60;
    private final HidingCheck.Script script;

    Machines(HidingCheck.Script script) {
        this.script = script;
    }

    void build() {
        script.server(Machines::createBase);
        script.calmWorld();
        script.server(this::others);
        script.stand(0.5, -45, -70, 0, 20);
        script.pause(300);
        script.server(this::report);
        Zoo measure = new Zoo(script);
        for (int round = 0; round < 24; round++) {
            script.then(() -> {
                for (BlockEntity be : blockEntities()) {
                    measure.measureBlock(be);
                }
            });
            script.pause(3);
        }
        script.then(measure::summary);
        // A long wall between the eye and everything, with one gap.
        script.command("fill -50 -60 -48 20 -52 -48 minecraft:stone", "fill 21 -60 -48 50 -52 -48 minecraft:stone",
                "fill -50 -60 56 50 -52 56 minecraft:stone");
        script.pause(60);
        script.then(() -> script.still = true);
        script.pause(20);
        Scenes.Compare compare = new Scenes.Compare(script);
        compare.at("behind the long wall", -20, -59, -56, 0, 3);
        compare.at("through the gap", 20.5, -59, -54, 0, 3);
        compare.at("over the wall", 0.5, -40, -66, 0, 25);
        compare.at("inside the base", -14, -55, -14, -45, 25);
        compare.at("the other machines behind their wall", 0.5, -59, 68, 180, 3);
        compare.at("smeltery and tanks", -12, -55, 30, -20, 20);
        compare.walk("walking along the wall", Scenes.line(-30, -59, -54, 30, -59, -54, 0.5, 0, 3));
        compare.walk("passing the gap", Scenes.line(17, -59, -50, 25, -59, -50, 0.15, 0, 3));
        compare.walk("rising over the wall", Scenes.line(0, -59, -54, 0, -40, -54, 0.5, 0, 20));
        compare.summary();
    }

    /** The same scene the measuring runs use (oat/bench), which only the base package can name. */
    private static void createBase(MinecraftServer server) {
        try {
            Class<?> scenario = Class.forName("io.github.neworangecatfish.oat.bench.Scenario");
            Method of = scenario.getDeclaredMethod("of", String.class);
            of.setAccessible(true);
            Object create = of.invoke(null, "create");
            Method setUp = scenario.getDeclaredMethod("setUp", MinecraftServer.class, ServerPlayer.class);
            setUp.setAccessible(true);
            setUp.invoke(create, server, server.getPlayerList().getPlayers().get(0));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot build the Create base: " + e.getCause(), e);
        }
    }

    /** At z 44 to 52, clear of the Create base: a Create tank, a smeltery and a Mekanism dynamic tank, each filled. */
    private void others(MinecraftServer server) {
        run(server,
                // Create tank, 2 by 2 and 4 high
                "fill -12 -60 45 -11 -57 46 create:fluid_tank",
                // Tinkers smeltery, 3 by 3 inside
                "fill -1 -60 45 1 -60 47 tconstruct:seared_bricks", "fill -1 -59 44 1 -58 44 tconstruct:seared_bricks",
                "fill -1 -59 48 1 -58 48 tconstruct:seared_bricks", "fill -2 -59 45 -2 -58 47 tconstruct:seared_bricks",
                "fill 2 -59 45 2 -58 47 tconstruct:seared_bricks", "setblock 0 -59 48 tconstruct:seared_fuel_tank",
                "setblock 1 -59 48 tconstruct:seared_drain[facing=south]", "setblock 0 -59 44 tconstruct:smeltery_controller[facing=north]",
                // Mekanism dynamic tank, 4 by 4 by 4 with a valve
                "fill 10 -60 44 13 -57 47 mekanism:dynamic_tank", "fill 11 -59 45 12 -58 46 minecraft:air",
                "setblock 11 -59 44 mekanism:dynamic_valve", "fill -3 -60 50 -3 -60 50 minecraft:chest");
        script.note("machines placed");
    }

    private static void run(MinecraftServer server, String... commands) {
        for (String c : commands) {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), c);
        }
    }

    /** Fills the three and says whether the two big ones formed. */
    private void report(MinecraftServer server) {
        ServerLevel level = server.overworld();
        fill(level, new BlockPos(-12, Y, 45), "minecraft:water", 40_000);
        fill(level, new BlockPos(1, -59, 48), "tconstruct:molten_iron", 8_000);
        fill(level, new BlockPos(11, -59, 44), "minecraft:water", 40_000);
        script.note("smeltery: " + level.getBlockState(new BlockPos(0, -59, 44)));
    }

    private void fill(ServerLevel level, BlockPos at, String fluid, int amount) {
        BlockEntity be = level.getBlockEntity(at);
        IFluidHandler tank = be == null ? null : be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElse(null);
        if (tank == null) {
            script.note("no tank to fill at " + at.toShortString());
            return;
        }
        int filled = tank.fill(new FluidStack(ForgeRegistries.FLUIDS.getValue(new net.minecraft.resources.ResourceLocation(fluid)), amount),
                IFluidHandler.FluidAction.EXECUTE);
        script.note("filled " + filled + " of " + fluid + " at " + at.toShortString());
    }

    private static List<BlockEntity> blockEntities() {
        List<BlockEntity> out = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                LevelChunk chunk = mc.level.getChunk(x, z);
                out.addAll(chunk.getBlockEntities().values());
            }
        }
        return out;
    }
}
