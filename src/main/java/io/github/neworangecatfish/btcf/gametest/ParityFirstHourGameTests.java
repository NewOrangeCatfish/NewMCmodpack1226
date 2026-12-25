package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.tinkers.TinkersChecks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The first hour under BTW's slow digging: the early tools have to be worth holding. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ParityFirstHourGameTests {
    private static final BlockPos AT = new BlockPos(3, 2, 3);

    private static float progress(GameTestHelper h, ServerPlayer p, ItemStack held, BlockState state) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        h.setBlock(AT, state);
        p.setOnGround(true);
        return state.getDestroyProgress(p, h.getLevel(), h.absolutePos(AT));
    }

    @GameTest(template = "arena", batch = "parityfirsthour")
    public static void sharpStoneDigsLogsAndStoneFasterThanTheHand(GameTestHelper h) {
        ServerPlayer p = ParityWorldGameTests.survivalPlayer(h);
        ItemStack chisel = new ItemStack(BtcfItems.get("sharp_stone"));
        for (BlockState s : new BlockState[] {Blocks.OAK_LOG.defaultBlockState(), Blocks.STONE.defaultBlockState()}) {
            float hand = progress(h, p, ItemStack.EMPTY, s);
            float sharp = progress(h, p, chisel, s);
            h.assertTrue(sharp > hand * 4, s.getBlock() + ": hand " + hand + ", sharp stone " + sharp);
        }
        h.assertTrue(!chisel.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "no cobblestone from a sharp stone");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Runs with REAL_MODS=tinkers: Tinkers is the only tool line, so its flint tools have to count as tools. */
    @GameTest(template = "arena", batch = "parityfirsthourtinkers")
    public static void tinkersFlintToolsDigAndTill(GameTestHelper h) {
        if (!ModList.get().isLoaded("tconstruct")) {
            h.succeed();
            return;
        }
        h.setBlock(AT.below(), Blocks.STONE);
        ServerPlayer p = ParityWorldGameTests.survivalPlayer(h);
        Object[][] work = {
                {"tconstruct:pickaxe", Blocks.STONE}, {"tconstruct:hand_axe", Blocks.OAK_LOG}, {"btcf:shovel", Blocks.DIRT}};
        for (Object[] w : work) {
            BlockState s = ((net.minecraft.world.level.block.Block) w[1]).defaultBlockState();
            float hand = progress(h, p, ItemStack.EMPTY, s);
            float tool = progress(h, p, TinkersChecks.tool((String) w[0], "tconstruct:flint"), s);
            ItemStack built = TinkersChecks.tool((String) w[0], "tconstruct:flint");
            h.assertTrue(tool > hand * 4, w[0] + " on " + s.getBlock() + ": hand " + hand + ", tool " + tool + ", speed "
                    + built.getDestroySpeed(s) + ", correct " + built.isCorrectToolForDrops(s) + ", " + built.getTag());
        }
        ItemStack kama = TinkersChecks.tool("tconstruct:kama", "tconstruct:flint");
        h.setBlock(AT, Blocks.GRASS_BLOCK);
        for (String step : new String[] {"loose_dirt", "farmland"}) {
            p.setItemInHand(InteractionHand.MAIN_HAND, kama);
            BlockPos at = h.absolutePos(AT);
            kama.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
            h.assertBlockPresent(BtcfBlocks.get(step), AT);
        }
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
