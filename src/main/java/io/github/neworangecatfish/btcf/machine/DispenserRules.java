package io.github.neworangecatfish.btcf.machine;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.endgame.soul.Possession;
import io.github.neworangecatfish.btcf.machine.entity.BlockDispenserBlockEntity;
import java.util.ArrayList;
import java.util.List;
import io.github.neworangecatfish.btcf.item.ArrowItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockSourceImpl;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * What the BTW block dispenser does besides placing blocks (BlockDispenserBlock and the per item
 * {@code onItemUsedByBlockDispenser} overrides): throw projectile items through the vanilla dispenser behaviours, take the
 * block in front back into its inventory by BTW's rules, and "eat" a wolf or a sheep standing in front.
 */
public final class DispenserRules {
    private DispenserRules() {}

    /** The vanilla behaviour table is private (no access transformer here): find the static map by its type. */
    @SuppressWarnings("unchecked")
    private static final java.util.Map<Item, DispenseItemBehavior> REGISTRY = findRegistry();

    private static java.util.Map<Item, DispenseItemBehavior> findRegistry() {
        for (java.lang.reflect.Field f : DispenserBlock.class.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers()) && java.util.Map.class.isAssignableFrom(f.getType())) {
                try {
                    f.setAccessible(true);
                    return (java.util.Map<Item, DispenseItemBehavior>) f.get(null);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("cannot read the dispenser behaviour table", e);
                }
            }
        }
        throw new IllegalStateException("dispenser behaviour table not found");
    }

    // ------------------------------------------------------------------ throwing

    /**
     * BTW registers dispenser behaviours for its broadhead and rotten arrows (BTWDispenserBehaviorManager); the vanilla
     * dispenser and the block dispenser both shoot them through the vanilla registry. Soul urn and mortar are registered by
     * the end game and cooking code, dynamite and the mining charge do not exist yet.
     */
    public static void registerArrowBehaviours() {
        arrowBehaviour("rotten_arrow", arrow -> {
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.addTag(ArrowItems.ROTTEN_TAG);
        });
        arrowBehaviour("broadhead_arrow", arrow -> arrow.setBaseDamage(arrow.getBaseDamage() * ArrowItems.BROADHEAD_DAMAGE));
    }

    private static void arrowBehaviour(String id, java.util.function.Consumer<Arrow> tune) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation("btcf", id));
        if (item == net.minecraft.world.item.Items.AIR) {
            return;
        }
        DispenserBlock.registerBehavior(item, new AbstractProjectileDispenseBehavior() {
            @Override
            protected Projectile getProjectile(Level level, Position pos, ItemStack stack) {
                Arrow arrow = new Arrow(level, pos.x(), pos.y(), pos.z());
                arrow.pickup = AbstractArrow.Pickup.ALLOWED;
                tune.accept(arrow);
                return arrow;
            }
        });
    }

    /**
     * Fires a whitelisted non-block item (eggs, snowballs, arrows, potions, soul urn, dynamite...) the way the vanilla
     * dispenser would. Returns true if one was used up.
     */
    public static boolean throwItem(ServerLevel level, BlockPos dispenserPos, BlockDispenserBlockEntity be, int slot) {
        ItemStack stack = be.getItem(slot);
        if (stack.isEmpty() || !stack.is(MachineTags.DISPENSER_THROWS)) {
            return false;
        }
        DispenseItemBehavior behaviour = REGISTRY.get(stack.getItem());
        if (behaviour == null || behaviour == DispenseItemBehavior.NOOP || behaviour.getClass() == net.minecraft.core.dispenser.DefaultDispenseItemBehavior.class) {
            return false;
        }
        int before = stack.getCount();
        ItemStack rest = behaviour.dispense(new BlockSourceImpl(level, dispenserPos), stack);
        be.setItem(slot, rest);
        return rest.isEmpty() || rest.getCount() < before;
    }

    // ------------------------------------------------------------------ taking blocks back

    /** True if the dispenser deletes this block when it takes it (BTW isBlockDestroyedByBlockDispenser: the lava pillow). */
    public static boolean isDestroyed(BlockState state) {
        return state.is(MachineTags.DISPENSER_DESTROYS);
    }

    /**
     * The items a dispenser gets for the block in front, or null if it cannot take it. BTW: the block as an item, except
     * unbreakable blocks, blocks it cannot pick up (cement), and crops that are not ripe (a ripe crop gives its harvest).
     */
    public static List<ItemStack> retrieved(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.is(MachineTags.DISPENSER_KEEPS) || state.getDestroySpeed(level, pos) < 0
                || !state.getFluidState().isEmpty() || level.getBlockEntity(pos) != null) {
            return null;
        }
        List<ItemStack> out = new ArrayList<>();
        if (state.getBlock() instanceof CropBlock crop) {
            if (!crop.isMaxAge(state)) {
                return null;
            }
            for (ItemStack drop : Block.getDrops(state, level, pos, null)) {
                out.add(drop);
            }
            return out.isEmpty() ? null : out;
        }
        ItemStack stack = new ItemStack(state.getBlock());
        if (stack.isEmpty()) {
            return null;
        }
        out.add(stack);
        return out;
    }

    /** Called after the block was taken (or destroyed): the lava pillow turns into lava. */
    public static void onRemoved(ServerLevel level, BlockPos pos, BlockState state) {
        level.removeBlock(pos, false);
        if (!state.is(MachineTags.DISPENSER_DESTROYS)) {
            return;
        }
        level.levelEvent(2001, pos, Block.getId(state));
        boolean water = false;
        for (Direction d : Direction.values()) {
            if (d != Direction.DOWN && level.getFluidState(pos.relative(d)).is(net.minecraft.tags.FluidTags.WATER)) {
                water = true;
            }
        }
        if (water) {
            return;
        }
        level.setBlock(pos, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 1), 3);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos n = pos.relative(d);
            if (level.getBlockState(n).isAir()) {
                level.setBlock(n, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 2), 3);
            }
        }
    }

    // ------------------------------------------------------------------ eating entities

    /**
     * An entity in the target cell that the dispenser consumes. A wolf becomes a companion cube in the inventory, a
     * sheep that can be sheared is sheared into the inventory. Returns true if something was consumed.
     */
    public static boolean consumeEntity(ServerLevel level, BlockPos dispenserPos, BlockPos target, BlockDispenserBlockEntity be) {
        for (Entity e : level.getEntities((Entity) null, new AABB(target), x -> x.isAlive())) {
            if (e instanceof Wolf wolf && wolf.getType() == net.minecraft.world.entity.EntityType.WOLF) {
                Item cube = BuiltInRegistries.ITEM.get(new ResourceLocation("btcf", "companion_cube"));
                if (cube != net.minecraft.world.item.Items.AIR && be.addItem(new ItemStack(cube)).isEmpty()) {
                    fire(level, dispenserPos, e);
                    level.playSound(null, target, SoundEvents.WOLF_WHINE, SoundSource.BLOCKS, 1.0F, 0.8F);
                    wolf.discard();
                    return true;
                }
            } else if (e instanceof Sheep sheep && sheep.readyForShearing()) {
                DyeColor color = sheep.getColor();
                ItemStack wool = new ItemStack(woolItem(color), 1 + level.random.nextInt(3));
                if (be.roomFor(wool, 0, be.getContainerSize() - 1) >= wool.getCount()) {
                    fire(level, dispenserPos, e);
                    sheep.setSheared(true);
                    be.addItem(wool);
                    level.playSound(null, target, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
                    return true;
                }
            }
        }
        return false;
    }

    private static Item woolItem(DyeColor color) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation("minecraft", color.getName() + "_wool"));
    }

    private static void fire(ServerLevel level, BlockPos pos, Entity entity) {
        String id = String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
        boolean fully = entity instanceof net.minecraft.world.entity.Mob m && Possession.isFullyPossessed(m);
        BtcfAdvancementApi.fireNear(level, pos, 16.0, "entity_eaten_by_block_dispenser",
                BtcfAdvancementApi.facts("entity", id, "fully_possessed", String.valueOf(fully), "airborne", String.valueOf(!entity.onGround())));
    }
}
