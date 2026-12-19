package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * BTW placed shaft: a stick pushed into soft ground (anything a wooden shovel is efficient against). FACING is the side
 * it is stuck into. No collision, drops a stick, falls out when the ground goes. A shaft stuck in the block below and
 * with something above it carries that block on its tip (small centre hard point up), as in BTW.
 */
public class PlacedShaftBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);
    private static final VoxelShape SUPPORTING = Block.box(7, 0, 7, 9, 16, 9);

    static {
        // BTW boxShaft 0.4375..0.5625 wide, 0.25..1 along the shaft, tilted to every facing (base at the stuck side)
        SHAPES.put(Direction.DOWN, Block.box(7, 4, 7, 9, 16, 9));
        SHAPES.put(Direction.UP, Block.box(7, 0, 7, 9, 12, 9));
        SHAPES.put(Direction.NORTH, Block.box(7, 7, 4, 9, 9, 16));
        SHAPES.put(Direction.SOUTH, Block.box(7, 7, 0, 9, 9, 12));
        SHAPES.put(Direction.WEST, Block.box(4, 7, 7, 16, 9, 9));
        SHAPES.put(Direction.EAST, Block.box(0, 7, 7, 12, 9, 9));
    }

    public PlacedShaftBlock(Properties p) {
        super(p.noOcclusion().noCollission());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        if (s.getValue(FACING) == Direction.DOWN && !g.getBlockState(pos.above()).isAir()) return SUPPORTING;
        return SHAPES.get(s.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        return Shapes.empty();
    }

    @Override
    public VoxelShape getBlockSupportShape(BlockState s, BlockGetter g, BlockPos pos) {
        return s.getValue(FACING) == Direction.DOWN ? SUPPORTING : Shapes.empty();
    }

    /** What a wooden shovel is efficient against: the soft blocks a stick can be pushed into. */
    public static boolean canStickIn(BlockState s) {
        return s.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }

    @Override
    public boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        Direction f = s.getValue(FACING);
        BlockPos anchor = pos.relative(f);
        return canStickIn(level.getBlockState(anchor)) && Block.canSupportCenter(level, anchor, f.getOpposite());
    }

    @Override
    public BlockState updateShape(BlockState s, Direction side, BlockState nState, LevelAccessor level, BlockPos pos, BlockPos nPos) {
        return s.canSurvive(level, pos) ? s : Blocks.AIR.defaultBlockState();
    }

    @Override
    public List<ItemStack> getDrops(BlockState s, LootParams.Builder b) {
        return List.of(new ItemStack(Items.STICK));
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter g, BlockPos pos, BlockState s) {
        return new ItemStack(Items.STICK);
    }

    /** Pushes the stick in {@code stack} into the clicked block's {@code face}; true when a shaft was placed (or would be, on the client). */
    public static boolean tryPlace(Player player, Level level, BlockPos clicked, Direction face, ItemStack stack) {
        if (!stack.is(Items.STICK) || !canStickIn(level.getBlockState(clicked))) return false;
        BlockPos target = clicked.relative(face);
        BlockState there = level.getBlockState(target);
        if (!there.canBeReplaced() || !there.getFluidState().isEmpty()) return false;
        BlockState shaft = BtcfBlocks.get("placed_shaft").defaultBlockState().setValue(FACING, face.getOpposite());
        if (!shaft.canSurvive(level, target)) return false;
        if (!level.isClientSide) {
            level.setBlock(target, shaft, 3);
            SoundTypeHelper.playPlace(level, clicked);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return true;
    }

    public static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        if (e.getFace() == null) return;
        if (tryPlace(e.getEntity(), e.getLevel(), e.getPos(), e.getFace(), e.getItemStack())) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        }
    }

    /** Plays the place sound of the block the stick went into, quietly (BTW 0.5 volume, 0.8 pitch). */
    private static final class SoundTypeHelper {
        static void playPlace(Level level, BlockPos anchor) {
            net.minecraft.sounds.SoundEvent ev = level.getBlockState(anchor).getSoundType().getPlaceSound();
            level.playSound(null, anchor, ev, SoundSource.BLOCKS, 0.5F, 0.8F);
        }
    }
}
