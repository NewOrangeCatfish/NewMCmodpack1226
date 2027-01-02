package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Water wheel: a 5 x 5 disk on a horizontal axle. Turns with flowing water, works in every dimension, never overpowers. */
public class WaterWheelEntity extends MillEntity {
    public static final int RADIUS = 2;

    public WaterWheelEntity(EntityType<? extends WaterWheelEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item dropItem() {
        return PowerRegistry.WATER_WHEEL.get();
    }

    @Override
    protected float[] boxSize() {
        return new float[] {4.8f, 4.8f, 0.8f};
    }

    public static boolean canStandAt(ServerLevel level, BlockPos c, Direction.Axis axis) {
        BlockState s = level.getBlockState(c);
        return s.getBlock() instanceof AxleBlock && s.getValue(AxleBlock.AXIS) == axis && axis != Direction.Axis.Y
                && diskFree(level, c, axis, RADIUS, true);
    }

    @Override
    protected boolean structureValid(ServerLevel level, BlockPos c) {
        return canStandAt(level, c, getMillAxis());
    }

    /**
     * The horizontal direction the bottom of the disk moves in at a positive speed: the drawn wheel turns right-handed about +X or
     * +Z, so that is -Z for a west-east axle and +X for a north-south axle. Water pushes the bottom along its flow and pushes a side
     * down, which gives BTW's signs (WaterWheelEntity.computeRotation).
     */
    private Direction positiveAlongDisk() {
        return getMillAxis() == Direction.Axis.X ? Direction.NORTH : Direction.EAST;
    }

    @Override
    protected float computeSpeed(ServerLevel level, BlockPos c) {
        Direction h = positiveAlongDisk();
        BlockPos below = c.below(2);
        double flow = 0;
        if (PowerWalk.isWater(level, below)) {
            Vec3 f = level.getFluidState(below).getFlow(level, below);
            flow = f.x * h.getStepX() + f.z * h.getStepZ();
        }
        boolean neg = PowerWalk.isWater(level, c.relative(h.getOpposite(), 2));
        boolean pos = PowerWalk.isWater(level, c.relative(h, 2));
        return PowerRules.waterWheelSpeed(flow, neg, pos);
    }

    @Override
    protected void applyPower(ServerLevel level, BlockPos c, boolean give) {
        MillAxles.swap(level, c, getMillAxis(), give);
        if (!give) PowerWalk.recheckGearBoxesAlong(level, c);
    }

    @Override
    protected void overpower(ServerLevel level, BlockPos c) {}

    /** BTW: lightning does not harm a water wheel. */
    @Override
    public void thunderHit(ServerLevel level, net.minecraft.world.entity.LightningBolt bolt) {}
}
