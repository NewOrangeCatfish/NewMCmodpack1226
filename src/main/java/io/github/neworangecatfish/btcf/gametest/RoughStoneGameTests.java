package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.RoughStoneBlock;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW RoughStoneBlock: a chisel chips rough stone step by step (arena template). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class RoughStoneGameTests {
    private static final BlockPos P = new BlockPos(3, 2, 3);

    private static boolean chip(GameTestHelper h, Player p) {
        BlockPos abs = h.absolutePos(P);
        BlockState st = h.getLevel().getBlockState(abs);
        return st.use(h.getLevel(), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)).consumesAction();
    }

    private static Player holding(GameTestHelper h, String chisel) {
        Player p = h.makeMockPlayer();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BtcfItems.get(chisel)));
        return p;
    }

    private static int items(GameTestHelper h, Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(7, 7, 7)))).stream()
                .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static int damage(GameTestHelper h) {
        return h.getLevel().getBlockState(h.absolutePos(P)).getValue(RoughStoneBlock.DAMAGE);
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void anIronChiselThrowsAPieceEverySecondStep(GameTestHelper h) {
        h.setBlock(P, BtcfBlocks.get("upper_strata_rough_stone"));
        Player p = holding(h, "iron_chisel");
        h.setBlock(P, BtcfBlocks.get("upper_strata_rough_stone").defaultBlockState().setValue(RoughStoneBlock.DAMAGE, 6));
        h.assertTrue(chip(h, p) && damage(h) == 7 && items(h, BtcfItems.get("stone_piece")) == 0, "step 7: no piece, damage " + damage(h));
        h.assertTrue(chip(h, p) && damage(h) == 8 && items(h, BtcfItems.get("stone_piece")) == 1, "step 8 throws one piece");
        for (int i = 0; i < 4; i++) chip(h, p);
        h.assertTrue(damage(h) == 12 && items(h, BtcfItems.get("gravel_pile")) == 1, "step 12 throws a gravel pile, damage " + damage(h));
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void anIronChiselSkipsToBrickPiecesOnOddSteps(GameTestHelper h) {
        h.setBlock(P, BtcfBlocks.get("upper_strata_rough_stone"));
        Player p = holding(h, "iron_chisel");
        h.assertTrue(chip(h, p) && damage(h) == 4 && items(h, BtcfItems.get("stone_brick_piece")) == 1, "odd step 1 jumps to 4 with a brick piece, damage " + damage(h));
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void brokenRoughStoneDropsPiecesByDamageAndGravelAtTheEnd(GameTestHelper h) {
        var b = (RoughStoneBlock) BtcfBlocks.get("upper_strata_rough_stone");
        h.assertTrue(b.componentDrops(0).get(0).getCount() == 8 && b.componentDrops(5).get(0).getCount() == 6, "8 pieces fresh, 6 at damage 5");
        var g = b.componentDrops(10);
        h.assertTrue(g.get(0).is(BtcfItems.get("gravel_pile")) && g.get(0).getCount() == 2 && b.componentDrops(13).get(0).getCount() == 1, "gravel piles late");
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void anIronChiselCannotChipDeepStrataButADiamondOneCan(GameTestHelper h) {
        h.setBlock(P, BtcfBlocks.get("deep_strata_rough_stone"));
        Player wood = holding(h, "iron_chisel");
        h.assertTrue(!chip(h, wood) && damage(h) == 0, "iron chisel does nothing to deep strata");
        Player dia = holding(h, "diamond_chisel");
        chip(h, dia);
        chip(h, dia);
        h.assertTrue(damage(h) == 8 && items(h, BtcfItems.get("deep_strata_stone_brick_piece")) == 2, "diamond chisel chips it (two brick jumps), damage " + damage(h));
        h.succeed();
    }

    @GameTest(template = "arena", timeoutTicks = 40)
    public static void roughStoneAtStepFifteenIsUsedUp(GameTestHelper h) {
        h.setBlock(P, BtcfBlocks.get("upper_strata_rough_stone").defaultBlockState().setValue(RoughStoneBlock.DAMAGE, 15));
        Player p = holding(h, "iron_chisel");
        chip(h, p);
        h.assertBlockNotPresent(BtcfBlocks.get("upper_strata_rough_stone"), P);
        h.assertTrue(items(h, BtcfItems.get("gravel_pile")) == 1, "a gravel pile");
        h.succeed();
    }

    /** The iron chisel's speed is 1, like a bare hand's: it still counts as the tool for wood and stone (seen in the client). */
    @GameTest(template = "empty", batch = "btcf_chisel_speed")
    public static void ironChiselDigsStumpsAsATool(GameTestHelper h) {
        var stump = net.minecraftforge.registries.ForgeRegistries.BLOCKS
                .getValue(new net.minecraft.resources.ResourceLocation("btcf", "oak_stump")).defaultBlockState();
        var mode = io.github.neworangecatfish.btcf.core.difficulty.ModeSnapshot.STANDARD;
        float hand = io.github.neworangecatfish.btcf.tool.BtwMining.factor(h.makeMockPlayer(), stump, mode);
        float iron = io.github.neworangecatfish.btcf.tool.BtwMining.factor(holding(h, "iron_chisel"), stump, mode);
        float diamond = io.github.neworangecatfish.btcf.tool.BtwMining.factor(holding(h, "diamond_chisel"), stump, mode);
        h.assertTrue(iron > hand * 3 && iron == diamond, "iron chisel " + iron + ", diamond " + diamond + ", hand " + hand);
        h.succeed();
    }
}
