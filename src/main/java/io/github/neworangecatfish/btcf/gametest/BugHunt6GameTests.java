package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.underworld.mob.UnderworldMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Regressions from the bug hunt that played the new content in a real client. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BugHunt6GameTests {
    /** A dead boss's skulls are still falling: what it left must not be blown away (seen with the Awakened Wither). */
    @GameTest(template = "empty", batch = "bugHunt6Trophy")
    public static void bossDropsLieThroughExplosions(GameTestHelper h) {
        BlockPos at = h.absolutePos(new BlockPos(1, 4, 1));
        for (Item item : new Item[] {UnderworldMobs.AWAKENED_STAR.get(), NightmareItems.BLOOD_STAR.get(), NightmareItems.WITHER_SOUL.get()}) {
            ItemEntity drop = new ItemEntity(h.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new ItemStack(item));
            h.getLevel().addFreshEntity(drop);
            drop.hurt(h.getLevel().damageSources().explosion(null, null), 100.0F);
            h.assertTrue(drop.isAlive(), item + " survives a blast");
            drop.discard();
        }
        ItemEntity plain = new ItemEntity(h.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new ItemStack(Items.DIAMOND));
        h.getLevel().addFreshEntity(plain);
        plain.hurt(h.getLevel().damageSources().explosion(null, null), 100.0F);
        h.assertTrue(!plain.isAlive(), "an ordinary drop does not");
        h.succeed();
    }
}
