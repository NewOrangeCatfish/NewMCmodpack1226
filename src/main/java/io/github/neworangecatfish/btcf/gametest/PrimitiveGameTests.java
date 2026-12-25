package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.block.CampfireBlock;
import io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity;
import io.github.neworangecatfish.btcf.item.ClubItem;
import io.github.neworangecatfish.btcf.item.FireStarterItem;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Headless tests of the Getting Started items: clubs and the primitive fire starters. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PrimitiveGameTests {
    private static double damage(Item item) {
        return item.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE).stream()
                .mapToDouble(AttributeModifier::getAmount).sum();
    }

    @GameTest(template = "arena")
    public static void clubsHaveBtwDamageAndDurability(GameTestHelper h) {
        Item wood = BtcfItems.get("wooden_club");
        Item bone = BtcfItems.get("bone_club");
        h.assertTrue(wood instanceof ClubItem && bone instanceof ClubItem, "clubs use ClubItem");
        h.assertTrue(damage(wood) == 1.0, "wooden club +1 damage, got " + damage(wood));
        h.assertTrue(damage(bone) == 3.0, "bone club +3 damage, got " + damage(bone));
        h.assertTrue(wood.getMaxDamage(new ItemStack(wood)) == 10, "wooden club 10 uses");
        h.assertTrue(bone.getMaxDamage(new ItemStack(bone)) == 20, "bone club 20 uses");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void clubCostsOneUseToHitAndTwoToMine(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        ItemStack club = new ItemStack(BtcfItems.get("bone_club"));
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, Blocks.STONE);
        club.getItem().mineBlock(club, h.getLevel(), Blocks.STONE.defaultBlockState(), h.absolutePos(pos), p);
        h.assertTrue(club.getDamageValue() == 2, "mining stone costs 2, got " + club.getDamageValue());
        club.getItem().mineBlock(club, h.getLevel(), Blocks.AIR.defaultBlockState(), h.absolutePos(pos), p);
        h.assertTrue(club.getDamageValue() == 2, "a zero-hardness block (air) costs nothing");
        club.getItem().hurtEnemy(club, p, p);
        h.assertTrue(club.getDamageValue() == 3, "a hit costs 1, got " + club.getDamageValue());
        h.succeed();
    }

    private static InteractionResult use(GameTestHelper h, Player p, ItemStack stack, BlockPos rel) {
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(h.absolutePos(rel)), Direction.UP, h.absolutePos(rel), false);
        return stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
    }

    private static ItemStack sure(String name) {
        ItemStack s = new ItemStack(BtcfItems.get(name));
        s.getOrCreateTag().putFloat("BtcfFireChance", 1.0F);
        return s;
    }

    @GameTest(template = "arena")
    public static void firePloughLightsCampfireAndCostsDurability(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, HeatRegistry.CAMPFIRE.get());
        h.assertBlockState(pos, s -> s.getValue(CampfireBlock.LEVEL) == 0, () -> "campfire starts unlit");
        ItemStack plough = sure("fire_plough");
        h.assertTrue(plough.getItem() instanceof FireStarterItem, "fire plough uses FireStarterItem");
        InteractionResult r = use(h, p, plough, pos);
        h.assertTrue(r.consumesAction(), "use is consumed");
        h.assertBlockState(pos, s -> s.getValue(CampfireBlock.LEVEL) > 0, () -> "campfire lit");
        h.assertTrue(plough.getDamageValue() == 1, "one durability per use");
        h.assertTrue(plough.getTag().getFloat("BtcfFireChance") < 0.0F, "chance reset to the negative base after a light, got " + plough.getTag().getFloat("BtcfFireChance"));
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void freshPloughNeverLightsFirst(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, HeatRegistry.CAMPFIRE.get());
        ItemStack drill = new ItemStack(BtcfItems.get("bow_drill"));
        for (int i = 0; i < 10; i++) use(h, p, drill, pos);
        h.assertBlockState(pos, s -> s.getValue(CampfireBlock.LEVEL) == 0, () -> "10 tries with a fresh bow drill never light it");
        h.assertTrue(drill.getDamageValue() == 10, "each try costs durability, got " + drill.getDamageValue());
        float acc = drill.getTag().getFloat("BtcfFireChance");
        h.assertTrue(Math.abs(acc - (-0.1F + 10 * 0.004F)) < 1e-4, "chance rose by 0.004 per use, got " + acc);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void fireStarterIgnoresOtherBlocksAndLightsFueledOven(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BlockPos stone = new BlockPos(2, 1, 2);
        h.setBlock(stone, Blocks.STONE);
        ItemStack plough = sure("fire_plough");
        h.assertTrue(use(h, p, plough, stone) == InteractionResult.PASS, "stone is not lightable");
        h.assertTrue(plough.getDamageValue() == 0, "no durability spent on a block it cannot light");

        BlockPos oven = new BlockPos(4, 1, 4);
        h.setBlock(oven, HeatRegistry.OVEN.get());
        OvenBlockEntity be = (OvenBlockEntity) h.getBlockEntity(oven);
        use(h, p, sure("bow_drill"), oven);
        h.assertTrue(be.fuel() == 0, "oven has no fuel");
        be.setFuel(1000);
        ItemStack drill = sure("bow_drill");
        use(h, p, drill, oven);
        h.assertTrue(((OvenBlockEntity) h.getBlockEntity(oven)).lit(), "oven with fuel is lit by the drill");
        h.succeed();
    }

    /** A real right click runs the block first, then the item. The block must not eat or swallow the fire starter. */
    @GameTest(template = "arena", batch = "btcf_firestarter_click")
    public static void rightClickWithAFireStarterLightsInsteadOfFeeding(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BlockPos camp = new BlockPos(3, 1, 3);
        h.setBlock(camp, HeatRegistry.CAMPFIRE.get());
        CampfireBlockEntity fire = (CampfireBlockEntity) h.getBlockEntity(camp);
        ItemStack sticks = new ItemStack(net.minecraft.world.item.Items.STICK, 2);
        click(h, p, sticks, camp);
        h.assertTrue(sticks.getCount() == 2 && fire.fire().burn() == 0, "a cold fire takes no fuel");
        ItemStack drill = new ItemStack(BtcfItems.get("bow_drill"));
        click(h, p, drill, camp);
        h.assertTrue(drill.getCount() == 1 && drill.getDamageValue() == 1, "the drill is used, not burned: " + drill);
        h.assertBlockState(camp, s -> !s.getValue(CampfireBlock.BURNED), () -> "a fresh campfire is not ash");
        ItemStack plough = sure("fire_plough");
        click(h, p, plough, camp);
        h.assertBlockState(camp, s -> s.getValue(CampfireBlock.BURNED), () -> "a lit one is, for good");
        h.assertTrue(plough.getCount() == 1 && fire.fire().lit(), "the plough lights the fire");
        int burn = fire.fire().burn();
        click(h, p, sticks, camp);
        h.assertTrue(sticks.getCount() == 1 && fire.fire().burn() > burn, "a burning fire takes fuel");

        BlockPos oven = new BlockPos(1, 1, 1);
        h.setBlock(oven, HeatRegistry.OVEN.get());
        OvenBlockEntity be = (OvenBlockEntity) h.getBlockEntity(oven);
        h.assertTrue(click(h, p, sure("fire_plough"), oven).consumesAction() && !be.lit(), "an empty oven only opens");
        be.setFuel(1000);
        click(h, p, sure("fire_plough"), oven);
        h.assertTrue(be.lit(), "a loaded oven is lit by the plough");
        h.succeed();
    }

    /** Vanilla order of a right click that is not a sneak: the block, and the item only if the block passes. */
    private static InteractionResult click(GameTestHelper h, Player p, ItemStack stack, BlockPos rel) {
        BlockPos abs = h.absolutePos(rel);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(abs),
                net.minecraft.core.Direction.UP, abs, false);
        InteractionResult r = h.getLevel().getBlockState(abs).use(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        if (r.consumesAction()) return r;
        return stack.useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
    }
}
