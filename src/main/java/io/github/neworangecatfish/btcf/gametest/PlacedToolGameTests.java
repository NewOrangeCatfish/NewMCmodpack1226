package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.music.JukeboxHook;
import io.github.neworangecatfish.btcf.placedtool.PlacedToolBlock;
import io.github.neworangecatfish.btcf.placedtool.PlacedToolBlockEntity;
import io.github.neworangecatfish.btcf.placedtool.PlacedToolPlacement;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the placed tool (event tool_placed) and the jukebox hook (event listen_to_music). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlacedToolGameTests {
    private static ServerPlayer serverPlayer(GameTestHelper h, double x) {
        MinecraftServer server = h.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-tool"));
        new ServerGamePacketListenerImpl(server, conn, p);
        p.setGameMode(GameType.SURVIVAL);
        p.setPos(x, 100, 0);
        return p;
    }

    private static boolean done(ServerPlayer p, MinecraftServer s, String id) {
        Advancement a = s.getAdvancements().getAdvancement(new ResourceLocation(id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    private static void awardWithParents(ServerPlayer p, MinecraftServer s, String id) {
        Advancement a = s.getAdvancements().getAdvancement(new ResourceLocation(id));
        if (a == null) return;
        if (a.getParent() != null) awardWithParents(p, s, a.getParent().getId().toString());
        for (String c : new java.util.ArrayList<String>() {{ p.getAdvancements().getOrStartProgress(a).getRemainingCriteria().forEach(this::add); }}) {
            p.getAdvancements().award(a, c);
        }
    }

    private static InteractionResult stick(GameTestHelper h, Player p, ItemStack stack, BlockPos rel, Direction face) {
        return PlacedToolPlacement.place(p, stack, h.getLevel(), h.absolutePos(rel), face);
    }

    @GameTest(template = "arena", batch = "placedtool")
    public static void toolSticksToTheFaceAndStaysThere(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        p.getAbilities().instabuild = false;
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        ItemStack axe = new ItemStack(Items.STONE_AXE);
        h.assertTrue(stick(h, p, axe, new BlockPos(3, 1, 3), Direction.UP).consumesAction(), "placed");
        h.assertBlock(new BlockPos(3, 2, 3), b -> b instanceof PlacedToolBlock, () -> "placed tool block above the stone");
        PlacedToolBlockEntity be = (PlacedToolBlockEntity) h.getBlockEntity(new BlockPos(3, 2, 3));
        h.assertTrue(be.tool().is(Items.STONE_AXE), "tool stored");
        h.assertTrue(be.attached() == Direction.DOWN, "stuck to the stone below");
        h.assertTrue(axe.isEmpty(), "one tool used up");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "placedtool")
    public static void sideFaceSticksSideways(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        stick(h, p, new ItemStack(Items.IRON_SWORD), new BlockPos(3, 1, 3), Direction.EAST);
        PlacedToolBlockEntity be = (PlacedToolBlockEntity) h.getBlockEntity(new BlockPos(4, 1, 3));
        h.assertTrue(be.attached() == Direction.WEST, "stuck to the west side, got " + be.attached());
        h.succeed();
    }

    @GameTest(template = "arena", batch = "placedtool")
    public static void needsAnOpenSpotAndASturdyFace(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(3, 1, 3), Blocks.OAK_SLAB);
        h.assertTrue(!stick(h, p, new ItemStack(Items.STONE_AXE), new BlockPos(3, 1, 3), Direction.UP).consumesAction(), "a bottom slab top is not sturdy");
        h.setBlock(new BlockPos(5, 1, 5), Blocks.STONE);
        h.setBlock(new BlockPos(5, 2, 5), Blocks.STONE);
        h.assertTrue(!stick(h, p, new ItemStack(Items.STONE_AXE), new BlockPos(5, 1, 5), Direction.UP).consumesAction(), "no room above");
        h.assertBlock(new BlockPos(3, 2, 3), b -> b == Blocks.AIR, () -> "nothing placed on the slab");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "placedtool")
    public static void onlyToolsCanBeStuck(GameTestHelper h) {
        h.assertTrue(PlacedToolPlacement.isPlaceable(new ItemStack(Items.IRON_PICKAXE)), "pickaxe");
        h.assertTrue(PlacedToolPlacement.isPlaceable(new ItemStack(Items.WOODEN_HOE)), "hoe");
        h.assertTrue(PlacedToolPlacement.isPlaceable(new ItemStack(Items.DIAMOND_SWORD)), "sword");
        h.assertTrue(PlacedToolPlacement.isPlaceable(new ItemStack(BtcfItems.get("iron_chisel"))), "chisel");
        h.assertTrue(!PlacedToolPlacement.isPlaceable(new ItemStack(Items.STICK)), "stick is not a tool");
        h.assertTrue(!PlacedToolPlacement.isPlaceable(ItemStack.EMPTY), "empty hand");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "placedtool")
    public static void rightClickGivesTheToolBack(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        stick(h, p, new ItemStack(Items.STONE_SHOVEL), new BlockPos(3, 1, 3), Direction.UP);
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
        InteractionResult r = h.getLevel().getBlockState(at).use(h.getLevel(), p, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(r.consumesAction(), "use consumed");
        h.assertBlock(new BlockPos(3, 2, 3), b -> b == Blocks.AIR, () -> "block gone");
        h.assertTrue(p.getInventory().contains(new ItemStack(Items.STONE_SHOVEL)), "shovel back in the inventory");
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2)).isEmpty(), "nothing dropped twice");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "placedtool")
    public static void losingTheSupportDropsTheTool(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        stick(h, p, new ItemStack(Items.GOLDEN_PICKAXE), new BlockPos(3, 1, 3), Direction.UP);
        h.setBlock(new BlockPos(3, 1, 3), Blocks.AIR);
        h.assertBlock(new BlockPos(3, 2, 3), b -> b == Blocks.AIR, () -> "tool block removed");
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(3, 2, 3))).inflate(2));
        h.assertTrue(drops.size() == 1 && drops.get(0).getItem().is(Items.GOLDEN_PICKAXE), "the pickaxe dropped once, got " + drops.size());
        h.succeed();
    }

    @GameTest(template = "arena", batch = "placedtool")
    public static void blockEntityKeepsItsData(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        stick(h, p, new ItemStack(Items.IRON_AXE), new BlockPos(3, 1, 3), Direction.NORTH);
        PlacedToolBlockEntity a = (PlacedToolBlockEntity) h.getBlockEntity(new BlockPos(3, 1, 2));
        PlacedToolBlockEntity b = new PlacedToolBlockEntity(a.getBlockPos(), a.getBlockState());
        b.load(a.saveWithoutMetadata());
        h.assertTrue(b.tool().is(Items.IRON_AXE) && b.attached() == a.attached() && b.turn() == a.turn(), "saved and loaded");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "placedtool")
    public static void placingUnlocksThePlaceToolAchievement(GameTestHelper h) {
        ServerPlayer p = serverPlayer(h, 7000);
        MinecraftServer s = h.getLevel().getServer();
        awardWithParents(p, s, "btcf:getting_started/find_string");
        h.assertTrue(!done(p, s, "btcf:getting_started/place_tool"), "not yet");
        h.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        stick(h, p, new ItemStack(Items.IRON_AXE), new BlockPos(3, 1, 3), Direction.UP);
        h.assertTrue(done(p, s, "btcf:getting_started/place_tool"), "place_tool done");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "placedtool")
    public static void aDiscInAJukeboxUnlocksListenToMusic(GameTestHelper h) {
        ServerPlayer p = serverPlayer(h, 8000);
        p.setPos(h.absoluteVec(new Vec3(3, 2, 3)));
        MinecraftServer s = h.getLevel().getServer();
        awardWithParents(p, s, "btcf:iron_age/craft_diamond_ingot");
        h.assertTrue(!done(p, s, "btcf:iron_age/listen_to_music"), "not yet");
        BlockPos rel = new BlockPos(3, 1, 3);
        h.setBlock(rel, Blocks.JUKEBOX);
        BlockPos abs = h.absolutePos(rel);
        JukeboxHook.queue(h.getLevel(), abs);
        ItemStack disc = new ItemStack(Items.MUSIC_DISC_13);
        p.setItemInHand(InteractionHand.MAIN_HAND, disc);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        disc.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
        h.getLevel().addNewPlayer(p);
        try {
            JukeboxHook.check();
        } finally {
            h.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        h.assertTrue(done(p, s, "btcf:iron_age/listen_to_music"), "listen_to_music done");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "placedtool")
    public static void anEmptyJukeboxFiresNothing(GameTestHelper h) {
        ServerPlayer p = serverPlayer(h, 9000);
        p.setPos(h.absoluteVec(new Vec3(3, 2, 3)));
        MinecraftServer s = h.getLevel().getServer();
        awardWithParents(p, s, "btcf:iron_age/craft_diamond_ingot");
        BlockPos rel = new BlockPos(3, 1, 3);
        h.setBlock(rel, Blocks.JUKEBOX);
        JukeboxHook.queue(h.getLevel(), h.absolutePos(rel));
        JukeboxHook.check();
        h.assertTrue(!done(p, s, "btcf:iron_age/listen_to_music"), "no disc, no event");
        h.succeed();
    }
}
