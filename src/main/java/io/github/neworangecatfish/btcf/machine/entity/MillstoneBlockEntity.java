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
    /** Ticks between two puffs while grinding (inferred: BTW's random display tick comes about this often). */
    public static final int PUFF_INTERVAL = 30;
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
        // BTW: every contents change with a whole companion cube inside makes the wolf whine (method_543).
        if (level != null && !level.isClientSide && containsWholeCompanionCube()) {
            io.github.neworangecatfish.btcf.automation.CompanionCubeBlock.whine(level, worldPosition);
        }
    }

    /** BTW getCurrentGrindingType: 0 empty, 1 grinding, 2 netherrack, 3 a whole companion cube, 4 jammed. */
    public int grindType() {
        return switch (contents) {
            case EMPTY -> 0;
            case JAMMED -> 4;
            case NETHERRACK -> 2;
            case GRINDING -> containsWholeCompanionCube() ? 3 : 1;
        };
    }

    /** True when slot 0 holds a companion cube item (the slab is a different item). */
    public boolean containsWholeCompanionCube() {
        ItemStack stack = getItem(0);
        return !stack.isEmpty() && stack.getItem() == net.minecraft.core.registries.BuiltInRegistries.ITEM
                .get(new net.minecraft.resources.ResourceLocation("btcf", "companion_cube"));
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
        if (!PoweredEntityBlock.isOn(state)) {
            return;
        }
        // BTW emits the puffs and the rumble from the block's random display tick for as long as it turns, loaded or not
        if (level.getGameTime() % PUFF_INTERVAL == 0) {
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.MILLSTONE_GRIND, pos, be.grindType());
        }
        if (be.recipe == null) {
            return;
        }
        be.progress++;
        // saved with the chunk only if the chunk is marked; not setChanged(), which would look the recipe up again
        level.blockEntityChanged(pos);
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
        if (containsWholeCompanionCube() && level instanceof net.minecraft.server.level.ServerLevel sl) {
            // BTW effect 2242: hearts and a whine at the mill stone as the cube goes in.
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 7, 0.4, 0.3, 0.4, 0.02);
            io.github.neworangecatfish.btcf.automation.CompanionCubeBlock.whine(level, pos);
        }
        ItemStack left = getItem(0).copy(); // only one goes in by hand; anything above that is kept
        left.shrink(1);
        setItem(0, left);
        if (r != null) {
            for (ItemStack out : r.outputs()) {
                eject(level, pos, out.copy());
            }
        }
        dirty = true;
    }

    /** A click on a loaded stone gets the item back, out of the side clicked. */
    public void ejectContents(Level level, BlockPos pos, Direction face) {
        ItemStack stack = removeItemNoUpdate(0);
        progress = 0;
        setChanged();
        if (!stack.isEmpty()) {
            ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5 + face.getStepX() * 0.65, pos.getY() + 0.45,
                    pos.getZ() + 0.5 + face.getStepZ() * 0.65, stack);
            entity.setDeltaMovement(face.getStepX() * 0.06, 0.1, face.getStepZ() * 0.06);
            entity.setPickUpDelay(10);
            level.addFreshEntity(entity);
        }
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
