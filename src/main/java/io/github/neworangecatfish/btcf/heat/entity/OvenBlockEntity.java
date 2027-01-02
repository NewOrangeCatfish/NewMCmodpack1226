package io.github.neworangecatfish.btcf.heat.entity;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.HeatTags;
import io.github.neworangecatfish.btcf.heat.block.OvenBlock;
import io.github.neworangecatfish.btcf.heat.logic.HeatMath;
import io.github.neworangecatfish.btcf.storage.BasketBlock;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;

/**
 * Brick oven: no screen and no hopper input (BTW CE OvenTileEntity). It is a furnace that keeps a fuel reserve (up to 7100 ticks, BTW 14200: halved) that does not burn until the oven is lit by
 * hand, burns fuel at 4 times the vanilla value (BTW 2 x 4, halved) and cooks at 200 << shift times 4 (BTW 400) ticks per item.
 * Slots: 0 input, 1 fuel, 2 output. (data/machines.json "brick_oven")
 */
public class OvenBlockEntity extends BaseContainerBlockEntity {
    public static final int INPUT = 0, FUEL = 1, OUTPUT = 2;

    /** BTW {@code WickerPieceItem.getCanBeFedDirectlyIntoBrickOven} is false: the half-made wicker piece is no oven fuel. (read) */
    public static boolean acceptsAsFuel(ItemStack s) {
        net.minecraft.resources.ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem());
        return id == null || !(id.getNamespace().equals("btcf") && id.getPath().equals("wicker_pane"));
    }
    public static final double SPREAD_CHANCE = 0.01;

    private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);
    private int fuel;
    private boolean lit;
    private int progress;
    private int total;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) { case 0 -> fuel; case 1 -> lit ? 1 : 0; case 2 -> progress; case 3 -> total; default -> 0; };
        }
        @Override public void set(int i, int v) {
            switch (i) { case 0 -> fuel = v; case 1 -> lit = v != 0; case 2 -> progress = v; case 3 -> total = v; default -> { } }
        }
        @Override public int getCount() { return 4; }
    };

    public OvenBlockEntity(BlockPos pos, BlockState state) {
        super(HeatRegistry.OVEN_BE.get(), pos, state);
    }

    public int fuel() { return fuel; }
    public boolean lit() { return lit; }

    /** BTW updateCookStack: what shows in the oven and what a click takes: the food, else the result, else waiting fuel. */
    public ItemStack cookStack() {
        if (!items.get(INPUT).isEmpty()) return items.get(INPUT);
        return !items.get(OUTPUT).isEmpty() ? items.get(OUTPUT) : items.get(FUEL);
    }

    /**
     * BTW givePlayerCookStack: everything comes out. The shown stack goes to the player; anything else (only an oven from an
     * older version, or one with a hopper's leftovers, holds more) is thrown out of the front.
     */
    public void giveContents(net.minecraft.world.entity.player.Player player, Direction front) {
        if (level == null) return;
        ItemStack shown = cookStack();
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) continue;
            items.set(i, ItemStack.EMPTY);
            if (s == shown) {
                BasketBlock.giveOrEject(level, worldPosition, front, player, s);
            } else {
                BlockPos out = worldPosition.relative(front);
                net.minecraft.world.Containers.dropItemStack(level, out.getX() + 0.5, out.getY() + 0.25, out.getZ() + 0.5, s);
            }
        }
        progress = 0;
        setChanged();
    }

    /** BTW attemptToAddFuel: as many as fit; one even without room while the fuel shows low. Returns how many were taken. */
    public int addFuelFromHand(ItemStack stack) {
        int per = HeatMath.ovenBurnTime(ForgeHooks.getBurnTime(stack, null));
        int take = HeatMath.ovenFuelItemsToTake(fuel, per, stack.getCount());
        if (take > 0) {
            fuel += per * take;
            setChanged();
        }
        return take;
    }
    public int progress() { return progress; }
    public int total() { return total; }
    public void setFuel(int f) { fuel = f; }

    /** Light the oven by hand. Needs fuel in the reserve. */
    public boolean ignite() {
        if (fuel <= 0) return false;
        lit = true;
        updateLitState();
        return true;
    }

    private void updateLitState() {
        if (level == null) return;
        BlockState st = getBlockState();
        if (st.getBlock() instanceof OvenBlock && st.getValue(OvenBlock.LIT) != lit) level.setBlock(worldPosition, st.setValue(OvenBlock.LIT, lit), 3);
        setChanged();
    }

    // ---- container ----
    @Override public int getContainerSize() { return 3; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int i) { return items.get(i); }
    @Override public ItemStack removeItem(int i, int n) { ItemStack r = ContainerHelper.removeItem(items, i, n); if (!r.isEmpty()) setChanged(); return r; }
    @Override public ItemStack removeItemNoUpdate(int i) { return ContainerHelper.takeItem(items, i); }
    @Override public void setItem(int i, ItemStack s) { items.set(i, s); if (s.getCount() > getMaxStackSize()) s.setCount(getMaxStackSize()); setChanged(); }
    @Override public void clearContent() { items.clear(); }
    /** BTW doesBlockHopperInsert: nothing is fed in from outside. Taking the result from below still works. */
    @Override public boolean canPlaceItem(int slot, ItemStack s) { return false; }
    @Override public boolean canTakeItem(net.minecraft.world.Container target, int slot, ItemStack s) { return slot == OUTPUT; }
    @Override public boolean stillValid(net.minecraft.world.entity.player.Player p) { return Container_stillValid(p); }
    private boolean Container_stillValid(net.minecraft.world.entity.player.Player p) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && p.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }
    @Override protected Component getDefaultName() { return Component.translatable("container.btcf.oven"); }
    /** BTW has no oven screen. */
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inv) { return null; }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("Fuel", fuel);
        tag.putBoolean("Lit", lit);
        tag.putInt("Progress", progress);
        tag.putInt("Total", total);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(3, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        fuel = tag.getInt("Fuel");
        lit = tag.getBoolean("Lit");
        progress = tag.getInt("Progress");
        total = tag.getInt("Total");
    }

    /** The stack last sent to clients (the renderer draws what is in the oven). */
    private ItemStack sentShown = ItemStack.EMPTY;

    private void syncShown() {
        if (level == null || level.isClientSide || ItemStack.matches(cookStack(), sentShown)) return;
        sentShown = cookStack().copy();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, items);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OvenBlockEntity be) {
        if (level instanceof ServerLevel sl) {
            be.tickOnce(sl, pos);
            be.syncShown();
        }
    }

    /** One tick; public for GameTests. */
    public void tickOnce(ServerLevel sl, BlockPos pos) {
        int fuelBefore = fuel;
        int progressBefore = progress;
        burnAndCook(sl, pos);
        // saved with the chunk only if the chunk is marked (a cook takes minutes)
        if (fuel != fuelBefore || progress != progressBefore) sl.blockEntityChanged(pos);
    }

    private void burnAndCook(ServerLevel sl, BlockPos pos) {
        // 1. load fuel from the fuel slot into the reserve (not burning yet)
        ItemStack fuelStack = items.get(FUEL);
        if (!fuelStack.isEmpty()) {
            int vanilla = ForgeHooks.getBurnTime(fuelStack, null);
            int per = HeatMath.ovenBurnTime(vanilla);
            int take = HeatMath.ovenFuelItemsToTake(fuel, per, fuelStack.getCount());
            if (take > 0 && per > 0) {
                fuel = Math.min(HeatMath.OVEN_MAX_FUEL, fuel + per * take);
                fuelStack.shrink(take);
                setChanged();
            }
        }
        // 2. burn the reserve while lit
        if (lit) {
            if (fuel > 0) fuel--;
            if (fuel <= 0) { fuel = 0; lit = false; updateLitState(); }
            else if (sl.random.nextDouble() < SPREAD_CHANCE) trySpread(sl, pos);
        }
        // 3. cook
        ItemStack in = items.get(INPUT);
        var recipe = HeatRecipes.findSmeltingRecipe(sl, in);
        Optional<ItemStack> result = recipe.map(r -> r.getResultItem(sl.registryAccess()).copy());
        if (result.isPresent() && canOutput(result.get())) {
            // the recipe time already is 400 << shift (see AbstractCookingRecipeMixin and the recipe generator); the oven takes 4 times as long
            total = recipe.get().getCookingTime() * HeatMath.OVEN_COOK_MULT;
            if (lit) {
                if (++progress >= total) {
                    progress = 0;
                    ItemStack out = items.get(OUTPUT);
                    if (out.isEmpty()) items.set(OUTPUT, result.get().copy()); else out.grow(result.get().getCount());
                    in.shrink(1);
                    setChanged();
                }
            } else if (progress > 0) {
                progress = Math.max(0, progress - 2);
            }
        } else {
            progress = 0;
        }
    }

    private boolean canOutput(ItemStack result) {
        ItemStack out = items.get(OUTPUT);
        if (out.isEmpty()) return true;
        return ItemStack.isSameItemSameTags(out, result) && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    /** Inferred from "chance of fire spread 1% per tick, target: the block in front": ignite a flammable block there. */
    private void trySpread(ServerLevel sl, BlockPos pos) {
        BlockState st = getBlockState();
        if (!(st.getBlock() instanceof OvenBlock)) return;
        Direction front = st.getValue(OvenBlock.FACING);
        BlockPos target = pos.relative(front);
        if (sl.isEmptyBlock(target)) {
            for (Direction n : Direction.values()) {
                BlockPos np = target.relative(n);
                if (np.equals(pos)) continue;
                if (sl.getBlockState(np).isFlammable(sl, np, n.getOpposite())) {
                    sl.setBlock(target, Blocks.FIRE.defaultBlockState(), 3);
                    return;
                }
            }
        }
    }

    public ContainerData dataAccess() { return data; }
}
