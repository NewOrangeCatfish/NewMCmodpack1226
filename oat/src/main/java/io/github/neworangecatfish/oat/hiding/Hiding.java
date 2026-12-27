package io.github.neworangecatfish.oat.hiding;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import io.github.neworangecatfish.oat.base.OatSwitches;
import io.github.neworangecatfish.oat.hiding.core.OpenedLog;
import io.github.neworangecatfish.oat.hiding.core.SolidMap;
import io.github.neworangecatfish.oat.hiding.core.WallTest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;

/**
 * Skips drawing mobs, items, chests and machines that are fully behind solid blocks.
 *
 * <p>Only what the game is about to draw is asked about. Once a tick the things asked about are handed to a second thread,
 * which answers from its own copy of the solid blocks. A "hidden" answer is used only while it still holds: the eye is
 * inside the little cube the answer was worked out for, the thing is inside the box that was tested, and no block between
 * them has gone away. In every other case the thing is drawn. Everything here except {@link #look} is the game thread's.
 */
public final class Hiding {
    /** Most block cells looked at for one thing before giving up and drawing it. */
    private static final int BUDGET = 20_000;
    private static final int SECTIONS_PER_TICK = 48;
    private static final int REFRESHED_PER_TICK = 4;
    /** How far things are still worth testing; farther ones are drawn. */
    private static final double RANGE = 160;

    private record Answer(boolean hidden, double x, double y, double z, double slack, AABB box, long stamp) {}

    private static final class Tracked {
        AABB box;
        int asked;
        volatile Answer answer;
    }

    private record Job(Tracked thing, double x, double y, double z, double slack, AABB box, long stamp) {}

    private static final Map<Entity, Tracked> ENTITIES = new IdentityHashMap<>();
    private static final Map<BlockEntity, Tracked> BLOCK_ENTITIES = new IdentityHashMap<>();
    private static final SolidMap MAP = new SolidMap();
    private static final OpenedLog OPENED = new OpenedLog();
    private static final SolidBlocks SOLID = new SolidBlocks();
    private static final BlockingQueue<List<Job>> WORK = new ArrayBlockingQueue<>(1);

    private static ClientLevel level;
    private static Thread looker;
    private static int tick;
    private static boolean worldPass;
    private static double eyeX;
    private static double eyeY;
    private static double eyeZ;
    private static Vec3 lastEye = Vec3.ZERO;
    private static List<Long> refreshing = new ArrayList<>();
    private static int entitiesAsked;
    private static int entitiesHidden;
    private static int blockEntitiesAsked;
    private static int blockEntitiesHidden;
    private static int[] lastCounts = new int[4];
    private static boolean paused;
    /** Time spent so far by the game thread and by the looking thread, for the check's speed scene. */
    private static long gameThreadNanos;
    private static volatile long lookingNanos;
    private static boolean frozen;
    private static java.util.Set<String> seen;

    private Hiding() {}

    private static boolean wanted(String fix) {
        // Without the watch on block changes an answer could outlive the wall it was about.
        return !paused && worldPass && OatSwitches.on("hiding.watch") && OatSwitches.on(fix);
    }

    public static boolean hides(Entity e) {
        if (!wanted("hiding.entities") || e.level() != level) {
            return false;
        }
        entitiesAsked++;
        Tracked t = ENTITIES.computeIfAbsent(e, k -> new Tracked());
        t.asked = tick;
        Answer a = holds(t);
        if (a == null || Boxes.alwaysDrawn(e)) {
            return false;
        }
        // Where the thing is right now must be inside what was tested.
        AABB now = Boxes.entity(e);
        if (now == null || !inside(now, a.box)) {
            return false;
        }
        entitiesHidden++;
        if (seen != null) {
            seen.add(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.getType()).toString());
        }
        return true;
    }

    public static boolean hides(BlockEntity be) {
        if (!wanted("hiding.blockentities") || be.getLevel() != level) {
            return false;
        }
        blockEntitiesAsked++;
        Tracked t = BLOCK_ENTITIES.computeIfAbsent(be, k -> new Tracked());
        t.asked = tick;
        if (holds(t) == null) {
            return false;
        }
        blockEntitiesHidden++;
        if (seen != null) {
            seen.add(net.minecraftforge.registries.ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(be.getType()).toString());
        }
        return true;
    }

    /** The answer, if it says hidden and still holds for this eye and these blocks. */
    private static Answer holds(Tracked t) {
        Answer a = t.answer;
        if (a == null || !a.hidden || Math.abs(eyeX - a.x) > a.slack || Math.abs(eyeY - a.y) > a.slack
                || Math.abs(eyeZ - a.z) > a.slack) {
            return null;
        }
        if (a.stamp != OPENED.now() && OPENED.openedSince(a.stamp, Math.min(a.box.minX, a.x - a.slack),
                Math.min(a.box.minY, a.y - a.slack), Math.min(a.box.minZ, a.z - a.slack), Math.max(a.box.maxX, a.x + a.slack),
                Math.max(a.box.maxY, a.y + a.slack), Math.max(a.box.maxZ, a.z + a.slack))) {
            t.answer = null;
            return null;
        }
        return a;
    }

    private static boolean inside(AABB inner, AABB outer) {
        return inner.minX >= outer.minX && inner.minY >= outer.minY && inner.minZ >= outer.minZ && inner.maxX <= outer.maxX
                && inner.maxY <= outer.maxY && inner.maxZ <= outer.maxZ;
    }

    static void beginWorld(Vec3 eye) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            reset(mc.level);
        }
        eyeX = eye.x;
        eyeY = eye.y;
        eyeZ = eye.z;
        entitiesAsked = entitiesHidden = blockEntitiesAsked = blockEntitiesHidden = 0;
        worldPass = level != null;
    }

    static void endWorld() {
        if (worldPass) {
            lastCounts = new int[] {entitiesHidden, entitiesAsked, blockEntitiesHidden, blockEntitiesAsked};
        }
        worldPass = false;
    }

    /** Nanoseconds spent so far: once a tick on the game thread, and on the looking thread. */
    public static long[] spent() {
        return new long[] {gameThreadNanos, lookingNanos};
    }

    /** For the check: collects the kinds of things that were skipped. */
    public static void collect(java.util.Set<String> into) {
        seen = into;
    }

    /** For the picture comparison in the check: draws everything while true. */
    public static void pause(boolean on) {
        paused = on;
    }

    /** For the check: no new looks, so that only the watch on block changes can bring something back. */
    public static void freeze(boolean on) {
        frozen = on;
    }

    /** Mobs and items skipped, asked about, block entities skipped, asked about: in the last drawn picture. */
    public static int[] counts() {
        return lastCounts.clone();
    }

    static void reset(ClientLevel next) {
        level = next;
        ENTITIES.clear();
        BLOCK_ENTITIES.clear();
        WORK.clear();
        MAP.clear();
        refreshing.clear();
        worldPass = false;
        lastCounts = new int[4];
    }

    static void forgetModels() {
        SOLID.forget();
        reset(level);
    }

    static void tick() {
        long start = System.nanoTime();
        update();
        gameThreadNanos += System.nanoTime() - start;
    }

    private static void update() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            reset(mc.level);
        }
        if (level == null || !OatSwitches.on("hiding.watch")) {
            return;
        }
        if (frozen) {
            return;
        }
        tick++;
        copyBlocks();
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        Vec3 moved = eye.subtract(lastEye);
        lastEye = eye;
        if (tick % 100 == 0) {
            ENTITIES.entrySet().removeIf(e -> tick - e.getValue().asked > 100 || e.getKey().isRemoved());
            BLOCK_ENTITIES.entrySet().removeIf(e -> tick - e.getValue().asked > 100 || e.getKey().isRemoved());
        }
        // An eye inside a block (spectator, suffocation) sees through walls: draw everything.
        BlockPos in = BlockPos.containing(eye);
        if (SOLID.solid(level.getBlockState(in))) {
            forgetAnswers();
            return;
        }
        if (WORK.remainingCapacity() == 0) {
            return;
        }
        // The answers must hold until the next ones arrive: around here and a step further on.
        double speed = Math.max(Math.abs(moved.x), Math.max(Math.abs(moved.y), Math.abs(moved.z)));
        double slack = 0.25 + Math.min(speed, 1);
        double x = eye.x + Math.max(-1, Math.min(1, moved.x)) * 0.5;
        double y = eye.y + Math.max(-1, Math.min(1, moved.y)) * 0.5;
        double z = eye.z + Math.max(-1, Math.min(1, moved.z)) * 0.5;
        long stamp = OPENED.now();
        List<Job> jobs = new ArrayList<>();
        for (Iterator<Map.Entry<Entity, Tracked>> it = ENTITIES.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Entity, Tracked> entry = it.next();
            Entity e = entry.getKey();
            Tracked t = entry.getValue();
            if (tick - t.asked > 2) {
                t.answer = null;
                continue;
            }
            AABB box = e.isRemoved() || Boxes.alwaysDrawn(e) ? null : Boxes.entity(e);
            if (box == null) {
                t.answer = null;
                continue;
            }
            // Room to keep walking until the next look.
            box = box.expandTowards((e.getX() - e.xo) * 2, (e.getY() - e.yo) * 2, (e.getZ() - e.zo) * 2).inflate(0.1);
            add(jobs, t, box, x, y, z, slack, stamp);
        }
        for (Map.Entry<BlockEntity, Tracked> entry : BLOCK_ENTITIES.entrySet()) {
            BlockEntity be = entry.getKey();
            Tracked t = entry.getValue();
            if (tick - t.asked > 2) {
                t.answer = null;
                continue;
            }
            AABB box = be.isRemoved() ? null : Boxes.blockEntity(be);
            // A box that grew (a belt made longer, a smeltery rebuilt) voids the answer at once.
            if (box == null || t.box != null && !inside(box, t.box)) {
                t.answer = null;
            }
            t.box = box;
            if (box != null) {
                add(jobs, t, box, x, y, z, slack, stamp);
            }
        }
        if (!jobs.isEmpty()) {
            startLooker();
            WORK.offer(jobs);
        }
    }

    private static void add(List<Job> jobs, Tracked t, AABB box, double x, double y, double z, double slack, long stamp) {
        double dx = (box.minX + box.maxX) / 2 - x;
        double dy = (box.minY + box.maxY) / 2 - y;
        double dz = (box.minZ + box.maxZ) / 2 - z;
        if (dx * dx + dy * dy + dz * dz > RANGE * RANGE) {
            t.answer = null;
            return;
        }
        jobs.add(new Job(t, x, y, z, slack, box, stamp));
    }

    private static void forgetAnswers() {
        ENTITIES.values().forEach(t -> t.answer = null);
        BLOCK_ENTITIES.values().forEach(t -> t.answer = null);
    }

    private static void startLooker() {
        if (looker == null || !looker.isAlive()) {
            looker = new Thread(Hiding::look, "OAT hiding");
            looker.setDaemon(true);
            looker.setPriority(Thread.NORM_PRIORITY - 1);
            looker.start();
        }
    }

    /** The second thread. */
    private static void look() {
        try {
            while (true) {
                List<Job> jobs = WORK.take();
                long start = System.nanoTime();
                try {
                    WallTest test = new WallTest(MAP.reader());
                    for (Job j : jobs) {
                        boolean hidden = test.hidden(j.x, j.y, j.z, j.slack, j.box.minX, j.box.minY, j.box.minZ, j.box.maxX,
                                j.box.maxY, j.box.maxZ, BUDGET);
                        j.thing.answer = new Answer(hidden, j.x, j.y, j.z, j.slack, j.box, j.stamp);
                    }
                } catch (RuntimeException e) {
                    LogManager.getLogger("oat").error("hiding: a look failed, everything is drawn until the next one", e);
                }
                lookingNanos += System.nanoTime() - start;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Copies the block cubes the looking thread asked for, and now and then re-checks one already copied. */
    private static void copyBlocks() {
        int done = 0;
        for (Iterator<Long> it = MAP.wanted().iterator(); it.hasNext() && done < SECTIONS_PER_TICK; done++) {
            long key = it.next();
            it.remove();
            copy(key);
        }
        for (int i = 0; i < REFRESHED_PER_TICK; i++) {
            if (refreshing.isEmpty()) {
                refreshing = new ArrayList<>(MAP.keys());
                if (refreshing.isEmpty()) {
                    return;
                }
            }
            copy(refreshing.remove(refreshing.size() - 1));
        }
    }

    /** Also the safety net: a block that went away without the game saying so is noticed here. */
    private static void copy(long key) {
        int cx = SolidMap.cubeX(key);
        int cy = SolidMap.cubeY(key);
        int cz = SolidMap.cubeZ(key);
        long[] old = MAP.get(key);
        long[] bits = null;
        boolean loaded = true;
        int index = cy - level.getMinSection();
        if (index >= 0 && index < level.getSectionsCount()) {
            LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
            if (chunk == null || chunk instanceof EmptyLevelChunk) {
                loaded = false;
            } else {
                bits = bits(chunk.getSections()[index]);
            }
        }
        if (old != null) {
            for (int i = 0; i < old.length; i++) {
                if ((old[i] & ~(bits == null ? 0 : bits[i])) != 0) {
                    OPENED.add(cx << 4, cy << 4, cz << 4, (cx << 4) + 15, (cy << 4) + 15, (cz << 4) + 15);
                    break;
                }
            }
        }
        if (loaded) {
            MAP.put(key, bits);
        } else {
            MAP.remove(key);
        }
    }

    private static long[] bits(LevelChunkSection section) {
        if (section.hasOnlyAir() || !section.maybeHas(SOLID::solid)) {
            return null;
        }
        long[] bits = new long[64];
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    if (SOLID.solid(section.getBlockState(x, y, z))) {
                        int bit = SolidMap.bit(x, y, z);
                        bits[bit >> 6] |= 1L << (bit & 63);
                    }
                }
            }
        }
        return bits;
    }

    /** The game changed one block. */
    public static void blockChanged(Object world, BlockPos pos, BlockState before, BlockState after) {
        if (world != level || before == after) {
            return;
        }
        boolean solid = SOLID.solid(after);
        boolean was = MAP.set(pos.getX(), pos.getY(), pos.getZ(), solid);
        if (!solid && (was || SOLID.solid(before))) {
            OPENED.add(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY(), pos.getZ());
        }
    }

    /** A whole column of the world arrived or left. */
    static void columnChanged(Object world, int cx, int cz) {
        if (world != level || level == null) {
            return;
        }
        for (int cy = level.getMinSection(); cy < level.getMaxSection(); cy++) {
            long key = SolidMap.key(cx, cy, cz);
            if (MAP.has(key)) {
                MAP.remove(key);
            }
        }
        OPENED.add(cx << 4, level.getMinBuildHeight(), cz << 4, (cx << 4) + 15, level.getMaxBuildHeight() - 1, (cz << 4) + 15);
    }
}
