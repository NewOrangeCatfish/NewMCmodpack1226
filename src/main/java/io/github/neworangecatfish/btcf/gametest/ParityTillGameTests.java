package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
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

/** BTW two step tilling, the only source of hemp seeds. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ParityTillGameTests {
    @GameTest(template = "arena", batch = "paritytill")
    public static void hoeingBreaksGrassUpFirstAndShakesOutHempSeeds(GameTestHelper h) {
        BlockPos at = new BlockPos(3, 2, 3);
        h.setBlock(at.below(), Blocks.STONE);
        ServerLevel level = h.getLevel();
        ServerPlayer p = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "btcf-till"));
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel ch = new EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        level.getServer().getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(GameType.SURVIVAL);
        AABB box = new AABB(h.absolutePos(at)).inflate(4);
        for (int i = 0; i < 100; i++) {
            h.setBlock(at, Blocks.GRASS_BLOCK);
            hoe(h, p, at);
            h.assertBlockPresent(BtcfBlocks.get("loose_dirt"), at);
        }
        int seeds = level.getEntitiesOfClass(ItemEntity.class, box).stream()
                .filter(e -> e.getItem().is(BtcfItems.get("hemp_seeds"))).mapToInt(e -> e.getItem().getCount()).sum()
                + p.getInventory().countItem(BtcfItems.get("hemp_seeds"));
        h.assertTrue(seeds > 0 && seeds < 40, "hemp seeds from 100 grass blocks: " + seeds);
        level.getEntitiesOfClass(ItemEntity.class, box).forEach(ItemEntity::discard);
        hoe(h, p, at);
        h.assertBlockPresent(BtcfBlocks.get("farmland"), at);
        level.getServer().getPlayerList().remove(p);
        h.succeed();
    }

    private static void hoe(GameTestHelper h, ServerPlayer p, BlockPos rel) {
        ItemStack stack = new ItemStack(Items.IRON_HOE);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos at = h.absolutePos(rel);
        stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
    }
}
