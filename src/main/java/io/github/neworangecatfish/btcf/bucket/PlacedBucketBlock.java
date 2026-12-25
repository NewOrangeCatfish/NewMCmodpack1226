package io.github.neworangecatfish.btcf.bucket;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW placed bucket (BucketBlock and its Full subclasses, read): a bucket standing in the world as a block. It falls
 * when nothing holds it. Its facing says where the mouth points: UP is upright and keeps its contents; a horizontal
 * facing is tilted, so a full bucket spills into the block in front of it and becomes an empty placed bucket. An
 * empty upright bucket fills when water, milk or chocolate milk flows into it from above. Breaking one drops the
 * bucket item. One class for the five registry blocks, the content is a constructor argument.
 * Not done: the spill with a lava pillow (obsidian or
 * cobblestone here) and falling milk entities (milk is a puddle block here, see {@link #tryFill}). (inferred)
 */
public class PlacedBucketBlock extends FallingBlock implements LiquidBlockContainer {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /**
     * Collision per facing: the upright box rotated like the blockstate model (a tilted bucket hangs on the wall behind
     * it with its bottom at the wall and its mouth at the block centre).
     */
    private static final VoxelShape SHAPE_UP = net.minecraft.world.level.block.Block.box(4.5, 1, 4.5, 11.5, 8, 11.5);
    private static final VoxelShape SHAPE_DOWN = net.minecraft.world.level.block.Block.box(4.5, 8, 4.5, 11.5, 15, 11.5);
    private static final VoxelShape SHAPE_NORTH = net.minecraft.world.level.block.Block.box(4.5, 4.5, 8, 11.5, 11.5, 15);
    private static final VoxelShape SHAPE_SOUTH = net.minecraft.world.level.block.Block.box(4.5, 4.5, 1, 11.5, 11.5, 8);
    private static final VoxelShape SHAPE_EAST = net.minecraft.world.level.block.Block.box(1, 4.5, 4.5, 8, 11.5, 11.5);
    private static final VoxelShape SHAPE_WEST = net.minecraft.world.level.block.Block.box(8, 4.5, 4.5, 15, 11.5, 11.5);

    /** The collision and outline box of a placed bucket with this facing. */
    public static VoxelShape shapeFor(Direction facing) {
        return switch (facing) {
            case UP -> SHAPE_UP;
            case DOWN -> SHAPE_DOWN;
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case EAST -> SHAPE_EAST;
            case WEST -> SHAPE_WEST;
        };
    }

    /** What a placed bucket holds. */
    public enum Content { EMPTY, WATER, MILK, CEMENT, CHOCOLATE }

    private final Content content;

    public PlacedBucketBlock(Properties properties, Content content) {
        super(properties.noOcclusion());
        this.content = content;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    public Content content() {
        return content;
    }

    /** The registry block for a content kind. */
    public static net.minecraft.world.level.block.Block block(Content c) {
        return BtcfBlocks.get(switch (c) {
            case EMPTY -> "placed_bucket";
            case WATER -> "placed_water_bucket";
            case MILK -> "placed_milk_bucket";
            case CEMENT -> "placed_cement_bucket";
            case CHOCOLATE -> "placed_milk_chocolate_bucket";
        });
    }

    /** The bucket item a placed bucket gives back. */
    public net.minecraft.world.item.Item item() {
        return switch (content) {
            case EMPTY -> Items.BUCKET;
            case WATER -> Items.WATER_BUCKET;
            case MILK -> Items.MILK_BUCKET;
            case CEMENT -> BtcfItems.get("cement_bucket");
            case CHOCOLATE -> BtcfItems.get("milk_chocolate_bucket");
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapeFor(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState();
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (content != Content.EMPTY && state.getValue(FACING).getAxis().isHorizontal()) {
            level.scheduleTick(pos, this, 2);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.tick(state, level, pos, random); // falls when unsupported
        BlockState now = level.getBlockState(pos);
        if (!now.is(this) || content == Content.EMPTY) return;
        Direction facing = now.getValue(FACING);
        if (!facing.getAxis().isHorizontal()) return;
        if (spillInto(level, pos.relative(facing))) {
            level.setBlock(pos, block(Content.EMPTY).defaultBlockState().setValue(FACING, facing), 3);
        }
    }

    /** Pour the contents at {@code target}; false when the target is solid (BTW attemptToSpillIntoBlock). */
    public boolean spillInto(ServerLevel level, BlockPos target) {
        BlockState at = level.getBlockState(target);
        if (!at.isAir() && !at.canBeReplaced() && at.getFluidState().isEmpty()) return false;
        switch (content) {
            case WATER -> {
                if (level.dimensionType().ultraWarm()) {
                    // BTW effect 2278: a hiss and white clouds where the water boils away
                    io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.WATER_EVAPORATION, target, 0);
                } else if (at.getFluidState().is(Fluids.LAVA) || at.getFluidState().is(Fluids.FLOWING_LAVA)) {
                    level.setBlockAndUpdate(target, at.getFluidState().isSource() ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState());
                    level.playSound(null, target, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F);
                } else if (!(at.getFluidState().is(Fluids.WATER) && at.getFluidState().isSource())) {
                    level.setBlockAndUpdate(target, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 6));
                }
            }
            case MILK -> level.setBlockAndUpdate(target, BtcfBlocks.get("milk_fluid").defaultBlockState());
            case CHOCOLATE -> level.setBlockAndUpdate(target, BtcfBlocks.get("chocolate_milk_fluid").defaultBlockState());
            case CEMENT -> {
                level.playSound(null, target, SoundEvents.GHAST_AMBIENT, SoundSource.BLOCKS, 0.5F, 2.0F);
                level.setBlockAndUpdate(target, ((io.github.neworangecatfish.btcf.cement.CementBlock) BtcfBlocks.get("cement")).source());
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- filling an empty bucket

    private static Content contentOf(Fluid fluid) {
        if (fluid.isSame(Fluids.WATER)) return Content.WATER;
        return null;
    }

    @Override
    public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return content == Content.EMPTY && state.getValue(FACING) == Direction.UP && contentOf(fluid) != null
                && level.getFluidState(pos.above()).getType().isSame(fluid);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        Content c = contentOf(fluid.getType());
        if (c == null || content != Content.EMPTY) return false;
        level.setBlock(pos, block(c).defaultBlockState().setValue(FACING, Direction.UP), 3);
        return true;
    }

    /**
     * Fill an empty upright placed bucket at {@code pos} with milk or chocolate milk. Called by the milk puddle block
     * when a puddle lands on or is placed over an empty bucket (BTW: the empty bucket takes the falling milk entity).
     * Returns true when it filled.
     */
    public static boolean tryFill(Level level, BlockPos pos, Content filling) {
        BlockState s = level.getBlockState(pos);
        if (filling == Content.EMPTY || filling == Content.CEMENT
                || !(s.getBlock() instanceof PlacedBucketBlock b) || b.content != Content.EMPTY || s.getValue(FACING) != Direction.UP) {
            return false;
        }
        level.setBlock(pos, block(filling).defaultBlockState().setValue(FACING, Direction.UP), 3);
        return true;
    }

    // ---------------------------------------------------------------- items

    /**
     * BTW BucketItem placing (PlaceAsBlockItem): the bucket stands on the clicked block (face up on a block that
     * holds it), or hangs tilted on a side face with its mouth pointing away from the wall, where a full one spills.
     * The held stack shrinks by one. Returns false when the target is not free.
     */
    public static boolean placeFromItem(net.minecraft.world.item.context.UseOnContext ctx, Content content) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState clicked = level.getBlockState(pos);
        Direction face = ctx.getClickedFace();
        BlockPos target = clicked.canBeReplaced() ? pos : pos.relative(face);
        BlockState at = level.getBlockState(target);
        if (!at.isAir() && !at.canBeReplaced()) return false;
        Direction facing;
        if (face == Direction.UP || clicked.canBeReplaced()) {
            BlockPos under = target.below();
            facing = level.getBlockState(under).isFaceSturdy(level, under, Direction.UP) ? Direction.UP
                    : ctx.getHorizontalDirection();
        } else {
            facing = face;
        }
        if (!level.isClientSide) {
            level.setBlock(target, block(content).defaultBlockState().setValue(FACING, facing), 11);
            level.playSound(null, target, SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        }
        return true;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of(new ItemStack(item()));
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(item());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return true;
    }
}
