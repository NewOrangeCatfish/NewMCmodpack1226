package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Vertical wind mill: 9 x 7 x 9 around a column of 7 axles that all turn into source axles. */
public class VerticalWindMillEntity extends MillEntity {
    public static final int HALF_HEIGHT = 3;
    public static final int HALF_WIDTH = 4;

    public VerticalWindMillEntity(EntityType<? extends VerticalWindMillEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item dropItem() {
        return PowerRegistry.VERTICAL_WINDMILL.get();
    }

    @Override
    protected float[] boxSize() {
        return new float[] {8.8f, 6.8f, 8.8f};
    }

    @Override
    public boolean isVertical() {
        return true;
    }

    /** The free box is air except the axle column and the column holds 7 vertical axles. */
    public static boolean canStandAt(ServerLevel level, BlockPos c) {
        for (int dy = -HALF_HEIGHT; dy <= HALF_HEIGHT; dy++) {
            for (int dx = -HALF_WIDTH; dx <= HALF_WIDTH; dx++) {
                for (int dz = -HALF_WIDTH; dz <= HALF_WIDTH; dz++) {
                    BlockState s = level.getBlockState(c.offset(dx, dy, dz));
                    if (dx == 0 && dz == 0) {
                        if (!(s.getBlock() instanceof AxleBlock) || s.getValue(AxleBlock.AXIS) != Direction.Axis.Y) return false;
                    } else if (!s.isAir()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    @Override
    protected boolean structureValid(ServerLevel level, BlockPos c) {
        return canStandAt(level, c);
    }

    private boolean anyColumn(ServerLevel level, BlockPos c, boolean storm) {
        for (int dx = -HALF_WIDTH; dx <= HALF_WIDTH; dx++) {
            for (int dz = -HALF_WIDTH; dz <= HALF_WIDTH; dz++) {
                BlockPos p = c.offset(dx, 0, dz);
                if (storm ? stormOn(level, p) : skyOpen(level, p)) return true;
            }
        }
        return false;
    }

    @Override
    protected float computeSpeed(ServerLevel level, BlockPos c) {
        // BTW: the vertical mill turns in the Nether's hot updraught, sky or no sky
        if (PowerWalk.dimensionKind(level) == 1) return -PowerRules.windSpeed(true, 1, false);
        if (!anyColumn(level, c, false)) return 0f;
        return -PowerRules.windSpeed(true, PowerWalk.dimensionKind(level), anyColumn(level, c, true));
    }

    @Override
    protected boolean stormOverpowers(ServerLevel level, BlockPos c) {
        return anyColumn(level, c, true);
    }

    @Override
    public int bladeCount() {
        return 8;
    }

    @Override
    protected java.util.List<BlockPos> axleCells(BlockPos c) {
        java.util.List<BlockPos> column = new java.util.ArrayList<>();
        for (int dy = -HALF_HEIGHT; dy <= HALF_HEIGHT; dy++) column.add(c.above(dy));
        return column;
    }

    @Override
    protected void applyPower(ServerLevel level, BlockPos c, boolean give) {
        MillAxles.swap(level, axleCells(c), Direction.Axis.Y, give);
        if (!give) PowerWalk.recheckGearBoxesAlong(level, c);
    }

    @Override
    protected void overpower(ServerLevel level, BlockPos c) {
        PowerWalk.overpowerAlong(level, c);
    }
}
