package io.github.neworangecatfish.btcf.machine.entity;

import io.github.neworangecatfish.btcf.machine.HopperSouls;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.block.PoweredEntityBlock;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import io.github.neworangecatfish.btcf.recipe.HopperFilteringRecipe;
import io.github.neworangecatfish.btcf.machine.block.MechanicalHopperBlock;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenuKind;
import java.util.ArrayList;
import java.util.List;
import io.github.neworangecatfish.btcf.machine.HopperFilters;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * BTW hopper logic (numbers from data/machines.json). 19 slots: 0 to 8 take input (hoppers, players, the top), 0 to 17 are
 * storage and can be ejected, 18 is the filter. Powered, it ejects up to 8 items of a random occupied slot every 3 ticks
 * into the block below. A soul sand filter turns soul items into souls and swallows xp orbs.
 */
public class MechanicalHopperBlockEntity extends MachineBlockEntity {
    public static final int INPUT_LAST = 8;
    public static final int STORAGE_LAST = 17;
    public static final int FILTER_SLOT = 18;
    public static final int EJECT_TICKS = 3;
    public static final int EJECT_MAX_ITEMS = 8;
    public static final int XP_CAPACITY = 100;
    public static final int XP_EJECT_UNIT = 20;
    public static final int XP_DROP_DELAY = 10;
    public static final int OVERLOAD_SOULS = 8;
    public static final int POSSESSION_ROLL = 8;
    public static final int POSSESSION_ON_OVERLOAD = 4;
    public static final int POSSESSION_RADIUS = 16;

    private int ejectCounter;
    private int souls;
    private int xp;
    private int xpDelay = XP_DROP_DELAY;

    public MechanicalHopperBlockEntity(BlockPos pos, BlockState state) {
        super(MachineRegistry.HOPPER_BE.get(), pos, state, MachineMenuKind.HOPPER);
    }

    public int souls() {
        return souls;
    }

    public int xp() {
        return xp;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot <= INPUT_LAST; // other hoppers and pipes may only fill the input slots
    }

    @Override
    public boolean mayPlaceByPlayer(int slot, ItemStack stack) {
        return slot != FILTER_SLOT || HopperFilters.isFilter(stack); // BTW SlotHopperFilter
    }

    public ItemStack filter() {
        return getItem(FILTER_SLOT);
    }

    public boolean hasSoulSandFilter() {
        return filter().is(Items.SOUL_SAND);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("EjectCounter", ejectCounter);
        tag.putInt("Souls", souls);
        tag.putInt("Xp", xp);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ejectCounter = tag.getInt("EjectCounter");
        souls = tag.getInt("Souls");
        xp = tag.getInt("Xp");
    }

    /** Comparator value: slots 0 to 7 only, average fill plus 1 if any stack (BTW rule, vanilla formula). */
    public int comparatorSignal() {
        float fill = 0.0F;
        boolean any = false;
        for (int i = 0; i <= 7; i++) {
            ItemStack s = getItem(i);
            if (!s.isEmpty()) {
                fill += (float) s.getCount() / (float) Math.min(getMaxStackSize(), s.getMaxStackSize());
                any = true;
            }
        }
        fill /= 8.0F;
        return (int) Math.floor(fill * 14.0F) + (any ? 1 : 0);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MechanicalHopperBlockEntity be) {
        boolean hasFilter = !be.filter().isEmpty();
        if (state.getValue(MechanicalHopperBlock.HAS_FILTER) != hasFilter) {
            state = state.setValue(MechanicalHopperBlock.HAS_FILTER, hasFilter);
            level.setBlock(pos, state, 3);
        }
        if (level.getGameTime() % 2 == 0) {
            be.collect(level, pos);
        }
        if (!PoweredEntityBlock.isOn(state)) {
            return;
        }
        be.ejectCounter++;
        if (be.ejectCounter >= EJECT_TICKS) {
            be.ejectCounter = 0;
            be.ejectItems(level, pos);
            be.spendSouls(level, pos);
        }
        be.ejectXp(level, pos);
    }

    /** The block a filter item stands for (the recipes name filters as blocks). */
    private static BlockState filterState(ItemStack filter) {
        return net.minecraft.world.level.block.Block.byItem(filter.getItem()).defaultBlockState();
    }

    // ---- intake ----

    private void collect(Level level, BlockPos pos) {
        AABB zone = new AABB(pos.getX(), pos.getY() + 0.9, pos.getZ(), pos.getX() + 1.0, pos.getY() + 1.3, pos.getZ() + 1.0);
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, zone)) {
            if (!e.isRemoved() && !e.hasPickUpDelay()) {
                intake(level, e);
            }
        }
        if (hasSoulSandFilter()) {
            for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, zone)) {
                if (!orb.isRemoved() && swallowXp(orb.getValue())) {
                    orb.discard();
                }
            }
        }
    }

    private void intake(Level level, ItemEntity entity) {
        ItemStack stack = entity.getItem();
        ItemStack filter = filter();
        if (!HopperFilters.canProcess(filter, stack)) {
            return; // the filter's category does not take this item (BTW canCurrentFilterProcessItem)
        }
        Optional<HopperFilteringRecipe> found = filter.isEmpty() ? Optional.empty()
                : BtcfRecipes.findHopperFiltering(level, stack, filterState(filter), hasSoulSandFilter());
        if (found.isEmpty()) {
            ItemStack rest = insertRange(stack.copy(), 0, INPUT_LAST);
            if (rest.getCount() != stack.getCount()) {
                if (rest.isEmpty()) {
                    entity.discard();
                } else {
                    entity.setItem(rest);
                }
            }
            return;
        }
        HopperFilteringRecipe r = found.get();
        if (r.isSoulRecipe()) {
            // Soul sand rule: the item becomes its soul form (the filtered output) and every item adds a soul.
            if (r.filteredOutput().isEmpty()) {
                return;
            }
            ItemStack out = r.filteredOutput();
            out.setCount(stack.getCount() * Math.max(1, out.getCount()));
            drop(level, entity.position(), out);
            entity.discard();
            addSouls(level, getBlockPos(), stack.getCount());
            setChanged();
            return;
        }
        if (r.hopperOutput().isEmpty()) {
            return;
        }
        ItemStack out = r.hopperOutput();
        int perInput = Math.max(1, out.getCount());
        int wanted = stack.getCount() * perInput;
        int room = roomFor(out, 0, INPUT_LAST);
        int swallow = Math.min(wanted, room) / perInput * perInput;
        int processed = swallow / perInput;
        if (processed <= 0) {
            return;
        }
        int left = swallow;
        while (left > 0) {
            ItemStack part = out.copy();
            part.setCount(Math.min(left, part.getMaxStackSize()));
            left -= part.getCount();
            insertRange(part, 0, INPUT_LAST);
        }
        for (ItemStack extra : r.filteredOutput().isEmpty() ? java.util.List.<ItemStack>of() : java.util.List.of(r.filteredOutput())) {
            ItemStack fall = extra.copy();
            fall.setCount(extra.getCount() * processed);
            drop(level, entity.position(), fall);
        }
        if (processed >= stack.getCount()) {
            entity.discard();
        } else {
            ItemStack rest = stack.copy();
            rest.shrink(processed);
            entity.setItem(rest);
        }
        setChanged();
    }

    private static void drop(Level level, Vec3 at, ItemStack stack) {
        ItemEntity e = new ItemEntity(level, at.x, at.y, at.z, stack);
        e.setPickUpDelay(10);
        level.addFreshEntity(e);
    }

    /** Nightmare Mode (HopperTileEntityMixin, MIT): a hopper holds ten times the experience and passes it on every 2 ticks. */
    public static final int NIGHTMARE_XP_CAPACITY = 1000;
    public static final int NIGHTMARE_XP_DROP_DELAY = 2;

    public static int xpCapacity() {
        return io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() ? NIGHTMARE_XP_CAPACITY : XP_CAPACITY;
    }

    public static int xpDropDelay() {
        return io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() ? NIGHTMARE_XP_DROP_DELAY : XP_DROP_DELAY;
    }

    /** Takes xp if there is room (BTW: capacity 100). */
    public boolean swallowXp(int amount) {
        if (xp + amount > xpCapacity()) {
            return false;
        }
        xp += amount;
        setChanged();
        return true;
    }

    // ---- ejection ----

    private void ejectItems(Level level, BlockPos pos) {
        List<Integer> occupied = new ArrayList<>();
        for (int i = 0; i <= STORAGE_LAST; i++) {
            if (!getItem(i).isEmpty()) {
                occupied.add(i);
            }
        }
        if (occupied.isEmpty()) {
            return;
        }
        int slot = occupied.get(level.random.nextInt(occupied.size()));
        ItemStack stack = getItem(slot);
        int count = Math.min(EJECT_MAX_ITEMS, stack.getCount());
        ItemStack portion = stack.copy();
        portion.setCount(count);
        BlockPos below = pos.below();
        Container target = HopperBlockEntity.getContainerAt(level, below);
        int moved;
        if (target instanceof io.github.neworangecatfish.btcf.nightmare.HellforgeBlockEntity forge) {
            // Nightmare: the hopper puts one item into an empty Hellforge
            if (!forge.getItem(0).isEmpty() || !forge.smeltable(portion)) {
                return;
            }
            forge.setItem(0, portion.copyWithCount(1));
            moved = 1;
        } else if (target != null) {
            MechanicalHopperBlockEntity other = target instanceof BlockEntityHost host ? BlockEntityHost.unwrap(host.inner(), MechanicalHopperBlockEntity.class)
                    : target instanceof MechanicalHopperBlockEntity direct ? direct : null;
            if (other != null && !other.filter().isEmpty()) {
                return; // a filtered hopper below takes nothing from above
            }
            ItemStack rest = HopperBlockEntity.addItem(this, target, portion, Direction.UP);
            moved = count - rest.getCount();
        } else if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
            Vec3 c = Vec3.atBottomCenterOf(pos).add(0.0, -0.3, 0.0);
            ItemEntity e = new ItemEntity(level, c.x, c.y, c.z, portion);
            e.setDeltaMovement(0.0, -0.1, 0.0);
            e.setPickUpDelay(10);
            level.addFreshEntity(e);
            moved = count;
        } else {
            return; // blocked
        }
        if (moved > 0) {
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.ITEM_COLLECTION_POP, pos, 0); // BTW effect 2231
            stack.shrink(moved);
            if (stack.isEmpty()) {
                setItem(slot, ItemStack.EMPTY);
            }
            setChanged();
        }
    }

    private void ejectXp(Level level, BlockPos pos) {
        if (xp <= 0) {
            return;
        }
        if (--xpDelay > 0) {
            return;
        }
        xpDelay = xpDropDelay() + level.random.nextInt(3);
        BlockPos below = pos.below();
        int unit = Math.min(XP_EJECT_UNIT, xp);
        MechanicalHopperBlockEntity other = BlockEntityHost.unwrap(level.getBlockEntity(below), MechanicalHopperBlockEntity.class);
        if (other != null) {
            if (other.hasSoulSandFilter() && other.swallowXp(unit)) {
                xp -= unit;
                io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.XP_EJECT_POP, pos, 0); // BTW effect 2232
                setChanged();
            }
            return;
        }
        if (level.getBlockEntity(below) instanceof io.github.neworangecatfish.btcf.endgame.vessel.ArcaneVesselBlockEntity vessel) {
            // BTW attemptToEjectXPIntoArcaneVessel: regular experience goes into the vessel below (20 points a step) unless it is
            // being turned by a mechanical power source. The vessel keeps dragon xp apart, a hopper never carries it.
            boolean vesselPowered = io.github.neworangecatfish.btcf.power.MechPower.isPowered(level, below, level.getBlockState(below));
            xp -= vessel.insertRegularXp(unit, vesselPowered);
            setChanged();
            return;
        }
        if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
            xp -= unit;
            level.addFreshEntity(new ExperienceOrb(level, pos.getX() + 0.5, pos.getY() - 0.3, pos.getZ() + 0.5, unit));
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.HOPPER_EJECT_XP, pos, 0); // BTW effect 2230
            setChanged();
        }
    }

    // ---- souls ----

    private void spendSouls(Level level, BlockPos pos) {
        if (souls <= 0 || !(level instanceof ServerLevel server)) {
            return;
        }
        if (souls >= OVERLOAD_SOULS) {
            overloadOrFillUrn(server, pos);
            return;
        }
        if (urnBelow(level, pos)) {
            return; // BTW: souls are only spent on creatures when no urn stands below (the urn is filling up)
        }
        int spent = 0;
        for (int i = 0; i < souls; i++) {
            if (level.random.nextInt(POSSESSION_ROLL) == 0) {
                spent++;
            }
        }
        if (spent > 0) {
            souls -= spent;
            HopperSouls.possess(server, pos, spent, POSSESSION_RADIUS);
            setChanged();
        }
    }

    /** Test hook: add souls and run the overload check at once. */
    public void addSouls(Level level, BlockPos pos, int n) {
        souls += n;
        if (souls >= OVERLOAD_SOULS && level instanceof ServerLevel server) {
            overloadOrFillUrn(server, pos);
        }
    }

    private static boolean urnBelow(Level level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("urn_block"));
    }

    /**
     * 8 souls: a powered hopper with an urn below turns the urn into a soul urn item (BTW HopperTileEntity, the urn is
     * consumed and the item is ejected where it stood); otherwise the hopper overloads and blows up with possessions.
     */
    private void overloadOrFillUrn(ServerLevel server, BlockPos pos) {
        souls = 0;
        if (PoweredEntityBlock.isOn(getBlockState()) && urnBelow(server, pos)) {
            BlockPos urn = pos.below();
            server.setBlock(urn, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            drop(server, net.minecraft.world.phys.Vec3.atCenterOf(urn), new ItemStack(io.github.neworangecatfish.btcf.registry.BtcfItems.get("soul_urn")));
            setChanged();
            return;
        }
        HopperSouls.possessOnExplosion(server, pos, POSSESSION_ON_OVERLOAD, POSSESSION_RADIUS);
        server.destroyBlock(pos, true);
    }
}
