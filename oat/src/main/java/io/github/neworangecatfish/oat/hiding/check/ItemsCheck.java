package io.github.neworangecatfish.oat.hiding.check;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.neworangecatfish.oat.drawing.ItemQuads;
import io.github.neworangecatfish.oat.drawing.QuadOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The check of the two item drawing fixes (drawing.itemquads and drawing.itemsort): a Create base full of items on belts,
 * depots and basins. First every item of the pack, and made-up faces, are written both ways and the bytes compared; then
 * the same pictures with the fixes on and off; then frame times and the drawing thread's time, on and off in turns.
 */
final class ItemsCheck {
    private static final int SIDE = 5;
    private static final String[] ITEMS = {"minecraft:cobblestone", "minecraft:iron_ingot", "minecraft:oak_planks",
            "minecraft:stick", "create:andesite_alloy", "minecraft:sand", "create:cogwheel", "minecraft:redstone"};
    private final HidingCheck.Script script;

    ItemsCheck(HidingCheck.Script script) {
        this.script = script;
    }

    void build() {
        script.calmWorld();
        script.stand(0.5, -45, -40, 0, 30);
        script.pause(100);
        for (int i = 0; i < SIDE; i++) {
            for (int j = 0; j < SIDE; j++) {
                BlockPos o = new BlockPos((i - SIDE / 2) * 12 - 5, -60, (j - SIDE / 2) * 12 - 5);
                module(o);
            }
        }
        script.pause(40);
        for (int round = 0; round < 6; round++) {
            for (int i = 0; i < SIDE; i++) {
                for (int j = 0; j < SIDE; j++) {
                    BlockPos o = new BlockPos((i - SIDE / 2) * 12 - 5, -60, (j - SIDE / 2) * 12 - 5);
                    int r = round;
                    script.server(server -> fill(server, o, r));
                }
            }
            script.pause(12);
        }
        script.pause(200);
        QuadBytes.steps(script);
        script.then(() -> script.still = true);
        script.pause(20);
        picture("overview", 0.5, -38, -48, 0, 32);
        picture("inside", 0.5, -55, -20, 0, 20);
        picture("close", -3, -57, -8, 20, 25);
        picture("basins", 3, -58, 0, 0, 40);
        script.then(() -> {
            script.note("PICTURES " + pictures + ", with a difference " + different);
            script.still = false;
        });
        script.pause(40);
        for (int round = 0; round < 3; round++) {
            for (boolean off : new boolean[] {round % 2 != 0, round % 2 == 0}) {
                measure("overview", 0.5, -38, -48, 0, 32, off);
                measure("inside", 0.5, -55, -20, 0, 20, off);
                measure("close", -3, -57, -8, 20, 25, off);
            }
        }
    }

    private void module(BlockPos o) {
        String at = o.getX() + " ";
        for (int lane = 0; lane < 2; lane++) {
            BlockPos a = o.offset(0, 1, lane * 3);
            set(a.offset(0, -1, -1), "minecraft:stone");
            set(a.offset(0, 0, -1), "create:creative_motor[facing=south]");
            set(a, "create:shaft[axis=z]");
            set(a.offset(8, 0, 0), "create:shaft[axis=z]");
            set(a.offset(-1, 0, 0), "minecraft:stone");
            set(a.offset(9, 0, 0), "minecraft:stone");
            script.server(server -> {
                try {
                    Class.forName("com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem")
                            .getMethod("createBelts", net.minecraft.world.level.Level.class, BlockPos.class, BlockPos.class)
                            .invoke(null, server.overworld(), a, a.offset(8, 0, 0));
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
        }
        for (int i = 0; i < 4; i++) {
            set(o.offset(i * 2, 0, 6), "create:depot");
        }
        set(o.offset(8, 0, 6), "create:basin");
        set(o.offset(10, 0, 6), "create:basin");
        for (int y = 0; y < 3; y++) {
            set(o.offset(10, y, 0), "create:fluid_tank");
        }
        for (int i = 0; i < 3; i++) {
            set(o.offset(i * 2, 0, 9), "create:depot");
            set(o.offset(i * 2, 2, 8), "create:creative_motor[facing=south]");
            set(o.offset(i * 2, 2, 9), "create:mechanical_press[facing=north]");
        }
        set(o.offset(8, 0, 9), "create:mechanical_arm");
        set(o.offset(8, -1, 9), "create:creative_motor[facing=up]");
    }

    private void set(BlockPos at, String state) {
        script.command("setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " " + state);
    }

    private static void fill(MinecraftServer server, BlockPos o, int round) {
        ServerLevel level = server.overworld();
        for (int lane = 0; lane < 2; lane++) {
            for (int s = 8; s >= 0; s -= 1) {
                if ((s + round) % 2 == 0) {
                    insert(level, o.offset(s, 1, lane * 3), ITEMS[(s + round + lane) % ITEMS.length], 1 + round * 4);
                }
            }
        }
        if (round == 0) {
            for (int i = 0; i < 4; i++) {
                insert(level, o.offset(i * 2, 0, 6), ITEMS[i], 32);
            }
            for (int b = 8; b <= 10; b += 2) {
                for (int i = 0; i < 5; i++) {
                    insert(level, o.offset(b, 0, 6), ITEMS[i], 16);
                }
                fluid(level, o.offset(b, 0, 6), 1000);
            }
            fluid(level, o.offset(10, 0, 0), 12000);
        }
    }

    private static void insert(ServerLevel level, BlockPos at, String item, int count) {
        BlockEntity be = level.getBlockEntity(at);
        if (be == null) {
            return;
        }
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(item)), count);
        be.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(h -> ItemHandlerHelper.insertItemStacked(h, stack, false));
    }

    private static void fluid(ServerLevel level, BlockPos at, int amount) {
        BlockEntity be = level.getBlockEntity(at);
        if (be != null) {
            be.getCapability(ForgeCapabilities.FLUID_HANDLER).ifPresent(t -> t.fill(new FluidStack(
                    ForgeRegistries.FLUIDS.getValue(new net.minecraft.resources.ResourceLocation("minecraft:water")), amount),
                    IFluidHandler.FluidAction.EXECUTE));
        }
    }

    private int pictures;
    private int different;
    private int recorded;

    private static void pause(boolean off) {
        ItemQuads.paused = off;
        QuadOrder.paused = off;
    }

    /** The same still picture with the fixes on and off. */
    private void picture(String name, double x, double y, double z, float yaw, float pitch) {
        script.stand(x, y, z, yaw, pitch);
        script.settle();
        script.pause(30);
        NativeImage[] with = {null};
        script.then(() -> pause(false));
        script.pause(2);
        script.shoot(image -> with[0] = image);
        script.then(() -> pause(true));
        script.pause(2);
        script.shoot(without -> {
            int n = 0;
            for (int px = 0; px < without.getWidth(); px++) {
                for (int py = 0; py < without.getHeight(); py++) {
                    if (without.getPixelRGBA(px, py) != with[0].getPixelRGBA(px, py)) {
                        n++;
                    }
                }
            }
            pictures++;
            different += n > 0 ? 1 : 0;
            script.note("picture " + name + ": " + n + " pixels differ");
            try {
                Path dir = script.out.resolveSibling("pictures");
                java.nio.file.Files.createDirectories(dir);
                with[0].writeToFile(dir.resolve("items " + name + ".png"));
                if (n > 0) {
                    without.writeToFile(dir.resolve("items " + name + " WITHOUT.png"));
                }
            } catch (java.io.IOException e) {
                script.note("could not save a picture: " + e);
            }
            with[0].close();
            without.close();
            pause(false);
        });
    }

    private void measure(String name, double x, double y, double z, float yaw, float pitch, boolean off) {
        int frames = 400;
        script.then(() -> pause(off));
        script.stand(x, y, z, yaw, pitch);
        script.settle();
        script.pause(60);
        long[] nanos = new long[frames];
        int[] n = {0};
        long[] cpu = {0};
        jdk.jfr.Recording[] record = {null};
        script.then(() -> {
            record[0] = new jdk.jfr.Recording();
            record[0].enable("jdk.ExecutionSample").withPeriod(java.time.Duration.ofMillis(2));
            record[0].start();
            cpu[0] = ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();
            script.frames(nanos, n);
        });
        script.steps.add(() -> {
            HidingCheck.Script.look(x, y, z, yaw, pitch);
            return n[0] >= frames;
        });
        script.then(() -> {
            long used = ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime() - cpu[0];
            try {
                record[0].stop();
                record[0].dump(script.out.resolveSibling(name + (off ? "-off-" : "-on-") + recorded++ + ".jfr"));
                record[0].close();
            } catch (java.io.IOException e) {
                script.note(e.toString());
            }
            long[] sorted = nanos.clone();
            Arrays.sort(sorted);
            script.note(String.format(Locale.ROOT, "SPEED %s, fixes %s: frame median %.2f ms, slowest 5%% %.2f ms, drawing thread %.2f ms a frame",
                    name, off ? "off" : "on", sorted[frames / 2] / 1e6, sorted[frames * 95 / 100] / 1e6, used / 1e6 / frames));
        });
    }
}
