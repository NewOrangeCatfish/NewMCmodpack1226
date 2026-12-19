package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.item.ArrowItems;
import io.github.neworangecatfish.btcf.placed.VaseBlock;
import io.github.neworangecatfish.btcf.placed.VaseBlockEntity;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Vase and the arrow dispensers (arena template, 7x7x7). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlacedGameTests {
    private static final BlockPos AT = new BlockPos(3, 2, 3);

    private static AABB arena(GameTestHelper h) {
        return new AABB(h.absolutePos(BlockPos.ZERO), h.absolutePos(new BlockPos(7, 7, 7)));
    }

    private static int itemsOf(GameTestHelper h, net.minecraft.world.item.Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, arena(h)).stream().filter(e -> e.getItem().is(item))
                .mapToInt(e -> e.getItem().getCount()).sum();
    }

    // ---------------------------------------------------------------- vase
    @GameTest(template = "arena")
    public static void vaseTakesOneItemAndOnlyOne(GameTestHelper h) {
        h.setBlock(AT, BtcfBlocks.get("red_vase"));
        Player p = h.makeMockPlayer();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND, 3));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(AT)), Direction.UP, h.absolutePos(AT), false);
        BlockState state = h.getBlockState(AT);
        state.use(h.getLevel(), p, InteractionHand.MAIN_HAND, hit);
        VaseBlockEntity vase = (VaseBlockEntity) h.getBlockEntity(AT);
        h.assertTrue(vase.getItem(0).is(Items.DIAMOND) && vase.getItem(0).getCount() == 1, "one diamond went in");
        h.assertTrue(p.getMainHandItem().getCount() == 2, "two diamonds left in hand");
        state.use(h.getLevel(), p, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(vase.getItem(0).getCount() == 1 && p.getMainHandItem().getCount() == 2, "a full vase takes nothing more");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void brokenVaseThrowsItsContentOut(GameTestHelper h) {
        h.setBlock(AT, BtcfBlocks.get("vase"));
        ((VaseBlockEntity) h.getBlockEntity(AT)).setItem(0, new ItemStack(Items.EMERALD));
        ((VaseBlock) h.getBlockState(AT).getBlock()).breakVase(h.getLevel(), h.absolutePos(AT));
        h.assertTrue(h.getBlockState(AT).isAir(), "the vase is gone");
        h.assertTrue(itemsOf(h, Items.EMERALD) == 1, "the emerald dropped");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void vaseWithBlastingOilExplodes(GameTestHelper h) {
        h.setBlock(AT, BtcfBlocks.get("vase"));
        ((VaseBlockEntity) h.getBlockEntity(AT)).setItem(0, new ItemStack(BtcfItems.get("blasting_oil")));
        h.assertTrue(VaseBlock.holdsBlastingOil(h.getLevel(), h.absolutePos(AT)), "it holds the oil");
        h.assertTrue(VaseBlock.explodeIfBlastingOil(h.getLevel(), h.absolutePos(AT)), "it exploded");
        h.assertTrue(itemsOf(h, BtcfItems.get("blasting_oil")) == 0, "the oil is used up");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void vaseDropsItselfOnlyForSilkTouch(GameTestHelper h) {
        h.setBlock(AT, BtcfBlocks.get("lime_vase"));
        BlockState state = h.getBlockState(AT);
        BlockPos abs = h.absolutePos(AT);
        var plain = Block_getDrops(h, state, abs, new ItemStack(Items.IRON_PICKAXE));
        ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        var withSilk = Block_getDrops(h, state, abs, silk);
        h.assertTrue(plain.isEmpty(), "no drop without Silk Touch, got " + plain);
        h.assertTrue(withSilk.size() == 1 && withSilk.get(0).is(BtcfItems.get("lime_vase")), "the vase itself with Silk Touch, got " + withSilk);
        h.succeed();
    }

    private static java.util.List<ItemStack> Block_getDrops(GameTestHelper h, BlockState state, BlockPos abs, ItemStack tool) {
        return net.minecraft.world.level.block.Block.getDrops(state, h.getLevel(), abs, h.getLevel().getBlockEntity(abs), null, tool);
    }

    // ---------------------------------------------------------------- arrow dispensers
    private static void dispense(GameTestHelper h, String arrowItem) {
        h.setBlock(AT, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH));
        ((DispenserBlockEntity) h.getBlockEntity(AT)).setItem(0, new ItemStack(BtcfItems.get(arrowItem)));
        h.setBlock(AT.west(), Blocks.REDSTONE_BLOCK);
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void dispenserShootsABroadheadArrow(GameTestHelper h) {
        dispense(h, "broadhead_arrow");
        h.runAfterDelay(10, () -> {
            h.assertTrue(((DispenserBlockEntity) h.getBlockEntity(AT)).isEmpty(), "the dispenser fired its arrow");
            var arrows = h.getLevel().getEntitiesOfClass(Arrow.class, arena(h).inflate(60)).stream()
                    .filter(a -> a.pickup == AbstractArrow.Pickup.ALLOWED && a.getBaseDamage() > 2.9 && a.getBaseDamage() < 3.1).toList();
            h.assertTrue(!arrows.isEmpty(), "a pickup-able arrow with 1.5 times the damage is flying");
            h.succeed();
        });
    }

    @GameTest(template = "arena", timeoutTicks = 60)
    public static void dispenserShootsARottenArrow(GameTestHelper h) {
        dispense(h, "rotten_arrow");
        h.runAfterDelay(10, () -> {
            h.assertTrue(((DispenserBlockEntity) h.getBlockEntity(AT)).isEmpty(), "the dispenser fired its arrow");
            var arrows = h.getLevel().getEntitiesOfClass(Arrow.class, arena(h).inflate(60)).stream()
                    .filter(a -> a.getTags().contains(ArrowItems.ROTTEN_TAG) && a.pickup == AbstractArrow.Pickup.CREATIVE_ONLY).toList();
            h.assertTrue(!arrows.isEmpty(), "a rotten arrow only creative players can pick up is flying");
            h.succeed();
        });
    }
}
