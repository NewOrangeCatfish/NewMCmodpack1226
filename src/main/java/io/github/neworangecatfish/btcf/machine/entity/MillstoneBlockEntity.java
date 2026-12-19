package io.github.neworangecatfish.btcf.machine.entity;

import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.block.PoweredEntityBlock;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import io.github.neworangecatfish.btcf.recipe.BulkRecipe;
import io.github.neworangecatfish.btcf.recipe.BulkSystem;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenuKind;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Mill stone logic (BTW CE: 200 ticks per item, one item in the slot, output thrown out of a random side, jammed if the
 * item has no recipe, netherrack makes nearby players sick).
 */
public class MillstoneBlockEntity extends MachineBlockEntity {
    public static final int GRIND_TICKS = 200;
    public static final int NAUSEA_INTERVAL = 40;
    public static final int NAUSEA_DURATION = 120;
    public static final double NAUSEA_RANGE = 10.0;

    /** What the stone currently holds. */
    public enum Contents { EMPTY, GRINDING, NETHERRACK, JAMMED }

    private int progress;
    private Contents contents = Contents.EMPTY;
    private BulkRecipe recipe;
    private boolean dirty = true;

    public MillstoneBlockEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.MILLSTONE_BE.get(), pos, state, MachineMenuKind.MILLSTONE);
    }

    public int progress() {
        return progress;
    }

    public Contents contents() {
        return contents;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        dirty = true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return getItem(0).isEmpty();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Progress", progress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        progress = tag.getInt("Progress");
        dirty = true;
    }

    private void validate(Level level) {
        dirty = false;
        ItemStack stack = getItem(0);
        if (stack.isEmpty()) {
            progress = 0;
            recipe = null;
            contents = Contents.EMPTY;
            return;
        }
        Optional<BulkRecipe> found = BtcfRecipes.findBulk(level, BulkSystem.MILL_STONE, java.util.List.of(stack));
        if (found.isEmpty()) {
            progress = 0;
            recipe = null;
            contents = Contents.JAMMED;
        } else {
            recipe = found.get();
            contents = stack.is(Items.NETHERRACK) ? Contents.NETHERRACK : Contents.GRINDING;
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MillstoneBlockEntity be) {
        if (be.dirty) {
            be.validate(level);
        }
        if (be.recipe == null || !PoweredEntityBlock.isOn(state)) {
            return;
        }
        be.progress++;
        if (be.progress == 1) {
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.MILLSTONE_GRIND, pos,
                    be.contents == Contents.NETHERRACK ? 4 : 1);
        }
        if (be.contents == Contents.NETHERRACK && level.getGameTime() % NAUSEA_INTERVAL == 0) {
            be.nauseate(level, pos);
        }
        if (be.progress >= GRIND_TICKS) {
            be.grind(level, pos);
        }
    }

    private void nauseate(Level level, BlockPos pos) {
        AABB range = new AABB(pos).inflate(NAUSEA_RANGE);
        for (Player player : level.getEntitiesOfClass(Player.class, range)) {
            nauseate(player, pos);
        }
    }

    /** Nausea for one player within 10 blocks on each axis, never for creative or spectator players. Public for tests. */
    public static boolean nauseate(Player player, BlockPos pos) {
        if (player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (Math.abs(player.getX() - (pos.getX() + 0.5)) > NAUSEA_RANGE || Math.abs(player.getY() - (pos.getY() + 0.5)) > NAUSEA_RANGE
                || Math.abs(player.getZ() - (pos.getZ() + 0.5)) > NAUSEA_RANGE) {
            return false;
        }
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_DURATION, 0, true, true));
        return true;
    }

    private void grind(Level level, BlockPos pos) {
        progress = 0;
        BulkRecipe r = recipe;
        setItem(0, ItemStack.EMPTY);
        if (r != null) {
            for (ItemStack out : r.outputs()) {
                eject(level, pos, out.copy());
            }
        }
        dirty = true;
    }

    /** Throws a stack out of a random horizontal side with a small random speed and a 10 tick pickup delay. */
    public static void eject(Level level, BlockPos pos, ItemStack stack) {
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(level.random);
        Vec3 origin = Vec3.atCenterOf(pos).add(side.getStepX() * 0.65, -0.05, side.getStepZ() * 0.65);
        ItemEntity entity = new ItemEntity(level, origin.x, origin.y, origin.z, stack);
        entity.setDeltaMovement(side.getStepX() * 0.06 + level.random.nextGaussian() * 0.02, 0.1 + level.random.nextGaussian() * 0.02,
                side.getStepZ() * 0.06 + level.random.nextGaussian() * 0.02);
        entity.setPickUpDelay(10);
        level.addFreshEntity(entity);
    }
}
