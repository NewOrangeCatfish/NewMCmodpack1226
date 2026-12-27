package io.github.neworangecatfish.oat.hiding.check;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.neworangecatfish.oat.hiding.Hiding;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** What the check builds and where it looks from. */
final class Scenes {
    private Scenes() {}

    static void build(HidingCheck.Script script) {
        switch (script.scene) {
            case "walls" -> new Walls(script).build();
            case "machines" -> new Machines(script).build();
            case "zoo" -> new Zoo(script).build();
            case "speed" -> new Speed(script).build();
            case "items" -> new ItemsCheck(script).build();
            default -> throw new IllegalArgumentException("unknown oat.hiding.check scene: " + script.scene);
        }
    }

    /** Takes pictures with the hiding on and off and counts the pixels that differ. */
    static final class Compare {
        private final HidingCheck.Script script;
        private final Set<String> kinds = new TreeSet<>();
        int pictures;
        int different;
        int withSomethingHidden;
        long hiddenTotal;
        private NativeImage with;
        private final List<NativeImage> series = new ArrayList<>();

        Compare(HidingCheck.Script script) {
            this.script = script;
            script.then(() -> Hiding.collect(kinds));
        }

        /** One place, after the answers had time to settle. */
        void at(String name, double x, double y, double z, float yaw, float pitch) {
            script.stand(x, y, z, yaw, pitch);
            script.settle();
            script.pause(12);
            int[] hidden = {0};
            script.then(() -> hidden[0] = HidingCheck.Script.hiddenNow());
            script.shoot(image -> with = image);
            script.then(() -> Hiding.pause(true));
            script.pause(2);
            NativeImage[] whole = {null};
            script.shoot(image -> whole[0] = image);
            script.pause(2);
            script.shoot(again -> {
                int[] n = diff(with, whole[0], again);
                count(hidden[0], n[0]);
                script.note(name + ": " + hidden[0] + " not drawn, " + n[0] + " pixels differ, flickering " + n[1]);
                save(name, with);
                if (n[0] > 0) {
                    save(name + " WITH", with);
                    save(name + " WITHOUT", whole[0]);
                }
                with.close();
                whole[0].close();
                again.close();
                with = null;
            });
            script.then(() -> Hiding.pause(false));
        }

        /**
         * Moves along the positions one per tick, photographing each right after the move, when the answers are still from the
         * place before: the hardest moment. Then the same positions again with the hiding off.
         */
        void walk(String name, List<double[]> path) {
            // Once along the path first, so that the terrain is ready: its late arrival would show up as differences.
            for (double[] p : path) {
                script.stand(p[0], p[1], p[2], (float) p[3], (float) p[4]);
                script.pause(1);
            }
            backToStart(path);
            List<Integer> hidden = new ArrayList<>();
            for (double[] p : path) {
                script.stand(p[0], p[1], p[2], (float) p[3], (float) p[4]);
                script.shoot(image -> {
                    series.add(image);
                    hidden.add(HidingCheck.Script.hiddenNow());
                });
            }
            script.then(() -> Hiding.pause(true));
            // Twice with everything drawn: a pixel that differs between those two is the game's own flicker, not ours.
            List<NativeImage> first = new ArrayList<>();
            backToStart(path);
            for (double[] p : path) {
                script.stand(p[0], p[1], p[2], (float) p[3], (float) p[4]);
                script.shoot(first::add);
            }
            int[] i = {0};
            int[] bad = {0};
            int[] flicker = {0};
            backToStart(path);
            for (double[] p : path) {
                script.stand(p[0], p[1], p[2], (float) p[3], (float) p[4]);
                script.shoot(second -> {
                    NativeImage seen = series.get(i[0]);
                    NativeImage whole = first.get(i[0]);
                    int[] n = diff(seen, whole, second);
                    if (n[0] > 0 && bad[0] < 3) {
                        save(name + " step " + i[0] + " WITH", seen);
                        save(name + " step " + i[0] + " WITHOUT", whole);
                    }
                    count(hidden.get(i[0]), n[0]);
                    bad[0] += n[0] > 0 ? 1 : 0;
                    flicker[0] += n[1];
                    seen.close();
                    whole.close();
                    second.close();
                    i[0]++;
                });
            }
            script.then(() -> {
                series.clear();
                Hiding.pause(false);
                script.note(name + ": " + path.size() + " steps, " + bad[0] + " with differing pixels, not drawn per step "
                        + hidden.stream().mapToInt(Integer::intValue).min().orElse(0) + " to "
                        + hidden.stream().mapToInt(Integer::intValue).max().orElse(0) + ", flickering pixels " + flicker[0]);
            });
        }

        /**
         * Each pass along a path starts the same way. Right after a long path the server has not sent the far chunks again,
         * so a pass that started at once would see another horizon than one that waited.
         */
        private void backToStart(List<double[]> path) {
            double[] p = path.get(0);
            script.stand(p[0], p[1], p[2], (float) p[3], (float) p[4]);
            script.pause(60);
            script.settle();
            script.pause(12);
        }

        /**
         * Pixels where the picture with hiding differs from both pictures without it, and pixels where the two without it
         * differ from each other.
         */
        private int[] diff(NativeImage with, NativeImage without, NativeImage again) {
            int[] n = {0, 0};
            for (int x = 0; x < with.getWidth(); x++) {
                for (int y = 0; y < with.getHeight(); y++) {
                    int a = with.getPixelRGBA(x, y);
                    int b = without.getPixelRGBA(x, y);
                    int c = again.getPixelRGBA(x, y);
                    if (a != b && a != c) {
                        n[0]++;
                    }
                    if (b != c) {
                        n[1]++;
                    }
                }
            }
            return n;
        }

        private void count(int hidden, int pixels) {
            pictures++;
            different += pixels > 0 ? 1 : 0;
            withSomethingHidden += hidden > 0 ? 1 : 0;
            hiddenTotal += hidden;
        }

        private void save(String name, NativeImage image) {
            try {
                Path dir = script.out.resolveSibling("pictures");
                Files.createDirectories(dir);
                image.writeToFile(dir.resolve(script.scene + " " + name + ".png"));
            } catch (IOException e) {
                script.note("could not save a picture: " + e);
            }
        }

        void summary() {
            script.then(() -> {
                script.note("PICTURES " + pictures + ", with a difference " + different + ", with something not drawn "
                        + withSomethingHidden + ", not drawn in total " + hiddenTotal);
                script.note("kinds that were not drawn at some point: " + kinds);
                Hiding.collect(null);
            });
        }
    }

    static List<double[]> line(double x0, double y0, double z0, double x1, double y1, double z1, double step, float yaw, float pitch) {
        double length = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
        int n = (int) Math.ceil(length / step);
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i <= n; i++) {
            double t = i / (double) n;
            out.add(new double[] {x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, z0 + (z1 - z0) * t, yaw, pitch});
        }
        return out;
    }

    /**
     * Opens a block in front of things that are not drawn, with no new looks allowed from that moment: only the watch on
     * block changes can bring them back. The picture is taken when the new terrain and light are ready.
     */
    static void openHole(HidingCheck.Script script, Compare compare, String name, BlockPos hole, double x, double y, double z,
            float yaw, float pitch) {
        script.stand(x, y, z, yaw, pitch);
        script.settle();
        script.pause(12);
        int[] before = {0};
        script.then(() -> before[0] = HidingCheck.Script.hiddenNow());
        script.then(() -> {
            Hiding.freeze(true);
            script.still = false;
        });
        script.pause(2);
        script.command("setblock " + hole.getX() + " " + hole.getY() + " " + hole.getZ() + " minecraft:air");
        script.steps.add(() -> Minecraft.getInstance().level.getBlockState(hole).isAir());
        script.pause(30);
        script.then(() -> script.still = true);
        script.settle();
        NativeImage[] with = {null};
        int[] after = {0};
        script.shoot(image -> {
            with[0] = image;
            after[0] = HidingCheck.Script.hiddenNow();
        });
        script.then(() -> Hiding.pause(true));
        script.pause(2);
        NativeImage[] whole = {null};
        script.shoot(image -> whole[0] = image);
        script.pause(2);
        script.shoot(again -> {
            int[] n = compare.diff(with[0], whole[0], again);
            compare.count(before[0], n[0]);
            script.note(name + ": " + before[0] + " not drawn before, " + after[0] + " after opening, " + n[0]
                    + " pixels differ, flickering " + n[1]);
            compare.save(name, with[0]);
            with[0].close();
            whole[0].close();
            again.close();
        });
        script.then(() -> {
            Hiding.pause(false);
            Hiding.freeze(false);
        });
    }
}
