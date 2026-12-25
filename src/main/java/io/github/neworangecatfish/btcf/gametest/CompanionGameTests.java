package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.CompanionCubeBlock;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.block.SawBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Companion cube and slab: placement, saw rules, the poke advancement (arena template, 7x7x7). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompanionGameTests {
    private static final BlockPos CUBE = new BlockPos(3, 2, 3);

    private static Block block(String name) {
        return BtcfBlocks.get(name);
    }

    private static void sawFrom(GameTestHelper h, Direction bladeDir) {
        BlockPos saw = CUBE.relative(bladeDir.getOpposite());
        h.setBlock(saw, MachineRegistry.SAW.get().defaultBlockState().setValue(SawBlock.FACING, bladeDir));
        ((SawBlock) h.getBlockState(saw).getBlock()).sawBlockToFront(h.getLevel(), h.absolutePos(saw), h.getBlockState(saw));
    }

    private static int slabItems(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(7, 7, 7)))).stream()
                .filter(e -> e.getItem().getItem() == BtcfItems.get("companion_slab")).mapToInt(e -> e.getItem().getCount()).sum();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aCubeFacesThePlayerThatPlacesIt(GameTestHelper h) {
        h.setBlock(CUBE.below(), Blocks.STONE);
        Player p = h.makeMockPlayer();
        p.setYRot(-90);
        p.setYHeadRot(-90);
        p.setXRot(0);
        ItemStack st = new ItemStack(BtcfItems.get("companion_cube"));
        p.setItemInHand(InteractionHand.MAIN_HAND, st);
        BlockPos floor = h.absolutePos(CUBE.below());
        st.useOn(new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, st, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
        BlockState s = h.getBlockState(CUBE);
        h.assertTrue(s.getBlock() == block("companion_cube"), "cube placed");
        h.assertTrue(s.getValue(CompanionCubeBlock.FACING) == Direction.WEST, "front toward the player looking east, was " + s.getValue(CompanionCubeBlock.FACING));
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aSidewaysSawHalvesTheCube(GameTestHelper h) {
        h.setBlock(CUBE, block("companion_cube"));
        sawFrom(h, Direction.EAST);
        h.assertBlockPresent(block("companion_slab"), CUBE);
        h.assertTrue(slabItems(h) == 1, "one slab dropped, " + slabItems(h));
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aVerticalSawGivesTwoSlabsAndNoBlock(GameTestHelper h) {
        h.setBlock(CUBE, block("companion_cube"));
        sawFrom(h, Direction.DOWN);
        h.assertBlockPresent(Blocks.AIR, CUBE);
        h.assertTrue(slabItems(h) == 2, "two slabs dropped, " + slabItems(h));
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aSlabIgnoresASidewaysSaw(GameTestHelper h) {
        h.setBlock(CUBE, block("companion_slab"));
        sawFrom(h, Direction.NORTH);
        h.assertBlockPresent(block("companion_slab"), CUBE);
        h.assertTrue(slabItems(h) == 0, "nothing dropped");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void aSlabIsCutUpByAVerticalSaw(GameTestHelper h) {
        h.setBlock(CUBE, block("companion_slab"));
        sawFrom(h, Direction.DOWN);
        h.assertBlockPresent(Blocks.AIR, CUBE);
        h.assertTrue(slabItems(h) == 1, "one slab dropped, " + slabItems(h));
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 100)
    public static void pokingTheCubeWithASwordUnlocksTheAdvancement(GameTestHelper h) {
        h.setBlock(CUBE, block("companion_cube"));
        MinecraftServer server = h.getLevel().getServer();
        Connection conn = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conn);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "btcf-poke"));
        new ServerGamePacketListenerImpl(server, conn, p);
        BlockPos abs = h.absolutePos(CUBE);
        p.setPos(abs.getX() + 0.5, abs.getY(), abs.getZ() + 2.5);
        h.getLevel().addNewPlayer(p);
        Advancement parent = server.getAdvancements().getAdvancement(new ResourceLocation("btcf:automation/make_companion_cube"));
        for (String c : p.getAdvancements().getOrStartProgress(parent).getRemainingCriteria()) p.getAdvancements().award(parent, c);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.LeftClickBlock(p, abs, Direction.SOUTH, PlayerInteractEvent.LeftClickBlock.Action.START));
        Advancement a = server.getAdvancements().getAdvancement(new ResourceLocation("btcf:automation/poke_companion"));
        boolean ok = p.getAdvancements().getOrStartProgress(a).isDone();
        h.getLevel().removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        h.assertTrue(ok, "poke_companion awarded");
        h.succeed();
    }
}
