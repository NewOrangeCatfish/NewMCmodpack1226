package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.death.DeathItemLifetime;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW rules of the standard mode: digging speed, building, startling, loose dirt, grass seeds and death drops. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ParityWorldGameTests {

    /**
     * Removes players a failed test left behind. A far away player makes new monsters despawn, and every player online
     * has a say in things like the crimson bottle. Only for a test that is alone in its batch.
     */
    static void removeLeftoverPlayers(GameTestHelper h) {
        var players = h.getLevel().getServer().getPlayerList();
        java.util.List.copyOf(players.getPlayers()).forEach(players::remove);
    }

    static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-parity"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(0.5, 2.0, 0.5));
        p.teleportTo(level, at.x, at.y, at.z, 0f, 0f);
        p.setOnGround(true);
        return p;
    }

    private static void finish(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Break progress per tick on a block, as the server computes it. */
    private static float progress(GameTestHelper h, ServerPlayer p, ItemStack held, BlockState state) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        return state.getDestroyProgress(p, h.getLevel(), h.absolutePos(new BlockPos(2, 2, 2)));
    }

    private static void near(GameTestHelper h, float got, float want, String what) {
        h.assertTrue(Math.abs(got - want) < 1e-5f, what + ": progress " + got + " per tick, expected " + want);
    }

    @GameTest(template = "empty", batch = "paritymining")
    public static void diggingWithoutTheToolIsSlow(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        near(h, progress(h, p, ItemStack.EMPTY, dirt), 1f / 0.5f / 200f, "bare hand on dirt");
        near(h, progress(h, p, new ItemStack(Items.IRON_SHOVEL), dirt), 6f / 0.5f / 30f, "iron shovel on dirt");
        near(h, progress(h, p, new ItemStack(Items.STONE_SHOVEL), dirt), 1.01f / 3f / 0.5f / 30f, "stone shovel on dirt");
        near(h, progress(h, p, new ItemStack(Items.IRON_PICKAXE), dirt), 1f / 0.5f / 200f, "iron pickaxe on dirt");
        near(h, progress(h, p, ItemStack.EMPTY, Blocks.OAK_LOG.defaultBlockState()), 1f / 1.25f / 200f, "bare hand on a log");
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "paritystoneshovel")
    public static void stoneShovelBreaksDirtIntoPiles(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(1, 2, 1));
        List<ItemStack> stone = Block.getDrops(Blocks.DIRT.defaultBlockState(), h.getLevel(), at, null, null, new ItemStack(Items.STONE_SHOVEL));
        h.assertTrue(stone.size() == 1 && stone.get(0).is(BtcfItems.get("dirt_pile")) && stone.get(0).getCount() == 6, "stone shovel: " + stone);
        List<ItemStack> iron = Block.getDrops(Blocks.DIRT.defaultBlockState(), h.getLevel(), at, null, null, new ItemStack(Items.IRON_SHOVEL));
        h.assertTrue(iron.size() == 1 && iron.get(0).is(BtcfBlocks.get("loose_dirt").asItem()), "iron shovel: " + iron);
        List<ItemStack> clay = Block.getDrops(Blocks.CLAY.defaultBlockState(), h.getLevel(), at, null, null, new ItemStack(Items.STONE_SHOVEL));
        h.assertTrue(clay.size() == 1 && clay.get(0).is(Items.CLAY_BALL), "stone shovel on clay: " + clay);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "paritygrass")
    public static void tallGrassGivesNoWheatSeeds(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(1, 2, 1));
        for (int i = 0; i < 200; i++) {
            List<ItemStack> hand = Block.getDrops(Blocks.GRASS.defaultBlockState(), h.getLevel(), at, null, null, ItemStack.EMPTY);
            h.assertTrue(hand.isEmpty(), "grass dropped " + hand);
        }
        List<ItemStack> shears = Block.getDrops(Blocks.GRASS.defaultBlockState(), h.getLevel(), at, null, null, new ItemStack(Items.SHEARS));
        h.assertTrue(shears.size() == 1 && shears.get(0).is(Items.GRASS), "shears: " + shears);
        h.succeed();
    }

    private static InteractionHand place(GameTestHelper h, ServerPlayer p, BlockPos onTopOf) {
        BlockPos abs = h.absolutePos(onTopOf);
        ItemStack stack = new ItemStack(Items.OAK_PLANKS, 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
        p.gameMode.useItemOn(p, h.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
        return InteractionHand.MAIN_HAND;
    }

    @GameTest(template = "empty", batch = "parityplacing")
    public static void noBuildingInMidAirAndBuildingStartlesCows(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, 2, 2, 2);
        ServerPlayer p = survivalPlayer(h);
        p.setOnGround(false);
        place(h, p, new BlockPos(1, 1, 1));
        h.assertBlockNotPresent(Blocks.OAK_PLANKS, new BlockPos(1, 2, 1));
        h.assertTrue(cow.getLastHurtByMob() == null, "nothing was placed, the cow has nothing to fear");
        p.setOnGround(true);
        place(h, p, new BlockPos(1, 1, 1));
        h.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(1, 2, 1));
        h.assertTrue(cow.getLastHurtByMob() == p, "the cow is startled by the building");
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "parityloosedirt")
    public static void diggingDirtByHandLoosensTheDirtAroundIt(GameTestHelper h) {
        BlockPos hole = new BlockPos(1, 2, 1);
        h.setBlock(hole.below(), Blocks.STONE);
        h.setBlock(hole, Blocks.DIRT);
        h.setBlock(hole.east(), Blocks.DIRT);
        h.setBlock(hole.east().below(), Blocks.STONE);
        h.setBlock(hole.south(), Blocks.GRASS_BLOCK);
        h.setBlock(hole.south().below(), Blocks.STONE);
        h.setBlock(hole.above(), Blocks.GRASS_BLOCK);
        ServerPlayer p = survivalPlayer(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SHOVEL));
        p.gameMode.destroyBlock(h.absolutePos(hole));
        h.assertBlockPresent(Blocks.DIRT, hole.east());
        h.setBlock(hole, Blocks.DIRT);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.gameMode.destroyBlock(h.absolutePos(hole));
        h.assertBlockPresent(BtcfBlocks.get("loose_dirt"), hole.east());
        h.assertBlockPresent(Blocks.GRASS_BLOCK, hole.south()); // grass beside the hole holds
        h.assertBlockNotPresent(Blocks.GRASS_BLOCK, hole.above()); // grass over it does not
        finish(h, p);
    }

    @GameTest(template = "empty", batch = "paritydeathitems")
    public static void deathDropsWaitForTheNextDeath(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        ItemEntity item = new ItemEntity(h.getLevel(), p.getX(), p.getY(), p.getZ(), new ItemStack(Items.DIAMOND));
        DeathItemLifetime.mark(item, p);
        h.assertTrue(item.lifespan == DeathItemLifetime.RECHECK_TICKS, "lifespan " + item.lifespan);
        // past the grace period, but only the death that dropped it
        item.getPersistentData().getCompound(DeathItemLifetime.TAG).putLong("graceEnds", 0L);
        p.getStats().setValue(p, Stats.CUSTOM.get(Stats.DEATHS), 1);
        h.assertTrue(ForgeEventFactory.onItemExpire(item, item.getItem()) >= 0, "the item must be kept after one death");
        p.getStats().setValue(p, Stats.CUSTOM.get(Stats.DEATHS), 2);
        h.assertTrue(ForgeEventFactory.onItemExpire(item, item.getItem()) < 0, "the item goes after the next death");
        finish(h, p);
    }
}
