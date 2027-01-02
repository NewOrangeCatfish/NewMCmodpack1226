package io.github.neworangecatfish.btcf.machine;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.automation.MiningChargeEntity;
import io.github.neworangecatfish.btcf.log.ChewedLogBlock;
import io.github.neworangecatfish.btcf.log.LogChewing;
import io.github.neworangecatfish.btcf.log.WorkStumpBlock;
import io.github.neworangecatfish.btcf.endgame.soul.Possession;
import io.github.neworangecatfish.btcf.machine.entity.BlockDispenserBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockSourceImpl;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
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

    // ------------------------------------------------------------------ effects (BTW world events)

    /** Effect 2241: ten puffs of smoke leaving the front face of the dispenser. */
    public static void smoke(ServerLevel level, BlockPos pos, Direction facing) {
        double x = pos.getX() + 0.5 + facing.getStepX() * 0.6;
        double y = pos.getY() + 0.5 + facing.getStepY() * 0.6;
        double z = pos.getZ() + 0.5 + facing.getStepZ() * 0.6;
        for (int i = 0; i < 10; i++) {
            double speed = level.random.nextDouble() * 0.2 + 0.01;
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
                    x + facing.getStepX() * 0.01 + (level.random.nextDouble() - 0.5) * (facing.getStepX() * 0.5),
                    y + facing.getStepY() * 0.01 + (level.random.nextDouble() - 0.5) * 0.5,
                    z + facing.getStepZ() * 0.01 + (level.random.nextDouble() - 0.5) * (facing.getStepZ() * 0.5),
                    0, facing.getStepX() * speed, facing.getStepY() * speed - 0.03, facing.getStepZ() * speed, 1.0);
        }
    }

    // ------------------------------------------------------------------ throwing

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

    /**
     * BTW MiningChargeBlockItem.onItemUsedByBlockDispenser: the charge does not become a block, it is lit as an entity
     * in the cell in front, facing the way the dispenser faces. Returns true if the item in the slot was one.
     */
    public static boolean dispenseMiningCharge(ServerLevel level, BlockPos dispenserPos, Direction facing, BlockDispenserBlockEntity be, int slot) {
        ItemStack stack = be.getItem(slot);
        if (stack.isEmpty() || stack.getItem() != BuiltInRegistries.ITEM.get(new ResourceLocation("btcf", "mining_charge"))) {
            return false;
        }
        MiningChargeEntity charge = new MiningChargeEntity(level, dispenserPos.relative(facing), facing, MiningChargeEntity.DEFAULT_FUSE);
        level.addFreshEntity(charge);
        level.playSound(null, dispenserPos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
        stack.shrink(1);
        return true;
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
        if (state.getBlock() instanceof io.github.neworangecatfish.btcf.torch.FiniteTorchBlock
                || state.getBlock() instanceof io.github.neworangecatfish.btcf.torch.FiniteWallTorchBlock) {
            // BTW FiniteBurningTorchBlock.getStackRetrievedByBlockDispenser: the torch item with its remaining burn time (a spent torch: nothing)
            ItemStack torch = io.github.neworangecatfish.btcf.torch.FiniteTorch.stackFor(level, pos, state);
            return torch.isEmpty() ? null : new java.util.ArrayList<>(List.of(torch));
        }
        if (state.getBlock() instanceof io.github.neworangecatfish.btcf.cluster.PlacedStoneBlock cluster) {
            // BTW ClusterBlock.getStackRetrievedByBlockDispenser: all the pieces of the cluster in one stack
            return new ArrayList<>(List.of(new ItemStack(cluster.piece(), io.github.neworangecatfish.btcf.cluster.PlacedStoneBlock.count(state))));
        }
        if (state.isAir() || state.is(MachineTags.DISPENSER_KEEPS) || state.getDestroySpeed(level, pos) < 0
                || !state.getFluidState().isEmpty() || level.getBlockEntity(pos) != null) {
            return null;
        }
        if (state.getBlock() instanceof CakeBlock && state.getValue(CakeBlock.BITES) > 0) {
            return null; // a bitten cake would come back whole
        }
        if (state.getBlock() instanceof io.github.neworangecatfish.btcf.farm.BtcfCropBlock plant && !plant.isFullyGrown(state)) {
            return null; // BTW: only a ripe crop can be taken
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
        ItemStack stack = stackFor(state);
        if (stack.isEmpty()) {
            return null;
        }
        stack.setCount(pieces(state));
        keepChewing(state, stack);
        out.add(stack);
        return out;
    }

    /** How many items the block in front is made of: a double slab, a cluster of candles, layers of snow. */
    private static int pieces(BlockState state) {
        if (state.getBlock() instanceof SlabBlock) {
            return state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE ? 2 : 1;
        }
        for (IntegerProperty stacked : STACKED) {
            if (state.hasProperty(stacked)) {
                return state.getValue(stacked);
            }
        }
        return 1;
    }

    private static final List<IntegerProperty> STACKED = List.of(BlockStateProperties.CANDLES, BlockStateProperties.PICKLES,
            BlockStateProperties.EGGS, BlockStateProperties.LAYERS, BlockStateProperties.FLOWER_AMOUNT,
            io.github.neworangecatfish.btcf.extras.CandleBlock.COUNT);

    /**
     * A chewed log keeps how far it was chewed (BTW keeps it in the item's metadata, and a chewed stump comes out as a
     * plain chewed log). Without this the dispenser handed back a new log to chew again, for sticks and saw dust for ever.
     */
    private static void keepChewing(BlockState state, ItemStack stack) {
        if (!(state.getBlock() instanceof ChewedLogBlock)) {
            return;
        }
        int damage = state.getValue(ChewedLogBlock.DAMAGE);
        if (damage > 0) {
            CompoundTag tag = new CompoundTag();
            tag.putString(ChewedLogBlock.DAMAGE.getName(), Integer.toString(damage));
            stack.getOrCreateTag().put(BlockItem.BLOCK_STATE_TAG, tag);
        }
    }

    /**
     * The item a taken block turns into. BTW: the block itself with its metadata; a work stump gives the log of its wood
     * (it asks the log block); a wall torch has no item of its own, it gives the standing torch.
     */
    private static ItemStack stackFor(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof WorkStumpBlock && state.hasProperty(WorkStumpBlock.WOOD)) {
            String wood = LogChewing.WOODS[state.getValue(WorkStumpBlock.WOOD)];
            return new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation("minecraft", wood + "_log")));
        }
        ItemStack stack = new ItemStack(block);
        if (stack.isEmpty()) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            String base = id.getPath().replace("wall_", "").replace("_wall", "");
            if (!base.equals(id.getPath())) {
                stack = new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(id.getNamespace(), base)));
            }
        }
        return stack;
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
     * An entity in the target cell that the dispenser consumes (BTW onBlockDispenserConsume, read from the patch):
     * a wolf is removed and a companion cube goes into the inventory, with two strings spat out; a sheep that is not a
     * lamb and not sheared is sheared into 2 wool of its colour, also with two strings spat out; a chicken is removed and
     * an egg goes into the inventory. Whatever does not fit is spat out too. Returns true if something was consumed.
     */
    public static boolean consumeEntity(ServerLevel level, BlockPos dispenserPos, BlockPos target, BlockDispenserBlockEntity be) {
        Direction facing = level.getBlockState(dispenserPos).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING);
        for (Entity e : level.getEntities((Entity) null, new AABB(target), x -> x.isAlive())) {
            // BTW also swallows boats and minecarts (vanilla ones here); whoever sits in them is put off first
            ItemStack vehicle = vehicleItem(e);
            if (!vehicle.isEmpty()) {
                fire(level, dispenserPos, e);
                e.ejectPassengers();
                e.discard(); // a chest minecart drops what it holds
                give(level, dispenserPos, facing, be, vehicle);
                return true;
            }
            if (e instanceof Wolf) {
                fire(level, dispenserPos, e);
                // effect 2239 at the wolf: wolf hurt, volume 0.4, pitch 1 +- 0.2
                level.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.WOLF_HURT, SoundSource.BLOCKS, 0.4F,
                        (level.random.nextFloat() - level.random.nextFloat()) * 0.2F + 1.0F);
                e.discard();
                give(level, dispenserPos, facing, be, new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation("btcf", "companion_cube"))));
                spit(level, dispenserPos, facing, new ItemStack(net.minecraft.world.item.Items.STRING, 2));
                return true;
            } else if (e instanceof Sheep sheep && !sheep.isBaby() && !sheep.isSheared()) {
                fire(level, dispenserPos, e);
                sheep.setSheared(true);
                level.playSound(null, target, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
                give(level, dispenserPos, facing, be, new ItemStack(woolItem(sheep.getColor()), 2));
                spit(level, dispenserPos, facing, new ItemStack(net.minecraft.world.item.Items.STRING, 2));
                return true;
            } else if (e instanceof net.minecraft.world.entity.animal.Chicken) {
                fire(level, dispenserPos, e);
                // effect 2240 at the dispenser: chicken hurt, volume 1, pitch 1 +- 0.2
                level.playSound(null, dispenserPos, SoundEvents.CHICKEN_HURT, SoundSource.BLOCKS, 1.0F,
                        (level.random.nextFloat() - level.random.nextFloat()) * 0.2F + 1.0F);
                e.discard();
                give(level, dispenserPos, facing, be, new ItemStack(net.minecraft.world.item.Items.EGG));
                return true;
            }
        }
        return false;
    }

    private static ItemStack vehicleItem(Entity e) {
        EntityType<?> type = e.getType();
        if (type == EntityType.BOAT) return new ItemStack(((net.minecraft.world.entity.vehicle.Boat) e).getDropItem());
        if (type == EntityType.CHEST_MINECART) return new ItemStack(net.minecraft.world.item.Items.CHEST_MINECART);
        if (type == EntityType.FURNACE_MINECART) return new ItemStack(net.minecraft.world.item.Items.FURNACE_MINECART);
        if (type == EntityType.MINECART || type == EntityType.HOPPER_MINECART || type == EntityType.TNT_MINECART) {
            return new ItemStack(net.minecraft.world.item.Items.MINECART);
        }
        return ItemStack.EMPTY;
    }

    /** Adds to the inventory, spits out what does not fit. */
    private static void give(ServerLevel level, BlockPos dispenserPos, Direction facing, BlockDispenserBlockEntity be, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStack rest = be.addItem(stack);
        if (!rest.isEmpty()) {
            spit(level, dispenserPos, facing, rest);
        }
    }

    /** BTW spitOutItem: the item leaves the front face with a little speed and scatter. */
    public static void spit(ServerLevel level, BlockPos dispenserPos, Direction facing, ItemStack stack) {
        double x = dispenserPos.getX() + 0.5 + facing.getStepX() * 0.5;
        double y = dispenserPos.getY() + 0.2 + facing.getStepY() * 0.5;
        double z = dispenserPos.getZ() + 0.5 + facing.getStepZ() * 0.5;
        double heading = facing.getAxis().isHorizontal() ? 0.1 : facing.getStepY();
        double speed = level.random.nextDouble() * 0.1 + 0.2;
        net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(level, x, y, z, stack);
        item.setDeltaMovement(
                facing.getStepX() * speed + level.random.nextGaussian() * 0.045,
                heading * speed + 0.2 + level.random.nextGaussian() * 0.045,
                facing.getStepZ() * speed + level.random.nextGaussian() * 0.045);
        level.addFreshEntity(item);
    }

    private static Item woolItem(DyeColor color) {
        return io.github.neworangecatfish.btcf.mob.BtwDrops.woolPiece(color);
    }

    private static void fire(ServerLevel level, BlockPos pos, Entity entity) {
        String id = String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
        boolean fully = entity instanceof net.minecraft.world.entity.Mob m && Possession.isFullyPossessed(m);
        BtcfAdvancementApi.fireNear(level, pos, 16.0, "entity_eaten_by_block_dispenser",
                BtcfAdvancementApi.facts("entity", id, "fully_possessed", String.valueOf(fully), "airborne", String.valueOf(!entity.onGround())));
    }
}
