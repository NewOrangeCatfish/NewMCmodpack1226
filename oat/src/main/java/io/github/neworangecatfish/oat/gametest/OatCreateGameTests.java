package io.github.neworangecatfish.oat.gametest;

import io.github.neworangecatfish.oat.Oat;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The "create" part without Create: block entities still tick with the tick-range cache in place. Create itself is covered
 * by btcf's real-mod tests run with OAT loaded, and by the factory measuring scene, which fails if a machine stands still.
 */
@GameTestHolder(Oat.MOD_ID)
@PrefixGameTestTemplate(false)
public class OatCreateGameTests {
    @GameTest(template = "empty", batch = "oat_create_tickrange", timeoutTicks = 100)
    public static void blockEntitiesStillTick(GameTestHelper h) {
        BlockPos hopper = new BlockPos(0, 2, 0);
        h.setBlock(hopper.below(), Blocks.CHEST);
        h.setBlock(hopper, Blocks.HOPPER);
        ((HopperBlockEntity) h.getBlockEntity(hopper)).setItem(0, new ItemStack(Items.DIRT, 3));
        h.succeedWhen(() -> {
            ChestBlockEntity chest = (ChestBlockEntity) h.getBlockEntity(hopper.below());
            h.assertTrue(chest.countItem(Items.DIRT) == 3, "the hopper moved " + chest.countItem(Items.DIRT) + " of 3");
        });
    }
}
