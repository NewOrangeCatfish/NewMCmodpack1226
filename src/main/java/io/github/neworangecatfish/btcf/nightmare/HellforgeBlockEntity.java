package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity;
import io.github.neworangecatfish.btcf.heat.logic.HeatMath;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;

/**
 * The Hellforge's contents (slot 0 being smelted, slot 1 finished) and fuel. Times are BTW's halved, like every heat machine of
 * this mod (the source: at most 132000 ticks of fuel; netherrack 3200, nethercoal 10000, ground netherrack 400).
 *
 * <p>Without fuel it still smelts, at half speed. With fuel the speed is six times the share of the store that is full. A finished
 * item goes straight into a chest beside it (the left one first) and one fuel is pulled from a container underneath.</p>
 *
 * <p>Changed from the source: taking fuel from below adds the worth of the one item taken (the source added the worth of the
 * whole stack and took one, which multiplies fuel). Vanilla hoppers cannot reach its slots (as in the source); the BTW hopper
 * can put one item in.</p>
 */
public class HellforgeBlockEntity extends BlockEntity implements WorldlyContainer {
    public static final int INPUT = 0, OUTPUT = 1;
    public static final int FUEL_LIMIT = 66000;
    /** Room that stays free at the top of the store (the source: 1400). */
    private static final int MARGIN = 700;
    private static final int[] NO_SLOTS = new int[0];

    private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private int fuel;
    private int progress;

    public HellforgeBlockEntity(BlockPos pos, BlockState state) {
        super(NightmareBlocks.HELLFORGE_BE.get(), pos, state);
    }

    public int fuel() {
        return fuel;
    }

    public void setFuel(int ticks) {
        fuel = ticks;
        setChanged();
    }

    public int progress() {
        return progress;
    }

    /** How long one smelt takes now, for a recipe of {@code base} ticks. */
    public static int cookTime(int base, int fuelTicks) {
        double speed = fuelTicks <= 0 ? 0.5 : Math.min(fuelTicks * 6.0 / FUEL_LIMIT, 6.0);
        return Math.max(1, (int) (base / speed));
    }

    /** Ticks of fire one of these gives here, 0 if it is no fuel. */
    public static int fuelValue(ItemStack stack) {
        if (stack.is(Items.NETHERRACK)) {
            return 1600;
        }
        if (stack.is(BtcfItems.get("nethercoal"))) {
            return 5000;
        }
        if (stack.is(BtcfItems.get("ground_netherrack"))) {
            return 200;
        }
        if (stack.hasCraftingRemainingItem() || !OvenBlockEntity.acceptsAsFuel(stack)) {
            return 0; // a lava bucket would take the bucket with it
        }
        return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) * HeatMath.FURNACE_BURN_MULT;
    }

    private static boolean netherFuel(ItemStack stack) {
        return stack.is(Items.NETHERRACK) || stack.is(BtcfItems.get("nethercoal")) || stack.is(BtcfItems.get("ground_netherrack"));
    }

    /** As many of the stack as still fit; the last one may overfill a nearly empty store. Returns how many were used up. */
    public int addFuel(ItemStack stack) {
        int value = fuelValue(stack);
        int room = FUEL_LIMIT - MARGIN - fuel;
        if (value <= 0 || room <= 0) {
            return 0;
        }
        int count = room / value;
        if (count == 0 && fuel < 8000) {
            count = 1;
        }
        count = Math.min(count, stack.getCount());
        if (count > 0) {
            fuel += value * count;
            setChanged();
        }
        return count;
    }

    /** One netherrack, ground netherrack or nethercoal from the container underneath, if it fits. */
    public void pullFuelFromBelow() {
        if (level == null || !(level.getBlockEntity(worldPosition.below()) instanceof Container below)) {
            return;
        }
        for (int slot = 0; slot < below.getContainerSize(); slot++) {
            ItemStack stack = below.getItem(slot);
            if (!stack.isEmpty() && netherFuel(stack)) {
                if (addFuel(stack.copyWithCount(1)) > 0) {
                    below.removeItem(slot, 1);
                    below.setChanged();
                }
                return;
            }
        }
    }

    /** True when the stack can be smelted at all. */
    public boolean smeltable(ItemStack stack) {
        return level instanceof ServerLevel sl && !stack.isEmpty() && HeatRecipes.findSmeltingRecipe(sl, stack).isPresent();
    }

    /** A hand on the front: the upper part takes the item out or puts one in, the lower part feeds fuel. */
    public boolean click(Player player, InteractionHand hand, boolean upper) {
        ItemStack held = player.getItemInHand(hand);
        boolean client = level == null || level.isClientSide;
        if (!upper) {
            if (held.isEmpty() || fuelValue(held) <= 0) {
                return false;
            }
            if (!client) {
                int used = addFuel(held);
                if (used > 0) {
                    if (!player.getAbilities().instabuild) {
                        held.shrink(used);
                    }
                    level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.25F, 1.0F);
                }
            }
            return true;
        }
        // the client knows nothing of the contents, so the server alone decides
        if (client) {
            return true;
        }
        if (!isEmpty()) {
            for (int slot = 0; slot < items.size(); slot++) {
                ItemStack out = removeItemNoUpdate(slot);
                if (!out.isEmpty() && !player.getInventory().add(out)) {
                    player.drop(out, false);
                }
            }
            progress = 0;
            setChanged();
            return true;
        }
        if (!smeltable(held)) {
            return false;
        }
        setItem(INPUT, held.copyWithCount(1));
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
        }
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HellforgeBlockEntity forge) {
        if (level instanceof ServerLevel sl) {
            forge.tickOnce(sl);
        }
    }

    /** One tick; public for GameTests. */
    public void tickOnce(ServerLevel sl) {
        if (fuel > 0) {
            fuel--;
            setChanged();
        }
        ItemStack in = items.get(INPUT);
        var recipe = in.isEmpty() ? java.util.Optional.<net.minecraft.world.item.crafting.AbstractCookingRecipe>empty()
                : HeatRecipes.findSmeltingRecipe(sl, in);
        ItemStack result = recipe.map(r -> r.getResultItem(sl.registryAccess()).copy()).orElse(ItemStack.EMPTY);
        ItemStack out = items.get(OUTPUT);
        boolean fits = !result.isEmpty() && (out.isEmpty()
                || ItemStack.isSameItemSameTags(out, result) && out.getCount() + result.getCount() <= out.getMaxStackSize());
        if (fits) {
            if (++progress >= cookTime(recipe.get().getCookingTime(), fuel)) {
                progress = 0;
                if (out.isEmpty()) {
                    items.set(OUTPUT, result);
                } else {
                    out.grow(result.getCount());
                }
                in.shrink(1);
                ejectToChest();
                pullFuelFromBelow();
                sl.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
            setChanged();
        } else {
            progress = 0;
        }
        BlockState state = getBlockState();
        if (state.getBlock() instanceof HellforgeBlock && state.getValue(HellforgeBlock.LIT) != fuel > 0) {
            sl.setBlock(worldPosition, state.setValue(HellforgeBlock.LIT, fuel > 0), 3);
        }
    }

    /** Into the chest on the left (seen from the front), else the one on the right; what does not fit stays. */
    private void ejectToChest() {
        ItemStack out = items.get(OUTPUT);
        if (out.isEmpty() || level == null) {
            return;
        }
        Direction front = getBlockState().getValue(HellforgeBlock.FACING);
        for (Direction side : new Direction[] {front.getClockWise(), front.getCounterClockWise()}) {
            if (level.getBlockEntity(worldPosition.relative(side)) instanceof ChestBlockEntity chest) {
                for (int slot = 0; slot < chest.getContainerSize() && !out.isEmpty(); slot++) {
                    ItemStack there = chest.getItem(slot);
                    if (there.isEmpty()) {
                        chest.setItem(slot, out.copy());
                        out.setCount(0);
                    } else if (ItemStack.isSameItemSameTags(there, out) && there.getCount() < there.getMaxStackSize()) {
                        int n = Math.min(out.getCount(), there.getMaxStackSize() - there.getCount());
                        there.grow(n);
                        out.shrink(n);
                    }
                }
                chest.setChanged();
                return; // only the first chest found
            }
        }
    }

    // ---- container ----
    @Override
    public int getContainerSize() {
        return 2;
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack out = ContainerHelper.removeItem(items, slot, count);
        if (!out.isEmpty()) {
            setChanged();
        }
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
        if (slot == INPUT && !stack.isEmpty() && level != null && !level.isClientSide) {
            pullFuelFromBelow();
        }
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public int[] getSlotsForFace(Direction face) {
        return NO_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction face) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("Fuel", fuel);
        tag.putInt("Progress", progress);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(2, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        fuel = tag.getInt("Fuel");
        progress = tag.getInt("Progress");
    }
}
