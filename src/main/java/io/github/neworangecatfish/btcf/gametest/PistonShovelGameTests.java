package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.PistonShovelBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.netty.channel.embedded.EmbeddedChannel;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Piston shovel and the two piston advancement hooks (arena template, 7x7x7). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PistonShovelGameTests {
    private static final BlockPos PISTON = new BlockPos(3, 2, 1);
    private static final BlockPos SHOVEL = new BlockPos(3, 2, 2);
    private static final BlockPos FRONT = new BlockPos(3, 2, 3);

    private static Block block(String name) {
        return BtcfBlocks.get(name);
    }

    private static BlockState shovel(Direction facing, boolean up) {
        return block("piston_shovel").defaultBlockState().setValue(PistonShovelBlock.FACING, facing).setValue(PistonShovelBlock.TILT_UP, up);
    }

    /** Piston at (3,2,1) pointing south, a redstone block beside it switches it on. */
    private static void pistonOn(GameTestHelper h) {
        h.setBlock(PISTON, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.SOUTH));
        h.setBlock(new BlockPos(2, 2, 1), Blocks.REDSTONE_BLOCK);
    }

    private static int itemCount(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(7, 7, 7)))).stream()
                .mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void pushedShovelDigsTheBlockInFrontOfIt(GameTestHelper h) {
        h.setBlock(SHOVEL, shovel(Direction.SOUTH, true));
        h.setBlock(FRONT, block("solid_snow"));
        pistonOn(h);
        h.runAfterDelay(20, () -> {
            h.assertBlockState(PISTON, s -> s.getValue(PistonBaseBlock.EXTENDED), () -> "piston extended");
            h.assertTrue(h.getBlockState(FRONT).getBlock() instanceof PistonShovelBlock, "the shovel moved into the dug cell");
            h.assertTrue(itemCount(h) > 0, "the dug block's drops were thrown out");
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void shovelDoesNotDigBlocksThatAreNotShovelable(GameTestHelper h) {
        h.setBlock(SHOVEL, shovel(Direction.SOUTH, true));
        h.setBlock(FRONT, Blocks.STONE);
        pistonOn(h);
        h.runAfterDelay(20, () -> {
            h.assertBlockPresent(Blocks.STONE, FRONT.south());
            h.assertTrue(itemCount(h) == 0, "nothing was dug");
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void shovelPushedSidewaysDoesNotDig(GameTestHelper h) {
        h.setBlock(SHOVEL, shovel(Direction.EAST, true));
        h.setBlock(FRONT, block("solid_snow"));
        pistonOn(h);
        h.runAfterDelay(20, () -> {
            h.assertBlockPresent(block("solid_snow"), FRONT.south());
            h.assertTrue(itemCount(h) == 0, "the snow was pushed, not dug");
            h.succeed();
        });
    }

    @GameTest(template = "arena")
    public static void shovelEjectDirectionRules(GameTestHelper h) {
        h.assertTrue(PistonShovelBlock.ejectDirection(Direction.NORTH, true, Direction.NORTH) == Direction.UP, "pushed along the blade, tilted up");
        h.assertTrue(PistonShovelBlock.ejectDirection(Direction.NORTH, false, Direction.NORTH) == Direction.DOWN, "pushed along the blade, tilted down");
        h.assertTrue(PistonShovelBlock.ejectDirection(Direction.NORTH, true, Direction.UP) == Direction.NORTH, "pushed up, tilted up");
        h.assertTrue(PistonShovelBlock.ejectDirection(Direction.NORTH, true, Direction.DOWN) == null, "pushed against the tilt");
        h.assertTrue(PistonShovelBlock.ejectDirection(Direction.NORTH, true, Direction.EAST) == null, "pushed across the blade");
        h.succeed();
    }

    // ---------------------------------------------------------------- advancement hooks
    private static ServerPlayer playerAt(GameTestHelper h, BlockPos rel) {
        MinecraftServer server = h.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-piston"));
        new ServerGamePacketListenerImpl(server, conn, p);
        BlockPos abs = h.absolutePos(rel);
        p.setPos(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5);
        h.getLevel().addNewPlayer(p);
        return p;
    }

    private static boolean done(ServerPlayer p, String id) {
        Advancement a = p.server.getAdvancements().getAdvancement(new ResourceLocation(id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    private static void award(ServerPlayer p, String id) {
        Advancement a = p.server.getAdvancements().getAdvancement(new ResourceLocation(id));
        for (String c : p.getAdvancements().getOrStartProgress(a).getRemainingCriteria()) {
            p.getAdvancements().award(a, c);
        }
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void shovelingAwardsThePlayerNearby(GameTestHelper h) {
        ServerPlayer p = playerAt(h, new BlockPos(5, 2, 5));
        award(p, "btcf:automation/craft_piston");
        h.setBlock(SHOVEL, shovel(Direction.SOUTH, true));
        h.setBlock(FRONT, block("solid_snow"));
        pistonOn(h);
        h.runAfterDelay(20, () -> {
            boolean ok = done(p, "btcf:automation/use_piston_shovel");
            h.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            h.assertTrue(ok, "use_piston_shovel awarded");
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void packingAwardsThePlayerNearby(GameTestHelper h) {
        ServerPlayer p = playerAt(h, new BlockPos(5, 2, 5));
        award(p, "btcf:automation/craft_piston");
        // pocket at (3,2,3): sealed by stone on five sides (piston side open), 2 loose dirt pack into packed earth
        for (BlockPos wall : new BlockPos[] {new BlockPos(2, 2, 3), new BlockPos(4, 2, 3), new BlockPos(3, 3, 3), new BlockPos(3, 1, 3), new BlockPos(3, 2, 4)}) {
            h.setBlock(wall, Blocks.STONE);
        }
        BlockPos abs = h.absolutePos(FRONT);
        ItemEntity e = new ItemEntity(h.getLevel(), abs.getX() + 0.5, abs.getY() + 0.1, abs.getZ() + 0.5,
                new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(new ResourceLocation(BtcfInfo.MOD_ID, "loose_dirt")), 2));
        h.getLevel().addFreshEntity(e);
        pistonOn(h);
        h.runAfterDelay(20, () -> {
            boolean packed = !h.getBlockState(FRONT).isAir();
            boolean ok = done(p, "btcf:automation/make_packed_earth");
            h.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            h.assertTrue(packed, "something was packed in the pocket");
            h.assertTrue(ok, "make_packed_earth awarded");
            h.succeed();
        });
    }
}
