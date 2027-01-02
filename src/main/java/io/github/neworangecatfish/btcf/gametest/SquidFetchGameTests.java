package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.ai.FetchSquidGoal;
import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The whole walk: an idle zombie goes into the water for a squid, comes out wearing it and hunts a player at a base. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SquidFetchGameTests {
    private SquidFetchGameTests() {}

    /** A stone field with its floor two blocks up, a walled rim, and a pool two deep at x 9 to 13. */
    private static void shore(GameTestHelper h) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                boolean rim = x == 0 || z == 0 || x == 15 || z == 15;
                boolean pool = x >= 9 && x <= 13 && z >= 5 && z <= 9;
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 2; y++) {
                    h.setBlock(new BlockPos(x, y, z), pool ? Blocks.WATER : Blocks.STONE);
                }
                for (int y = 3; y <= 6; y++) {
                    h.setBlock(new BlockPos(x, y, z), rim ? Blocks.GLASS : Blocks.AIR);
                }
            }
        }
    }

    /** Where an entity is, counted from the test's corner. */
    private static BlockPos inside(GameTestHelper h, net.minecraft.world.entity.Entity e) {
        return e.blockPosition().subtract(h.absolutePos(BlockPos.ZERO));
    }

    private static ServerPlayer realPlayer(GameTestHelper h, BlockPos rel) {
        var level = h.getLevel();
        var server = level.getServer();
        var p = new ServerPlayer(server, level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "btcf-fetch"));
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var ch = new io.netty.channel.embedded.EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(rel.getX() + 0.5, rel.getY(), rel.getZ() + 0.5));
        p.teleportTo(level, at.x, at.y, at.z, 0f, 0f);
        return p;
    }

    @GameTest(template = "power_arena", batch = "squidFetchWalk", timeoutTicks = 1600)
    public static void aZombieFetchesASquidAndHuntsAPlayerWithIt(GameTestHelper h) {
        shore(h);
        h.getLevel().setDayTime(18000);
        Zombie zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(3, 3, 7));
        zombie.setBaby(false);
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        Squid squid = h.spawn(EntityType.SQUID, new BlockPos(11, 2, 7));
        BlockPos base = new BlockPos(3, 3, 12);
        ServerPlayer[] player = new ServerPlayer[1];
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(squid.getVehicle() == zombie,
                        "the zombie gets the squid, zombie at " + inside(h, zombie) + " squid at " + inside(h, squid)))
                .thenWaitUntil(() -> h.assertTrue(!zombie.isInWater() && inside(h, zombie).getX() < 9,
                        "it comes back out, at " + inside(h, zombie)))
                .thenExecute(() -> player[0] = realPlayer(h, base))
                .thenWaitUntil(() -> h.assertTrue(zombie.getTarget() == player[0], "it turns on the player"))
                .thenWaitUntil(() -> h.assertTrue(zombie.distanceTo(player[0]) < 3.0, "and reaches the base, " + zombie.distanceTo(player[0])))
                .thenExecute(() -> {
                    h.assertTrue(squid.getVehicle() == zombie, "still wearing the squid");
                    h.getLevel().getServer().getPlayerList().remove(player[0]);
                    squid.discard();
                    zombie.discard();
                })
                .thenSucceed();
    }

    /** What keeps it modest: no babies, no deep squids, and no third squid zombie in one place. */
    @GameTest(template = "power_arena", batch = "squidFetchLimits", timeoutTicks = 200)
    public static void onlyAFewZombiesAndOnlyShallowSquids(GameTestHelper h) {
        shore(h);
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 3, 7));
        zombie.setBaby(false);
        Squid squid = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(11, 2, 7));
        FetchSquidGoal goal = new FetchSquidGoal(zombie);
        h.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    h.assertTrue(goal.find() == squid, "a squid in shallow water is fetched");
                    var pos = squid.blockPosition();
                    for (int i = 1; i <= FetchSquidGoal.MAX_DEPTH; i++) {
                        h.getLevel().setBlockAndUpdate(pos.below(i), Blocks.WATER.defaultBlockState());
                    }
                    h.assertTrue(goal.find() == null, "a squid over deep water is left alone");
                    h.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                    h.assertTrue(goal.find() == squid, "shallow again");
                    for (int i = 0; i < FetchSquidGoal.NEARBY_LIMIT; i++) {
                        Zombie other = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 3, 2 + i * 3));
                        h.assertTrue(h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(2, 5, 2 + i * 3)).startRiding(other), "dressed");
                    }
                    h.assertTrue(goal.find() == null, "enough squid zombies here already");
                    h.assertTrue(!FetchSquidGoal.fetches(h.spawnWithNoFreeWill(EntityType.DROWNED, new BlockPos(6, 3, 2))), "not the drowned");
                    h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, zombie.getBoundingBox().inflate(16))
                            .forEach(net.minecraft.world.entity.Entity::discard);
                })
                .thenSucceed();
    }
}
