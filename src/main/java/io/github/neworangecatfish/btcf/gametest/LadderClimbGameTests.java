package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.tinkers.LadderChecks;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The pickaxe climb, one step at a time, in real Tinkers blocks: the pick of the step before mines the real ore blocks,
 * the drops are melted (mixed where the head is an alloy) and cast, and the cast head is the material of the next pick.
 * Chunks go through the server's smelting recipe first. Without Tinkers every test passes at once.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class LadderClimbGameTests {
    private static final Logger LOG = LoggerFactory.getLogger("LADDERCLIMB");
    private static final BlockPos ORE = new BlockPos(5, 2, 5);

    /** One kind of thing to fetch: this many of this drop, from these ore blocks. */
    private record Want(String item, int count, String ore) {}

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (item == null || item == Items.AIR) throw new GameTestAssertException("no item " + id);
        return item;
    }

    private static BlockState block(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id)).defaultBlockState();
    }

    private static String id(ItemStack s) {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(s.getItem()));
    }

    /** What the pick of {@code rung} brings home: the wanted drops, a chunk already smelted into its nugget. */
    private static List<ItemStack> fetch(GameTestHelper h, int rung, List<Want> wants) {
        List<ItemStack> out = new ArrayList<>();
        for (Want w : wants) {
            int have = 0, ores = 0;
            while (have < w.count() && ores < 40) {
                ores++;
                for (ItemStack got : LadderChecks.mine(h, rung, w.ore(), ORE)) {
                    ItemStack use = got;
                    if (id(got).endsWith("_ore_chunk")) {
                        var recipe = h.getLevel().getRecipeManager()
                                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(got), h.getLevel());
                        h.assertTrue(recipe.isPresent(), "nothing smelts " + id(got));
                        use = recipe.get().getResultItem(h.getLevel().registryAccess()).copyWithCount(got.getCount());
                    }
                    if (!id(use).equals(w.item())) continue;
                    for (int i = 0; i < use.getCount(); i++) {
                        out.add(use.copyWithCount(1));
                        have++;
                    }
                }
            }
            h.assertTrue(have >= w.count(), "pick " + rung + " got " + have + " " + w.item() + " from " + ores + " " + w.ore());
            LOG.info("LADDERCLIMB pick {} mined {} {} for {} {}", rung, ores, w.ore(), have, w.item());
        }
        return out;
    }

    private static IItemHandler items(GameTestHelper h, BlockPos pos) {
        return h.getBlockEntity(pos).getCapability(ForgeCapabilities.ITEM_HANDLER)
                .orElseThrow(() -> new GameTestAssertException("no items at " + pos));
    }

    private static FluidStack fluid(GameTestHelper h, BlockPos pos) {
        return h.getBlockEntity(pos).getCapability(ForgeCapabilities.FLUID_HANDLER)
                .map(f -> f.getFluidInTank(0).copy()).orElse(FluidStack.EMPTY);
    }

    private static String name(FluidStack f) {
        return f.isEmpty() ? "nothing" : f.getAmount() + " mB " + ForgeRegistries.FLUIDS.getKey(f.getFluid()).getPath();
    }

    /** Coal in a seared heater (all there is before the Nether), or lava in a seared fuel tank. */
    private static void fuel(GameTestHelper h, BlockPos pos, boolean lava) {
        if (lava) {
            h.setBlock(pos, block("tconstruct:seared_fuel_tank"));
            IFluidHandler tank = h.getBlockEntity(pos).getCapability(ForgeCapabilities.FLUID_HANDLER)
                    .orElseThrow(() -> new GameTestAssertException("tank has no fluid"));
            h.assertTrue(tank.fill(new FluidStack(Fluids.LAVA, 4000), IFluidHandler.FluidAction.EXECUTE) == 4000, "tank refused lava");
        } else {
            h.setBlock(pos, block("tconstruct:seared_heater"));
            h.assertTrue(items(h, pos).insertItem(0, new ItemStack(Items.COAL, 32), false).isEmpty(), "the heater refused coal");
        }
    }

    private static void feed(GameTestHelper h, BlockPos melter, Deque<ItemStack> queue) {
        IItemHandler in = items(h, melter);
        for (int slot = 0; slot < in.getSlots() && !queue.isEmpty(); slot++) {
            if (in.getStackInSlot(slot).isEmpty() && in.insertItem(slot, queue.peek().copy(), false).isEmpty()) queue.poll();
        }
    }

    /**
     * Casts the head of {@code material} from what the pick of {@code rung} mines: {@code a} into one melter, or {@code a}
     * and {@code b} into two melters that feed an alloyer.
     */
    private static void climb(GameTestHelper h, int rung, boolean lava, List<Want> a, List<Want> b, String material) {
        if (!ModList.get().isLoaded("tconstruct")) {
            h.succeed();
            return;
        }
        Deque<ItemStack> qa = new ArrayDeque<>(fetch(h, rung, a));
        Deque<ItemStack> qb = new ArrayDeque<>(fetch(h, rung, b));
        BlockPos main = new BlockPos(1, 2, 1);
        BlockPos table = new BlockPos(1, 1, 0);
        BlockPos faucet = new BlockPos(1, 2, 0);
        boolean alloy = !b.isEmpty();
        BlockPos left = alloy ? new BlockPos(0, 2, 1) : main;
        BlockPos right = new BlockPos(2, 2, 1);
        h.setBlock(main, block(alloy ? "tconstruct:scorched_alloyer" : "tconstruct:seared_melter"));
        fuel(h, main.below(), lava);
        if (alloy) {
            for (BlockPos melter : new BlockPos[] {left, right}) {
                h.setBlock(melter, block("tconstruct:seared_melter"));
                fuel(h, melter.below(), lava);
            }
        }
        h.setBlock(table, block("tconstruct:seared_table"));
        BlockState tap = block("tconstruct:seared_faucet");
        var facing = (DirectionProperty) tap.getBlock().getStateDefinition().getProperty("facing");
        BlockPos from = h.absolutePos(main), to = h.absolutePos(faucet);
        h.setBlock(faucet, tap.setValue(facing, Direction.getNearest(to.getX() - from.getX(), 0, to.getZ() - from.getZ())));
        h.assertTrue(items(h, table).insertItem(0, new ItemStack(item("tconstruct:pick_head_sand_cast")), false).isEmpty(),
                "the table refused the sand cast");
        boolean[] poured = {false};
        h.onEachTick(() -> {
            if (!qa.isEmpty()) feed(h, left, qa);
            if (!qb.isEmpty()) feed(h, right, qb);
        });
        h.succeedWhen(() -> {
            if (!poured[0]) {
                FluidStack have = fluid(h, main);
                h.assertTrue(have.getAmount() >= 180, "in the controller: " + name(have));
                Player player = h.makeMockPlayer();
                h.getLevel().getBlockState(to).use(h.getLevel(), player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(to), Direction.UP, to, false));
                poured[0] = true;
            }
            IItemHandler out = items(h, table);
            ItemStack head = ItemStack.EMPTY;
            for (int slot = 0; slot < out.getSlots(); slot++) {
                if (out.getStackInSlot(slot).is(item("tconstruct:pick_head"))) head = out.getStackInSlot(slot);
            }
            h.assertTrue(!head.isEmpty(), "no pickaxe head yet");
            String got = head.getTag() == null ? "" : head.getTag().getString("Material");
            h.assertTrue(got.startsWith(material), "head is " + got);
            LOG.info("LADDERCLIMB PASS pick {} gives the {} head", rung, got);
        });
    }

    private static List<Want> list(Want... wants) {
        return List.of(wants);
    }

    private static Want copper(int n) {
        return new Want("minecraft:raw_copper", n, "minecraft:copper_ore");
    }

    @GameTest(template = "arena", batch = "climbCopper", timeoutTicks = 3600)
    public static void flintGetsTheCopperHead(GameTestHelper h) {
        climb(h, 1, false, list(copper(2)), list(), "tconstruct:copper");
    }

    @GameTest(template = "arena", batch = "climbBronze", timeoutTicks = 3600)
    public static void copperGetsTheBronzeHead(GameTestHelper h) {
        climb(h, 2, false, list(copper(2)), list(new Want("btcf:raw_tin", 1, "btcf:tin_ore")), "tconstruct:bronze");
    }

    @GameTest(template = "arena", batch = "climbIron", timeoutTicks = 3600)
    public static void bronzeGetsTheIronHead(GameTestHelper h) {
        climb(h, 3, false, list(new Want("btcf:iron_nugget", 18, "minecraft:iron_ore")), list(), "tconstruct:iron");
    }

    @GameTest(template = "arena", batch = "climbDeepIron", timeoutTicks = 3600)
    public static void ironGetsTheDeepIronHead(GameTestHelper h) {
        climb(h, 4, false, list(new Want("btcf:raw_deep_iron", 2, "btcf:deep_iron_ore")), list(), "btcf:deep_iron");
    }

    @GameTest(template = "arena", batch = "climbSteel", timeoutTicks = 3600)
    public static void deepIronGetsTheSteelHead(GameTestHelper h) {
        climb(h, 5, false, list(new Want("btcf:raw_deep_iron", 1, "btcf:deep_iron_ore")),
                list(new Want("btcf:raw_manganese", 1, "btcf:manganese_ore")), "tconstruct:steel");
    }

    @GameTest(template = "arena", batch = "climbCobalt", timeoutTicks = 3600)
    public static void steelGetsTheCobaltHead(GameTestHelper h) {
        climb(h, 6, true, list(new Want("tconstruct:raw_cobalt", 2, "tconstruct:cobalt_ore")), list(), "tconstruct:cobalt");
    }

    @GameTest(template = "arena", batch = "climbMithril", timeoutTicks = 3600)
    public static void cobaltGetsTheMithrilHead(GameTestHelper h) {
        climb(h, 7, true, list(new Want("btcf:raw_mithril", 2, "btcf:mithril_ore")), list(), "btcf:mithril");
    }

    @GameTest(template = "arena", batch = "climbManyullyn", timeoutTicks = 3600)
    public static void mithrilGetsTheManyullynHead(GameTestHelper h) {
        climb(h, 8, true, list(new Want("tconstruct:raw_cobalt", 1, "tconstruct:cobalt_ore")),
                list(new Want("btcf:raw_ardite", 1, "btcf:ardite_ore")), "tconstruct:manyullyn");
    }

    @GameTest(template = "arena", batch = "climbNetherite", timeoutTicks = 3600)
    public static void manyullynGetsTheNetheriteHead(GameTestHelper h) {
        climb(h, 9, true, list(new Want("minecraft:ancient_debris", 2, "minecraft:ancient_debris")),
                list(new Want("minecraft:gold_nugget", 18, "minecraft:gold_ore")), "btcf:netherite");
    }

    @GameTest(template = "arena", batch = "climbAdamantium", timeoutTicks = 3600)
    public static void netheriteGetsTheAdamantiumHead(GameTestHelper h) {
        climb(h, 10, true, list(new Want("btcf:raw_adamantium", 2, "btcf:adamantium_ore")), list(), "btcf:adamantium");
    }

    /** The last step is not cast: three soulforged steel ingots' worth of nuggets, to go with the adamantium head. */
    @GameTest(template = "arena", batch = "climbSoulforged")
    public static void adamantiumGetsTheSoulforgedSteel(GameTestHelper h) {
        if (ModList.get().isLoaded("tconstruct")) {
            fetch(h, 11, list(new Want("btcf:steel_nugget", 27, "btcf:nm_steel_ore")));
        }
        h.succeed();
    }
}
