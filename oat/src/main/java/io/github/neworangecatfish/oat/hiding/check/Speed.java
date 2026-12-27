package io.github.neworangecatfish.oat.hiding.check;

import java.util.Arrays;
import java.util.Locale;

import io.github.neworangecatfish.oat.hiding.Hiding;
import net.minecraft.client.Minecraft;

/**
 * What the hiding gains and costs: frame times with 240 mobs and 64 chests, once behind a wall and once all in view, each
 * with the hiding on and off. A cloud machine draws without a graphics card, so only the direction of these numbers carries
 * over to a real PC.
 */
final class Speed {
    private static final int FRAMES = 300;
    private final HidingCheck.Script script;

    Speed(HidingCheck.Script script) {
        this.script = script;
    }

    void build() {
        script.calmWorld();
        script.command("fill -30 -60 8 30 -53 8 minecraft:stone", "time set 18000");
        String[] kinds = {"zombie", "skeleton", "cow", "pig", "sheep", "villager", "spider", "creeper"};
        for (int i = 0; i < 240; i++) {
            script.command("summon " + kinds[i % kinds.length] + " " + (i % 24 * 1.8 - 21) + " -60 " + (12 + i / 24 * 1.8)
                    + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Invulnerable:1b,Rotation:[180f,0f]}");
        }
        for (int i = 0; i < 64; i++) {
            script.command("setblock " + (i % 32 - 16) + " -60 " + (32 + i / 32 * 2) + " minecraft:chest[facing=north]");
        }
        script.pause(200);
        for (int round = 0; round < 2; round++) {
            measure("behind the wall", 0.5, -60, 0.5, 0, 0, false);
            measure("behind the wall", 0.5, -60, 0.5, 0, 0, true);
            measure("all in view", 0.5, -44, -2, 0, 35, false);
            measure("all in view", 0.5, -44, -2, 0, 35, true);
        }
    }

    private void measure(String name, double x, double y, double z, float yaw, float pitch, boolean off) {
        script.then(() -> Hiding.pause(off));
        script.stand(x, y, z, yaw, pitch);
        script.settle();
        script.pause(40);
        long[] nanos = new long[FRAMES];
        int[] n = {0};
        long[] before = {0, 0, 0};
        script.then(() -> {
            long[] spent = Hiding.spent();
            before[0] = spent[0];
            before[1] = spent[1];
            before[2] = System.nanoTime();
            script.frames(nanos, n);
        });
        script.steps.add(() -> {
            // keep the owner's eye where it was
            HidingCheck.Script.look(x, y, z, yaw, pitch);
            return n[0] >= FRAMES;
        });
        script.then(() -> {
            long[] spent = Hiding.spent();
            double ticks = (System.nanoTime() - before[2]) / 50e6;
            int[] counts = Hiding.counts();
            long[] sorted = nanos.clone();
            Arrays.sort(sorted);
            script.note(String.format(Locale.ROOT, "SPEED %s, hiding %s: frame median %.2f ms, slowest 5%% %.2f ms, not drawn %d;"
                    + " game thread %.3f ms per tick, looking thread %.3f ms per tick", name, off ? "off" : "on",
                    sorted[FRAMES / 2] / 1e6, sorted[FRAMES * 95 / 100] / 1e6, off ? 0 : counts[0] + counts[2],
                    (spent[0] - before[0]) / 1e6 / ticks, (spent[1] - before[1]) / 1e6 / ticks));
        });
    }
}
