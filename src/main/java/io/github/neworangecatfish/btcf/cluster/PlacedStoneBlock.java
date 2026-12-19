package io.github.neworangecatfish.btcf.cluster;

import io.github.neworangecatfish.btcf.brick.BrickSupport;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * BTW PlacedStoneBlock + ClusterBlock (read): up to four stone pieces lie in the four corners of one cell, flags
 * {@code sw, se, ne, nw} (BTW metadata bits 1, 2, 4, 8). Right clicking with the same piece on the cluster (or on a block
 * next to it) fills the corner under the click; an empty hand takes the piece under the click out again; breaking it drops
 * one piece per corner. It needs a solid floor, has no collision, and a turntable turns the corners. Differences: the
 * shape is the quarter-cell box of each corner (BTW has three look variants by position, the models do, the selection
 * box does not); the BTW dispenser pickup and "convert" tool actions are not ported.
 */
public class PlacedStoneBlock extends Block {
    public static final BooleanProperty SW = BooleanProperty.create("sw");
    public static final BooleanProperty SE = BooleanProperty.create("se");
    public static final BooleanProperty NE = BooleanProperty.create("ne");
    public static final BooleanProperty NW = BooleanProperty.create("nw");
    /** BTW mask order 1, 2, 4, 8. */
    public static final BooleanProperty[] CORNERS = {SW, SE, NE, NW};
    private static final double HEIGHT = 3.0;
    private static final VoxelShape[] BOX = {
            Block.box(0, 0, 8, 8, HEIGHT, 16), Block.box(8, 0, 8, 16, HEIGHT, 16), Block.box(8, 0, 0, 16, HEIGHT, 8), Block.box(0, 0, 0, 8, HEIGHT, 8)};

    private final Supplier<Item> piece;

    public PlacedStoneBlock(Properties properties, Supplier<Item> piece) {
        super(properties.noOcclusion().noCollission().instabreak());
        this.piece = piece;
        registerDefaultState(stateDefinition.any().setValue(SW, true).setValue(SE, false).setValue(NE, false).setValue(NW, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SW, SE, NE, NW);
    }

    public Item piece() {
        return piece.get();
    }

    /** Index into {@link #CORNERS} for a click inside the cell (BTW getMaskFromOffset). */
    public static int cornerAt(double fracX, double fracZ) {
        boolean east = fracX > 0.5, south = fracZ > 0.5;
        if (!east && !south) return 3;
        if (east && !south) return 2;
        return east ? 1 : 0;
    }

    private static int cornerOf(Vec3 click) {
        return cornerAt(click.x - Math.floor(click.x), click.z - Math.floor(click.z));
    }

    public static int count(BlockState state) {
        int n = 0;
        for (BooleanProperty c : CORNERS) if (state.getValue(c)) n++;
        return n;
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext ctx) {
        return ctx.getItemInHand().is(piece.get()) && !state.getValue(CORNERS[cornerOf(ctx.getClickLocation())]);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState there = ctx.getLevel().getBlockState(ctx.getClickedPos());
        BlockState base = there.is(this) ? there : defaultBlockState().setValue(SW, false);
        return base.setValue(CORNERS[cornerOf(ctx.getClickLocation())], true);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        VoxelShape s = Shapes.empty();
        for (int i = 0; i < 4; i++) if (state.getValue(CORNERS[i])) s = Shapes.or(s, BOX[i]);
        return s.isEmpty() ? BOX[0] : s;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && !canSurvive(state, level, pos)) level.destroyBlock(pos, true);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        int corner = cornerAt(hit.getLocation().x - pos.getX(), hit.getLocation().z - pos.getZ());
        if (!state.getValue(CORNERS[corner])) return InteractionResult.PASS;
        if (!level.isClientSide) {
            BlockState next = state.setValue(CORNERS[corner], false);
            ItemStack stack = new ItemStack(piece.get());
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            if (count(next) == 0) level.removeBlock(pos, false);
            else level.setBlock(pos, next, 3);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * BTW ClusterBlock.convertBlock and PlacedStoneBlock.decrementClusterCount: take the highest occupied corner out (mask 8
     * first) and return the state without it, or air when it was the last one.
     */
    public static BlockState withoutTopCorner(BlockState state) {
        for (int i = 3; i >= 0; i--) {
            if (state.getValue(CORNERS[i])) return state.setValue(CORNERS[i], false);
        }
        return state;
    }

    /** A turntable turns the four corners a quarter (BTW rotateAroundJAxis shifts the bit mask). */
    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        int steps = switch (rotation) {
            case CLOCKWISE_90 -> 1;
            case CLOCKWISE_180 -> 2;
            case COUNTERCLOCKWISE_90 -> 3;
            default -> 0;
        };
        // clockwise seen from above: nw to ne to se to sw to nw; CORNERS order is sw, se, ne, nw
        BlockState out = state;
        for (int i = 0; i < 4; i++) {
            int to = Math.floorMod(i + 3 * steps, 4); // sw(0) -> nw(3) -> ne(2) -> se(1) -> sw(0)
            out = out.setValue(CORNERS[to], state.getValue(CORNERS[i]));
        }
        return out;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(piece.get());
    }

    /** Placement sound (BTW onSuccessfulCombination plays the step sound at pitch 0.8). */
    public static void playCombine(Level level, BlockPos pos, BlockState state) {
        level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
    }
}
