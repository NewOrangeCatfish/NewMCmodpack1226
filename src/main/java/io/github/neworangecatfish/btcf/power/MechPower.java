package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Query helpers for machines (the "consumer interface"). All server or client safe, read only unless named otherwise. */
public final class MechPower {
    private MechPower() {}

    /** Level of an axle block state: 0..3 plain, 4 source axle, -1 when it is no axle. */
    public static int axleLevel(BlockState state) {
        if (state.getBlock() instanceof AxleBlock axle) return axle.levelOf(state);
        return -1;
    }

    /** True when the block on {@code side} of {@code pos} is an axle that points at pos and carries power. */
    public static boolean isPoweredByAxleToSide(LevelAccessor level, BlockPos pos, Direction side) {
        BlockState n = level.getBlockState(pos.relative(side));
        return n.getBlock() instanceof AxleBlock axle && axle.axisOf(n) == side.getAxis() && axle.levelOf(n) > 0;
    }

    /**
     * An extra source of shaft power next to a machine. Create installs one (a running Create shaft that points at the machine
     * powers it), nothing else does, so without Create this is null and the BTW axles are the only source.
     */
    @FunctionalInterface
    public interface ShaftSource {
        /** Does a running shaft on the {@code side} face of the machine at {@code pos} point at it? */
        boolean powers(LevelAccessor level, BlockPos pos, Direction side);
    }

    public static volatile ShaftSource shaftSource = null;

    /** True when an axle (or an installed {@link ShaftSource}) that points at the machine, on a side the machine accepts, carries power. */
    public static boolean isPoweredByAxle(LevelAccessor level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof MechanicalConsumer c)) return false;
        ShaftSource extra = shaftSource;
        for (Direction d : Direction.values()) {
            if (!c.acceptsAxleFrom(state, d)) continue;
            if (isPoweredByAxleToSide(level, pos, d)) return true;
            if (extra != null && extra.powers(level, pos, d)) return true;
        }
        return false;
    }

    /** True when a switched-on hand crank stands on an accepted side. */
    public static boolean isPoweredByHandCrank(LevelAccessor level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof MechanicalConsumer c)) return false;
        for (Direction d : Direction.values()) {
            if (d == Direction.DOWN || !c.acceptsHandCrankFrom(state, d)) continue;
            BlockState n = level.getBlockState(pos.relative(d));
            if (n.getBlock() instanceof HandCrankBlock && HandCrankBlock.isOn(n)) return true;
        }
        return false;
    }

    /** Axle or hand crank. The one call a machine normally needs. */
    public static boolean isPowered(LevelAccessor level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof ExternalPowered ext) return ext.isExternallyPowered(level, pos, state);
        return isPoweredByAxle(level, pos, state) || isPoweredByHandCrank(level, pos, state);
    }

    /** Breaks every powered axle on the 4 horizontal sides that points at the machine (used when a machine is turned). */
    public static void destroyHorizontallyAttachedAxles(Level level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (isPoweredByAxleToSide(level, pos, d)) PowerBreaks.breakAxle(level, pos.relative(d));
        }
    }

    /** True for the plain axle and the source axle. */
    public static boolean isAxle(BlockState state) {
        return state.getBlock() instanceof AxleBlock;
    }

    /** Is the block a gear box or clutch that is on? */
    public static boolean isPoweredGearBox(BlockState state) {
        return state.getBlock() instanceof GearBoxBlock && state.getValue(GearBoxBlock.ON);
    }

    static boolean isBlock(BlockState state, Block block) {
        return state.is(block);
    }
}
