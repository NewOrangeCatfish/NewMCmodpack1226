package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.block.CampfireBlock;
import io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW's campfire spit: food only goes on a pointy stick put across the fire, and a worn stick snaps under it. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class CampfireSpitGameTests {
    private static final BlockPos POS = new BlockPos(3, 1, 3);

    private static CampfireBlockEntity campfire(GameTestHelper h) {
        h.setBlock(POS.below(), Blocks.STONE);
        h.setBlock(POS, HeatRegistry.CAMPFIRE.get());
        return (CampfireBlockEntity) h.getBlockEntity(POS);
    }

    /** Uses the campfire with {@code stack} in hand and gives back what is in the hand afterwards. */
    private static ItemStack use(GameTestHelper h, Player p, ItemStack stack) {
        BlockPos abs = h.absolutePos(POS);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        h.getLevel().getBlockState(abs).use(h.getLevel(), p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        return p.getItemInHand(InteractionHand.MAIN_HAND);
    }

    private static boolean dropped(GameTestHelper h, net.minecraft.world.item.Item item) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(POS)).inflate(3.0))
                .stream().anyMatch(e -> e.getItem().is(item));
    }

    @GameTest(template = "arena", batch = "btcf_campfire_spit")
    public static void campfireCooksOnlyOnAPointyStickSpit(GameTestHelper h) {
        CampfireBlockEntity fire = campfire(h);
        Player p = h.makeMockPlayer();
        ItemStack beef = new ItemStack(Items.BEEF, 2);
        use(h, p, beef);
        h.assertTrue(fire.held().isEmpty() && beef.getCount() == 2, "no spit, the beef stays in the hand");

        ItemStack stick = new ItemStack(BtcfItems.get("pointy_stick"));
        use(h, p, stick);
        h.assertTrue(stick.isEmpty() && !fire.spit().isEmpty(), "the pointy stick becomes the spit");
        h.assertBlockState(POS, s -> s.getValue(CampfireBlock.SPIT), () -> "the block shows the spit");

        use(h, p, beef);
        h.assertTrue(fire.held().is(Items.BEEF) && beef.getCount() == 1, "one beef goes on the spit");
        ItemStack back = use(h, p, ItemStack.EMPTY);
        h.assertTrue(back.is(Items.BEEF) && fire.held().isEmpty() && !fire.spit().isEmpty(), "an empty hand takes the food first");
        back = use(h, p, ItemStack.EMPTY);
        h.assertTrue(back.is(BtcfItems.get("pointy_stick")) && fire.spit().isEmpty(), "then the spit");
        h.assertBlockState(POS, s -> !s.getValue(CampfireBlock.SPIT), () -> "the spit is gone from the block");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "btcf_campfire_spit")
    public static void aWornSpitSnapsAndABrokenCampfireDropsItsSpit(GameTestHelper h) {
        CampfireBlockEntity fire = campfire(h);
        Player p = h.makeMockPlayer();
        ItemStack worn = new ItemStack(BtcfItems.get("pointy_stick"));
        worn.setDamageValue(1);
        use(h, p, worn);
        ItemStack beef = new ItemStack(Items.BEEF, 2);
        use(h, p, beef);
        h.assertTrue(fire.spit().isEmpty() && fire.held().isEmpty() && beef.getCount() == 1, "the worn stick snaps and the beef falls off");
        h.assertTrue(dropped(h, Items.BEEF) && dropped(h, io.github.neworangecatfish.btcf.power.PowerRegistry.SAW_DUST.get()), "beef and saw dust on the ground");

        use(h, p, new ItemStack(BtcfItems.get("pointy_stick")));
        h.destroyBlock(POS);
        h.assertTrue(dropped(h, BtcfItems.get("pointy_stick")), "the spit drops with the campfire");
        h.succeed();
    }
}
