package io.github.neworangecatfish.btcf.heat.entity;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.HeatTags;
import io.github.neworangecatfish.btcf.heat.MechPower;
import io.github.neworangecatfish.btcf.heat.block.CampfireBlock;
import io.github.neworangecatfish.btcf.heat.block.StokedFireBlock;
import io.github.neworangecatfish.btcf.heat.logic.HeatMath;
import io.github.neworangecatfish.btcf.heat.logic.VesselCookState;
import io.github.neworangecatfish.btcf.heat.logic.VesselCookState.FireUnder;
import io.github.neworangecatfish.btcf.heat.menu.VesselMenu;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import io.github.neworangecatfish.btcf.heat.recipe.VesselMatch;
import io.github.neworangecatfish.btcf.recipe.BulkSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import io.github.neworangecatfish.btcf.power.AxleBlock;
import io.github.neworangecatfish.btcf.power.HandCrankBlock;
import io.github.neworangecatfish.btcf.power.PowerBreaks;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Shared engine of the cauldron and the crucible (data/machines.json "cooking_vessel_common"): 27 slots, cook
 * progress 4350 reached at the fire factor per tick, normal and stoked fire modes, tipping out when powered,
 * explosions when a stoked cook completes with explosives inside.
 */
public abstract class VesselBlockEntity extends RandomizableContainerBlockEntity {
    /** BTW stores 27 slots but only the first 9 (3x3) are reachable and used; we keep exactly those. */
    public static final int SLOTS = 9;
    public static final int OUTPUT_FIRST = 0;
    public static final int TIP_EJECT = 8;

    protected NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    protected final VesselCookState cook = new VesselCookState();
    /** Last measured fire factor, for tests and the screen. */
    public int lastFireFactor;
    public FireUnder lastFire = FireUnder.NONE;
    private boolean tipped;

    protected VesselBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public VesselCookState cookState() { return cook; }

    public abstract boolean isCrucible();

    // ---- container ----
    @Override public int getContainerSize() { return SLOTS; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> list) { items = list; }
    /** Synced to the screen: cook progress scaled to 0..1000. */
    private final net.minecraft.world.inventory.ContainerData data = new net.minecraft.world.inventory.ContainerData() {
        @Override public int get(int i) { return cook.progress() * 1000 / HeatMath.VESSEL_PROGRESS_NEEDED; }
        @Override public void set(int i, int v) { }
        @Override public int getCount() { return 1; }
    };

    @Override protected AbstractContainerMenu createMenu(int id, Inventory inv) { return new VesselMenu(id, inv, this, data, isCrucible()); }

    @Override
    public boolean stillValid(Player player) {
        return super.stillValid(player) && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("Progress", cook.progress());
        tag.putInt("Cooldown", cook.cooldown());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        cook.load(tag.getInt("Progress"), tag.getInt("Cooldown"));
    }

    // ---- heat ----
    private static boolean isNormalFire(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.is(Blocks.FIRE)) return true;
        return s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LEVEL) >= 2;
    }

    public static FireUnder fireUnder(Level level, BlockPos vesselPos) {
        BlockPos below = vesselPos.below();
        if (StokedFireBlock.isStokedFire(level, below)) return FireUnder.STOKED;
        if (isNormalFire(level, below)) return FireUnder.NORMAL;
        return FireUnder.NONE;
    }

    /** Heat blocks of the same kind in the 8 block ring around the block below. */
    public static int ringCount(Level level, BlockPos vesselPos, FireUnder fire) {
        int n = 0;
        BlockPos c = vesselPos.below();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos p = c.offset(dx, 0, dz);
                if (fire == FireUnder.STOKED ? StokedFireBlock.isStokedFire(level, p) : (fire == FireUnder.NORMAL && isNormalFire(level, p))) n++;
            }
        }
        return n;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, VesselBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        Direction from = poweredFrom(level, pos, state);
        if (from != null) breakOtherSources(sl, pos, from);
        boolean powered = MechPower.isPowered(level, pos);
        if (powered != be.tipped) {
            be.tipped = powered;
            level.playSound(null, pos, SoundEvents.GRAVEL_STEP, SoundSource.BLOCKS, 2.0F + level.random.nextFloat() * 0.1F,
                    0.5F + level.random.nextFloat() * 0.1F);
        }
        if (powered) { // tipped by mechanical power: spill, no cooking
            be.cook.reset();
            be.tipOut(sl, pos, tiltFacing(state, from));
            return;
        }
        be.collectFromTop(level, pos);
        FireUnder fire = fireUnder(level, pos);
        int factor = HeatMath.fireFactor(ringCount(level, pos, fire));
        be.lastFire = fire;
        be.lastFireFactor = fire == FireUnder.NONE ? 0 : factor;
        boolean can = fire != FireUnder.NONE && be.canCook(sl, fire == FireUnder.STOKED);
        if (be.cook.tick(fire, factor, can)) {
            be.completeCook(sl, pos, fire == FireUnder.STOKED);
        }
        if (level.getGameTime() % 20 == 0) be.setChanged();
    }

    /** The side an axle or a switched on hand crank (or a running Create shaft) drives the vessel from, or null. */
    @javax.annotation.Nullable
    private static Direction poweredFrom(Level level, BlockPos pos, BlockState state) {
        io.github.neworangecatfish.btcf.power.MechPower.ShaftSource extra = io.github.neworangecatfish.btcf.power.MechPower.shaftSource;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (io.github.neworangecatfish.btcf.power.MechPower.isPoweredByAxleToSide(level, pos, d) || crankOn(level, pos.relative(d))
                    || (extra != null && extra.powers(level, pos, d))) return d;
        }
        return null;
    }

    private static boolean crankOn(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.getBlock() instanceof HandCrankBlock && HandCrankBlock.isOn(s);
    }

    /** BTW breakPowerSourceThatOpposePoweredFacing (CC BY 4.0, rules only): a vessel is tipped from one side only. */
    private static void breakOtherSources(ServerLevel level, BlockPos pos, Direction from) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (d == from) continue;
            BlockPos p = pos.relative(d);
            BlockState s = level.getBlockState(p);
            boolean axle = d == from.getOpposite()
                    ? io.github.neworangecatfish.btcf.power.MechPower.isPoweredByAxleToSide(level, pos, d)
                    : s.getBlock() instanceof AxleBlock a && a.axisOf(s) == d.getAxis();
            if (axle) PowerBreaks.breakAxle(level, p);
            if (crankOn(level, p)) level.destroyBlock(p, true);
        }
    }

    /** BTW: powered from one side, it tips a quarter turn round from that side. */
    private static Direction tiltFacing(BlockState state, @javax.annotation.Nullable Direction from) {
        if (from != null) return from.getCounterClockWise();
        return state.hasProperty(HorizontalDirectionalBlock.FACING) ? state.getValue(HorizontalDirectionalBlock.FACING) : Direction.NORTH;
    }

    /** Spill up to 8 items per tick from the first occupied stack that is not kept (bricks). */
    private void tipOut(ServerLevel level, BlockPos pos, Direction facing) {
        BlockPos target = pos.relative(facing);
        BlockState ts = level.getBlockState(target);
        if (!(ts.isAir() || ts.canBeReplaced() || !ts.isSolid())) return;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty() || s.is(HeatTags.VESSEL_KEEPS)) continue;
            int n = Math.min(TIP_EJECT, s.getCount());
            ItemStack out = s.split(n);
            net.minecraft.world.Containers.dropItemStack(level, target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5, out);
            setChanged();
            return;
        }
    }

    /** BTW CookingVesselBlock: items lying on an upright vessel drop into it. */
    private void collectFromTop(Level level, BlockPos pos) {
        AABB top = new AABB(pos.getX(), pos.getY() + 0.99, pos.getZ(), pos.getX() + 1, pos.getY() + 1.05, pos.getZ() + 1);
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, top, ItemEntity::isAlive)) {
            ItemStack rest = entity.getItem().copy();
            int before = rest.getCount();
            insert(items, rest);
            if (rest.getCount() == before) continue;
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.25F,
                    ((level.random.nextFloat() - level.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
            if (rest.isEmpty()) entity.discard();
            else entity.setItem(rest);
            setChanged();
        }
    }

    /** BTW: the screen does not open while a solid block covers the open side. */
    public boolean openSideBlocked() {
        if (level == null) return false;
        Direction open = tipped ? tiltFacing(getBlockState(), poweredFrom(level, worldPosition, getBlockState())) : Direction.UP;
        return level.getBlockState(worldPosition.relative(open)).isSolid();
    }

    // ---- recipes ----
    protected abstract boolean canCook(ServerLevel level, boolean stoked);

    protected abstract void completeCook(ServerLevel level, BlockPos pos, boolean stoked);

    protected List<ItemStack> contents() {
        return items;
    }

    protected Optional<VesselMatch> findRecipe(BulkSystem system) {
        return level == null ? Optional.empty() : HeatRecipes.findVessel(level, system, items);
    }

    /** Outputs go into the 9 slots; what does not fit is thrown out above the vessel (as BTW does). */
    protected void insertOutputs(List<ItemStack> outputs) {
        for (ItemStack o : outputs) {
            ItemStack rest = o.copy();
            insert(items, rest);
            if (!rest.isEmpty() && level != null) {
                net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, rest);
            }
        }
    }

    private static boolean insert(List<ItemStack> inv, ItemStack stack) {
        for (int i = OUTPUT_FIRST; i < SLOTS && !stack.isEmpty(); i++) {
            ItemStack cur = inv.get(i);
            if (!cur.isEmpty() && ItemStack.isSameItemSameTags(cur, stack)) {
                int n = Math.min(stack.getCount(), cur.getMaxStackSize() - cur.getCount());
                cur.grow(n);
                stack.shrink(n);
            }
        }
        for (int i = OUTPUT_FIRST; i < SLOTS && !stack.isEmpty(); i++) {
            if (inv.get(i).isEmpty()) {
                inv.set(i, stack.copy());
                stack.setCount(0);
            }
        }
        return stack.isEmpty();
    }

    // ---- explosives ----
    protected int count(ItemStack match) {
        int n = 0;
        for (ItemStack s : items) if (ItemStack.isSameItem(s, match)) n += s.getCount();
        return n;
    }

    private int countId(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (item == null || item == Items.AIR) return 0;
        return count(new ItemStack(item));
    }

    public float explosivePower() {
        return HeatMath.explosionPower(countId("btcf:hellfire_dust"), count(new ItemStack(Items.GUNPOWDER)),
                countId("btcf:blasting_oil"), count(new ItemStack(Items.TNT)));
    }

    public boolean hasExplosives() {
        return countId("btcf:hellfire_dust") + countId("btcf:blasting_oil") + count(new ItemStack(Items.GUNPOWDER)) + count(new ItemStack(Items.TNT)) > 0;
    }

    protected void explode(ServerLevel level, BlockPos pos) {
        float power = explosivePower();
        items.clear();
        level.removeBlock(pos, false);
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, power, true, Level.ExplosionInteraction.BLOCK);
    }

    @Override
    public Component getDefaultName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    protected List<ItemStack> copyList() {
        return new ArrayList<>(items);
    }
}
