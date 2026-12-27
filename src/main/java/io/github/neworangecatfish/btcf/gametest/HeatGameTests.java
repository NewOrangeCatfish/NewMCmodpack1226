package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.MechPower;
import io.github.neworangecatfish.btcf.heat.block.BellowsBlock;
import io.github.neworangecatfish.btcf.heat.block.CampfireBlock;
import io.github.neworangecatfish.btcf.heat.block.HibachiBlock;
import io.github.neworangecatfish.btcf.heat.block.KilnBlock;
import io.github.neworangecatfish.btcf.heat.block.StokedFireBlock;
import io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.CauldronBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.CrucibleBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.VesselBlockEntity;
import io.github.neworangecatfish.btcf.heat.logic.CampfireState;
import io.github.neworangecatfish.btcf.heat.logic.HeatMath;
import io.github.neworangecatfish.btcf.heat.logic.VesselCookState.FireUnder;
import io.github.neworangecatfish.btcf.heat.menu.SoulforgeMenu;
import io.github.neworangecatfish.btcf.heat.recipe.GridRecipe;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import io.github.neworangecatfish.btcf.heat.recipe.KilnRecipe;
import io.github.neworangecatfish.btcf.heat.recipe.VesselRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless tests of the heat and cooking machines (one or more per machine). Most call the machine's tick directly
 * so they do not wait for real time. They use the 7x7x7 `arena` template. Test recipes use distinct inputs because
 * GameTests of one batch may run side by side and the recipe lists are shared.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class HeatGameTests {
    private static BlockState hibachi(boolean lit) {
        return HeatRegistry.HIBACHI.get().defaultBlockState().setValue(HibachiBlock.LIT, lit);
    }

    private static void tickBlock(GameTestHelper h, BlockPos rel) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(rel);
        level.getBlockState(abs).tick(level, abs, level.random);
    }

    /** Lit hibachi at (x,1,z) and a fire of the given kind above it at y=2. */
    private static void fireOnHibachi(GameTestHelper h, int x, int z, boolean stoked) {
        h.setBlock(new BlockPos(x, 1, z), hibachi(true));
        h.setBlock(new BlockPos(x, 2, z), stoked ? HeatRegistry.STOKED_FIRE.get().defaultBlockState() : Blocks.FIRE.defaultBlockState());
    }

    /** Plain fire needs a floor: stone at y=1, fire at y=2. */
    private static void plainFire(GameTestHelper h, int x, int z) {
        h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        h.setBlock(new BlockPos(x, 2, z), Blocks.FIRE);
    }

    private static void ring(GameTestHelper h, int cx, int cz, int count, boolean stoked) {
        int placed = 0;
        for (int dx = -1; dx <= 1 && placed < count; dx++) {
            for (int dz = -1; dz <= 1 && placed < count; dz++) {
                if (dx == 0 && dz == 0) continue;
                fireOnHibachi(h, cx + dx, cz + dz, stoked);
                placed++;
            }
        }
    }

    private static int countOf(VesselBlockEntity be, net.minecraft.world.item.Item item) {
        int n = 0;
        for (int i = 0; i < VesselBlockEntity.SLOTS; i++) if (be.getItem(i).is(item)) n += be.getItem(i).getCount();
        return n;
    }

    private static void tickVessel(GameTestHelper h, BlockPos rel, int times) {
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(rel);
        VesselBlockEntity be = (VesselBlockEntity) level.getBlockEntity(abs);
        for (int i = 0; i < times; i++) VesselBlockEntity.serverTick(level, abs, level.getBlockState(abs), be);
    }

    // ---------------------------------------------------------------- hibachi
    @GameTest(template = "arena", timeoutTicks = 100)
    public static void hibachiLightsFireWithSignal(GameTestHelper h) {
        BlockPos hib = new BlockPos(3, 1, 3);
        h.setBlock(hib, HeatRegistry.HIBACHI.get().defaultBlockState());
        h.setBlock(new BlockPos(4, 1, 3), Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(15, () -> {
            h.assertBlockState(hib, s -> s.getValue(HibachiBlock.LIT), () -> "hibachi lit by redstone");
            h.assertBlock(new BlockPos(3, 2, 3), b -> b == Blocks.FIRE, () -> "fire above a lit hibachi");
            BlockState below = h.getBlockState(hib);
            h.assertTrue(below.is(h.getLevel().dimensionType().infiniburn()), "hibachi is in the infiniburn tag, its fire never burns out");
            h.setBlock(new BlockPos(4, 1, 3), Blocks.AIR);
            h.runAfterDelay(15, () -> {
                h.assertBlockState(hib, s -> !s.getValue(HibachiBlock.LIT), () -> "hibachi unlit without signal");
                h.assertBlock(new BlockPos(3, 2, 3), b -> b == Blocks.AIR, () -> "fire put out when the signal ends");
                h.succeed();
            });
        });
    }

    // ---------------------------------------------------------------- bellows + stoked fire
    @GameTest(template = "arena")
    public static void bellowsStokesFireOverHibachiOnly(GameTestHelper h) {
        fireOnHibachi(h, 3, 3, false); // fire over a lit hibachi
        h.setBlock(new BlockPos(4, 1, 3), Blocks.STONE);
        h.setBlock(new BlockPos(4, 2, 3), Blocks.FIRE); // fire on plain stone: must stay plain
        BlockPos bellows = new BlockPos(3, 2, 1);
        h.setBlock(bellows, HeatRegistry.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, net.minecraft.core.Direction.SOUTH));
        MechPower.force(h.getLevel(), h.absolutePos(bellows), true);
        BellowsBlock.refresh(h.getLevel(), h.absolutePos(bellows));
        h.assertBlockState(bellows, s -> s.getValue(BellowsBlock.CONTRACTED), () -> "bellows contracts with power");
        h.assertBlock(new BlockPos(3, 2, 3), b -> b == HeatRegistry.STOKED_FIRE.get(), () -> "fire over hibachi is stoked");
        h.assertBlockState(new BlockPos(3, 2, 3), s -> s.getValue(StokedFireBlock.COUNTER) == 0, () -> "counter starts at 0");
        h.assertBlock(new BlockPos(4, 2, 3), b -> b == Blocks.FIRE, () -> "fire without hibachi is not stoked");
        MechPower.force(h.getLevel(), h.absolutePos(bellows), false);
        BellowsBlock.refresh(h.getLevel(), h.absolutePos(bellows));
        MechPower.force(h.getLevel(), h.absolutePos(bellows), null);
        h.assertBlockState(bellows, s -> !s.getValue(BellowsBlock.CONTRACTED), () -> "bellows relaxes without power");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void bellowsStopsAtSolidBlock(GameTestHelper h) {
        fireOnHibachi(h, 3, 4, false);
        h.setBlock(new BlockPos(3, 2, 2), Blocks.STONE); // wall between bellows and fire
        BlockPos bellows = new BlockPos(3, 2, 1);
        h.setBlock(bellows, HeatRegistry.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, net.minecraft.core.Direction.SOUTH));
        MechPower.force(h.getLevel(), h.absolutePos(bellows), true);
        BellowsBlock.refresh(h.getLevel(), h.absolutePos(bellows));
        MechPower.force(h.getLevel(), h.absolutePos(bellows), null);
        h.assertBlock(new BlockPos(3, 2, 4), b -> b == Blocks.FIRE, () -> "the blow stops at the first solid block");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void stokedFireCountsThenRevertsToFire(GameTestHelper h) {
        fireOnHibachi(h, 3, 3, true);
        BlockPos fire = new BlockPos(3, 2, 3);
        tickBlock(h, fire);
        h.assertBlockState(fire, s -> s.is(HeatRegistry.STOKED_FIRE.get()) && s.getValue(StokedFireBlock.COUNTER) == 1, () -> "counter 1");
        tickBlock(h, fire);
        h.assertBlockState(fire, s -> s.is(HeatRegistry.STOKED_FIRE.get()) && s.getValue(StokedFireBlock.COUNTER) == 2, () -> "counter 2");
        tickBlock(h, fire);
        h.assertBlock(fire, b -> b == Blocks.FIRE, () -> "stoked fire turns back into plain fire at 3");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void stokedFireVanishesWithoutHibachi(GameTestHelper h) {
        fireOnHibachi(h, 3, 3, true);
        h.setBlock(new BlockPos(3, 1, 3), hibachi(false));
        tickBlock(h, new BlockPos(3, 2, 3));
        h.assertBlock(new BlockPos(3, 2, 3), b -> b == Blocks.AIR, () -> "stoked fire needs a lit hibachi");
        h.succeed();
    }

    // ---------------------------------------------------------------- kiln
    @GameTest(template = "arena")
    public static void stokedFireTurnsLooseBrickIntoKiln(GameTestHelper h) {
        fireOnHibachi(h, 3, 3, true);
        h.setBlock(new BlockPos(3, 3, 3), HeatRegistry.LOOSE_BRICK.get());
        StokedFireBlock.convertBrickAbove(h.getLevel(), h.absolutePos(new BlockPos(3, 2, 3)));
        h.assertBlock(new BlockPos(3, 3, 3), b -> b == HeatRegistry.KILN.get(), () -> "loose brick became a kiln");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void kilnCooksBlockInSixteenSteps(GameTestHelper h) {
        HeatRecipes.KILN.add(new KilnRecipe(s -> s.is(Blocks.CLAY), 4, List.of(new ItemStack(Items.BRICK, 4))));
        fireOnHibachi(h, 3, 3, true);
        h.setBlock(new BlockPos(3, 3, 3), HeatRegistry.KILN.get());
        h.setBlock(new BlockPos(3, 4, 3), Blocks.CLAY);
        h.setBlock(new BlockPos(2, 4, 3), HeatRegistry.LOOSE_BRICK.get());
        h.setBlock(new BlockPos(4, 4, 3), HeatRegistry.LOOSE_BRICK.get());
        h.setBlock(new BlockPos(3, 4, 2), HeatRegistry.LOOSE_BRICK.get());
        BlockPos kiln = new BlockPos(3, 3, 3);
        h.assertTrue(KilnBlock.stepTicks(h.getLevel(), h.absolutePos(kiln), 4) == 640, "no ring: step 160 x multiplier 4");
        for (int i = 0; i < 15; i++) {
            tickBlock(h, kiln);
            final int expect = i + 1;
            h.assertBlockState(kiln, s -> s.getValue(KilnBlock.COOK) == expect, () -> "cook step " + expect);
            h.assertBlock(new BlockPos(3, 4, 3), b -> b == Blocks.CLAY, () -> "block not cooked before step 16");
        }
        tickBlock(h, kiln); // step 16
        h.assertBlock(new BlockPos(3, 4, 3), b -> b == Blocks.AIR, () -> "clay cooked after 16 steps");
        h.assertBlockState(kiln, s -> s.getValue(KilnBlock.COOK) == 0, () -> "counter reset");
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(3, 4, 3))).inflate(1));
        h.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(Items.BRICK) && e.getItem().getCount() == 4), "4 bricks dropped");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void kilnStepTimeFollowsStokedRing(GameTestHelper h) {
        fireOnHibachi(h, 3, 3, true);
        ring(h, 3, 3, 8, true);
        h.setBlock(new BlockPos(3, 3, 3), HeatRegistry.KILN.get());
        h.assertTrue(KilnBlock.stokedRing(h.getLevel(), h.absolutePos(new BlockPos(3, 3, 3))) == 8, "8 stoked fires in the ring");
        h.assertTrue(KilnBlock.stepTicks(h.getLevel(), h.absolutePos(new BlockPos(3, 3, 3)), 8) == HeatMath.kilnStepTicks(8) * 8, "step 40 x 8");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void kilnWithoutFireRevertsToLooseBrick(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 3, 3), HeatRegistry.KILN.get());
        tickBlock(h, new BlockPos(3, 3, 3));
        h.assertBlock(new BlockPos(3, 3, 3), b -> b == HeatRegistry.LOOSE_BRICK.get(), () -> "kiln reverts without stoked fire");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void kilnNeedsThreeWalls(GameTestHelper h) {
        HeatRecipes.KILN.add(new KilnRecipe(s -> s.is(Blocks.SAND), 1, List.of(new ItemStack(Items.GLASS_BOTTLE))));
        h.setBlock(new BlockPos(3, 4, 3), Blocks.SAND);
        h.setBlock(new BlockPos(2, 4, 3), HeatRegistry.LOOSE_BRICK.get());
        h.setBlock(new BlockPos(4, 4, 3), HeatRegistry.LOOSE_BRICK.get());
        h.assertFalse(KilnBlock.hasIntegrity(h.getLevel(), h.absolutePos(new BlockPos(3, 4, 3))), "2 walls are not enough");
        h.setBlock(new BlockPos(3, 5, 3), HeatRegistry.KILN.get());
        h.assertTrue(KilnBlock.hasIntegrity(h.getLevel(), h.absolutePos(new BlockPos(3, 4, 3))), "3 walls are enough");
        h.succeed();
    }

    // ---------------------------------------------------------------- cauldron and crucible
    @GameTest(template = "arena")
    public static void cauldronHeatFollowsFireAndRing(GameTestHelper h) {
        BlockPos vessel = new BlockPos(3, 3, 3);
        h.setBlock(vessel, HeatRegistry.CAULDRON.get());
        tickVessel(h, vessel, 1);
        CauldronBlockEntity be = (CauldronBlockEntity) h.getBlockEntity(vessel);
        h.assertTrue(be.lastFire == FireUnder.NONE && be.lastFireFactor == 0, "no fire, no heat");
        plainFire(h, 3, 3);
        tickVessel(h, vessel, 1);
        h.assertTrue(be.lastFire == FireUnder.NORMAL && be.lastFireFactor == 5, "plain fire, factor 5");
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if ((dx != 0 || dz != 0) && (dx + 1) * 3 + (dz + 1) < 3) plainFire(h, 3 + dx, 3 + dz);
        }
        tickVessel(h, vessel, 1);
        h.assertTrue(be.lastFireFactor == 5 + 3 * 3, "3 fires in the ring, factor 14 (got " + be.lastFireFactor + ")");
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) plainFire(h, 3 + dx, 3 + dz);
        tickVessel(h, vessel, 1);
        h.assertTrue(be.lastFireFactor == 29, "full ring, factor 29");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void cauldronRecipeCompletes(GameTestHelper h) {
        HeatRecipes.CAULDRON.add(new VesselRecipe(List.of(new VesselRecipe.Input(Ingredient.of(Items.COAL), 2)), List.of(new ItemStack(Items.GUNPOWDER))));
        BlockPos vessel = new BlockPos(3, 3, 3);
        h.setBlock(vessel, HeatRegistry.CAULDRON.get());
        plainFire(h, 3, 3);
        CauldronBlockEntity be = (CauldronBlockEntity) h.getBlockEntity(vessel);
        be.setItem(0, new ItemStack(Items.COAL, 3));
        tickVessel(h, vessel, HeatMath.vesselCookTicks(5) - 1);
        h.assertTrue(be.getItem(0).getCount() == 3, "nothing consumed before the cook ends");
        tickVessel(h, vessel, 1);
        h.assertTrue(be.getItem(0).getCount() == 1, "2 coal consumed, 1 left");
        boolean found = false;
        for (int i = VesselBlockEntity.OUTPUT_FIRST; i < VesselBlockEntity.SLOTS; i++) if (be.getItem(i).is(Items.GUNPOWDER)) found = true;
        h.assertTrue(found, "gunpowder in the output slots");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void cauldronCooksOneFoodItem(GameTestHelper h) {
        BlockPos vessel = new BlockPos(3, 3, 3);
        h.setBlock(vessel, HeatRegistry.CAULDRON.get());
        plainFire(h, 3, 3);
        CauldronBlockEntity be = (CauldronBlockEntity) h.getBlockEntity(vessel);
        be.setItem(0, new ItemStack(Items.BEEF, 2));
        tickVessel(h, vessel, HeatMath.vesselCookTicks(5));
        h.assertTrue(be.getItem(0).getCount() == 1, "one raw beef left");
        boolean cooked = false;
        for (int i = VesselBlockEntity.OUTPUT_FIRST; i < VesselBlockEntity.SLOTS; i++) if (be.getItem(i).is(Items.COOKED_BEEF)) cooked = true;
        h.assertTrue(cooked, "one cooked beef made");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void stokedCauldronRecipeNeedsStokedFire(GameTestHelper h) {
        HeatRecipes.STOKED_CAULDRON.add(new VesselRecipe(List.of(new VesselRecipe.Input(Ingredient.of(Items.SUGAR), 2)), List.of(new ItemStack(Items.BONE_MEAL))));
        BlockPos vessel = new BlockPos(3, 3, 3);
        h.setBlock(vessel, HeatRegistry.CAULDRON.get());
        fireOnHibachi(h, 3, 3, false); // plain fire first
        CauldronBlockEntity be = (CauldronBlockEntity) h.getBlockEntity(vessel);
        be.setItem(0, new ItemStack(Items.SUGAR, 2));
        tickVessel(h, vessel, 2000);
        h.assertTrue(be.getItem(0).getCount() == 2, "a stoked recipe does not run on plain fire");
        h.setBlock(new BlockPos(3, 2, 3), HeatRegistry.STOKED_FIRE.get());
        tickVessel(h, vessel, HeatMath.vesselCookTicks(5) + 1);
        h.assertTrue(countOf(be, Items.SUGAR) == 0, "sugar consumed on stoked fire");
        boolean found = false;
        for (int i = VesselBlockEntity.OUTPUT_FIRST; i < VesselBlockEntity.SLOTS; i++) if (be.getItem(i).is(Items.BONE_MEAL)) found = true;
        h.assertTrue(found, "bone meal made");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void stokedCrucibleRecipeAndIncineration(GameTestHelper h) {
        HeatRecipes.STOKED_CRUCIBLE.add(new VesselRecipe(List.of(new VesselRecipe.Input(Ingredient.of(Items.GOLDEN_PICKAXE), 1)), List.of(new ItemStack(Items.GOLD_INGOT, 2))));
        BlockPos vessel = new BlockPos(3, 3, 3);
        h.setBlock(vessel, HeatRegistry.CRUCIBLE.get());
        fireOnHibachi(h, 3, 3, true);
        CrucibleBlockEntity be = (CrucibleBlockEntity) h.getBlockEntity(vessel);
        be.setItem(0, new ItemStack(Items.GOLDEN_PICKAXE));
        tickVessel(h, vessel, HeatMath.vesselCookTicks(5) + 1);
        h.assertTrue(countOf(be, Items.GOLDEN_PICKAXE) == 0, "pickaxe melted");
        boolean ingots = false;
        for (int i = VesselBlockEntity.OUTPUT_FIRST; i < VesselBlockEntity.SLOTS; i++) if (be.getItem(i).is(Items.GOLD_INGOT) && be.getItem(i).getCount() == 2) ingots = true;
        h.assertTrue(ingots, "2 gold ingots made");
        // incineration: rotten flesh is in the tag, one item per cook
        be.setItem(1, new ItemStack(Items.ROTTEN_FLESH, 3));
        tickVessel(h, vessel, HeatMath.vesselCookTicks(5) + 1);
        h.assertTrue(be.getItem(1).getCount() == 2, "one rotten flesh incinerated per cook");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void cauldronWithExplosivesExplodesOnStokedFire(GameTestHelper h) {
        BlockPos vessel = new BlockPos(3, 3, 3);
        h.setBlock(vessel, HeatRegistry.CAULDRON.get());
        fireOnHibachi(h, 3, 3, true);
        CauldronBlockEntity be = (CauldronBlockEntity) h.getBlockEntity(vessel);
        be.setItem(0, new ItemStack(Items.GUNPOWDER, 1));
        h.assertTrue(be.hasExplosives() && be.explosivePower() == 2f, "gunpowder counts as an explosive, power clamped to 2");
        tickVessel(h, vessel, HeatMath.vesselCookTicks(5) + 1);
        h.assertBlock(vessel, b -> b != HeatRegistry.CAULDRON.get(), () -> "cauldron destroyed by the explosion");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void vesselNoFireNoProgress(GameTestHelper h) {
        BlockPos vessel = new BlockPos(3, 3, 3);
        h.setBlock(vessel, HeatRegistry.CAULDRON.get());
        CauldronBlockEntity be = (CauldronBlockEntity) h.getBlockEntity(vessel);
        be.setItem(0, new ItemStack(Items.CHICKEN));
        tickVessel(h, vessel, 2000);
        h.assertTrue(be.getItem(0).getCount() == 1 && be.cookState().progress() == 0, "no fire: nothing cooks");
        h.succeed();
    }

    // ---------------------------------------------------------------- campfire
    @GameTest(template = "arena")
    public static void campfireWarmsUpThenCooksFood(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, HeatRegistry.CAMPFIRE.get());
        CampfireBlockEntity be = (CampfireBlockEntity) h.getBlockEntity(pos);
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(pos);
        be.addFuel(1000);
        be.ignite();
        h.assertBlockState(pos, s -> s.getValue(CampfireBlock.LEVEL) == 1, () -> "small fire while warming up");
        for (int i = 0; i < 200; i++) be.tickOnce(level, abs);
        h.assertBlockState(pos, s -> s.getValue(CampfireBlock.LEVEL) >= 2, () -> "medium or large after 200 ticks");
        // btcf:burned_meat exists now (blocks/items thread), so a large fire burns food instead of cooking it:
        // drop to a medium fire (burn below the blaze level) before the beef goes on
        be.fire().load(true, 2000, 300, 0);
        be.setHeld(new ItemStack(Items.BEEF));
        for (int i = 0; i < CampfireState.COOK_TICKS; i++) {
            if (be.fire().burn() < 1000) be.fire().load(true, 2000, 300, 0); // keep it burning at medium, test only
            be.tickOnce(level, abs);
        }
        h.assertTrue(be.held().is(Items.COOKED_BEEF), "beef cooked after the campfire cook time (held: " + be.held() + ")");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void campfireLargeFireBurnsHeldFoodAfter1200(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, HeatRegistry.CAMPFIRE.get());
        CampfireBlockEntity be = (CampfireBlockEntity) h.getBlockEntity(pos);
        be.fire().load(true, 6000, 300, 0);
        be.setHeld(new ItemStack(Items.BEEF));
        for (int i = 0; i < 1200; i++) {
            if (be.fire().burn() < 5000) be.fire().load(true, 6000, 300, 0); // keep it large, test only
            be.tickOnce(h.getLevel(), h.absolutePos(pos));
        }
        net.minecraft.world.item.Item burned = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "burned_meat"));
        if (burned == null || burned == Items.AIR) { h.succeed(); return; } // item thread not merged
        h.assertTrue(be.held().is(burned), "beef burns after 1200 ticks at large (held: " + be.held() + ")");
        h.succeed();
    }

    /** Seen with two real clients: food taken off the campfire stayed drawn, because the empty update packet was dropped. */
    @GameTest(template = "arena", batch = "campfireSync")
    public static void campfireTellsClientsThatTheFoodIsGone(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, HeatRegistry.CAMPFIRE.get());
        CampfireBlockEntity server = (CampfireBlockEntity) h.getBlockEntity(pos);
        // the client's copy of the block entity, fed only by the update packets
        CampfireBlockEntity client = new CampfireBlockEntity(h.absolutePos(pos), h.getBlockState(pos));
        server.setHeld(new ItemStack(Items.BEEF));
        client.onDataPacket(null, (net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket) server.getUpdatePacket());
        h.assertTrue(client.held().is(Items.BEEF), "the client draws the beef");
        server.setHeld(ItemStack.EMPTY);
        client.onDataPacket(null, (net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket) server.getUpdatePacket());
        h.assertTrue(client.held().isEmpty(), "the client still draws " + client.held());
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void campfireSmallFireDoesNotCook(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, HeatRegistry.CAMPFIRE.get());
        CampfireBlockEntity be = (CampfireBlockEntity) h.getBlockEntity(pos);
        be.ignite();
        be.setHeld(new ItemStack(Items.BEEF));
        for (int i = 0; i < 150; i++) be.tickOnce(h.getLevel(), h.absolutePos(pos));
        h.assertTrue(be.cookTicks() == 0, "a small fire cooks nothing");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void campfireHeatsCauldronOnlyAtMediumOrLarge(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 3), HeatRegistry.CAMPFIRE.get().defaultBlockState().setValue(CampfireBlock.LEVEL, 1));
        h.setBlock(new BlockPos(3, 2, 3), HeatRegistry.CAULDRON.get());
        h.assertTrue(VesselBlockEntity.fireUnder(h.getLevel(), h.absolutePos(new BlockPos(3, 2, 3))) == FireUnder.NONE, "small campfire gives no heat");
        h.setBlock(new BlockPos(3, 1, 3), HeatRegistry.CAMPFIRE.get().defaultBlockState().setValue(CampfireBlock.LEVEL, 2));
        h.assertTrue(VesselBlockEntity.fireUnder(h.getLevel(), h.absolutePos(new BlockPos(3, 2, 3))) == FireUnder.NORMAL, "medium campfire heats like plain fire");
        h.succeed();
    }

    // ---------------------------------------------------------------- brick oven and furnace
    @GameTest(template = "arena")
    public static void ovenCooksAtQuadrupleTime(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, HeatRegistry.OVEN.get());
        OvenBlockEntity be = (OvenBlockEntity) h.getBlockEntity(pos);
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(pos);
        be.setItem(OvenBlockEntity.INPUT, new ItemStack(Items.BEEF, 1));
        be.setFuel(5000);
        h.assertTrue(be.ignite(), "oven lights when it has fuel");
        for (int i = 0; i < 799; i++) be.tickOnce(level, abs);
        h.assertTrue(be.getItem(OvenBlockEntity.OUTPUT).isEmpty(), "not done before 800 ticks (200 x 4)");
        be.tickOnce(level, abs);
        h.assertTrue(be.getItem(OvenBlockEntity.OUTPUT).is(Items.COOKED_BEEF), "cooked at tick 800");
        h.assertTrue(be.total() == 800, "total time 800");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void looseOvenBecomesMortaredOvenAndKeepsContents(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(pos, HeatRegistry.LOOSE_OVEN.get());
        OvenBlockEntity be = (OvenBlockEntity) h.getBlockEntity(pos);
        be.setItem(OvenBlockEntity.INPUT, new ItemStack(Items.BEEF, 3));
        be.setFuel(777);
        net.minecraft.world.level.block.state.BlockState st = h.getBlockState(pos);
        h.assertTrue(!((io.github.neworangecatfish.btcf.heat.block.OvenBlock) st.getBlock()).isMortared(), "loose oven is not mortared");
        h.assertTrue(((io.github.neworangecatfish.btcf.heat.block.OvenBlock) st.getBlock()).applyMortar(h.getLevel(), h.absolutePos(pos)), "mortar applies");
        h.assertBlockPresent(HeatRegistry.OVEN.get(), pos);
        OvenBlockEntity after = (OvenBlockEntity) h.getBlockEntity(pos);
        h.assertTrue(after.getItem(OvenBlockEntity.INPUT).getCount() == 3 && after.fuel() == 777, "contents and fuel kept");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void mortarTurnsLooseBlocksIntoMortaredOnes(GameTestHelper h) {
        h.assertTrue(new ItemStack(Items.CLAY_BALL).is(io.github.neworangecatfish.btcf.heat.MortarApplication.MORTARS)
                && new ItemStack(Items.SLIME_BALL).is(io.github.neworangecatfish.btcf.heat.MortarApplication.MORTARS), "clay and slime balls are mortar");
        var reg = net.minecraftforge.registries.ForgeRegistries.BLOCKS;
        var loose = reg.getValue(new net.minecraft.resources.ResourceLocation("btcf", "loose_brick_stairs"));
        h.assertTrue(loose != null && loose != net.minecraft.world.level.block.Blocks.AIR, "loose brick stairs exist");
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, loose.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, net.minecraft.core.Direction.EAST)
                .setValue(net.minecraft.world.level.block.StairBlock.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
        BlockPos abs = h.absolutePos(pos);
        h.assertTrue(io.github.neworangecatfish.btcf.heat.MortarApplication.apply(h.getLevel(), abs), "mortar applies to loose brick stairs");
        var now = h.getBlockState(pos);
        h.assertTrue(now.is(net.minecraft.world.level.block.Blocks.BRICK_STAIRS)
                && now.getValue(net.minecraft.world.level.block.StairBlock.FACING) == net.minecraft.core.Direction.EAST
                && now.getValue(net.minecraft.world.level.block.StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.TOP,
                "became brick stairs with facing and half kept (got " + now + ")");
        h.assertTrue(!io.github.neworangecatfish.btcf.heat.MortarApplication.apply(h.getLevel(), abs), "a mortared block takes no more mortar");
        // loose oven goes through the same entry point
        h.setBlock(pos, HeatRegistry.LOOSE_OVEN.get());
        h.assertTrue(io.github.neworangecatfish.btcf.heat.MortarApplication.apply(h.getLevel(), abs), "mortar applies to the loose oven");
        h.assertBlockPresent(HeatRegistry.OVEN.get(), pos);
        h.assertTrue(io.github.neworangecatfish.btcf.heat.MortarApplication.map().size() >= 20, "most loose blocks have a mortared partner (" + io.github.neworangecatfish.btcf.heat.MortarApplication.map().size() + ")");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void ovenFuelReserveDoesNotBurnUntilLit(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, HeatRegistry.OVEN.get());
        OvenBlockEntity be = (OvenBlockEntity) h.getBlockEntity(pos);
        be.setItem(OvenBlockEntity.FUEL, new ItemStack(Items.COAL, 4));
        be.tickOnce(h.getLevel(), h.absolutePos(pos));
        h.assertTrue(be.fuel() == HeatMath.ovenBurnTime(1600), "one coal stored as 6400 ticks (got " + be.fuel() + ")");
        h.assertTrue(be.getItem(OvenBlockEntity.FUEL).getCount() == 3, "3 coal left in the slot");
        for (int i = 0; i < 100; i++) be.tickOnce(h.getLevel(), h.absolutePos(pos));
        h.assertTrue(be.fuel() == 6400 && !be.lit(), "reserve is untouched until the oven is lit by hand");
        be.ignite();
        be.tickOnce(h.getLevel(), h.absolutePos(pos));
        h.assertTrue(be.fuel() == 6399, "burning after lighting");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void furnaceFuelBurnsAsRaw(GameTestHelper h) {
        h.assertTrue(ForgeHooks.getBurnTime(new ItemStack(Items.COAL), RecipeType.SMELTING) == 1600, "coal burns 1600 in a furnace (BTW 3200, halved with the cook times)");
        h.assertTrue(ForgeHooks.getBurnTime(new ItemStack(Items.COAL), null) == 1600, "raw value stays 1600");
        h.succeed();
    }

    // ---------------------------------------------------------------- soulforge
    @GameTest(template = "arena")
    public static void soulforgeGridCraftsShapedRecipe(GameTestHelper h) {
        Ingredient iron = Ingredient.of(Items.IRON_INGOT);
        HeatRecipes.SOULFORGE.add(new GridRecipe(2, 2, List.of(iron, iron, iron, Ingredient.EMPTY), new ItemStack(Items.ANVIL)));
        Player player = h.makeMockPlayer();
        SoulforgeMenu menu = new SoulforgeMenu(1, player.getInventory(), ContainerLevelAccess.NULL);
        menu.grid().setItem(5, new ItemStack(Items.IRON_INGOT));
        menu.grid().setItem(6, new ItemStack(Items.IRON_INGOT));
        menu.grid().setItem(9, new ItemStack(Items.IRON_INGOT));
        h.assertTrue(menu.resultContainer().getItem(0).is(Items.ANVIL), "L shape of 3 ingots anywhere in the 4x4 grid gives the result");
        menu.grid().setItem(10, new ItemStack(Items.IRON_INGOT));
        h.assertTrue(menu.resultContainer().getItem(0).isEmpty(), "an extra item breaks the pattern");
        h.succeed();
    }

    // ---------------------------------------------------------------- power network
    @GameTest(template = "arena")
    public static void bellowsAndVesselAcceptPowerSides(GameTestHelper h) {
        BlockState bellows = HeatRegistry.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, net.minecraft.core.Direction.SOUTH);
        var b = (io.github.neworangecatfish.btcf.power.MechanicalConsumer) bellows.getBlock();
        h.assertTrue(b.acceptsAxleFrom(bellows, net.minecraft.core.Direction.NORTH), "bellows takes an axle behind it");
        h.assertTrue(b.acceptsAxleFrom(bellows, net.minecraft.core.Direction.DOWN), "bellows takes an axle below");
        h.assertFalse(b.acceptsAxleFrom(bellows, net.minecraft.core.Direction.SOUTH), "not through its own front");
        h.assertFalse(b.acceptsAxleFrom(bellows, net.minecraft.core.Direction.UP), "not from the top");
        BlockState v = HeatRegistry.CAULDRON.get().defaultBlockState();
        var vb = (io.github.neworangecatfish.btcf.power.MechanicalConsumer) v.getBlock();
        h.assertTrue(vb.acceptsAxleFrom(v, net.minecraft.core.Direction.EAST), "vessel takes horizontal axles");
        h.assertFalse(vb.acceptsAxleFrom(v, net.minecraft.core.Direction.UP), "vessel does not take vertical axles");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void poweredVesselTipsItemsOut(GameTestHelper h) {
        BlockPos vessel = new BlockPos(3, 3, 3);
        h.setBlock(vessel, HeatRegistry.CAULDRON.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.EAST));
        CauldronBlockEntity be = (CauldronBlockEntity) h.getBlockEntity(vessel);
        be.setItem(0, new ItemStack(Items.COBBLESTONE, 20));
        MechPower.force(h.getLevel(), h.absolutePos(vessel), true);
        tickVessel(h, vessel, 1);
        MechPower.force(h.getLevel(), h.absolutePos(vessel), null);
        h.assertTrue(be.getItem(0).getCount() == 12, "powered vessel spills 8 items per tick (left " + be.getItem(0).getCount() + ")");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void cauldronRunsDatapackRecipe(GameTestHelper h) {
        // data/btcf/recipes/cauldron/0089_yellow_terracotta.json (from the recipe-type port): dye + 8 terracotta
        BlockPos vessel = new BlockPos(3, 3, 3);
        h.setBlock(vessel, HeatRegistry.CAULDRON.get());
        plainFire(h, 3, 3);
        CauldronBlockEntity be = (CauldronBlockEntity) h.getBlockEntity(vessel);
        be.setItem(0, new ItemStack(Items.YELLOW_DYE, 1));
        be.setItem(1, new ItemStack(Items.TERRACOTTA, 8));
        tickVessel(h, vessel, HeatMath.vesselCookTicks(5));
        boolean made = false;
        for (int i = VesselBlockEntity.OUTPUT_FIRST; i < VesselBlockEntity.SLOTS; i++) {
            if (be.getItem(i).is(Items.YELLOW_TERRACOTTA) && be.getItem(i).getCount() == 8) made = true;
        }
        h.assertTrue(made, "the datapack cauldron recipe made 8 yellow terracotta");
        h.assertTrue(countOf(be, Items.YELLOW_DYE) == 0 && countOf(be, Items.TERRACOTTA) == 0, "inputs consumed");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void vesselOverflowIsThrownOutAbove(GameTestHelper h) {
        HeatRecipes.CAULDRON.add(new VesselRecipe(List.of(new VesselRecipe.Input(Ingredient.of(Items.FLINT), 1)), List.of(new ItemStack(Items.STICK))));
        BlockPos vessel = new BlockPos(3, 3, 3);
        h.setBlock(vessel, HeatRegistry.CAULDRON.get());
        plainFire(h, 3, 3);
        CauldronBlockEntity be = (CauldronBlockEntity) h.getBlockEntity(vessel);
        h.assertTrue(be.getContainerSize() == 9, "a vessel has the 9 slots of the 3x3 screen");
        be.setItem(0, new ItemStack(Items.FLINT, 2));
        for (int i = 1; i < 9; i++) be.setItem(i, new ItemStack(Items.WOODEN_SWORD));
        tickVessel(h, vessel, HeatMath.vesselCookTicks(5));
        h.assertTrue(be.getItem(0).getCount() == 1, "one flint used");
        var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(vessel).above()).inflate(1));
        h.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(Items.STICK)), "no room: the stick is thrown out above the vessel");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void vanillaFurnaceRecipesTake400Ticks(GameTestHelper h) {
        var rm = h.getLevel().getRecipeManager();
        var beef = rm.getRecipeFor(RecipeType.SMELTING, new net.minecraft.world.SimpleContainer(new ItemStack(Items.BEEF)), h.getLevel());
        h.assertTrue(beef.isPresent() && beef.get().getCookingTime() == 200, "beef smelts in 200 ticks (200 << 0, BTW 400)");
        long wrong = rm.getAllRecipesFor(RecipeType.SMELTING).stream()
                .filter(r -> r.getId().getNamespace().equals("minecraft") && r.getCookingTime() < 200).count();
        h.assertTrue(wrong == 0, wrong + " vanilla smelting recipes are below the 200 tick base");
        // BTW per-recipe shift: this mod's own recipes carry 200 << shift (BTW 400, halved) (2 for unfired bricks, 3 for ore chunks)
        var brick = rm.getAllRecipesFor(RecipeType.SMELTING).stream()
                .filter(r -> r.getId().getNamespace().equals("btcf") && r.getResultItem(h.getLevel().registryAccess()).is(Items.BRICK)).findFirst();
        h.assertTrue(brick.isPresent() && brick.get().getCookingTime() == (200 << 2), "unfired brick smelts in 200 << 2 = 800");
        var nugget = rm.getAllRecipesFor(RecipeType.SMELTING).stream()
                .filter(r -> r.getId().getNamespace().equals("btcf") && r.getIngredients().get(0).getItems().length > 0
                        && net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(r.getIngredients().get(0).getItems()[0].getItem()).getPath().equals("iron_ore_chunk")).findFirst();
        h.assertTrue(nugget.isPresent() && nugget.get().getCookingTime() == (200 << 3), "ore chunk smelts in 200 << 3 = 1600");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void soulforgeKeepsMouldMask(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, HeatRegistry.SOULFORGE.get());
        var be = (io.github.neworangecatfish.btcf.heat.entity.SoulforgeBlockEntity) h.getBlockEntity(pos);
        be.setMould(0);
        be.setMould(15);
        h.assertTrue(be.mouldMask() == (1 | (1 << 15)) && be.hasMould(15) && !be.hasMould(7), "one bit per grid cell");
        net.minecraft.nbt.CompoundTag tag = be.saveWithoutMetadata();
        be.clearMoulds();
        be.load(tag);
        h.assertTrue(be.mouldMask() == (1 | (1 << 15)), "mask survives save and load");
        be.ejectMoulds(h.getLevel(), h.absolutePos(pos));
        h.assertTrue(be.mouldMask() == 0, "ejecting clears the mask");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void campfireRefusesLogsAndHalfMadeWickerAsFuel(GameTestHelper h) {
        h.assertTrue(!io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity.canBeFedDirectly(new ItemStack(Items.OAK_LOG)), "logs are no campfire fuel");
        h.assertTrue(!io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity.canBeFedDirectly(new ItemStack(Items.JUNGLE_LOG)), "jungle log either");
        h.assertTrue(io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity.canBeFedDirectly(new ItemStack(Items.OAK_PLANKS)), "planks are");
        h.assertTrue(io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity.canBeFedDirectly(new ItemStack(Items.STICK)), "sticks are");
        var wicker = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "wicker_pane"));
        h.assertTrue(!io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity.canBeFedDirectly(new ItemStack(wicker)), "wicker pieces are not");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void ovenFuelSlotRefusesWickerPieces(GameTestHelper h) {
        var player = h.makeMockPlayer();
        var menu = new io.github.neworangecatfish.btcf.heat.menu.OvenMenu(0, player.getInventory(),
                new net.minecraft.world.SimpleContainer(3), new net.minecraft.world.inventory.SimpleContainerData(4));
        var wicker = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "wicker_pane"));
        h.assertTrue(!menu.getSlot(1).mayPlace(new ItemStack(wicker)), "no wicker piece in the fuel slot");
        h.assertTrue(menu.getSlot(1).mayPlace(new ItemStack(Items.COAL)), "coal goes in");
        h.assertTrue(menu.getSlot(0).mayPlace(new ItemStack(wicker)), "the input slot is not restricted");
        h.succeed();
    }
}
