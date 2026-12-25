package io.github.neworangecatfish.btcf.log;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * BTW work stump. A stump log shaped with an iron or diamond chisel becomes an unfinished work stump, a second chisel break
 * finishes it, and a finished one is a 3x3 crafting station (BTW opens the workbench menu when nothing solid sits above it).
 * Any other break turns it into a chewed stump. Hardness 1.25 x 3.
 */
public class WorkStumpBlock extends Block {
    public static final BooleanProperty FINISHED = BooleanProperty.create("finished");
    /** Index into {@link LogChewing#WOODS}: oak, spruce, birch, jungle (BTW keeps it in the low metadata bits). */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty WOOD =
            net.minecraft.world.level.block.state.properties.IntegerProperty.create("wood", 0, 3);

    public WorkStumpBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FINISHED, true).setValue(WOOD, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FINISHED, WOOD);
    }

    @Override
    public float getDestroyProgress(BlockState s, Player player, BlockGetter g, BlockPos pos) {
        return super.getDestroyProgress(s, player, g, pos) / 3.0F;
    }

    @Override
    public InteractionResult use(BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // An unfinished or covered stump must let the click through (placing a block or torch against it).
        if (!s.getValue(FINISHED) || level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), net.minecraft.core.Direction.DOWN)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        player.openMenu(menu(level, pos));
        return InteractionResult.CONSUME;
    }

    private static MenuProvider menu(Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inv, p) -> new CraftingMenu(id, inv, ContainerLevelAccess.create(level, pos)) {
            @Override
            public boolean stillValid(Player player) {
                return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
            }
        }, Component.translatable("container.crafting"));
    }

    @Override
    public int getFlammability(BlockState s, BlockGetter level, BlockPos pos, net.minecraft.core.Direction face) {
        return 5;
    }

    @Override
    public int getFireSpreadSpeed(BlockState s, BlockGetter level, BlockPos pos, net.minecraft.core.Direction face) {
        return 5;
    }
}
