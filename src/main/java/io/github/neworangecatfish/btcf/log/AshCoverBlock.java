package io.github.neworangecatfish.btcf.log;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW ash ground cover (read from BTW AshGroundCoverBlock and GroundCoverBlock): a 2/16 high layer with no collision, it needs a
 * block under it with a sturdy top, vanishes when that goes, is washed away by rain, gives way to anything placed on it and drops
 * nothing. Wood cinders scatter it when they land ({@link #scatter}).
 */
public class AshCoverBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

    public AshCoverBlock(Properties p) {
        super(p);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    public boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState s, Direction dir, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (dir == Direction.DOWN && !canSurvive(s, level, pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(s, dir, neighbour, level, pos, neighbourPos);
    }

    @Override
    public boolean canBeReplaced(BlockState s, BlockPlaceContext ctx) {
        return true;
    }

    @Override
    public boolean isRandomlyTicking(BlockState s) {
        return true;
    }

    /** BTW plays "townaura" (the mycelium spores) over ash one tick in ten. */
    @Override
    public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0) {
            level.addParticle(net.minecraft.core.particles.ParticleTypes.MYCELIUM, pos.getX() + random.nextFloat(), pos.getY() + 0.15D + random.nextFloat() * 0.5D, pos.getZ() + random.nextFloat(), 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    public void randomTick(BlockState s, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isRainingAt(pos)) level.removeBlock(pos, false);
    }

    /** BTW {@code canAshReplaceBlock}: air or something a block can be placed into, but not fire, a fluid or ash itself. */
    public static boolean canReplace(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir()) return true;
        return s.canBeReplaced() && s.getFluidState().isEmpty() && !(s.getBlock() instanceof AshCoverBlock) && !(s.getBlock() instanceof BaseFireBlock);
    }

    /** BTW {@code attemptToPlaceAshAt}: put ash at {@code pos} when it may go there and has something to stand on. */
    public static boolean attemptPlace(Level level, BlockPos pos) {
        if (!canReplace(level, pos)) return false;
        BlockState ash = BtcfBlocks.get("ash_cover_block").defaultBlockState();
        if (!ash.canSurvive(level, pos)) return false;
        level.setBlock(pos, ash, 3);
        return true;
    }

    /** What cinders do on landing: ash at the landing spot, else on top, else up to 16 tries around (x +-3, y +-2, z +-3). */
    public static boolean scatter(Level level, BlockPos pos, RandomSource random) {
        if (attemptPlace(level, pos) || attemptPlace(level, pos.above())) return true;
        for (int i = 0; i < 16; i++) {
            BlockPos p = pos.offset(random.nextInt(7) - 3, random.nextInt(5) - 2, random.nextInt(7) - 3);
            if (attemptPlace(level, p)) return true;
        }
        return false;
    }
}
