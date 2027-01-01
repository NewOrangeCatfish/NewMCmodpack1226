package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.tinkers.TinkersChecks;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * MEASUREMENT ONLY (thread "Measure the work per ladder step"), not meant for dev: prints {@code [ladder]} lines with what real
 * Tinkers picks do under btcf's BTW rules. Runs with REAL_MODS=tinkers; without Tinkers every test passes at once.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class LadderWorkMeasureGameTests {
    private static final BlockPos P = new BlockPos(3, 2, 3);
    /** Client pause between two blocks that are not instant (vanilla MultiPlayerGameMode destroyDelay). */
    private static final int BREAK_DELAY = 5;
    private static final String[] HEADS = {"flint", "rock", "copper", "bronze", "iron", "steel", "cobalt", "manyullyn"};

    private static boolean skip(GameTestHelper h) {
        if (ModList.get().isLoaded("tconstruct")) return false;
        h.succeed();
        return true;
    }

    private static void log(String s) {
        System.out.println("[ladder] " + s);
    }

    private static Block block(String id) {
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        if (b == null || b == Blocks.AIR && !id.equals("minecraft:air")) throw new IllegalStateException("no block " + id);
        return b;
    }

    private static ItemStack item(String id, int n) {
        var i = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (i == null || i == net.minecraft.world.item.Items.AIR) throw new IllegalStateException("no item " + id);
        return new ItemStack(i, n);
    }

    @SuppressWarnings("unchecked")
    private static BlockState state(String spec) {
        int at = spec.indexOf('@');
        BlockState s = block(at < 0 ? spec : spec.substring(0, at)).defaultBlockState();
        if (at >= 0) {
            var prop = (IntegerProperty) s.getBlock().getStateDefinition().getProperty("damage");
            s = s.setValue(prop, Integer.parseInt(spec.substring(at + 1)));
        }
        return s;
    }

    private static AABB around(GameTestHelper h) {
        return new AABB(h.absolutePos(P)).inflate(3);
    }

    private static Map<String, Integer> sweep(GameTestHelper h) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, around(h))) {
            out.merge(ForgeRegistries.ITEMS.getKey(e.getItem().getItem()).getPath(), e.getItem().getCount(), Integer::sum);
            e.discard();
        }
        return out;
    }

    /** Ticks of holding the button to finish one break of what stands at P, or -1 if it never finishes. */
    private static int ticks(GameTestHelper h, ServerPlayer p) {
        BlockPos at = h.absolutePos(P);
        float progress = h.getLevel().getBlockState(at).getDestroyProgress(p, h.getLevel(), at);
        return progress <= 0 ? -1 : (int) Math.max(1, Math.ceil(1f / progress - 1e-4));
    }

    @GameTest(template = "arena", batch = "ladderMining", timeoutTicks = 400)
    public static void mining(GameTestHelper h) {
        if (skip(h)) return;
        String[] blocks = {"minecraft:stone", "btcf:upper_strata_rough_stone@4", "minecraft:deepslate", "btcf:mid_strata_rough_stone@4",
                "btcf:deep_strata_stone", "btcf:deep_strata_rough_stone@4", "minecraft:coal_ore", "minecraft:copper_ore",
                "minecraft:iron_ore", "minecraft:deepslate_iron_ore", "btcf:deep_strata_iron_ore", "minecraft:deepslate_gold_ore",
                "btcf:deep_strata_gold_ore", "minecraft:netherrack", "minecraft:nether_gold_ore", "tconstruct:cobalt_ore",
                "minecraft:ancient_debris", "minecraft:obsidian"};
        ServerPlayer p = PathPlayers.join(h, new BlockPos(1, 2, 1));
        try {
            for (String head : HEADS) {
                ItemStack probe = TinkersChecks.tool("tconstruct:pickaxe", "tconstruct:" + head);
                var stats = probe.getTag().getCompound("tic_stats");
                log(String.format("TOOL %s durability=%.0f speed=%.2f tier=%s maxDamage=%d", head,
                        stats.getFloat("tconstruct:durability"), stats.getFloat("tconstruct:mining_speed"),
                        stats.getString("tconstruct:harvest_tier"), probe.getMaxDamage()));
                for (String spec : blocks) {
                    ItemStack tool = TinkersChecks.tool("tconstruct:pickaxe", "tconstruct:" + head);
                    p.setItemInHand(InteractionHand.MAIN_HAND, tool);
                    p.setOnGround(true);
                    h.setBlock(P, Blocks.AIR);
                    sweep(h);
                    h.setBlock(P, state(spec));
                    int first = ticks(h, p);
                    Map<String, Integer> drops = new LinkedHashMap<>();
                    Map<String, Integer> firstDrops = null;
                    int breaks = 0, total = 0;
                    StringBuilder steps = new StringBuilder();
                    while (!h.getBlockState(P).isAir() && breaks < 30) {
                        int t = ticks(h, p);
                        if (t < 0) break;
                        total += t + (t > 1 ? BREAK_DELAY : 0);
                        steps.append(steps.length() == 0 ? "" : "+").append(t);
                        p.gameMode.destroyBlock(h.absolutePos(P));
                        breaks++;
                        Map<String, Integer> got = sweep(h);
                        if (firstDrops == null) firstDrops = got;
                        got.forEach((k, v) -> drops.merge(k, v, Integer::sum));
                    }
                    boolean gone = h.getBlockState(P).isAir();
                    log(String.format("BREAK %s %s firstTicks=%d breaks=%d totalTicks=%d gone=%s wear=%d steps=%s firstDrops=%s allDrops=%s",
                            head, spec, first, breaks, total, gone, tool.getDamageValue(), steps, firstDrops, drops));
                }
            }
        } finally {
            h.setBlock(P, Blocks.AIR);
            sweep(h);
            PathPlayers.leave(p);
        }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "ladderDrops", timeoutTicks = 200)
    public static void oreDrops(GameTestHelper h) {
        if (skip(h)) return;
        int rolls = 4000;
        for (String head : new String[] {"flint", "bronze", "iron", "cobalt"}) {
            ItemStack tool = TinkersChecks.tool("tconstruct:pickaxe", "tconstruct:" + head);
            for (String id : new String[] {"minecraft:coal_ore", "minecraft:copper_ore", "minecraft:deepslate_copper_ore",
                    "minecraft:iron_ore", "minecraft:deepslate_iron_ore", "minecraft:deepslate_gold_ore", "minecraft:nether_gold_ore",
                    "tconstruct:cobalt_ore", "minecraft:ancient_debris"}) {
                BlockState s = block(id).defaultBlockState();
                h.setBlock(P, s);
                Map<String, Integer> sum = new LinkedHashMap<>();
                for (int i = 0; i < rolls; i++) {
                    for (ItemStack d : Block.getDrops(s, h.getLevel(), h.absolutePos(P), null, null, tool)) {
                        sum.merge(ForgeRegistries.ITEMS.getKey(d.getItem()).getPath(), d.getCount(), Integer::sum);
                    }
                }
                StringBuilder avg = new StringBuilder();
                sum.forEach((k, v) -> avg.append(k).append('=').append(String.format("%.3f", v / (double) rolls)).append(' '));
                log("DROPS " + head + " " + id + " " + avg);
            }
        }
        h.setBlock(P, Blocks.AIR);
        h.succeed();
    }

    /** Does a sledge hammer take the eight neighbours through the same rough stone steps? */
    @GameTest(template = "arena", batch = "ladderHammer", timeoutTicks = 200)
    public static void hammer(GameTestHelper h) {
        if (skip(h)) return;
        ServerPlayer p = PathPlayers.join(h, new BlockPos(3, 2, 1));
        try {
            ItemStack tool = TinkersChecks.tool("tconstruct:sledge_hammer", "tconstruct:iron");
            p.setItemInHand(InteractionHand.MAIN_HAND, tool);
            p.setOnGround(true);
            p.setYRot(0f);
            p.setXRot(0f);
            for (int x = 2; x <= 4; x++) for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(x, y, 3), Blocks.STONE);
            sweep(h);
            int t = ticks(h, p);
            p.gameMode.destroyBlock(h.absolutePos(P));
            StringBuilder out = new StringBuilder();
            for (int y = 3; y >= 1; y--) {
                for (int x = 2; x <= 4; x++) out.append(ForgeRegistries.BLOCKS.getKey(h.getBlockState(new BlockPos(x, y, 3)).getBlock()).getPath()).append(',');
                out.append(" / ");
            }
            log("HAMMER iron ticks=" + t + " wear=" + tool.getDamageValue() + " after one break: " + out + " drops=" + sweep(h));
            for (int x = 2; x <= 4; x++) for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(x, y, 3), Blocks.AIR);
        } finally {
            sweep(h);
            PathPlayers.leave(p);
        }
        h.succeed();
    }

    private static void fullBlock(GameTestHelper h, ServerPlayer p, ItemStack tool, BlockPos at, String spec, String label) {
        p.setItemInHand(InteractionHand.MAIN_HAND, tool);
        p.setOnGround(true);
        h.getLevel().setBlock(at, state(spec), 3);
        int breaks = 0, total = 0;
        StringBuilder steps = new StringBuilder();
        while (!h.getLevel().getBlockState(at).isAir() && breaks < 30) {
            float pr = h.getLevel().getBlockState(at).getDestroyProgress(p, h.getLevel(), at);
            if (pr <= 0) break;
            int t = (int) Math.max(1, Math.ceil(1f / pr - 1e-4));
            total += t + (t > 1 ? BREAK_DELAY : 0);
            steps.append(steps.length() == 0 ? "" : "+").append(t);
            p.gameMode.destroyBlock(at);
            breaks++;
        }
        log(String.format("DEPTH %s y=%d %s breaks=%d totalTicks=%d steps=%s", label, at.getY(), spec, breaks, total, steps));
        h.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3)).forEach(ItemEntity::discard);
    }

    /** Copper's "dwarven" trait reads the height; bronze exists only with tin (stand-in tag for this measurement). */
    @GameTest(template = "arena", batch = "ladderDepth", timeoutTicks = 400)
    public static void depthAndBronze(GameTestHelper h) {
        if (skip(h)) return;
        ServerPlayer p = PathPlayers.join(h, new BlockPos(1, 2, 1));
        try {
            BlockPos base = h.absolutePos(P);
            log("arena y=" + base.getY());
            for (String head : new String[] {"copper", "bronze", "iron"}) {
                ItemStack probe = TinkersChecks.tool("tconstruct:pickaxe", "tconstruct:" + head);
                var stats = probe.getTag().getCompound("tic_stats");
                log(String.format("TOOL2 %s durability=%.0f speed=%.2f tier=%s", head, stats.getFloat("tconstruct:durability"),
                        stats.getFloat("tconstruct:mining_speed"), stats.getString("tconstruct:harvest_tier")));
                for (int y : new int[] {60, 20, -20, -50}) {
                    BlockPos at = new BlockPos(base.getX(), y, base.getZ());
                    Vec3 stand = new Vec3(at.getX() - 1.5, y, at.getZ() - 1.5);
                    p.teleportTo(h.getLevel(), stand.x, stand.y, stand.z, 0f, 0f);
                    for (String spec : new String[] {"minecraft:stone", "minecraft:deepslate", "minecraft:iron_ore"}) {
                        fullBlock(h, p, TinkersChecks.tool("tconstruct:pickaxe", "tconstruct:" + head), at, spec, head);
                    }
                }
            }
        } finally {
            PathPlayers.leave(p);
        }
        h.succeed();
    }

    /** Control for the hammer test: the same swing on cobblestone, which has no rough stone step. */
    @GameTest(template = "arena", batch = "ladderHammer2", timeoutTicks = 200)
    public static void hammerControl(GameTestHelper h) {
        if (skip(h)) return;
        ServerPlayer p = PathPlayers.join(h, new BlockPos(3, 2, 1));
        try {
            for (String id : new String[] {"minecraft:cobblestone", "minecraft:iron_ore"}) {
                ItemStack tool = TinkersChecks.tool("tconstruct:sledge_hammer", "tconstruct:iron");
                p.setItemInHand(InteractionHand.MAIN_HAND, tool);
                p.setOnGround(true);
                for (int x = 2; x <= 4; x++) for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(x, y, 3), block(id));
                sweep(h);
                p.gameMode.destroyBlock(h.absolutePos(P));
                int air = 0;
                for (int x = 2; x <= 4; x++) for (int y = 1; y <= 3; y++) if (!h.getBlockState(new BlockPos(x, y, 3)).is(block(id))) air++;
                log("HAMMER control " + id + " blocks changed by one swing=" + air + " drops=" + sweep(h));
                for (int x = 2; x <= 4; x++) for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(x, y, 3), Blocks.AIR);
            }
        } finally {
            sweep(h);
            PathPlayers.leave(p);
        }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "ladderTin", timeoutTicks = 1200)
    public static void tinAndBronze(GameTestHelper h) {
        if (skip(h)) return;
        melt(h, 0, false, "minecraft:clay_ball", 1);
        cast(h, 0, "tconstruct:molten_bronze");
        h.runAtTickTime(1160, h::succeed);
    }

    // ---- melting and casting ------------------------------------------------------------------------------------------

    private static IItemHandler items(GameTestHelper h, BlockPos rel) {
        return h.getBlockEntity(rel).getCapability(ForgeCapabilities.ITEM_HANDLER, null).orElseThrow(() -> new IllegalStateException("no items at " + rel));
    }

    private static IFluidHandler fluids(GameTestHelper h, BlockPos rel, Direction side) {
        return h.getBlockEntity(rel).getCapability(ForgeCapabilities.FLUID_HANDLER, side).orElseThrow(() -> new IllegalStateException("no fluid at " + rel));
    }

    private static int mb(GameTestHelper h, BlockPos rel) {
        IFluidHandler f = fluids(h, rel, null);
        int sum = 0;
        for (int i = 0; i < f.getTanks(); i++) sum += f.getFluidInTank(i).getAmount();
        return sum;
    }

    private static String contents(GameTestHelper h, BlockPos rel) {
        IFluidHandler f = fluids(h, rel, null);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < f.getTanks(); i++) {
            FluidStack s = f.getFluidInTank(i);
            if (!s.isEmpty()) out.append(ForgeRegistries.FLUIDS.getKey(s.getFluid()).getPath()).append('=').append(s.getAmount()).append("mB ");
        }
        return out.toString();
    }

    /** One melter on its own heat source; logs the ticks until the tank stops rising and the items are gone. */
    private static void melt(GameTestHelper h, int column, boolean lava, String itemId, int count) {
        BlockPos heat = new BlockPos(1 + column * 2, 2, 1);
        BlockPos melter = heat.above();
        h.setBlock(heat, block(lava ? "tconstruct:seared_fuel_tank" : "tconstruct:seared_heater"));
        h.setBlock(melter, block("tconstruct:seared_melter"));
        if (lava) {
            int n = fluids(h, heat, null).fill(new FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 4000), IFluidHandler.FluidAction.EXECUTE);
            log("fuel lava filled " + n);
        } else {
            ItemHandlerHelper.insertItem(items(h, heat), item("minecraft:coal", 64), false);
        }
        ItemStack left = ItemHandlerHelper.insertItem(items(h, melter), item(itemId, count), false);
        int inside = count - left.getCount();
        long start = h.getTick();
        long[] done = {-1};
        h.onEachTick(() -> {
            if (done[0] >= 0) return;
            IItemHandler in = items(h, melter);
            boolean empty = true;
            for (int i = 0; i < in.getSlots(); i++) empty &= in.getStackInSlot(i).isEmpty();
            if (empty) {
                done[0] = h.getTick() - start;
                log("MELT " + (lava ? "lava " : "coal ") + inside + "x " + itemId + " ticks=" + done[0] + " got " + contents(h, melter));
            }
        });
        h.runAtTickTime(1150, () -> {
            if (done[0] < 0) log("MELT " + (lava ? "lava " : "coal ") + inside + "x " + itemId + " NOT DONE after 1150 ticks, tank " + mb(h, melter) + "mB " + contents(h, melter));
        });
    }

    @GameTest(template = "arena", batch = "ladderMelt", timeoutTicks = 1200)
    public static void meltingCoal(GameTestHelper h) {
        if (skip(h)) return;
        melt(h, 0, false, "minecraft:raw_copper", 1);
        melt(h, 1, false, "btcf:iron_ore_chunk", 3);
        melt(h, 2, false, "btcf:iron_ore_chunk_storage", 2);
        h.runAtTickTime(1160, h::succeed);
    }

    @GameTest(template = "arena", batch = "ladderMeltTwo", timeoutTicks = 1200)
    public static void meltingCoalAndLava(GameTestHelper h) {
        if (skip(h)) return;
        melt(h, 0, false, "minecraft:iron_ingot", 1);
        melt(h, 1, true, "tconstruct:raw_cobalt", 2);
        melt(h, 2, true, "minecraft:iron_ingot", 1);
        h.runAtTickTime(1160, h::succeed);
    }

    private static void cast(GameTestHelper h, int column, String fluidId) {
        BlockPos table = new BlockPos(1 + column, 2, 5);
        h.setBlock(table, block("tconstruct:seared_table"));
        ItemStack left = ItemHandlerHelper.insertItem(items(h, table), item("tconstruct:pick_head_cast", 1), false);
        Fluid fluid = ForgeRegistries.FLUIDS.getValue(new ResourceLocation(fluidId));
        int n = fluids(h, table, Direction.UP).fill(new FluidStack(fluid, 180), IFluidHandler.FluidAction.EXECUTE);
        long start = h.getTick();
        long[] done = {-1};
        h.onEachTick(() -> {
            if (done[0] >= 0) return;
            IItemHandler in = items(h, table);
            for (int i = 0; i < in.getSlots(); i++) {
                ItemStack s = in.getStackInSlot(i);
                if (!s.isEmpty() && ForgeRegistries.ITEMS.getKey(s.getItem()).getPath().equals("pick_head")) {
                    done[0] = h.getTick() - start;
                    log("CAST " + fluidId + " filled=" + n + "mB castLeft=" + left.getCount() + " ticks=" + done[0]);
                }
            }
        });
        h.runAtTickTime(1150, () -> {
            if (done[0] < 0) log("CAST " + fluidId + " filled=" + n + "mB castLeft=" + left.getCount() + " NOT DONE");
        });
    }

    @GameTest(template = "arena", batch = "ladderCast", timeoutTicks = 1200)
    public static void casting(GameTestHelper h) {
        if (skip(h)) return;
        String[] metals = {"copper", "bronze", "iron", "steel", "cobalt"};
        for (int i = 0; i < metals.length; i++) cast(h, i, "tconstruct:molten_" + metals[i]);
        h.runAtTickTime(1160, h::succeed);
    }
}
