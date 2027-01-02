package io.github.neworangecatfish.btcf.machine.entity;

import io.github.neworangecatfish.btcf.power.MechPower;
import io.github.neworangecatfish.btcf.power.GearBoxBlock;
import io.github.neworangecatfish.btcf.power.AnchorBlock;
import io.github.neworangecatfish.btcf.machine.block.SawBlock;
import io.github.neworangecatfish.btcf.machine.block.LensBlock;
import io.github.neworangecatfish.btcf.heat.block.BellowsBlock;
import io.github.neworangecatfish.btcf.automation.CompanionSlabBlock;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.MachineTags;
import io.github.neworangecatfish.btcf.machine.block.PoweredEntityBlock;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import io.github.neworangecatfish.btcf.recipe.TurntableRecipe;
import io.github.neworangecatfish.btcf.machine.block.TurntableBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Turntable logic. While powered it counts ticks; every {@code TICKS_BY_SETTING[setting]} ticks it makes one turn:
 * the two blocks above are rotated by a quarter turn (redstone power reverses the direction) and the block directly
 * above advances its turntable recipe (e.g. unfired clay to pottery after 8 turns).
 */
public class TurntableBlockEntity extends BlockEntity {
    /** Ticks per turn for switch settings 0 to 3 (data/machines.json: only these four of the 11 table entries are reachable). */
    public static final int[] TICKS_BY_SETTING = {10, 20, 40, 80};
    public static final int ROTATE_HEIGHT = 2;
    public static final int LOADED_AREA_RADIUS = 9;

    private int tickCounter;
    private int craftTurns;

    public TurntableBlockEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.TURNTABLE_BE.get(), pos, state);
    }

    public int craftTurns() {
        return craftTurns;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("TickCounter", tickCounter);
        tag.putInt("CraftTurns", craftTurns);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        tickCounter = tag.getInt("TickCounter");
        craftTurns = tag.getInt("CraftTurns");
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TurntableBlockEntity be) {
        if (!PoweredEntityBlock.isOn(state) || !level.isAreaLoaded(pos, LOADED_AREA_RADIUS)) {
            return;
        }
        be.tickCounter++;
        if (be.tickCounter >= TICKS_BY_SETTING[state.getValue(TurntableBlock.SETTING)]) {
            be.tickCounter = 0;
            be.turn(level, pos);
        }
    }

    /**
     * One turn. Public for tests. BTW (TurntableTileEntity.rotateTurntable, CC BY 4.0, rules only): the block above turns if
     * it can, a solid block swings what hangs on its sides and passes the turn on to the second block, and a block with a
     * turntable recipe counts the turn.
     */
    public void turn(Level level, BlockPos pos) {
        boolean reverse = level.hasNeighborSignal(pos);
        Rotation rotation = reverse ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_90;
        boolean crafting = false;
        for (int i = 1; i <= ROTATE_HEIGHT; i++) {
            BlockPos p = pos.above(i);
            BlockState s = level.getBlockState(p);
            if (s.isAir() || s.is(MachineTags.TURNTABLE_IGNORES)) {
                break;
            }
            BlockState rotated = s.rotate(level, p, rotation);
            Optional<TurntableRecipe> recipe = BtcfRecipes.findTurntable(level, s);
            boolean sideways = transmitsSideways(level, p, s);
            boolean up = transmitsUp(level, p, s);
            if (!canRotate(s) || rotated == s && recipe.isEmpty() && !sideways && !up) {
                break; // cannot turn: it stays, and so does everything above it
            }
            if (rotated != s) {
                level.setBlock(p, rotated, 3);
                cutAxles(level, p);
            }
            if (sideways) {
                swingAttachedBlocks(level, p, rotation);
            }
            if (recipe.isPresent() && !crafting) {
                crafting = true;
                advanceRecipe(level, p, recipe.get());
            }
            if (!up) {
                break;
            }
        }
        if (!crafting) {
            craftTurns = 0;
        }
        level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.2F, 0.6F);
        setChanged();
    }

    /** BTW: a few blocks never turn. */
    private static boolean canRotate(BlockState s) {
        Block b = s.getBlock();
        if (b instanceof LensBlock || b instanceof TurntableBlock || b instanceof CompanionSlabBlock) return false;
        if (b instanceof SawBlock && s.getValue(SawBlock.FACING) == Direction.DOWN) return false;
        return !(b instanceof AnchorBlock && s.getValue(AnchorBlock.FACING) == Direction.DOWN);
    }

    private static boolean transmitsSideways(Level level, BlockPos pos, BlockState s) {
        return s.isRedstoneConductor(level, pos) || s.is(MachineTags.TURNTABLE_TRANSMITS_SIDEWAYS);
    }

    private static boolean transmitsUp(Level level, BlockPos pos, BlockState s) {
        if (s.getBlock() instanceof SawBlock) return s.getValue(SawBlock.FACING).getAxis().isHorizontal();
        if (s.is(MachineTags.TURNTABLE_STOPS_HERE)) return false;
        return s.isRedstoneConductor(level, pos) || s.is(MachineTags.TURNTABLE_TRANSMITS_UP);
    }

    /** BTW: turning a saw, gear box or bellows wrenches the powered axles off its sides. */
    private static void cutAxles(Level level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        Block b = s.getBlock();
        if (!(b instanceof SawBlock || b instanceof GearBoxBlock || b instanceof BellowsBlock)) return;
        MechPower.destroyHorizontallyAttachedAxles(level, pos);
        BlockState now = level.getBlockState(pos);
        if (now.getBlock() instanceof GearBoxBlock && now.getValue(GearBoxBlock.ON)) {
            level.setBlock(pos, now.setValue(GearBoxBlock.ON, false), 3);
        }
    }

    /** True for a block hung on the side of another one (wall torch, ladder, wall sign, wall button or lever). */
    public static boolean isHungOnSide(BlockState state, Direction side) {
        if (state.is(MachineTags.TURNTABLE_SWINGS)) {
            return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && state.getValue(BlockStateProperties.HORIZONTAL_FACING) == side;
        }
        Block b = state.getBlock();
        if (b instanceof WallTorchBlock || b instanceof RedstoneWallTorchBlock || b instanceof LadderBlock || b instanceof WallSignBlock
                || b instanceof WallBannerBlock || b instanceof WallSkullBlock) {
            return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && state.getValue(BlockStateProperties.HORIZONTAL_FACING) == side;
        }
        if (b instanceof FaceAttachedHorizontalDirectionalBlock && state.hasProperty(BlockStateProperties.ATTACH_FACE)) {
            return state.getValue(BlockStateProperties.ATTACH_FACE) == AttachFace.WALL
                    && state.getValue(FaceAttachedHorizontalDirectionalBlock.FACING) == side;
        }
        return false;
    }

    /**
     * Moves the blocks hung on the four sides of {@code center} one quarter turn round it. All of them are lifted off
     * first, then put down again; one whose new place is taken (or cannot hold it) drops as an item where it was.
     */
    public static void swingAttachedBlocks(Level level, BlockPos center, Rotation rotation) {
        record Moving(BlockPos from, BlockState state, BlockPos to, BlockState turned) {}
        List<Moving> moving = new ArrayList<>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos from = center.relative(side);
            BlockState hung = level.getBlockState(from);
            if (hung.isAir() || !isHungOnSide(hung, side)) {
                continue;
            }
            Direction to = rotation.rotate(side);
            moving.add(new Moving(from, hung, center.relative(to), hung.rotate(level, from, rotation)));
        }
        for (Moving m : moving) {
            level.setBlock(m.from, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        for (Moving m : moving) {
            BlockState there = level.getBlockState(m.to);
            if ((there.isAir() || there.canBeReplaced()) && m.turned.canSurvive(level, m.to)) {
                level.setBlock(m.to, m.turned, 3);
            } else if (level instanceof ServerLevel sl) {
                Block.dropResources(m.state, sl, m.from);
            }
        }
    }

    private void advanceRecipe(Level level, BlockPos above, TurntableRecipe recipe) {
        craftTurns++;
        if (craftTurns < recipe.rotations()) {
            return;
        }
        craftTurns = 0;
        Optional<Block> out = recipe.outputBlock();
        if (out.isPresent()) {
            level.setBlock(above, out.get().defaultBlockState(), 3);
        } else if (recipe.removesBlock()) {
            level.removeBlock(above, false);
        } else {
            return; // result block is not registered
        }
        Vec3 c = Vec3.atCenterOf(above);
        for (ItemStack extra : recipe.ejectedItems()) {
            ItemEntity e = new ItemEntity(level, c.x, c.y + 0.6, c.z, extra.copy());
            e.setPickUpDelay(10);
            level.addFreshEntity(e);
        }
    }
}
