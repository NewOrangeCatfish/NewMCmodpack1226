package io.github.neworangecatfish.btcf.machine.entity;

import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.MachineTags;
import io.github.neworangecatfish.btcf.machine.block.PoweredEntityBlock;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import io.github.neworangecatfish.btcf.recipe.TurntableRecipe;
import io.github.neworangecatfish.btcf.machine.block.TurntableBlock;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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

    /** One turn. Public for tests. */
    public void turn(Level level, BlockPos pos) {
        boolean reverse = level.hasNeighborSignal(pos);
        Rotation rotation = reverse ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_90;
        for (int i = 1; i <= ROTATE_HEIGHT; i++) {
            BlockPos p = pos.above(i);
            BlockState s = level.getBlockState(p);
            if (s.isAir() || s.is(MachineTags.TURNTABLE_IGNORES)) {
                break;
            }
            BlockState rotated = s.rotate(level, p, rotation);
            if (rotated != s) {
                level.setBlock(p, rotated, 3);
            }
        }
        level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.2F, 0.6F);
        advanceRecipe(level, pos);
        setChanged();
    }

    private void advanceRecipe(Level level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState s = level.getBlockState(above);
        Optional<TurntableRecipe> recipe = BtcfRecipes.findTurntable(level, s);
        if (recipe.isEmpty()) {
            craftTurns = 0;
            return;
        }
        craftTurns++;
        if (craftTurns < recipe.get().rotations()) {
            return;
        }
        craftTurns = 0;
        Optional<Block> out = recipe.get().outputBlock();
        if (out.isPresent()) {
            level.setBlock(above, out.get().defaultBlockState(), 3);
        } else if (recipe.get().removesBlock()) {
            level.removeBlock(above, false);
        } else {
            return; // result block is not registered
        }
        Vec3 c = Vec3.atCenterOf(above);
        for (ItemStack extra : recipe.get().ejectedItems()) {
            ItemEntity e = new ItemEntity(level, c.x, c.y + 0.6, c.z, extra.copy());
            e.setPickUpDelay(10);
            level.addFreshEntity(e);
        }
    }
}
