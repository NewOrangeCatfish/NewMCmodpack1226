package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconKind;
import io.github.neworangecatfish.btcf.nightmare.KnittingNeedlesItem;
import io.github.neworangecatfish.btcf.nightmare.NightmareBlocks;
import io.github.neworangecatfish.btcf.nightmare.NightmareDamage;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Nightmare items, blocks and rules added in the "finish items, world and M.E.A." pass: Iron Knitting Needles, Road, Asphalt, the
 * Asphalt layer, the Blood Ingot and Refined Diamond blocks as beacon bases, hunger drain by damage source, the armour ignoring saw.
 * Every test has its own batch (the default batch is crowded and new tests shift its timing).
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareItemsMeaGameTests {
    private static TransientCraftingContainer grid(ItemStack... stacks) {
        var g = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override
            public ItemStack quickMoveStack(Player p, int i) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player p) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < stacks.length; i++) {
            g.setItem(i, stacks[i]);
        }
        return g;
    }

    /**
     * The Nightmare recipe for the grid. These recipes exist only while Nightmare is on (NightmareRecipeSwap), so they are looked up
     * in the set the server would use then, without switching the server's recipes for every other running test.
     */
    private static java.util.Optional<net.minecraft.world.item.crafting.CraftingRecipe> nightmare(GameTestHelper h, TransientCraftingContainer g) {
        return io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap.visibleRecipes(true).stream()
                .filter(r -> r.getType() == RecipeType.CRAFTING && r.getId().getPath().startsWith("nightmare_"))
                .map(r -> (net.minecraft.world.item.crafting.CraftingRecipe) r)
                .filter(r -> r.matches(g, h.getLevel()))
                .findFirst();
    }

    @GameTest(template = "empty", batch = "nmNeedlesCraft")
    public static void needlesLoseOneUseAndBreakOnTheLast(GameTestHelper h) {
        ItemStack needles = new ItemStack(NightmareItems.KNITTING_NEEDLES.get());
        h.assertTrue(needles.getMaxDamage() == KnittingNeedlesItem.USES && needles.getMaxStackSize() == 1, "64 uses, stack of one");
        ItemStack web = new ItemStack(io.github.neworangecatfish.btcf.registry.BtcfItems.get("tangled_web"));
        var g = grid(needles, web);
        var recipe = nightmare(h, g);
        h.assertTrue(recipe.isPresent(), "needles + tangled web has a recipe");
        h.assertTrue(recipe.get().assemble(g, h.getLevel().registryAccess()).is(Items.STRING), "it gives string");
        var left = recipe.get().getRemainingItems(g);
        h.assertTrue(left.get(0).is(NightmareItems.KNITTING_NEEDLES.get()) && left.get(0).getDamageValue() == 1, "needles come back with 1 damage, got " + left.get(0));
        h.assertTrue(left.get(1).isEmpty(), "the web is used up");
        ItemStack worn = new ItemStack(NightmareItems.KNITTING_NEEDLES.get());
        worn.setDamageValue(KnittingNeedlesItem.USES - 1);
        h.assertTrue(worn.getItem().getCraftingRemainingItem(worn).isEmpty(), "the last use breaks them");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmNeedlesWool")
    public static void needlesKnitWoolAndWeaveWicker(GameTestHelper h) {
        ItemStack needles = new ItemStack(NightmareItems.KNITTING_NEEDLES.get());
        ItemStack piece = new ItemStack(io.github.neworangecatfish.btcf.registry.BtcfItems.get("red_wool_piece"), 1);
        var g = grid(needles, piece, piece.copy());
        var r = nightmare(h, g);
        h.assertTrue(r.isPresent() && r.get().assemble(g, h.getLevel().registryAccess()).is(io.github.neworangecatfish.btcf.registry.BtcfItems.get("red_knit_wool")), "needles + 2 red wool pieces = red knit wool");
        var cane = new ItemStack(Items.SUGAR_CANE);
        var g2 = grid(needles, cane, cane.copy(), cane.copy(), cane.copy());
        var r2 = nightmare(h, g2);
        h.assertTrue(r2.isPresent() && r2.get().assemble(g2, h.getLevel().registryAccess()).is(io.github.neworangecatfish.btcf.registry.BtcfItems.get("legacy_wicker_pane")), "needles + 4 sugar cane = wicker pane");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmRoadRecipes")
    public static void roadAsphaltAndLayerRecipesWork(GameTestHelper h) {
        var gravel = new ItemStack(Items.GRAVEL);
        var loose = new ItemStack(io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("loose_cobblestone"));
        var g = grid(gravel, loose, ItemStack.EMPTY, loose.copy(), gravel.copy());
        var r = nightmare(h, g);
        ItemStack out = r.map(x -> x.assemble(g, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        h.assertTrue(out.is(NightmareBlocks.ROAD_ITEM.get()) && out.getCount() == 2, "gravel and loose cobblestone make 2 road, got " + out);
        var road = new ItemStack(NightmareBlocks.ROAD_ITEM.get());
        var urn = new ItemStack(io.github.neworangecatfish.btcf.registry.BtcfItems.get("soul_urn"));
        var g2 = grid(road, road.copy(), road.copy(), road.copy(), urn, road.copy(), road.copy(), road.copy(), road.copy());
        ItemStack out2 = nightmare(h, g2).map(x -> x.assemble(g2, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        h.assertTrue(out2.is(NightmareBlocks.ASPHALT_ITEM.get()) && out2.getCount() == 8, "8 road round a soul urn make 8 asphalt, got " + out2);
        var asphalt = new ItemStack(NightmareBlocks.ASPHALT_ITEM.get());
        var g3 = grid(asphalt, asphalt.copy(), asphalt.copy());
        ItemStack out3 = nightmare(h, g3).map(x -> x.assemble(g3, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        h.assertTrue(out3.is(NightmareBlocks.ASPHALT_LAYER_ITEM.get()) && out3.getCount() == 6, "3 asphalt make 6 layers, got " + out3);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmRoadFalls")
    public static void roadFallsLikeGravelAndWalksFaster(GameTestHelper h) {
        h.assertTrue(NightmareBlocks.ROAD.get().getSpeedFactor() == 1.5F, "road speed 1.5");
        h.assertTrue(NightmareBlocks.ASPHALT.get().getSpeedFactor() == 1.85F, "asphalt speed 1.85");
        h.assertTrue(NightmareBlocks.ASPHALT_LAYER.get().getSpeedFactor() == 1.85F, "layer speed 1.85");
        BlockPos high = new BlockPos(2, 5, 2);
        h.setBlock(high, NightmareBlocks.ROAD.get().defaultBlockState());
        h.runAfterDelay(30, () -> {
            h.assertTrue(h.getBlockState(high).isAir(), "the road block left its spot");
            h.assertTrue(h.getBlockState(new BlockPos(2, 1, 2)).is(NightmareBlocks.ROAD.get())
                    || h.getBlockState(new BlockPos(2, 2, 2)).is(NightmareBlocks.ROAD.get()) || h.getBlockState(new BlockPos(2, 0, 2)).is(NightmareBlocks.ROAD.get()),
                    "it landed below");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "nmLayerNeedsSupport")
    public static void asphaltLayerBreaksWithoutSupport(GameTestHelper h) {
        BlockPos base = new BlockPos(2, 3, 2);
        BlockPos layer = base.above();
        h.setBlock(base, Blocks.STONE.defaultBlockState());
        h.setBlock(layer, NightmareBlocks.ASPHALT_LAYER.get().defaultBlockState());
        h.assertTrue(h.getBlockState(layer).is(NightmareBlocks.ASPHALT_LAYER.get()), "the layer stands on stone");
        h.setBlock(base, Blocks.AIR.defaultBlockState());
        h.runAfterDelay(3, () -> {
            h.assertTrue(h.getBlockState(layer).isAir(), "the layer goes when the block under it goes");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "nmBeaconBases")
    public static void bloodAndDiamondBlocksAreBeaconBases(GameTestHelper h) {
        h.assertTrue(NightmareBlocks.BLOOD_INGOT_BLOCK.get().defaultBlockState().is(BeaconKind.STRENGTH.baseTag), "blood ingot block = strength beacon");
        h.assertTrue(NightmareBlocks.REFINED_DIAMOND_BLOCK.get().defaultBlockState().is(BeaconKind.SPEED.baseTag), "refined diamond block = speed beacon");
        var ingot = new ItemStack(NightmareItems.BLOOD_INGOT.get());
        var g = grid(ingot, ingot.copy(), ingot.copy(), ingot.copy(), ingot.copy(), ingot.copy(), ingot.copy(), ingot.copy(), ingot.copy());
        ItemStack out = nightmare(h, g).map(x -> x.assemble(g, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
        h.assertTrue(out.is(NightmareBlocks.BLOOD_INGOT_BLOCK_ITEM.get()), "9 blood ingots make the block, got " + out);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmHungerDrain")
    public static void damageSourcesDrainTheHungerBarAsInTheSource(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        p.getAbilities().invulnerable = false;
        var src = h.getLevel().damageSources();
        p.getFoodData().setExhaustion(0f);
        NightmareDamage.applyDrain(p, src.fall());
        h.assertTrue(Math.abs(p.getFoodData().getExhaustionLevel() - 0.1F) < 1e-4, "fall drains 0.1, got " + p.getFoodData().getExhaustionLevel());
        p.getFoodData().setExhaustion(0f);
        NightmareDamage.applyDrain(p, src.generic());
        h.assertTrue(Math.abs(p.getFoodData().getExhaustionLevel() - 0.2F) < 1e-4, "generic drains 0.2, got " + p.getFoodData().getExhaustionLevel());
        p.getFoodData().setExhaustion(0f);
        NightmareDamage.applyDrain(p, src.onFire());
        h.assertTrue(Math.abs(p.getFoodData().getExhaustionLevel() - 0.02F) < 1e-4, "fire drains 0.02, got " + p.getFoodData().getExhaustionLevel());
        p.getFoodData().setExhaustion(0f);
        NightmareDamage.applyDrain(p, io.github.neworangecatfish.btcf.player.PlayerRules.gloomSource(h.getLevel()));
        h.assertTrue(Math.abs(p.getFoodData().getExhaustionLevel() - 0.3F) < 1e-4, "gloom drains 0.3, got " + p.getFoodData().getExhaustionLevel());
        p.getFoodData().setExhaustion(0f);
        DamageSource saw = NightmareDamage.sawSource(h.getLevel(), io.github.neworangecatfish.btcf.machine.MachineTags.SAW_DAMAGE);
        NightmareDamage.applyDrain(p, saw);
        float total = p.getFoodData().getExhaustionLevel() + saw.getFoodExhaustion() * 3f; // the game charges the type's 0.1, BTW tops it up to 0.3
        h.assertTrue(Math.abs(total - 0.5F) < 1e-4, "saw drains 0.5 in all, got " + total);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmSawArmour")
    public static void sawIgnoresArmourOnlyWhileNightmareIsOn(GameTestHelper h) {
        NightmareState.forceEnabled(true);
        try {
            DamageSource on = NightmareDamage.sawSource(h.getLevel(), io.github.neworangecatfish.btcf.machine.MachineTags.SAW_DAMAGE);
            h.assertTrue(on.is(DamageTypeTags.BYPASSES_ARMOR), "Nightmare saw ignores armour");
            DamageSource chop = NightmareDamage.sawSource(h.getLevel(), io.github.neworangecatfish.btcf.machine.MachineTags.CHOPPING_BLOCK_DAMAGE);
            h.assertTrue(!chop.is(DamageTypeTags.BYPASSES_ARMOR), "the chopping block source is left alone");
        } finally {
            NightmareState.forceEnabled(null);
        }
        NightmareState.forceEnabled(false);
        try {
            DamageSource off = NightmareDamage.sawSource(h.getLevel(), io.github.neworangecatfish.btcf.machine.MachineTags.SAW_DAMAGE);
            h.assertTrue(!off.is(DamageTypeTags.BYPASSES_ARMOR), "plain BTW saw respects armour");
        } finally {
            NightmareState.forceEnabled(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmCementTick")
    public static void cementTicksTwiceAsFastInNightmare(GameTestHelper h) {
        NightmareState.forceEnabled(true);
        try {
            h.assertTrue(io.github.neworangecatfish.btcf.cement.CementBlock.tickRate() == 10, "Nightmare cement ticks every 10");
            NightmareState.forceEnabled(false);
            h.assertTrue(io.github.neworangecatfish.btcf.cement.CementBlock.tickRate() == 20, "BTW cement ticks every 20");
        } finally {
            NightmareState.forceEnabled(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmStackSizes")
    public static void foodAndPotionStacksFollowTheDragon(GameTestHelper h) {
        io.github.neworangecatfish.btcf.nightmare.NightmareEvents.restoreStackSizes(); // a test that forced Nightmare over a server tick may have left them
        int bread = Items.BREAD.getMaxStackSize();
        int golden = Items.GOLDEN_APPLE.getMaxStackSize();
        int potion = Items.POTION.getMaxStackSize();
        try {
            io.github.neworangecatfish.btcf.nightmare.NightmareEvents.applyStackSizes(false);
            h.assertTrue(Items.BREAD.getMaxStackSize() == 16 && Items.POTION.getMaxStackSize() == 8, "before the Dragon: food 16, potions 8");
            io.github.neworangecatfish.btcf.nightmare.NightmareEvents.applyStackSizes(true);
            h.assertTrue(Items.BREAD.getMaxStackSize() == 32 && Items.POTION.getMaxStackSize() == 16, "after the Dragon: food 32, potions 16");
            h.assertTrue(Items.GOLDEN_APPLE.getMaxStackSize() == golden, "golden apples keep their own rule");
            h.assertTrue(Items.COBBLESTONE.getMaxStackSize() == 64, "blocks are untouched");
        } finally {
            io.github.neworangecatfish.btcf.nightmare.NightmareEvents.restoreStackSizes();
        }
        h.assertTrue(Items.BREAD.getMaxStackSize() == bread && Items.POTION.getMaxStackSize() == potion, "sizes are restored");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmPerfectFood")
    public static void perfectStartBeginsWithSixShanks(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        NightmareState.forceQol(true, false, null);
        try {
            h.assertTrue(io.github.neworangecatfish.btcf.nightmare.NightmareEvents.giveStartKit(p), "the kit is given once");
        } finally {
            NightmareState.forceQol(null, null, null);
        }
        h.assertTrue(p.getFoodData().getFoodLevel() == 12, "food level 12, got " + p.getFoodData().getFoodLevel());
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmBrownCap")
    public static void brownMushroomCapsDropNothingBeforeHardmode(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 3, 2);
        h.setBlock(pos, Blocks.BROWN_MUSHROOM_BLOCK);
        var level = h.getLevel();
        var player = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level);
        var stageBefore = NightmareState.stage();
        boolean blood = NightmareState.bloodMoon();
        boolean eclipse = NightmareState.eclipse();
        boolean hell = NightmareState.hell();
        NightmareState.forceEnabled(true);
        try {
            NightmareState.force(io.github.neworangecatfish.btcf.core.nightmare.NightmareStage.HARDMODE, false, false);
            var later = new net.minecraftforge.event.level.BlockEvent.BreakEvent(level, h.absolutePos(pos), level.getBlockState(h.absolutePos(pos)), player);
            io.github.neworangecatfish.btcf.nightmare.NightmareEvents.brownCapBroken(later);
            h.assertTrue(!later.isCanceled(), "in the hardmode the cap breaks as usual");
            NightmareState.force(io.github.neworangecatfish.btcf.core.nightmare.NightmareStage.PRE_HARDMODE, false, false);
            var early = new net.minecraftforge.event.level.BlockEvent.BreakEvent(level, h.absolutePos(pos), level.getBlockState(h.absolutePos(pos)), player);
            io.github.neworangecatfish.btcf.nightmare.NightmareEvents.brownCapBroken(early);
            h.assertTrue(early.isCanceled(), "before the hardmode the vanilla break is replaced");
        } finally {
            NightmareState.force(stageBefore, blood, eclipse);
            NightmareState.forceHell(hell);
            NightmareState.forceEnabled(null);
        }
        h.assertBlockPresent(Blocks.AIR, pos);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "meaBones")
    public static void meaSkeletonsDropFewerBones(GameTestHelper h) {
        var sk = net.minecraft.world.entity.EntityType.SKELETON.create(h.getLevel());
        h.assertTrue(sk != null, "skeleton");
        io.github.neworangecatfish.btcf.mea.MeaState.forceEnabled(true);
        try {
            for (int i = 0; i < 40; i++) {
                java.util.List<net.minecraft.world.entity.item.ItemEntity> drops = new java.util.ArrayList<>();
                drops.add(new net.minecraft.world.entity.item.ItemEntity(h.getLevel(), 0, 0, 0, new ItemStack(Items.BONE, 2)));
                drops.add(new net.minecraft.world.entity.item.ItemEntity(h.getLevel(), 0, 0, 0, new ItemStack(Items.ARROW, 2)));
                var e = new net.minecraftforge.event.entity.living.LivingDropsEvent(sk, h.getLevel().damageSources().generic(), drops, 0, true);
                io.github.neworangecatfish.btcf.mea.MeaEvents.fewerBones(e);
                int bones = e.getDrops().stream().filter(d -> d.getItem().is(Items.BONE)).mapToInt(d -> d.getItem().getCount()).sum();
                h.assertTrue(bones <= 1, "without Looting 0 or 1 bone, got " + bones);
                h.assertTrue(e.getDrops().stream().anyMatch(d -> d.getItem().is(Items.ARROW)), "arrows stay");
            }
        } finally {
            io.github.neworangecatfish.btcf.mea.MeaState.forceEnabled(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmModeMask")
    public static void theHudModeMaskFollowsTheConfig(GameTestHelper h) {
        io.github.neworangecatfish.btcf.mea.MeaState.forceEnabled(false);
        NightmareState.forceEnabled(true);
        NightmareState.forceChallenges2(false, true);
        try {
            int on = io.github.neworangecatfish.btcf.nightmare.NightmareToggles.modeMask();
            h.assertTrue((on & io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.NO_HIT) != 0, "NoHit is in the mask");
            h.assertTrue((on & io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.MEA) == 0, "no M.E.A. bit while M.E.A. is off");
            NightmareState.forceEnabled(false);
            io.github.neworangecatfish.btcf.mea.MeaState.forceEnabled(true);
            int mea = io.github.neworangecatfish.btcf.nightmare.NightmareToggles.modeMask();
            h.assertTrue(mea == io.github.neworangecatfish.btcf.core.nightmare.ModeFlags.MEA, "only the M.E.A. bit with Nightmare off, got " + mea);
        } finally {
            NightmareState.forceChallenges2(null, null);
            NightmareState.forceEnabled(null);
            io.github.neworangecatfish.btcf.mea.MeaState.forceEnabled(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "meaSunZombie")
    public static void meaBurnedZombieGetsUpAsASkeleton(GameTestHelper h) {
        var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(h.getLevel());
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        zombie.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        h.getLevel().addFreshEntity(zombie);
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SHOVEL));
        io.github.neworangecatfish.btcf.mea.MeaState.forceEnabled(true);
        NightmareState.forceEnabled(false);
        try {
            var e = new net.minecraftforge.event.entity.living.LivingHurtEvent(zombie, h.getLevel().damageSources().onFire(), 100.0F);
            var before = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Skeleton.class, zombie.getBoundingBox().inflate(1.0));
            io.github.neworangecatfish.btcf.mea.MeaEvents.onZombieBurnsUp(e);
            h.assertTrue(e.isCanceled() && zombie.isRemoved(), "the zombie is replaced");
            var after = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Skeleton.class, zombie.getBoundingBox().inflate(1.0));
            after.removeAll(before);
            h.assertTrue(after.size() == 1, "one skeleton gets up, got " + after.size());
            var sk = after.get(0);
            h.assertTrue(sk.getMainHandItem().is(Items.IRON_SHOVEL), "it holds the zombie's shovel");
            h.assertTrue(sk.getHealth() == (float) Math.ceil(sk.getMaxHealth() / 2.0F), "half health, got " + sk.getHealth() + " of " + sk.getMaxHealth());
            sk.discard();
        } finally {
            NightmareState.forceEnabled(null);
            io.github.neworangecatfish.btcf.mea.MeaState.forceEnabled(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "meaRangedMobs")
    public static void meaSkeletonsAndWitchesWalkFasterAndHuntVillagers(GameTestHelper h) {
        var sk = net.minecraft.world.entity.EntityType.SKELETON.create(h.getLevel());
        var witch = net.minecraft.world.entity.EntityType.WITCH.create(h.getLevel());
        for (net.minecraft.world.entity.Mob mob : new net.minecraft.world.entity.Mob[] {sk, witch}) {
            io.github.neworangecatfish.btcf.mea.MeaMobs.apply(mob, 0);
            io.github.neworangecatfish.btcf.mea.MeaMobs.behaviours(mob);
            double speed = mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getBaseValue();
            h.assertTrue(speed == 0.375, "walks at 0.375, got " + speed);
            h.assertTrue(mob.targetSelector.getAvailableGoals().stream()
                    .anyMatch(g -> g.getGoal() instanceof io.github.neworangecatfish.btcf.mea.MeaMobs.HuntVillagers), "hunts villagers");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmHopperXp")
    public static void nightmareHoppersHoldAndPassMoreExperience(GameTestHelper h) {
        NightmareState.forceEnabled(true);
        try {
            h.assertTrue(io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity.xpCapacity() == 1000, "Nightmare hopper holds 1000");
            h.assertTrue(io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity.xpDropDelay() == 2, "and passes it every 2 ticks");
            NightmareState.forceEnabled(false);
            h.assertTrue(io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity.xpCapacity() == 100, "BTW hopper holds 100");
            h.assertTrue(io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity.xpDropDelay() == 10, "every 10 ticks");
        } finally {
            NightmareState.forceEnabled(null);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nmDiamondLure")
    public static void villagersHaveTheDiamondLure(GameTestHelper h) {
        var villager = io.github.neworangecatfish.btcf.villager.BtcfVillagers.VILLAGER.get().create(h.getLevel());
        h.assertTrue(villager != null && villager.goalSelector.getAvailableGoals().stream()
                .anyMatch(g -> g.getGoal() instanceof io.github.neworangecatfish.btcf.villager.BtcfVillager.DiamondLure), "the lure goal is there");
        h.succeed();
    }
}
