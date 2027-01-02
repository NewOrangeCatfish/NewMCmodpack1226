package io.github.neworangecatfish.btcf.endgame.enchant;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.logic.InfernalRules;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;

/**
 * The infernal enchanter screen: slot 0 holds an arcane scroll, slot 1 the item. Five buttons (power level 1 to 5)
 * show their cost in player levels. Pressing one spends the levels and the scroll and adds the scroll's enchantment
 * at that power. Needs as many bookshelves within 8 blocks as the cost. See {@link InfernalRules}.
 */
public class InfernalEnchanterMenu extends AbstractContainerMenu {
    public static final int SCROLL_SLOT = 0, ITEM_SLOT = 1;
    private final ContainerLevelAccess access;
    private final Container table = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };
    private final DataSlot[] cost = {DataSlot.standalone(), DataSlot.standalone(), DataSlot.standalone(), DataSlot.standalone(), DataSlot.standalone()};
    private final DataSlot bookshelves = DataSlot.standalone();

    public InfernalEnchanterMenu(int id, Inventory inv) {
        this(id, inv, ContainerLevelAccess.NULL);
    }

    public InfernalEnchanterMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(EndgameRegistry.INFERNAL_MENU.get(), id);
        this.access = access;
        addSlot(new Slot(table, SCROLL_SLOT, 17, 37) {
            @Override
            public boolean mayPlace(ItemStack s) {
                return s.getItem() == EndgameRegistry.arcaneScroll();
            }
        });
        addSlot(new Slot(table, ITEM_SLOT, 17, 75));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 129 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 187));
        for (DataSlot d : cost) addDataSlot(d);
        addDataSlot(bookshelves);
        access.execute((level, pos) -> bookshelves.set(countBookshelves(level, pos)));
    }

    public int costOf(int button) {
        return cost[button].get();
    }

    public int bookshelves() {
        return bookshelves.get();
    }

    public Container table() {
        return table;
    }

    /** BTW isBookshelfValidForEnchanting: a bookshelf counts only with air on one of its four sides. */
    public static boolean isOpenBookshelf(net.minecraft.world.level.Level level, BlockPos p) {
        if (!level.getBlockState(p).is(Blocks.BOOKSHELF)) return false;
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(p.relative(d)).isAir()) return true;
        }
        return false;
    }

    /** Counts the open bookshelves in the 17 x 17 x 17 box around the enchanter. */
    public static int countBookshelves(net.minecraft.world.level.Level level, BlockPos pos) {
        int n = 0;
        int r = InfernalRules.BOOKSHELF_RADIUS;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            if (isOpenBookshelf(level, p)) n++;
        }
        return n;
    }

    @Override
    public void slotsChanged(Container c) {
        if (c != table) return;
        for (DataSlot d : cost) d.set(0);
        ItemStack scroll = table.getItem(SCROLL_SLOT), item = table.getItem(ITEM_SLOT);
        Enchantment e = scroll.isEmpty() ? null : ArcaneScrollItem.enchantmentOf(scroll);
        if (e == null || item.isEmpty()) return;
        InfernalLimits.Limits lim = InfernalLimits.of(item);
        Map<Enchantment, Integer> have = EnchantmentHelper.getEnchantments(item);
        if (lim.maxCost() <= 0 || !InfernalRules.hasRoom(have.size(), lim.maxNum())) return;
        boolean nightmare = io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled();
        if (!InfernalFits.applies(e, item)) return;
        for (Enchantment other : have.keySet()) if (InfernalFits.conflicts(e, other, nightmare)) return;
        int[] costs = nightmare
                ? InfernalRules.nightmareCosts(maxPower(e, item), have.size(), lim.maxCost(), InfernalLimits.isBlood(item))
                : InfernalRules.costs(maxPower(e, item), have.size(), lim.maxCost());
        for (int i = 0; i < 5; i++) cost[i].set(costs[i]);
    }

    /** The highest power an enchantment can reach on this item; the plate helmet takes respiration up to 5. */
    static int maxPower(Enchantment e, ItemStack item) {
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item.getItem());
        if (e == net.minecraft.world.item.enchantment.Enchantments.RESPIRATION && key != null && key.getPath().equals("plate_helmet")) return 5;
        return Math.min(InfernalRules.MAX_POWER, e.getMaxLevel());
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button < 0 || button > 4) return false;
        int price = cost[button].get();
        if (price <= 0 || player.level().isClientSide) return false;
        boolean creative = player.getAbilities().instabuild;
        if (!InfernalRules.canAfford(price, creative ? Integer.MAX_VALUE : player.experienceLevel, bookshelves.get())) return false;
        ItemStack scroll = table.getItem(SCROLL_SLOT), item = table.getItem(ITEM_SLOT);
        Enchantment e = ArcaneScrollItem.enchantmentOf(scroll);
        if (e == null || item.isEmpty()) return false;
        InfernalLimits.Limits lim = InfernalLimits.of(item);
        item.enchant(e, button + 1);
        if (!creative) {
            boolean blood = io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() && InfernalLimits.isBlood(item);
            player.giveExperienceLevels(-(blood ? InfernalRules.bloodLevelsTaken(price) : price));
        }
        scroll.shrink(1);
        table.setChanged();
        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.BLOCKS, 5.0F, 1.0F - player.level().random.nextFloat() * 0.2F);
        if (player instanceof ServerPlayer sp) {
            // BTW MAX_INFERNAL_ENCHANT compares with soulforged steel's limits whatever the item is: 4 x 30 (4 x 20 in Nightmare)
            var steel = InfernalLimits.STEEL_TOOL;
            int top = io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() ? InfernalRules.nightmareMaxCost(steel.maxCost()) : steel.maxCost();
            boolean max = InfernalRules.isMaxSpend(price, steel.maxNum(), top);
            BtcfAdvancementApi.fire(sp, "infernal_enchant", BtcfAdvancementApi.facts("max_power", Boolean.toString(max)));
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack out = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return out;
        ItemStack s = slot.getItem();
        out = s.copy();
        if (index <= ITEM_SLOT) {
            if (!moveItemStackTo(s, 2, 38, true)) return ItemStack.EMPTY;
        } else if (s.getItem() == EndgameRegistry.arcaneScroll()) {
            if (!moveItemStackTo(s, SCROLL_SLOT, SCROLL_SLOT + 1, false)) return ItemStack.EMPTY;
        } else if (InfernalLimits.of(s).maxCost() > 0) {
            if (!moveItemStackTo(s, ITEM_SLOT, ITEM_SLOT + 1, false)) return ItemStack.EMPTY;
        } else if (index < 29) {
            if (!moveItemStackTo(s, 29, 38, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(s, 2, 29, false)) {
            return ItemStack.EMPTY;
        }
        if (s.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (s.getCount() == out.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, s);
        return out;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, table));
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockState(pos).is(EndgameRegistry.infernalEnchanterBlock())
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= InfernalRules.MAX_USE_DISTANCE_SQ, true);
    }
}
