package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipeTypes;
import io.github.neworangecatfish.btcf.recipe.SoulforgeRecipe;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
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
 * TEST BRANCH ONLY. Runs each step of the proposed pickaxe ladder in real Tinkers blocks: melt, mix, cast the head.
 * Music discs stand in for the ores that do not exist yet. Without Tinkers every test passes at once.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class LadderGameTests {
    private static final Logger LOG = LoggerFactory.getLogger("LADDER");

    private static boolean skip(GameTestHelper h) {
        if (ModList.get().isLoaded("tconstruct")) {
            return false;
        }
        h.succeed();
        return true;
    }

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (item == null || item == Items.AIR) {
            throw new GameTestAssertException("no item " + id);
        }
        return item;
    }

    private static BlockState block(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id)).defaultBlockState();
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

    private static List<ItemStack> of(Item item, int n) {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(new ItemStack(item));
        }
        return out;
    }

    @SafeVarargs
    private static List<ItemStack> all(List<ItemStack>... lists) {
        List<ItemStack> out = new ArrayList<>();
        for (List<ItemStack> l : lists) {
            out.addAll(l);
        }
        return out;
    }

    /** "coal" or "bucket" (a lava bucket) in a seared heater, or "lava" in a seared fuel tank. */
    private static void fuel(GameTestHelper h, BlockPos pos, String kind) {
        if (kind.equals("lava")) {
            h.setBlock(pos, block("tconstruct:seared_fuel_tank"));
            IFluidHandler tank = h.getBlockEntity(pos).getCapability(ForgeCapabilities.FLUID_HANDLER)
                    .orElseThrow(() -> new GameTestAssertException("tank has no fluid"));
            h.assertTrue(tank.fill(new FluidStack(Fluids.LAVA, 4000), IFluidHandler.FluidAction.EXECUTE) == 4000, "tank refused lava");
        } else {
            h.setBlock(pos, block("tconstruct:seared_heater"));
            ItemStack f = kind.equals("coal") ? new ItemStack(Items.COAL, 32) : new ItemStack(Items.LAVA_BUCKET);
            h.assertTrue(items(h, pos).insertItem(0, f, false).isEmpty(), "the heater refused " + f);
        }
    }

    private static void feed(GameTestHelper h, BlockPos melter, Deque<ItemStack> queue) {
        IItemHandler in = items(h, melter);
        for (int slot = 0; slot < in.getSlots() && !queue.isEmpty(); slot++) {
            if (in.getStackInSlot(slot).isEmpty()) {
                ItemStack next = queue.peek();
                if (in.insertItem(slot, next.copy(), false).isEmpty()) {
                    queue.poll();
                }
            }
        }
    }

    private static Direction away(GameTestHelper h, BlockPos from, BlockPos to) {
        return Direction.getNearest(h.absolutePos(to).getX() - h.absolutePos(from).getX(), 0,
                h.absolutePos(to).getZ() - h.absolutePos(from).getZ());
    }

    /**
     * One rung: one melter, or two melters feeding an alloyer ({@code b} not null). Waits for {@code want} mB in the
     * controller, pours it over a pickaxe head sand cast and checks the head's material.
     */
    private static void rung(GameTestHelper h, String label, String fuel, List<ItemStack> a, List<ItemStack> b, String material) {
        if (skip(h)) {
            return;
        }
        BlockPos main = new BlockPos(1, 2, 1);
        BlockPos table = new BlockPos(1, 1, 0);
        BlockPos faucet = new BlockPos(1, 2, 0);
        BlockPos left = b == null ? main : new BlockPos(0, 2, 1);
        BlockPos right = new BlockPos(2, 2, 1);
        h.setBlock(main, block(b == null ? "tconstruct:seared_melter" : "tconstruct:scorched_alloyer"));
        fuel(h, main.below(), fuel);
        if (b != null) {
            h.setBlock(left, block("tconstruct:seared_melter"));
            fuel(h, left.below(), fuel);
            h.setBlock(right, block("tconstruct:seared_melter"));
            fuel(h, right.below(), fuel);
        }
        h.setBlock(table, block("tconstruct:seared_table"));
        BlockState tap = block("tconstruct:seared_faucet");
        var facing = (DirectionProperty) tap.getBlock().getStateDefinition().getProperty("facing");
        h.setBlock(faucet, tap.setValue(facing, away(h, main, faucet)));
        h.assertTrue(items(h, table).insertItem(0, new ItemStack(item("tconstruct:pick_head_sand_cast")), false).isEmpty(),
                "the table refused the sand cast");
        Deque<ItemStack> qa = new ArrayDeque<>(a);
        Deque<ItemStack> qb = new ArrayDeque<>(b == null ? List.of() : b);
        boolean[] poured = {false};
        long start = h.getTick();
        h.onEachTick(() -> {
            if (!qa.isEmpty()) {
                feed(h, left, qa);
            }
            if (!qb.isEmpty()) {
                feed(h, right, qb);
            }
            if (h.getTick() - start == 3000 && !poured[0]) {
                LOG.info("LADDER {}: STUCK, controller holds {}, left {}, right {}", label, name(fluid(h, main)),
                        name(fluid(h, left)), b == null ? "-" : name(fluid(h, right)));
            }
        });
        h.succeedWhen(() -> {
            if (!poured[0]) {
                FluidStack have = fluid(h, main);
                h.assertTrue(have.getAmount() >= 180, "in the controller: " + name(have));
                LOG.info("LADDER {}: {} ready after {} ticks, {} + {} inputs not yet used", label, name(have), h.getTick() - start, qa.size(), qb.size());
                BlockPos abs = h.absolutePos(faucet);
                Player player = h.makeMockPlayer();
                h.getLevel().getBlockState(abs).use(h.getLevel(), player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
                poured[0] = true;
            }
            IItemHandler out = items(h, table);
            ItemStack head = ItemStack.EMPTY;
            for (int slot = 0; slot < out.getSlots(); slot++) {
                if (out.getStackInSlot(slot).is(item("tconstruct:pick_head"))) {
                    head = out.getStackInSlot(slot);
                }
            }
            h.assertTrue(!head.isEmpty(), "no pickaxe head yet");
            String got = head.getTag() == null ? "" : head.getTag().getString("Material");
            h.assertTrue(got.startsWith(material), "head is " + got);
            String lava = fuel.equals("lava") ? ", lava used " + ((b == null ? 4000 : 12000) - fluid(h, main.below()).getAmount()
                    - (b == null ? 0 : fluid(h, left.below()).getAmount() + fluid(h, right.below()).getAmount())) + " mB" : "";
            LOG.info("LADDER {}: PASS head {} with {} heat{}", label, got, fuel, lava);
        });
    }

    // ---- the ladder, one rung each ----

    @GameTest(template = "empty", batch = "ladderCopper", timeoutTicks = 3600)
    public static void copper(GameTestHelper h) {
        rung(h, "copper", "coal", of(Items.RAW_COPPER, 2), null, "tconstruct:copper");
    }

    /** Two copper and one tin, with the bronze batch cut to 30 + 10 (Tinkers' 270 + 90 needs three copper). */
    @GameTest(template = "empty", batch = "ladderBronze", timeoutTicks = 3600)
    public static void bronze(GameTestHelper h) {
        rung(h, "bronze", "coal", of(Items.RAW_COPPER, 2), of(item("minecraft:music_disc_cat"), 1), "tconstruct:bronze");
    }

    @GameTest(template = "empty", batch = "ladderIron", timeoutTicks = 3600)
    public static void iron(GameTestHelper h) {
        rung(h, "iron", "coal", of(Items.RAW_IRON, 16), null, "tconstruct:iron");
    }

    @GameTest(template = "empty", batch = "ladderDeepIron", timeoutTicks = 3600)
    public static void deepIron(GameTestHelper h) {
        rung(h, "deep_iron", "coal", of(item("minecraft:music_disc_far"), 2), null, "btcf:deep_iron");
    }

    @GameTest(template = "empty", batch = "ladderSteel", timeoutTicks = 3600)
    public static void steel(GameTestHelper h) {
        rung(h, "steel", "coal", of(item("minecraft:music_disc_far"), 1), of(item("minecraft:music_disc_chirp"), 1), "tconstruct:steel");
    }

    @GameTest(template = "empty", batch = "ladderCobalt", timeoutTicks = 3600)
    public static void cobalt(GameTestHelper h) {
        rung(h, "cobalt", "lava", of(item("tconstruct:raw_cobalt"), 2), null, "tconstruct:cobalt");
    }

    @GameTest(template = "empty", batch = "ladderMithril", timeoutTicks = 3600)
    public static void mithril(GameTestHelper h) {
        rung(h, "mithril", "lava", of(item("minecraft:music_disc_mall"), 2), null, "btcf:mithril");
    }

    @GameTest(template = "empty", batch = "ladderManyullyn", timeoutTicks = 3600)
    public static void manyullyn(GameTestHelper h) {
        rung(h, "manyullyn", "lava", of(item("tconstruct:raw_cobalt"), 1), of(item("minecraft:music_disc_mellohi"), 1), "tconstruct:manyullyn");
    }

    @GameTest(template = "empty", batch = "ladderNetherite", timeoutTicks = 3600)
    public static void netheriteFromTwoDebrisAndEightGold(GameTestHelper h) {
        rung(h, "netherite", "lava", of(Items.ANCIENT_DEBRIS, 2), of(Items.GOLD_INGOT, 8), "btcf:netherite");
    }

    @GameTest(template = "empty", batch = "ladderAdamantium", timeoutTicks = 3600)
    public static void adamantium(GameTestHelper h) {
        rung(h, "adamantium", "lava", of(item("minecraft:music_disc_stal"), 2), null, "btcf:adamantium");
    }

    // ---- yields and limits ----

    /** What a melter holds after {@code ticks} of the given inputs and heat. */
    private static void measure(GameTestHelper h, String label, String fuel, List<ItemStack> in, int ticks) {
        if (skip(h)) {
            return;
        }
        BlockPos melter = new BlockPos(1, 2, 1);
        h.setBlock(melter, block("tconstruct:seared_melter"));
        fuel(h, melter.below(), fuel);
        Deque<ItemStack> queue = new ArrayDeque<>(in);
        h.onEachTick(() -> {
            if (!queue.isEmpty()) {
                feed(h, melter, queue);
            }
        });
        h.runAfterDelay(ticks, () -> {
            String lavaUsed = "";
            if (fuel.equals("lava")) {
                lavaUsed = ", lava used " + (4000 - fluid(h, melter.below()).getAmount()) + " mB";
            }
            LOG.info("LADDER measure {}: melter holds {} after {} ticks on {}{}", label, name(fluid(h, melter)), ticks, fuel, lavaUsed);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "ladderM1", timeoutTicks = 1600)
    public static void measureTwoDebris(GameTestHelper h) {
        measure(h, "2 ancient debris", "lava", of(Items.ANCIENT_DEBRIS, 2), 1500);
    }

    @GameTest(template = "empty", batch = "ladderM2", timeoutTicks = 1600)
    public static void measureTwoRawIron(GameTestHelper h) {
        measure(h, "2 raw iron", "coal", of(Items.RAW_IRON, 2), 1500);
    }

    @GameTest(template = "empty", batch = "ladderM3", timeoutTicks = 1600)
    public static void coalDoesNotMeltCobalt(GameTestHelper h) {
        measure(h, "cobalt on coal", "coal", of(item("tconstruct:raw_cobalt"), 1), 1500);
    }

    @GameTest(template = "empty", batch = "ladderM4", timeoutTicks = 1600)
    public static void lavaBucketInTheHeaterDoesNotMeltCobalt(GameTestHelper h) {
        measure(h, "cobalt on a lava bucket in the heater", "bucket", of(item("tconstruct:raw_cobalt"), 1), 1500);
    }

    @GameTest(template = "empty", batch = "ladderM5", timeoutTicks = 1600)
    public static void coalMeltsSandToGlass(GameTestHelper h) {
        measure(h, "sand (glass for the fuel tank)", "coal", of(Items.SAND, 1), 1500);
    }

    /** The glass for the lava fuel tank, from a coal melter: sand to molten glass to a block in the basin. */
    @GameTest(template = "empty", batch = "ladderGlass", timeoutTicks = 3600)
    public static void glassForTheFuelTankFromACoalMelter(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        BlockPos melter = new BlockPos(1, 2, 1);
        BlockPos basin = new BlockPos(1, 1, 0);
        BlockPos faucet = new BlockPos(1, 2, 0);
        h.setBlock(melter, block("tconstruct:seared_melter"));
        fuel(h, melter.below(), "coal");
        h.setBlock(basin, block("tconstruct:seared_basin"));
        BlockState tap = block("tconstruct:seared_faucet");
        var facing = (DirectionProperty) tap.getBlock().getStateDefinition().getProperty("facing");
        h.setBlock(faucet, tap.setValue(facing, away(h, melter, faucet)));
        h.assertTrue(items(h, melter).insertItem(0, new ItemStack(Items.SAND), false).isEmpty(), "the melter refused sand");
        boolean[] poured = {false};
        h.succeedWhen(() -> {
            if (!poured[0]) {
                h.assertTrue(fluid(h, melter).getAmount() >= 1000, "in the melter: " + name(fluid(h, melter)));
                BlockPos abs = h.absolutePos(faucet);
                h.getLevel().getBlockState(abs).use(h.getLevel(), h.makeMockPlayer(), InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
                poured[0] = true;
            }
            IItemHandler out = items(h, basin);
            ItemStack got = ItemStack.EMPTY;
            for (int slot = 0; slot < out.getSlots(); slot++) {
                if (!out.getStackInSlot(slot).isEmpty()) {
                    got = out.getStackInSlot(slot);
                }
            }
            h.assertTrue(!got.isEmpty(), "nothing in the basin yet");
            String tank = craft(h, "fuel tank from the cast glass", new String[] {"BBB", "BGB", "BBB"},
                    java.util.Map.of('B', item("tconstruct:seared_brick"), 'G', got.getItem()));
            h.assertTrue(tank.equals("tconstruct:seared_fuel_tank"), got + " does not make a fuel tank: " + tank);
            LOG.info("LADDER glass: PASS cast {} with coal heat, and it makes the fuel tank", ForgeRegistries.ITEMS.getKey(got.getItem()));
        });
    }

    // ---- crafting ----

    /** Crafts a 3x3 grid through the server's recipes; logs what comes out and how many recipes claim the grid. */
    private static String craft(GameTestHelper h, String label, String[] rows, java.util.Map<Character, Item> key) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu((MenuType<?>) null, -1) {
            @Override
            public ItemStack quickMoveStack(Player p, int i) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player p) {
                return true;
            }
        }, 3, 3);
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                if (rows[y].charAt(x) != ' ') {
                    grid.setItem(y * 3 + x, new ItemStack(key.get(rows[y].charAt(x))));
                }
            }
        }
        List<CraftingRecipe> found = h.getLevel().getRecipeManager().getRecipesFor(RecipeType.CRAFTING, grid, h.getLevel());
        StringBuilder out = new StringBuilder();
        for (CraftingRecipe r : found) {
            ItemStack s = r.assemble(grid, h.getLevel().registryAccess());
            out.append(s.getCount()).append("x ").append(ForgeRegistries.ITEMS.getKey(s.getItem())).append(" [").append(r.getId()).append("] ");
        }
        LOG.info("LADDER craft {}: {}", label, found.isEmpty() ? "NOTHING" : out.toString());
        return found.size() == 1 ? ForgeRegistries.ITEMS.getKey(found.get(0).assemble(grid, h.getLevel().registryAccess()).getItem()).toString() : "";
    }

    @GameTest(template = "empty", batch = "ladderCraft")
    public static void theBlocksCraftFromEarlyMaterials(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        Item brick = item("tconstruct:seared_brick");
        Item bricks = item("tconstruct:seared_bricks");
        var key = java.util.Map.of('B', brick, 'G', bricks);
        List<String> bad = new ArrayList<>();
        String[][] tests = {
                {"melter", "BGB/BBB", "tconstruct:seared_melter"},
                {"alloyer", "B B/BGB/BBB", "tconstruct:scorched_alloyer"},
                {"heater", "BBB/B B/BBB", "tconstruct:seared_heater"},
                {"casting table", "BBB/B B/B B", "tconstruct:seared_table"},
                {"faucet", "B B/ B ", "tconstruct:seared_faucet"}};
        for (String[] t : tests) {
            String got = craft(h, t[0], t[1].split("/"), key);
            if (!got.equals(t[2])) {
                bad.add(t[0] + " gave '" + got + "'");
            }
        }
        if (!craft(h, "fuel tank (needs glass)", new String[] {"BBB", "BGB", "BBB"}, java.util.Map.of('B', brick, 'G', Items.GLASS))
                .equals("tconstruct:seared_fuel_tank")) {
            bad.add("fuel tank");
        }
        if (!craft(h, "blank sand cast", new String[] {"SSS"}, java.util.Map.of('S', Items.SAND)).equals("tconstruct:blank_sand_cast")) {
            bad.add("sand cast");
        }
        for (String id : new String[] {"tconstruct:smeltery/casts/sand/builder_cast/pick_head", "tconstruct:tables/pattern",
                "tconstruct:smeltery/seared/grout"}) {
            boolean there = h.getLevel().getRecipeManager().byKey(new ResourceLocation(id)).isPresent();
            LOG.info("LADDER recipe {}: {}", id, there ? "loaded" : "MISSING");
            if (!there) {
                bad.add(id);
            }
        }
        h.assertTrue(bad.isEmpty(), "crafting problems: " + bad);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ladderSoulforge")
    public static void theSoulforgedPickNeedsAnAdamantiumHead(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        Item ingot = item("btcf:soulforged_steel_ingot");
        ItemStack handle = new ItemStack(ForgeRegistries.ITEMS.tags().getTag(
                net.minecraft.tags.ItemTags.create(new ResourceLocation("btcf:tool_handles/high_quality"))).iterator().next());
        h.assertTrue(!new ItemStack(ingot).is(net.minecraft.tags.ItemTags.create(new ResourceLocation("forge:ingots/steel"))),
                "soulforged steel is still tagged as steel");
        SoulforgeRecipe recipe = h.getLevel().getRecipeManager().getAllRecipesFor(BtcfRecipeTypes.SOULFORGE).stream()
                .filter(r -> r.getId().getPath().endsWith("0044_steel_pickaxe")).findFirst()
                .orElseThrow(() -> new GameTestAssertException("no soulforged pickaxe recipe"));
        for (String head : new String[] {"btcf:adamantium", "btcf:netherite", "none"}) {
            List<ItemStack> cells = new ArrayList<>(java.util.Collections.nCopies(16, ItemStack.EMPTY));
            for (int i = 0; i < 3; i++) {
                cells.set(i, new ItemStack(ingot));
                cells.set((i + 1) * 4 + 1, handle.copy());
            }
            if (!head.equals("none")) {
                ItemStack part = new ItemStack(item("tconstruct:pick_head"));
                part.getOrCreateTag().putString("Material", head);
                cells.set(6, part);
            }
            boolean ok = recipe.matches(cells);
            LOG.info("LADDER soulforge pickaxe with head {}: {}", head, ok ? "crafts" : "refused");
            h.assertTrue(ok == head.equals("btcf:adamantium"), "head " + head + " matches=" + ok);
        }
        h.succeed();
    }
}
