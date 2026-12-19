package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.machine.Sawable;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * BTW companion cube. It faces the player who places it (7 hearts when placed), whines when it is broken, turned on a
 * turntable (1 in 12) or poked with a sword, and a saw cuts it into companion slabs: a blade along a horizontal axis
 * cuts it in half (one slab drops and the other half stays), a blade pointing up or down gives two slabs and the block
 * is gone (read from BTW CE CompanionCubeBlock.onBlockSawed).
 */
public class CompanionCubeBlock extends Block implements Sawable {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public CompanionCubeBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getNearestLookingDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 7, 0.4, 0.3, 0.4, 0.02);
        }
    }

    public static void whine(Level level, BlockPos pos) {
        if (level.isClientSide) return;
        float pitch = 2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F;
        level.playSound(null, pos, SoundEvents.WOLF_WHINE, SoundSource.BLOCKS, 0.5F, pitch);
    }

    @Override
    public void destroy(LevelAccessor level, BlockPos pos, BlockState state) {
        if (level instanceof Level l) whine(l, pos);
    }

    @Override
    public BlockState rotate(BlockState s, LevelAccessor level, BlockPos pos, Rotation r) {
        BlockState out = s.setValue(FACING, r.rotate(s.getValue(FACING)));
        if (out != s && level instanceof Level l && l.random.nextInt(12) == 0) whine(l, pos);
        return out;
    }

    @Override
    public BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    public boolean sawedBy(Level level, BlockPos pos, BlockState state, BlockPos sawPos, Direction sawFacing, boolean simulate) {
        if (simulate) return true;
        if (!(level instanceof ServerLevel sl)) return true;
        if (sawFacing.getAxis().isHorizontal()) {
            eject(sl, pos, 1);
            sl.setBlock(pos, BtcfBlocks.get("companion_slab").defaultBlockState(), 3);
        } else {
            eject(sl, pos, 2);
            sl.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        }
        sl.playSound(null, pos, SoundEvents.WOLF_HURT, SoundSource.BLOCKS, 5.0F, 1.0F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F);
        return true;
    }

    static void eject(ServerLevel level, BlockPos pos, int slabs) {
        for (int i = 0; i < slabs; i++) {
            ItemEntity e = new ItemEntity(level, pos.getX() + 0.2 + level.random.nextFloat() * 0.6, pos.getY() + 0.2 + level.random.nextFloat() * 0.6,
                    pos.getZ() + 0.2 + level.random.nextFloat() * 0.6, new ItemStack(BtcfItems.get("companion_slab")));
            e.setPickUpDelay(10);
            level.addFreshEntity(e);
        }
    }
}
