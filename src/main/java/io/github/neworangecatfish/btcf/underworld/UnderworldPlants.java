package io.github.neworangecatfish.btcf.underworld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Underworld's plants (rules from Nightmare Mode's BlockTallFlower and BlockUnderworldLeaves). */
public final class UnderworldPlants {
    private UnderworldPlants() {}

    /** The Underworld's ground: what its own plants stand on. */
    static boolean soil(BlockState state) {
        return state.is(UnderworldBlocks.UNDER_GRASS.get()) || state.is(UnderworldBlocks.UNDER_DIRT.get())
                || state.is(UnderworldBlocks.FLOWER_GRASS.get()) || state.is(UnderworldBlocks.FLOWER_DIRT.get());
    }

    /** A shrub that hurts whatever walks through it. */
    public static class VoidShrubBlock extends BushBlock {
        public VoidShrubBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return soil(state) || super.mayPlaceOn(state, level, pos);
        }

        @Override
        public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (!level.isClientSide && entity instanceof LivingEntity living) {
                living.hurt(level.damageSources().generic(), 1.0F);
            }
        }
    }

    /**
     * The lucid bloom: one block tall until dusk, when its top opens (world time 11500 to 13500, one random tick in
     * three). Its seeds and petals come with the Underworld's items; for now it drops itself.
     */
    public static class LucidBloomBlock extends BushBlock {
        public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

        public LucidBloomBlock(Properties properties) {
            super(properties.randomTicks());
            registerDefaultState(stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(HALF);
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return soil(state) || super.mayPlaceOn(state, level, pos);
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
                BlockState below = level.getBlockState(pos.below());
                return below.is(this) && below.getValue(HALF) == DoubleBlockHalf.LOWER;
            }
            return super.canSurvive(state, level, pos);
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(HALF) != DoubleBlockHalf.LOWER || !level.isEmptyBlock(pos.above())) return;
            if (opens(level.getDayTime()) && random.nextInt(3) == 0) {
                level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
            }
        }

        /** An open bloom broken between dusk marks 12000 and 14000 also gives a petal or two. */
        @Override
        public void playerWillDestroy(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
                net.minecraft.world.entity.player.Player player) {
            if (!level.isClientSide && !player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.LOWER
                    && level.getBlockState(pos.above()).is(this) && petals(level.getDayTime())) {
                popResource(level, pos, new net.minecraft.world.item.ItemStack(UnderworldBlocks.LUCID_PETAL.get(),
                        1 + level.random.nextInt(2)));
            }
            super.playerWillDestroy(level, pos, state, player);
        }

        public static boolean petals(long dayTime) {
            long time = dayTime % 24000L;
            return time >= 12000L && time <= 14000L;
        }

        public static boolean opens(long dayTime) {
            long time = dayTime % 24000L;
            return time >= 11500L && time <= 13500L;
        }
    }

    /** Blight fruit: a low bush that ripens in three steps and is picked with a right click, which leaves the bush. */
    public static class BlightFruitBushBlock extends BushBlock {
        public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
        private static final VoxelShape SHAPE = Block.box(2.4D, 0.0D, 2.4D, 13.6D, 11.2D, 13.6D);

        public BlightFruitBushBlock(Properties properties) {
            super(properties.randomTicks());
            registerDefaultState(stateDefinition.any().setValue(AGE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(AGE);
        }

        @Override
        public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return soil(state);
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(AGE) < 3 && random.nextInt(6) == 0) {
                level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), 2);
            }
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                BlockHitResult hit) {
            if (state.getValue(AGE) != 3) return InteractionResult.PASS;
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(AGE, 0), 2);
                popResource(level, pos, new ItemStack(UnderworldBlocks.BLIGHT_FRUIT.get()));
                level.playSound(null, pos, SoundEvents.GRASS_BREAK, SoundSource.BLOCKS, 0.7F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** The gold leaves of the giant flowers and the shadow leaves of the void trees. They never decay. */
    public static class UnderworldLeavesBlock extends LeavesBlock {
        public UnderworldLeavesBlock(Properties properties) {
            super(properties);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return false;
        }

        @Override
        public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
            return 0;
        }
    }
}
