package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.item.SpecialItemEntities;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ItemEntityGameTests {
    @GameTest(batch = "itementities", template = "power_arena")
    public static void bloodWoodSaplingItemPlantsItselfOnSoulSand(GameTestHelper h) {
        BlockPos sand = new BlockPos(2, 1, 2);
        h.setBlock(sand, Blocks.SOUL_SAND);
        h.setBlock(sand.above(), Blocks.AIR);
        ItemEntity item = new ItemEntity(h.getLevel(), h.absolutePos(sand).getX() + 0.5, h.absolutePos(sand).getY() + 1.0,
                h.absolutePos(sand).getZ() + 0.5, new ItemStack(BtcfBlocks.get("blood_wood_sapling").asItem(), 2));
        item.setDeltaMovement(0, 0, 0);
        h.getLevel().addFreshEntity(item);
        h.succeedWhen(() -> {
            h.assertBlock(sand.above(), b -> b == BtcfBlocks.get("blood_wood_sapling"), "sapling planted");
            h.assertTrue(item.getItem().getCount() == 1, "one sapling used, one left");
        });
    }

    @GameTest(batch = "itementities", template = "power_arena")
    public static void saplingItemIsNotPlantedOnDirtAndSurvivesFire(GameTestHelper h) {
        BlockPos dirt = new BlockPos(2, 1, 2);
        h.setBlock(dirt, Blocks.DIRT);
        ItemEntity item = new ItemEntity(h.getLevel(), h.absolutePos(dirt).getX() + 0.5, h.absolutePos(dirt).getY() + 1.0,
                h.absolutePos(dirt).getZ() + 0.5, new ItemStack(BtcfBlocks.get("blood_wood_sapling").asItem()));
        h.getLevel().addFreshEntity(item);
        h.runAfterDelay(10, () -> {
            h.assertTrue(h.getBlockState(dirt.above()).isAir(), "nothing planted on dirt");
            h.assertTrue(!item.hurt(h.getLevel().damageSources().inFire(), 4.0F), "fire does not hurt the sapling item");
            h.assertTrue(!item.isRemoved(), "still there");
            h.succeed();
        });
    }

    @GameTest(batch = "itementities", template = "power_arena")
    public static void floatingItemRisesInWaterAndLeavesLava(GameTestHelper h) {
        BlockPos pool = new BlockPos(2, 1, 2);
        for (int dy = 0; dy < 4; dy++) h.setBlock(pool.above(dy), Blocks.WATER);
        ItemEntity item = new ItemEntity(h.getLevel(), h.absolutePos(pool).getX() + 0.5, h.absolutePos(pool).getY() + 0.5,
                h.absolutePos(pool).getZ() + 0.5, new ItemStack(net.minecraft.world.item.Items.COD));
        SpecialItemEntities.markFloating(item);
        item.setDeltaMovement(0, 0, 0);
        h.getLevel().addFreshEntity(item);
        double startY = item.getY();
        h.runAfterDelay(30, () -> {
            h.assertTrue(item.getY() > startY + 0.3, "floating item rose from " + startY + " to " + item.getY());
            h.succeed();
        });
    }

    private static java.util.List<ItemEntity> corpseEyes(GameTestHelper h) {
        var box = new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(2, 2, 2))).inflate(40);
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, box, i -> i.getItem().getItem() == io.github.neworangecatfish.btcf.registry.BtcfItems.get("corpse_eye"));
    }

    /** A thrown corpse eye flies toward the last death place and drops again with one more point of damage. */
    @GameTest(batch = "itementities", template = "power_arena", timeoutTicks = 200)
    public static void corpseEyeFliesAndDropsWithMoreDamage(GameTestHelper h) {
        for (int probe = 0; probe < 4; probe++) { BlockPos at = h.absolutePos(new BlockPos(2,2,2)); System.out.println("[probe] corpse " + probe + " loaded=" + h.getLevel().areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(at)) + " ticking=" + h.getLevel().isPositionEntityTicking(at)); break; }
        var p = h.makeMockPlayer();
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2, 2.5)));
        p.setLastDeathLocation(java.util.Optional.of(net.minecraft.core.GlobalPos.of(h.getLevel().dimension(), h.absolutePos(new BlockPos(8, 4, 8)))));
        ItemStack eye = new ItemStack(io.github.neworangecatfish.btcf.registry.BtcfItems.get("corpse_eye"));
        eye.setDamageValue(3);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, eye);
        eye.getItem().use(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().isEmpty(), "the eye is used up in survival");
        var eyes = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.EyeOfEnder.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(2, 2, 2))).inflate(40));
        h.assertTrue(!eyes.isEmpty(), "a thrown eye exists");
        h.runAfterDelay(120, () -> {
            // neighbouring tests may also have eyes in the world: look for the damage 4 drop
            boolean dropped = corpseEyes(h).stream().anyMatch(i -> i.getItem().getDamageValue() == 4);
            h.assertTrue(dropped, "dropped again with damage 4: " + corpseEyes(h));
            h.succeed();
        });
    }

    /** The eye with damage 9 breaks after its last flight instead of dropping. */
    @GameTest(batch = "itementities", template = "power_arena", timeoutTicks = 200)
    public static void lastCorpseEyeBreaks(GameTestHelper h) {
        var p = h.makeMockPlayer();
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2, 2.5)));
        ItemStack eye = new ItemStack(io.github.neworangecatfish.btcf.registry.BtcfItems.get("corpse_eye"));
        eye.setDamageValue(9);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, eye);
        eye.getItem().use(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.runAfterDelay(120, () -> {
            h.assertTrue(corpseEyes(h).stream().noneMatch(i -> i.getItem().getDamageValue() >= 9), "no eye dropped after the tenth flight");
            h.succeed();
        });
    }

    /** BTW bones stack to 16. */
    @GameTest(batch = "itementities", template = "power_arena")
    public static void bonesStackTo16(GameTestHelper h) {
        h.assertTrue(new ItemStack(net.minecraft.world.item.Items.BONE).getMaxStackSize() == 16, "bone stack size");
        h.assertTrue(new ItemStack(net.minecraft.world.item.Items.STICK).getMaxStackSize() == 64, "other items unchanged");
        h.succeed();
    }
}
