package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DetectorRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW's three detector rails: wood takes any cart, the vanilla one a loaded cart, soulforged steel a player's. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ParityRailGameTests {
    private static final BlockPos AT = new BlockPos(3, 2, 3);

    private static boolean pressed(GameTestHelper h, Block rail, EntityType<? extends AbstractMinecart> type, Entity rider) {
        h.setBlock(AT.below(), Blocks.STONE);
        h.setBlock(AT, Blocks.AIR);
        h.setBlock(AT, rail);
        AbstractMinecart cart = h.spawn(type, AT);
        if (rider != null) h.assertTrue(rider.startRiding(cart, true), "rider mounts");
        BlockState state = h.getBlockState(AT);
        state.entityInside(h.getLevel(), h.absolutePos(AT), cart);
        boolean powered = h.getBlockState(AT).getValue(DetectorRailBlock.POWERED);
        if (rider != null) rider.stopRiding();
        cart.discard();
        return powered;
    }

    @GameTest(template = "arena", batch = "parityrail")
    public static void eachDetectorRailAsksForItsOwnCart(GameTestHelper h) {
        ServerPlayer player = ParityWorldGameTests.survivalPlayer(h);
        Entity pig = h.spawn(EntityType.PIG, new BlockPos(1, 2, 1));
        Block wood = BtcfBlocks.get("wooden_detector_rail");
        Block stone = Blocks.DETECTOR_RAIL;
        Block steel = BtcfBlocks.get("steel_detector_rail");
        for (Block rail : new Block[] {wood, steel}) {
            h.assertTrue(BaseRailBlock.isRail(rail.defaultBlockState()), rail + " is a rail a cart can run on");
        }
        h.assertTrue(pressed(h, wood, EntityType.MINECART, null), "wood: empty cart");
        h.assertTrue(!pressed(h, stone, EntityType.MINECART, null), "stone: not an empty cart");
        h.assertTrue(pressed(h, stone, EntityType.CHEST_MINECART, null), "stone: chest cart");
        h.assertTrue(pressed(h, stone, EntityType.MINECART, pig), "stone: ridden cart");
        h.assertTrue(!pressed(h, steel, EntityType.MINECART, null), "steel: not an empty cart");
        h.assertTrue(!pressed(h, steel, EntityType.CHEST_MINECART, null), "steel: not a chest cart");
        h.assertTrue(!pressed(h, steel, EntityType.MINECART, pig), "steel: not a pig");
        h.assertTrue(pressed(h, steel, EntityType.MINECART, player), "steel: a player");
        h.getLevel().getServer().getPlayerList().remove(player);
        h.succeed();
    }
}
