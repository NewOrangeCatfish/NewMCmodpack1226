package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.machine.Sawable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * BTW's companion cube: a wool cube with a face that looks at whoever placed it. Hearts when placed, a whine when it
 * is broken or turned on a turntable (1 in 12 turns). A saw cuts it into companion slabs: from the side one slab is
 * left standing and one drops, from above or below it falls apart into two slabs.
 */
public class CompanionCubeBlock extends Block implements Sawable {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public CompanionCubeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** The face looks back at the placer. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel sl) {
            for (int i = 0; i < 7; i++) {
                sl.sendParticles(ParticleTypes.HEART, pos.getX() + level.random.nextFloat(), pos.getY() + 1 + level.random.nextFloat(),
                        pos.getZ() + level.random.nextFloat(), 1, level.random.nextGaussian() * 0.02,
                        level.random.nextGaussian() * 0.02, level.random.nextGaussian() * 0.02, 0.0);
            }
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            whine(level, pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    static void whine(LevelAccessor level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.WOLF_WHINE, SoundSource.BLOCKS, 0.5F,
                2.6F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.8F);
    }

    /** Only the four horizontal facings turn; a cube facing up or down does not rotate on a turntable. */
    @SuppressWarnings("deprecation")
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState rotate(BlockState state, LevelAccessor level, BlockPos pos, Rotation rotation) {
        BlockState turned = rotate(state, rotation);
        if (turned != state && !level.isClientSide() && level.getRandom().nextInt(12) == 0) {
            whine(level, pos);
        }
        return turned;
    }

    @Override
    public boolean onSawed(ServerLevel level, BlockPos pos, BlockState state, BlockPos sawPos, Direction sawFacing) {
        Block slab = BuiltInRegistries.BLOCK.get(new ResourceLocation("btcf", "companion_slab"));
        if (slab == Blocks.AIR) {
            return false;
        }
        if (sawFacing.getAxis().isHorizontal()) {
            Block.popResource(level, pos, new ItemStack(slab));
            level.setBlock(pos, slab.defaultBlockState(), 3);
        } else {
            Block.popResource(level, pos, new ItemStack(slab, 2));
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        level.playSound(null, pos, SoundEvents.WOLF_HURT, SoundSource.BLOCKS, 5.0F, 1.0F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F);
        return true;
    }
}
