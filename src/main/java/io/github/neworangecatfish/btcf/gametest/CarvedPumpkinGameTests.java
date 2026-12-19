package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.farm.CarvedPumpkinBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The carved pumpkin looks toward the player who places it (arena template). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class CarvedPumpkinGameTests {
    @GameTest(template = "arena", timeoutTicks = 40)
    public static void aCarvedPumpkinFacesThePlayer(GameTestHelper h) {
        BlockPos floor = new BlockPos(3, 1, 3);
        h.setBlock(floor, Blocks.STONE);
        Player p = h.makeMockPlayer();
        p.setYRot(-90);
        p.setYHeadRot(-90);
        ItemStack st = new ItemStack(BtcfItems.get("carved_pumpkin"));
        p.setItemInHand(InteractionHand.MAIN_HAND, st);
        BlockPos abs = h.absolutePos(floor);
        st.useOn(new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, st, new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));
        BlockState s = h.getBlockState(floor.above());
        h.assertTrue(s.getBlock() == BtcfBlocks.get("carved_pumpkin"), "placed");
        h.assertTrue(s.getValue(CarvedPumpkinBlock.FACING) == Direction.WEST, "carved face looks west at the player looking east, was " + s.getValue(CarvedPumpkinBlock.FACING));
        h.succeed();
    }
}
