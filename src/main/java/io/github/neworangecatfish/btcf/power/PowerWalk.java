package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Walks along axle lines (overpower) and weather helpers for the mills. */
public final class PowerWalk {
    private static final int MAX_WALK = 64;

    private PowerWalk() {}

    /** First block beyond the axles that continue from {@code from} (an axle) in direction {@code dir}. */
    public static BlockPos endOf(LevelAccessor level, BlockPos from, Direction dir) {
        BlockPos p = from.relative(dir);
        int n = 0;
        while (n++ < MAX_WALK) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof AxleBlock && s.getValue(AxleBlock.AXIS) == dir.getAxis()) p = p.relative(dir);
            else break;
        }
        return p;
    }

    /**
     * Follows a gear box's input back, axle line by axle line and gear box by gear box, until it reaches a source axle (a
     * mill). False when the chain comes round to a box it already passed: a ring of gear boxes that only feeds itself. BTW
     * 3.1.0 fixed that "looping mechanical power" by forcing one box off when a mill stops, but here the off and on pulses
     * can then travel round the ring for ever (ran), so the chain is followed instead. An unloaded part counts as fed.
     */
    public static boolean fedByAMill(Level level, BlockPos gearBox, Direction input) {
        java.util.Set<BlockPos> passed = new java.util.HashSet<>();
        BlockPos box = gearBox;
        Direction towardInput = input;
        while (passed.add(box)) {
            BlockPos p = box.relative(towardInput);
            for (int n = 0; ; n++) {
                if (n > MAX_WALK || !level.isLoaded(p)) return true;
                BlockState s = level.getBlockState(p);
                if (!(s.getBlock() instanceof AxleBlock a) || s.getValue(AxleBlock.AXIS) != towardInput.getAxis()) break;
                if (a.isSource()) return true;
                p = p.relative(towardInput);
            }
            BlockState end = level.getBlockState(p);
            if (!(end.getBlock() instanceof GearBoxBlock) || !end.getValue(GearBoxBlock.ON)
                    || end.getValue(GearBoxBlock.FACING) == towardInput.getOpposite()) {
                return false;
            }
            box = p;
            towardInput = end.getValue(GearBoxBlock.FACING);
        }
        return false;
    }

    /**
     * Overpower: from the centre axle, walks both ways along its axis over axles and calls
     * {@link MechanicalConsumer#onOverpower} on the first non-axle block at each end if it takes axle power from that side.
     */
    public static void overpowerAlong(ServerLevel level, BlockPos axle) {
        BlockState st = level.getBlockState(axle);
        if (!(st.getBlock() instanceof AxleBlock)) return;
        Direction.Axis axis = st.getValue(AxleBlock.AXIS);
        for (Direction.AxisDirection ad : Direction.AxisDirection.values()) {
            Direction dir = Direction.fromAxisAndDirection(axis, ad);
            BlockPos end = endOf(level, axle, dir);
            BlockState es = level.getBlockState(end);
            if (es.getBlock() instanceof MechanicalConsumer c && c.acceptsAxleFrom(es, dir.getOpposite())) {
                c.onOverpower(level, end, es);
            }
        }
    }

    /** After a mill stops: turns off, at once, the gear boxes at both ends that lost their input. */
    public static void recheckGearBoxesAlong(ServerLevel level, BlockPos axle) {
        BlockState st = level.getBlockState(axle);
        if (!(st.getBlock() instanceof AxleBlock)) return;
        Direction.Axis axis = st.getValue(AxleBlock.AXIS);
        for (Direction.AxisDirection ad : Direction.AxisDirection.values()) {
            Direction dir = Direction.fromAxisAndDirection(axis, ad);
            BlockPos end = endOf(level, axle, dir);
            BlockState es = level.getBlockState(end);
            if (es.getBlock() instanceof GearBoxBlock g) g.recheckNow(level, end, es);
        }
    }

    /** 0 overworld (and anything else), 1 nether, 2 end. */
    public static int dimensionKind(Level level) {
        if (level.dimension() == Level.NETHER) return 1;
        if (level.dimension() == Level.END) return 2;
        return 0;
    }

    /** True when no block is above {@code pos} (the heightmap of the column is at most one above it). */
    public static boolean openSky(Level level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY() + 1;
    }

    /** A thunderstorm with rain falling on the column of {@code pos}. */
    public static boolean stormRainOn(Level level, BlockPos pos) {
        return stormRainOn(level, pos, level.isRaining(), level.isThundering());
    }

    /**
     * Same check with the weather passed in, so a test can ask "what if it stormed here" without touching the
     * global weather of the test world.
     */
    public static boolean stormRainOn(Level level, BlockPos pos, boolean raining, boolean thundering) {
        if (!raining || !thundering || !openSky(level, pos)) return false;
        return level.getBiome(pos).value().getPrecipitationAt(pos) == Biome.Precipitation.RAIN;
    }

    public static boolean isWater(LevelAccessor level, BlockPos pos) {
        var f = level.getFluidState(pos);
        return !f.isEmpty() && f.is(FluidTags.WATER);
    }
}
