package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Anvils fall as in vanilla, but a fall wears them more. A four block fall always costs one stage. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class AnvilFallGameTests {
    private static final BlockPos FLOOR = new BlockPos(3, 1, 3);

    private static void drop(GameTestHelper h, Block anvil) {
        h.setBlock(FLOOR, Blocks.BEDROCK);
        h.setBlock(FLOOR.above(5), anvil);
    }

    @GameTest(template = "arena", batch = "anvilFallWorn", timeoutTicks = 100)
    public static void aFourBlockFallCostsAnAnvilOneStage(GameTestHelper h) {
        drop(h, Blocks.ANVIL);
        h.succeedWhen(() -> h.assertBlockPresent(Blocks.CHIPPED_ANVIL, FLOOR.above()));
    }

    @GameTest(template = "arena", batch = "anvilFallBroken", timeoutTicks = 100)
    public static void aFallThatBreaksAnAnvilLeavesMetalFragments(GameTestHelper h) {
        drop(h, Blocks.DAMAGED_ANVIL);
        h.succeedWhen(() -> {
            int n = h.getEntities(net.minecraft.world.entity.EntityType.ITEM, FLOOR.above(), 3).stream()
                    .map(ItemEntity::getItem).filter(s -> s.is(BtcfItems.get("metal_fragment")))
                    .mapToInt(s -> s.getCount()).sum();
            h.assertTrue(n == 7, "7 metal fragments from a broken anvil, got " + n);
            h.assertBlockPresent(Blocks.AIR, FLOOR.above());
        });
    }
}
