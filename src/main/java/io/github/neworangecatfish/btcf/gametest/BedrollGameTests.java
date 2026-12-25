package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.bedroll.BedrollRegistry;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the bedroll (Getting Started: craft_bedroll). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BedrollGameTests {
    private static ServerPlayer player(GameTestHelper h, GameType type) {
        MinecraftServer server = h.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-bedroll"));
        new ServerGamePacketListenerImpl(server, conn, p);
        p.setGameMode(type);
        p.setPos(h.absoluteVec(new Vec3(2.5, 1, 2.5)));
        return p;
    }

    private static void lay(GameTestHelper h, ServerPlayer p, BlockPos floorRel, Direction look) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) h.setBlock(floorRel.offset(dx, 0, dz), net.minecraft.world.level.block.Blocks.STONE);
        p.setYRot(look.toYRot());
        ItemStack stack = new ItemStack(BtcfItems.get("bedroll"));
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = h.absolutePos(floorRel);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
        stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
    }

    private static List<ItemEntity> drops(GameTestHelper h, BlockPos rel) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(3));
    }

    @GameTest(template = "arena", batch = "bedroll")
    public static void theItemLaysTwoHalvesAlongTheLookDirection(GameTestHelper h) {
        ServerPlayer p = player(h, GameType.SURVIVAL);
        lay(h, p, new BlockPos(3, 0, 3), Direction.SOUTH);
        BlockState foot = h.getBlockState(new BlockPos(3, 1, 3));
        BlockState head = h.getBlockState(new BlockPos(3, 1, 4));
        h.assertTrue(foot.is(BedrollRegistry.BEDROLL.get()) && foot.getValue(BedBlock.PART) == BedPart.FOOT, "foot half");
        h.assertTrue(head.is(BedrollRegistry.BEDROLL.get()) && head.getValue(BedBlock.PART) == BedPart.HEAD, "head half one block south");
        h.assertTrue(foot.getValue(BedBlock.FACING) == Direction.SOUTH, "facing the look direction");
        h.assertTrue(p.getMainHandItem().isEmpty(), "item used up");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "bedroll")
    public static void theBedrollIsLow(GameTestHelper h) {
        ServerPlayer p = player(h, GameType.SURVIVAL);
        lay(h, p, new BlockPos(3, 0, 3), Direction.EAST);
        BlockState s = h.getBlockState(new BlockPos(3, 1, 3));
        double top = s.getShape(h.getLevel(), h.absolutePos(new BlockPos(3, 1, 3))).max(Direction.Axis.Y);
        h.assertTrue(Math.abs(top - 0.125) < 1.0E-9, "1/8 high, got " + top);
        h.succeed();
    }

    @GameTest(template = "arena", batch = "bedroll")
    public static void breakingTheFootDropsOneBedrollAndTakesTheHead(GameTestHelper h) {
        ServerPlayer p = player(h, GameType.SURVIVAL);
        lay(h, p, new BlockPos(3, 0, 3), Direction.SOUTH);
        p.gameMode.destroyBlock(h.absolutePos(new BlockPos(3, 1, 3)));
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 4)).isAir(), "head gone");
        List<ItemEntity> d = drops(h, new BlockPos(3, 1, 3));
        h.assertTrue(d.size() == 1 && d.get(0).getItem().is(BtcfItems.get("bedroll")), "one bedroll dropped, got " + d.size());
        h.succeed();
    }

    @GameTest(template = "arena", batch = "bedroll")
    public static void breakingTheHeadDropsOneBedrollToo(GameTestHelper h) {
        ServerPlayer p = player(h, GameType.SURVIVAL);
        lay(h, p, new BlockPos(3, 0, 3), Direction.SOUTH);
        p.gameMode.destroyBlock(h.absolutePos(new BlockPos(3, 1, 4)));
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).isAir(), "foot gone");
        List<ItemEntity> d = drops(h, new BlockPos(3, 1, 3));
        h.assertTrue(d.size() == 1 && d.get(0).getItem().is(BtcfItems.get("bedroll")), "one bedroll dropped, got " + d.size());
        h.succeed();
    }

    @GameTest(template = "arena", batch = "bedroll")
    public static void creativeBreakingDropsNothing(GameTestHelper h) {
        ServerPlayer p = player(h, GameType.CREATIVE);
        lay(h, p, new BlockPos(3, 0, 3), Direction.SOUTH);
        p.gameMode.destroyBlock(h.absolutePos(new BlockPos(3, 1, 4)));
        h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).isAir(), "foot gone");
        h.assertTrue(drops(h, new BlockPos(3, 1, 3)).isEmpty(), "no drops in creative");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "bedroll")
    public static void aPlayerCanSleepOnItAtNight(GameTestHelper h) {
        ServerPlayer p = player(h, GameType.SURVIVAL);
        lay(h, p, new BlockPos(3, 0, 3), Direction.SOUTH);
        long before = h.getLevel().getDayTime();
        h.getLevel().setDayTime(14000L);
        h.getLevel().updateSkyBrightness();
        try {
            // monsters left in neighbouring test areas would make the bed unsafe
            h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,
                    new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(3, 1, 3))).inflate(10, 7, 10))
                    .forEach(net.minecraft.world.entity.Entity::discard);
            p.setPos(h.absoluteVec(new Vec3(3.5, 1.2, 3.5)));
            var r = p.startSleepInBed(h.absolutePos(new BlockPos(3, 1, 3)));
            h.assertTrue(r.left().isEmpty(), "sleep problem: " + r.left());
            h.assertTrue(p.isSleeping(), "sleeping");
            h.assertTrue(h.getBlockState(new BlockPos(3, 1, 3)).getValue(BedBlock.OCCUPIED), "occupied");
            p.stopSleeping();
        } finally {
            h.getLevel().setDayTime(before);
            h.getLevel().updateSkyBrightness();
        }
        h.succeed();
    }
}
