package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of farming and block rows: BTW potato drops, brick block drop. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class FarmRowsGameTests {
    private static int potatoes(GameTestHelper h, int age) {
        BlockState s = Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, age);
        BlockPos abs = h.absolutePos(new BlockPos(2, 2, 2));
        int n = 0;
        for (ItemStack st : Block.getDrops(s, h.getLevel(), abs, null)) {
            if (st.is(Items.POTATO)) n += st.getCount();
            else h.fail("only potatoes drop, got " + st);
        }
        return n;
    }

    @GameTest(template = "empty", batch = "farmrows")
    public static void potatoesDropNothingUntilGrownThenOneAndSometimesTwo(GameTestHelper h) {
        for (int age = 0; age < 7; age++) h.assertTrue(potatoes(h, age) == 0, "age " + age + " drops nothing in BTW");
        int ones = 0, twos = 0;
        for (int i = 0; i < 600; i++) {
            int n = potatoes(h, 7);
            if (n == 1) ones++; else if (n == 2) twos++; else h.fail("a grown potato drops 1 or 2, got " + n);
        }
        h.assertTrue(twos > 120 && twos < 280, "about one in three gives a second potato, got " + twos + " of 600");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "farmrows")
    public static void aBrickBlockDropsTheLooseBrickBlock(GameTestHelper h) {
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(new BlockPos(1, 1, 1))))
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, new ItemStack(Items.IRON_PICKAXE));
        var drops = Blocks.BRICKS.defaultBlockState().getDrops(params);
        h.assertTrue(drops.size() == 1 && net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(drops.get(0).getItem()).toString().equals("btcf:loose_brick"),
                "bricks drop one loose brick block, got " + drops);
        h.succeed();
    }
}
