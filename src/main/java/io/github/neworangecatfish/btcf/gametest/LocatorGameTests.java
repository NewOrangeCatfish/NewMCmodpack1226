package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.locator.PileFlight;
import io.github.neworangecatfish.btcf.locator.PileTargets;
import io.github.neworangecatfish.btcf.locator.PileTracers;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless tests of the three locator piles. They use a fake {@link PileTargets} (the test world has no generated
 * villages) and each test throws from its own far-away X so that tests sharing the tracer list do not mix.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class LocatorGameTests {
    private static ServerPlayer player(GameTestHelper h, double x) {
        MinecraftServer server = h.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-pile"));
        new ServerGamePacketListenerImpl(server, conn, p);
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(x, 100, 0);
        return p;
    }

    private static boolean done(ServerPlayer p, MinecraftServer s, String id) {
        Advancement a = s.getAdvancements().getAdvancement(new ResourceLocation(id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    /** Award an advancement and all its parents (the BTW prerequisite rule needs them). */
    private static void awardWithParents(ServerPlayer p, MinecraftServer s, String id) {
        Advancement a = s.getAdvancements().getAdvancement(new ResourceLocation(id));
        if (a == null) return;
        if (a.getParent() != null) awardWithParents(p, s, a.getParent().getId().toString());
        for (String c : new java.util.ArrayList<String>() {{ p.getAdvancements().getOrStartProgress(a).getRemainingCriteria().forEach(this::add); }}) {
            p.getAdvancements().award(a, c);
        }
    }

    private static long tracersAt(double x) {
        return PileTracers.snapshot().stream().filter(t -> Math.abs(t.flight().x - x) < 2.0).count();
    }

    private static PileTargets fake(List<BlockPos> villages, List<BlockPos> temples, Optional<BlockPos> fortress, Optional<BoundingBox> bounds) {
        return new PileTargets() {
            @Override public List<BlockPos> villages(ServerLevel l, BlockPos o) { return villages; }
            @Override public List<BlockPos> temples(ServerLevel l, BlockPos o) { return temples; }
            @Override public Optional<BlockPos> fortress(ServerLevel l, BlockPos o) { return fortress; }
            @Override public Optional<BoundingBox> fortressBounds(ServerLevel l, BlockPos o, BlockPos f) { return bounds; }
        };
    }

    @GameTest(template = "arena", batch = "locator")
    public static void emeraldPileSendsATrailAndUnlocksTheAchievement(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerPlayer p = player(h, 1000);
        PileTargets.set(fake(List.of(new BlockPos(3000, 64, 0)), List.of(), Optional.empty(), Optional.empty()));
        try {
            awardWithParents(p, server, "btcf:iron_age/craft_crucible");
            Item item = BtcfItems.get("emerald_pile");
            ItemStack stack = new ItemStack(item, 3);
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(stack.getCount() == 2, "one pile used, count " + stack.getCount());
            h.assertTrue(tracersAt(1000) == 1, "one trail towards the village, got " + tracersAt(1000));
            h.assertTrue(p.getCooldowns().isOnCooldown(item), "120 tick cooldown");
            h.assertTrue(done(p, server, "btcf:iron_age/use_emerald_pile"), "Trail of Trades unlocked");
        } finally {
            PileTargets.set(null);
        }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "locator")
    public static void diamondPileFindsEachTempleAndStillUnlocksWhenNothingIsNear(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerPlayer p = player(h, 2000);
        PileTargets.set(fake(List.of(), List.of(new BlockPos(2500, 64, 0), new BlockPos(2000, 64, 900), new BlockPos(1000, 64, -900)), Optional.empty(), Optional.empty()));
        try {
            awardWithParents(p, server, "btcf:iron_age/craft_crucible");
            Item item = BtcfItems.get("diamond_pile");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
            item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(tracersAt(2000) == 3, "a trail for each of 3 structures, got " + tracersAt(2000));
            h.assertTrue(done(p, server, "btcf:iron_age/use_diamond_pile"), "Trail of Treasures unlocked");
        } finally {
            PileTargets.set(null);
        }
        ServerPlayer q = player(h, 3000);
        PileTargets.set(fake(List.of(), List.of(), Optional.empty(), Optional.empty()));
        try {
            Item item = BtcfItems.get("emerald_pile");
            ItemStack stack = new ItemStack(item, 1);
            q.setItemInHand(InteractionHand.MAIN_HAND, stack);
            item.use(h.getLevel(), q, InteractionHand.MAIN_HAND);
            h.assertTrue(stack.isEmpty(), "pile used up");
            h.assertTrue(tracersAt(3000) == 1, "nothing found still leaves one pale trail, got " + tracersAt(3000));
        } finally {
            PileTargets.set(null);
        }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "locator")
    public static void creativePlayersKeepTheirPile(GameTestHelper h) {
        ServerPlayer p = player(h, 4000);
        p.setGameMode(GameType.CREATIVE);
        PileTargets.set(fake(List.of(), List.of(), Optional.empty(), Optional.empty()));
        try {
            Item item = BtcfItems.get("emerald_pile");
            ItemStack stack = new ItemStack(item, 1);
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(stack.getCount() == 1, "creative keeps the pile");
        } finally {
            PileTargets.set(null);
        }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "locator")
    public static void soulSandPileInTheNetherFindsTheFortressAndReportsItsBounds(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel nether = server.getLevel(Level.NETHER);
        h.assertTrue(nether != null, "the test server has a nether");
        ServerPlayer p = player(h, 5000);
        BoundingBox box = new BoundingBox(4990, 80, -10, 5010, 120, 10);
        PileTargets.set(fake(List.of(), List.of(), Optional.of(new BlockPos(5100, 64, 0)), Optional.of(box)));
        try {
            awardWithParents(p, server, "btcf:iron_age/locate_fortress_with_pile");
            // undo the award of the pile achievement itself: only its prerequisites are wanted
            Item item = BtcfItems.get("soul_sand_pile");
            ItemStack stack = new ItemStack(item, 1);
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            item.use(nether, p, InteractionHand.MAIN_HAND);
            h.assertTrue(stack.isEmpty(), "pile used up");
            var mine = PileTracers.snapshot().stream().filter(t -> Math.abs(t.flight().x - 5000) < 2.0).toList();
            h.assertTrue(mine.size() == 1, "one soul trail, got " + mine.size());
            h.assertTrue(mine.get(0).soul() && mine.get(0).bounds() == box, "soul trail carries the fortress box");
            h.assertTrue(mine.get(0).flight().tx > 5000, "it points east, towards the fortress");
            PileTracers.step(nether, mine.get(0));
            h.assertTrue(mine.get(0).reported()[0], "flying inside the box reports the bounds event once");
            h.assertTrue(done(p, server, "btcf:iron_age/locate_fortress_with_pile"), "Whispers of the Fortress unlocked");
        } finally {
            PileTargets.set(null);
        }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "locator")
    public static void soulSandPileInTheOverworldPointsAtTheNearestHardcoreSpawn(GameTestHelper h) {
        ServerPlayer p = player(h, 6000);
        // the spawn point list is shared by the whole test world; this point is the nearest one to a player at x 6000
        io.github.neworangecatfish.btcf.endgame.pile.SpawnLocations.get(h.getLevel().getServer()).addIfNew(new BlockPos(6040, 64, 0));
        PileTargets.set(fake(List.of(), List.of(), Optional.of(new BlockPos(6100, 64, 0)), Optional.empty()));
        try {
            Item item = BtcfItems.get("soul_sand_pile");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 1));
            item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            var mine = PileTracers.snapshot().stream().filter(t -> Math.abs(t.flight().x - 6000) < 2.0).toList();
            h.assertTrue(mine.size() == 1, "one trail");
            PileFlight f = mine.get(0).flight();
            h.assertTrue(f.tx > 6000 && f.tx <= 6040, "heads toward the spawn point at x 6040, target " + f.tx);
        } finally {
            PileTargets.set(null);
        }
        h.succeed();
    }
}
