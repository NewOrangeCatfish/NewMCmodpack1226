package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import io.netty.channel.embedded.EmbeddedChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server tick cost checks. Each test times the real Forge event bus with the real btcf handlers on real entities, so the
 * number is what one entity or one player costs per tick on a server. The numbers go to the log as {@code [btcf-perf]}
 * lines; the assertions are generous budgets (a slow CI machine must not fail them) that only catch a handler that got
 * an order of magnitude worse, for example an entity scan or a registry lookup added to a per tick path.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PerfGameTests {
    private static final int WARMUP = 3000;
    private static final int ITERATIONS = 20000;

    /** Average nanoseconds of one call of {@code r}, after a warm-up so the JIT has compiled it. */
    static double nsPerCall(Runnable r) {
        for (int i = 0; i < WARMUP; i++) r.run();
        long t = System.nanoTime();
        for (int i = 0; i < ITERATIONS; i++) r.run();
        return (System.nanoTime() - t) / (double) ITERATIONS;
    }

    private static void report(String name, double ns) {
        System.out.printf("[btcf-perf] %-48s %10.0f ns%n", name, ns);
    }

    private static ServerPlayer newPlayer(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, helper.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-perf"));
        new ServerGamePacketListenerImpl(server, conn, p);
        return p;
    }

    /** What every living entity costs per tick in btcf handlers (all LivingTickEvent listeners together). */
    @GameTest(batch = "perf", template = "arena", timeoutTicks = 600)
    public static void livingTickEventCostPerEntity(GameTestHelper h) {
        List<EntityType<? extends LivingEntity>> types = new ArrayList<>(List.of(
                EntityType.COW, EntityType.PIG, EntityType.SHEEP, EntityType.CHICKEN, EntityType.WOLF, EntityType.HORSE,
                EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.SQUID, EntityType.CREEPER, EntityType.VILLAGER,
                EntityType.BAT));
        double worst = 0;
        String worstName = "";
        for (EntityType<? extends LivingEntity> type : types) {
            LivingEntity e = h.spawn(type, new BlockPos(2, 2, 2));
            double ns = nsPerCall(() -> MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingTickEvent(e)));
            report("LivingTickEvent " + EntityType.getKey(type).getPath(), ns);
            if (ns > worst) {
                worst = ns;
                worstName = EntityType.getKey(type).getPath();
            }
            e.discard();
        }
        // 500 ns would already be 25 ms per tick for 50,000 entities; the budget is 20 microseconds per entity.
        h.assertTrue(worst < 20_000, "slowest living tick handler set: " + worstName + " " + worst + " ns (budget 20000)");
        h.succeed();
    }

    /** What every player costs per tick in btcf handlers (all PlayerTickEvent listeners together), full inventory. */
    @GameTest(batch = "perf", template = "arena", timeoutTicks = 600)
    public static void playerTickEventCostPerPlayer(GameTestHelper h) {
        ServerPlayer p = newPlayer(h);
        var items = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValues().stream()
                .filter(i -> i != Items.AIR).limit(41).toList();
        for (int i = 0; i < Math.min(36, items.size()); i++) p.getInventory().setItem(i, new ItemStack(items.get(i)));
        // tickCount 1: the advancement scan (every 20th tick) does not run, this is the cost of an ordinary tick
        p.tickCount = 1;
        double ns = nsPerCall(() -> MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p)));
        report("PlayerTickEvent (END), ordinary tick", ns);
        var end = new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p);
        report("  PlayerRules.tick", nsPerCall(() -> io.github.neworangecatfish.btcf.player.PlayerRules.tick(end)));
        report("  BeaconEvents.playerTick", nsPerCall(() -> io.github.neworangecatfish.btcf.endgame.beacon.BeaconEvents.playerTick(end)));
        report("  WeightedSwimming.onTick", nsPerCall(() -> io.github.neworangecatfish.btcf.player.WeightedSwimming.onTick(end)));
        report("  isInGloom", nsPerCall(() -> io.github.neworangecatfish.btcf.player.PlayerRules.isInGloom(p,
                io.github.neworangecatfish.btcf.difficulty.DifficultyData.current(p.getServer()))));
        report("  DifficultyData.current", nsPerCall(() -> io.github.neworangecatfish.btcf.difficulty.DifficultyData.current(p.getServer())));
        p.tickCount = 20;
        double scanTick = nsPerCall(() -> MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p)));
        report("PlayerTickEvent (END), scan tick (every 20th)", scanTick);
        double scan = nsPerCall(() -> io.github.neworangecatfish.btcf.advancement.AdvancementHooks.scanInventory(p));
        report("AdvancementHooks.scanInventory, 36 stacks", scan);
        h.assertTrue(ns < 100_000, "player tick handlers " + ns + " ns (budget 100000)");
        h.assertTrue(scan < 2_000_000, "inventory scan " + scan + " ns (budget 2000000)");
        h.succeed();
    }

    /** An item entity pays the ItemEntityMixin hook on every tick. */
    @GameTest(batch = "perf", template = "arena", timeoutTicks = 600)
    public static void itemEntityHookCost(GameTestHelper h) {
        ItemEntity plain = new ItemEntity(h.getLevel(), h.absolutePos(new BlockPos(2, 2, 2)).getX() + 0.5,
                h.absolutePos(new BlockPos(2, 2, 2)).getY(), h.absolutePos(new BlockPos(2, 2, 2)).getZ() + 0.5, new ItemStack(Items.COBBLESTONE));
        plain.setDeltaMovement(0, 0, 0);
        double ns = nsPerCall(() -> io.github.neworangecatfish.btcf.item.SpecialItemEntities.afterTick(plain));
        report("SpecialItemEntities.afterTick (plain item)", ns);
        Entity sap = new ItemEntity(h.getLevel(), plain.getX(), plain.getY(), plain.getZ(), new ItemStack(BtcfItems.get("blood_wood_sapling")));
        h.assertTrue(sap != null, "sapling item");
        h.assertTrue(ns < 5_000, "item hook " + ns + " ns (budget 5000)");
        h.succeed();
    }


    /**
     * Random ticks make saplings grow into trees and plants spread, and the blocks land outside the test's own template,
     * where a later test with a small template would meet them (two unrelated tests failed now and then, ran). Clear the
     * space above and around the test spot and the entities in it when the test is done.
     */
    private static void wipeAround(GameTestHelper h, BlockPos rel) {
        var level = h.getLevel();
        BlockPos c = h.absolutePos(rel);
        var box = new net.minecraft.world.phys.AABB(c).inflate(10.0, 0.0, 10.0).expandTowards(0, 22, 0);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-10, 0, -10), c.offset(10, 22, 10))) {
            if (!level.getBlockState(p).isAir()) level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
        }
        level.getEntitiesOfClass(Entity.class, box, e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(Entity::discard);
    }

    /** Idle and busy block entities: the cost of one server tick of each machine block entity that has a ticker. */
    @GameTest(batch = "perf", template = "arena", timeoutTicks = 600)
    public static void blockEntityTickerCost(GameTestHelper h) {
        String[] ids = {"oven", "campfire", "cauldron", "crucible", "millstone", "turntable", "hopper", "loom", "hamper", "basket",
                "bark_box", "beacon", "arcane_vessel", "crude_brick", "hibachi", "kiln"};
        BlockPos rel = new BlockPos(3, 2, 3);
        double worst = 0;
        String worstName = "";
        for (String id : ids) {
            var block = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, id));
            if (block == null || block == net.minecraft.world.level.block.Blocks.AIR) {
                System.out.println("[btcf-perf] (no block " + id + ")");
                continue;
            }
            h.setBlock(rel, block);
            BlockPos abs = h.absolutePos(rel);
            var level = h.getLevel();
            var state = level.getBlockState(abs);
            var be = level.getBlockEntity(abs);
            if (be == null) {
                System.out.println("[btcf-perf] (no block entity on " + id + ")");
                continue;
            }
            @SuppressWarnings({"unchecked", "rawtypes"})
            net.minecraft.world.level.block.entity.BlockEntityTicker<net.minecraft.world.level.block.entity.BlockEntity> t =
                    (net.minecraft.world.level.block.entity.BlockEntityTicker) state.getTicker(level, (net.minecraft.world.level.block.entity.BlockEntityType) be.getType());
            if (t == null) {
                System.out.println("[btcf-perf] (no server ticker on " + id + ")");
                continue;
            }
            double ns = nsPerCall(() -> t.tick(level, abs, level.getBlockState(abs), be));
            report("block entity tick idle " + id, ns);
            if (ns > worst) {
                worst = ns;
                worstName = id;
            }
            h.setBlock(rel, net.minecraft.world.level.block.Blocks.AIR);
        }
        h.assertTrue(worst < 50_000, "slowest idle block entity tick " + worstName + " " + worst + " ns (budget 50000)");
        h.succeed();
    }

    /** Random ticks: the average cost of a random tick of every btcf block that takes them, slowest first. */
    @GameTest(batch = "perf", template = "arena", timeoutTicks = 1200)
    public static void randomTickCostPerBlock(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos rel = new BlockPos(3, 2, 3);
        BlockPos abs = h.absolutePos(rel);
        var rnd = level.getRandom();
        List<String> rows = new ArrayList<>();
        double worst = 0;
        String worstName = "";
        int measured = 0;
        List<String> crashed = new ArrayList<>();
        for (var block : net.minecraftforge.registries.ForgeRegistries.BLOCKS) {
            var key = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(block);
            if (key == null || !key.getNamespace().equals(BtcfInfo.MOD_ID)) continue;
            var state = block.defaultBlockState();
            if (!state.isRandomlyTicking()) continue;
            h.setBlock(rel, state);
            long total = 0;
            int calls = 400;
            try {
                for (int i = 0; i < calls; i++) {
                    if (level.getBlockState(abs) != state) h.setBlock(rel, state);
                    long t0 = System.nanoTime();
                    state.randomTick(level, abs, rnd);
                    total += System.nanoTime() - t0;
                }
            } catch (RuntimeException ex) {
                // an exception in a random tick stops a real server, so it fails the test
                crashed.add(key.getPath() + ": " + ex);
                continue;
            }
            double ns = total / (double) calls;
            measured++;
            rows.add(String.format("%12.0f ns  %s", ns, key.getPath()));
            if (ns > worst) {
                worst = ns;
                worstName = key.getPath();
            }
            h.setBlock(rel, net.minecraft.world.level.block.Blocks.AIR);
        }
        wipeAround(h, rel);
        rows.sort((a, b) -> b.compareTo(a));
        System.out.println("[btcf-perf] random tick, " + measured + " btcf blocks, slowest first:");
        rows.stream().limit(25).forEach(r -> System.out.println("[btcf-perf]   " + r));
        h.assertTrue(crashed.isEmpty(), "random tick threw on: " + crashed);
        h.assertTrue(measured > 0, "no randomly ticking btcf block found");
        h.assertTrue(worst < 500_000, "slowest random tick " + worstName + " " + worst + " ns (budget 500000)");
        h.succeed();
    }

    /**
     * A scheduled tick and a random tick on the default state of every btcf block must not throw: an exception there stops
     * a real server. (Found: stairs built on a block with its own state property forwarded their tick to it.)
     */
    @GameTest(batch = "perf", template = "arena", timeoutTicks = 1200)
    public static void noBtcfBlockThrowsOnTick(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos rel = new BlockPos(3, 2, 3);
        BlockPos abs = h.absolutePos(rel);
        var rnd = level.getRandom();
        List<String> crashed = new ArrayList<>();
        int n = 0;
        for (var block : net.minecraftforge.registries.ForgeRegistries.BLOCKS) {
            var key = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(block);
            if (key == null || !key.getNamespace().equals(BtcfInfo.MOD_ID)) continue;
            var state = block.defaultBlockState();
            n++;
            try {
                h.setBlock(rel, state);
                state.tick(level, abs, rnd);
                level.getBlockState(abs).randomTick(level, abs, rnd);
            } catch (RuntimeException ex) {
                crashed.add(key.getPath() + ": " + ex);
            } finally {
                h.setBlock(rel, net.minecraft.world.level.block.Blocks.AIR);
                level.getEntitiesOfClass(Entity.class, new net.minecraft.world.phys.AABB(abs).inflate(2.0),
                        e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(Entity::discard);
            }
        }
        wipeAround(h, rel);
        System.out.println("[btcf-perf] ticked " + n + " btcf blocks, " + crashed.size() + " threw");
        h.assertTrue(crashed.isEmpty(), "tick threw on: " + crashed);
        h.succeed();
    }
}
