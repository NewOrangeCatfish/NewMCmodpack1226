package io.github.neworangecatfish.btcf.endgame.beacon;

import io.github.neworangecatfish.btcf.endgame.logic.BeaconRules;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Per-dimension list of working beacons (BTW's BeaconEffectLocationList and MagneticPointList in one). A beacon block
 * entity adds, changes or removes its row when its power state changes. Players, mobs and the magnetic compass
 * logic ask this list instead of scanning for beacons.
 */
public final class BeaconLocations extends SavedData {
    private static final String NAME = "btcf_beacons";

    /** One working beacon. */
    public static final class Point {
        public final BlockPos pos;
        public final BeaconKind kind;
        public int level;

        public Point(BlockPos pos, BeaconKind kind, int level) {
            this.pos = pos;
            this.kind = kind;
            this.level = level;
        }

        public int range() {
            return BeaconRules.RANGE_PER_LEVEL[Math.min(level, BeaconRules.MAX_LEVEL)];
        }

        public int fieldLevel() {
            return kind.isMagnetic() ? BeaconRules.magneticFieldLevel(level, kind.doubledMagneticField()) : 0;
        }
    }

    private final List<Point> points = new ArrayList<>();

    public static BeaconLocations get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(BeaconLocations::load, BeaconLocations::new, NAME);
    }

    public List<Point> points() {
        return points;
    }

    public Point at(BlockPos pos) {
        for (Point p : points) if (p.pos.equals(pos)) return p;
        return null;
    }

    public void remove(BlockPos pos) {
        if (points.removeIf(p -> p.pos.equals(pos))) setDirty();
    }

    /** Add the beacon or update its level and kind. A level of 0 removes it. */
    public void set(BlockPos pos, BeaconKind kind, int level) {
        if (level <= 0 || kind == null) {
            remove(pos);
            return;
        }
        points.removeIf(p -> p.pos.equals(pos) && p.kind != kind);
        Point p = at(pos);
        if (p == null) {
            points.add(new Point(pos.immutable(), kind, level));
        } else {
            p.level = level;
        }
        setDirty();
    }

    /** Highest level of this effect covering the column (x, z): a square of half side 20/40/80/160 around the beacon. */
    public int levelAt(BeaconKind kind, int x, int z) {
        int best = 0;
        for (Point p : points) {
            if (p.kind != kind) continue;
            if (kind.global || BeaconRules.inRange(p.level, x - p.pos.getX(), z - p.pos.getZ())) best = Math.max(best, p.level);
        }
        return best;
    }

    /**
     * Where a compass points from (x, z) in BTW: the beacon with the strongest magnetic field there, or null when the
     * compass is left to itself. In a natural world the world spawn pulls like a level 2 point and beacons have no range
     * limit; elsewhere a beacon pulls only within its range.
     */
    public BlockPos compassPull(double x, double z, boolean natural, BlockPos spawn) {
        BlockPos best = null;
        double strongest = 0.0;
        if (natural) {
            double dx = spawn.getX() - x, dz = spawn.getZ() - z;
            strongest = BeaconRules.MAGNETIC_FIELD_STRENGTH[2] / (dx * dx + dz * dz);
        }
        for (Point p : points) {
            int f = p.fieldLevel();
            if (f < 1) continue;
            double dx = p.pos.getX() - x, dz = p.pos.getZ() - z, d2 = dx * dx + dz * dz;
            double s = natural ? BeaconRules.MAGNETIC_FIELD_STRENGTH[f] / d2 : BeaconRules.magneticStrength(f, d2);
            if (s > strongest) {
                best = p.pos;
                strongest = s;
            }
        }
        return best;
    }

    /** Magnetic field strength at (x, z): sum over beacons in range, or -1 when none is in range. */
    public double magneticStrengthAt(double x, double z) {
        double sum = 0;
        boolean any = false;
        for (Point p : points) {
            int f = p.fieldLevel();
            if (f < 1) continue;
            double dx = p.pos.getX() + 0.5 - x, dz = p.pos.getZ() + 0.5 - z;
            double s = BeaconRules.magneticStrength(f, dx * dx + dz * dz);
            if (s >= 0) {
                sum += s;
                any = true;
            }
        }
        return any ? sum : -1.0;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Point p : points) {
            CompoundTag t = new CompoundTag();
            t.putInt("x", p.pos.getX());
            t.putInt("y", p.pos.getY());
            t.putInt("z", p.pos.getZ());
            t.putString("kind", p.kind.id);
            t.putInt("level", p.level);
            list.add(t);
        }
        tag.put("points", list);
        return tag;
    }

    private static BeaconLocations load(CompoundTag tag) {
        BeaconLocations out = new BeaconLocations();
        for (Tag raw : tag.getList("points", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            BeaconKind k = BeaconKind.byId(t.getString("kind"));
            if (k != null) out.points.add(new Point(new BlockPos(t.getInt("x"), t.getInt("y"), t.getInt("z")), k, t.getInt("level")));
        }
        return out;
    }
}
