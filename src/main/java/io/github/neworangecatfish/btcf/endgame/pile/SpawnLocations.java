package io.github.neworangecatfish.btcf.endgame.pile;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** BTW SpawnLocationList: the hardcore spawn points handed out in the world, so a soul sand pile can point to the nearest one. */
public final class SpawnLocations extends SavedData {
    private static final String NAME = "btcf_spawn_locations";
    private final List<BlockPos> points = new ArrayList<>();

    public static SpawnLocations get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(SpawnLocations::load, SpawnLocations::new, NAME);
    }

    public void addIfNew(BlockPos pos) {
        if (!points.contains(pos)) {
            points.add(pos.immutable());
            setDirty();
        }
    }

    public List<BlockPos> points() {
        return points;
    }

    /** BTW getClosestSpawnLocationForPosition: nearest by horizontal distance, null when none. */
    public BlockPos closest(double x, double z) {
        BlockPos best = null;
        double bestSq = 0;
        for (BlockPos p : points) {
            double dx = p.getX() - x, dz = p.getZ() - z;
            double d = dx * dx + dz * dz;
            if (best == null || d < bestSq) {
                best = p;
                bestSq = d;
            }
        }
        return best;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (BlockPos p : points) list.add(new net.minecraft.nbt.IntArrayTag(new int[] {p.getX(), p.getY(), p.getZ()}));
        tag.put("Points", list);
        return tag;
    }

    public static SpawnLocations load(CompoundTag tag) {
        SpawnLocations s = new SpawnLocations();
        for (Tag t : tag.getList("Points", Tag.TAG_INT_ARRAY)) {
            int[] a = ((net.minecraft.nbt.IntArrayTag) t).getAsIntArray();
            s.points.add(new BlockPos(a[0], a[1], a[2]));
        }
        return s;
    }
}
