package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW changes to vanilla items: tool and armor material numbers (mixins on Tiers and ArmorMaterials). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class VanillaChangesGameTests {
    @GameTest(template = "empty")
    public static void vanillaToolsUseBtwDurabilityAndSpeed(GameTestHelper h) {
        h.assertTrue(new ItemStack(Items.WOODEN_PICKAXE).getMaxDamage() == 10, "wood pickaxe has 10 uses");
        h.assertTrue(new ItemStack(Items.STONE_AXE).getMaxDamage() == 50, "stone axe has 50 uses");
        h.assertTrue(new ItemStack(Items.IRON_SHOVEL).getMaxDamage() == 500, "iron shovel has 500 uses");
        h.assertTrue(new ItemStack(Items.DIAMOND_SWORD).getMaxDamage() == 1561, "diamond sword keeps 1561 uses");
        h.assertTrue(new ItemStack(Items.GOLDEN_HOE).getMaxDamage() == 32, "gold hoe keeps 32 uses");
        h.assertTrue(Math.abs(net.minecraft.world.item.Tiers.WOOD.getSpeed() - 1.01F) < 0.001F, "wood tier speed 1.01");
        h.assertTrue(Math.abs(net.minecraft.world.item.Tiers.IRON.getSpeed() - 6.0F) < 0.001F, "iron tier speed 6");
        h.assertTrue(net.minecraft.world.item.Tiers.WOOD.getEnchantmentValue() == 0, "wood tools cannot be enchanted");
        h.assertTrue(net.minecraft.world.item.Tiers.DIAMOND.getEnchantmentValue() == 14, "diamond tier enchantability 14");
        h.assertTrue(net.minecraft.world.item.Tiers.NETHERITE.getUses() == 2031, "netherite stays vanilla");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaArmorUsesBtwDurability(GameTestHelper h) {
        h.assertTrue(new ItemStack(Items.LEATHER_HELMET).getMaxDamage() == 160, "leather armor 16 x 10 (got " + new ItemStack(Items.LEATHER_HELMET).getMaxDamage() + ")");
        h.assertTrue(new ItemStack(Items.IRON_BOOTS).getMaxDamage() == 320, "iron armor 16 x 20");
        h.assertTrue(new ItemStack(Items.IRON_CHESTPLATE).getMaxDamage() == 320, "every slot has the same base durability");
        h.assertTrue(new ItemStack(Items.CHAINMAIL_LEGGINGS).getMaxDamage() == 320, "chain armor 16 x 20");
        h.assertTrue(new ItemStack(Items.GOLDEN_HELMET).getMaxDamage() == 112, "gold armor 16 x 7");
        h.assertTrue(new ItemStack(Items.DIAMOND_CHESTPLATE).getMaxDamage() == 528, "diamond armor 16 x 33");
        h.assertTrue(new ItemStack(Items.NETHERITE_HELMET).getMaxDamage() == 407, "netherite stays vanilla");
        h.assertTrue(Items.IRON_CHESTPLATE instanceof net.minecraft.world.item.ArmorItem a && a.getDefense() == 6, "iron chestplate keeps 6 protection");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaFuelUsesBtwValuesDoubledInFurnaces(GameTestHelper h) {
        var smelting = net.minecraft.world.item.crafting.RecipeType.SMELTING;
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.OAK_PLANKS), smelting) == 400, "oak planks 400 x 1 (BTW doubled it, halved again with the cook times), got " + net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.OAK_PLANKS), smelting) + " raw " + net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.OAK_PLANKS), null));
        var shaft = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "shaft"));
        if (shaft != null && shaft != Items.AIR) h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(shaft), smelting) == 100,
                "btcf shaft 50 x 2 (got " + net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(shaft), smelting) + ")");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.SPRUCE_PLANKS), smelting) == 300, "spruce planks 300 x 1 (BTW doubled it, halved again with the cook times)");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.BIRCH_PLANKS), smelting) == 500, "birch planks 500 x 1 (BTW doubled it, halved again with the cook times)");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.JUNGLE_PLANKS), smelting) == 200, "jungle planks 200 x 1 (BTW doubled it, halved again with the cook times)");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.BLAZE_ROD), smelting) == 12800, "blaze rod 12800 x 1 (BTW doubled it, halved again with the cook times)");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.COAL), smelting) == 1600, "coal stays 1600 x 1 (BTW doubled it, halved again with the cook times)");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.OAK_PLANKS), null) == 400, "raw value (campfire, oven) is not doubled");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.OAK_LOG), smelting) == 1600, "oak log 4 x planks x 1 (BTW doubled it, halved again with the cook times)");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.BIRCH_LOG), smelting) == 2000, "birch log 2000 x 1 (BTW doubled it, halved again with the cook times)");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.BOOKSHELF), smelting) == 200, "bookshelf 200 x 1 (BTW doubled it, halved again with the cook times)");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.STICK), smelting) == 50, "stick 50 x 1 (BTW doubled it, halved again with the cook times)");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.BOW), smelting) == 150, "bow 150 x 1 (BTW doubled it, halved again with the cook times)");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.OAK_SAPLING), smelting) == 25, "sapling 25 x 1 (BTW doubled it, halved again with the cook times)");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.OAK_DOOR), smelting) == 0, "wooden door does not burn in BTW");
        h.assertTrue(net.minecraftforge.common.ForgeHooks.getBurnTime(new ItemStack(Items.WHITE_WOOL), smelting) == 0, "wool block does not burn in BTW");
        h.succeed();
    }

    private static java.util.Map<String, Integer> drops(GameTestHelper h, net.minecraft.world.level.block.Block block, ItemStack tool) {
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1))))
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, tool);
        java.util.Map<String, Integer> out = new java.util.TreeMap<>();
        for (ItemStack st : block.defaultBlockState().getDrops(params)) {
            out.merge(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(st.getItem()).toString(), st.getCount(), Integer::sum);
        }
        return out;
    }

    @GameTest(template = "empty")
    public static void vanillaBlocksNeedBtwToolLevels(GameTestHelper h) {
        var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        h.assertTrue(!new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(stone), "wooden pickaxe is not enough for stone");
        h.assertTrue(!new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(stone), "stone pickaxe is not enough for stone (BTW level 2)");
        h.assertTrue(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(stone), "iron pickaxe harvests stone");
        var planks = net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState();
        h.assertTrue(!new ItemStack(Items.STONE_AXE).isCorrectToolForDrops(planks) && new ItemStack(Items.IRON_AXE).isCorrectToolForDrops(planks), "planks need an iron axe");
        var sandstone = net.minecraft.world.level.block.Blocks.SANDSTONE.defaultBlockState();
        h.assertTrue(!new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(sandstone) && new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(sandstone), "sandstone needs a diamond pickaxe");
        h.assertTrue(new ItemStack(Items.STONE_AXE).isCorrectToolForDrops(net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState()), "logs only need an axe");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaBlocksDropPartsWithTheWrongTool(GameTestHelper h) {
        var iron = new ItemStack(Items.IRON_PICKAXE);
        var wood = new ItemStack(Items.WOODEN_PICKAXE);
        var hand = ItemStack.EMPTY;
        var stone = net.minecraft.world.level.block.Blocks.STONE;
        h.assertTrue(drops(h, stone, iron).equals(java.util.Map.of("btcf:loose_cobblestone", 1)), "stone with an iron pickaxe: " + drops(h, stone, iron));
        h.assertTrue(drops(h, stone, wood).equals(java.util.Map.of("btcf:stone_piece", 5, "btcf:gravel_pile", 3)), "stone with a wooden pickaxe: " + drops(h, stone, wood));
        var planks = net.minecraft.world.level.block.Blocks.OAK_PLANKS;
        h.assertTrue(drops(h, planks, new ItemStack(Items.IRON_AXE)).equals(java.util.Map.of("minecraft:oak_planks", 1)), "planks with an iron axe");
        h.assertTrue(drops(h, planks, hand).equals(java.util.Map.of("btcf:saw_dust", 2)), "planks by hand: " + drops(h, planks, hand));
        var dirt = net.minecraft.world.level.block.Blocks.DIRT;
        h.assertTrue(drops(h, dirt, new ItemStack(Items.IRON_SHOVEL)).equals(java.util.Map.of("btcf:loose_dirt", 1)), "dirt with a shovel: " + drops(h, dirt, new ItemStack(Items.IRON_SHOVEL)));
        h.assertTrue(drops(h, dirt, hand).equals(java.util.Map.of("btcf:dirt_pile", 6)), "dirt by hand: " + drops(h, dirt, hand));
        var log = net.minecraft.world.level.block.Blocks.BIRCH_LOG;
        h.assertTrue(drops(h, log, new ItemStack(Items.STONE_AXE)).equals(java.util.Map.of("minecraft:birch_log", 1)), "log with an axe");
        h.assertTrue(drops(h, log, hand).equals(java.util.Map.of("btcf:saw_dust", 6, "btcf:birch_bark", 1)), "log by hand: " + drops(h, log, hand));
        var chest = net.minecraft.world.level.block.Blocks.CHEST;
        h.assertTrue(drops(h, chest, wood).equals(java.util.Map.of("btcf:saw_dust", 6, "minecraft:stick", 2)), "chest with a pickaxe: " + drops(h, chest, wood));
        var sandstone = net.minecraft.world.level.block.Blocks.SANDSTONE;
        h.assertTrue(drops(h, sandstone, iron).equals(java.util.Map.of("btcf:sand_pile", 16)), "sandstone with an iron pickaxe: " + drops(h, sandstone, iron));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaBlocksUseBtwHardness(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        h.assertTrue(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState().getDestroySpeed(level, pos) == 2.25F, "stone hardness 2.25");
        h.assertTrue(net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState().getDestroySpeed(level, pos) == 1.0F, "planks hardness 1.0");
        h.assertTrue(net.minecraft.world.level.block.Blocks.SPRUCE_LOG.defaultBlockState().getDestroySpeed(level, pos) == 1.25F, "log hardness 1.25");
        h.assertTrue(net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState().getDestroySpeed(level, pos) == 0.5F, "dirt keeps 0.5");
        h.assertTrue(net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK.getExplosionResistance() == 3.0F, "quartz blast resistance 3.0 (got " + net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK.getExplosionResistance() + ")");
        h.assertTrue(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState().getDestroySpeed(level, pos) == 50.0F, "obsidian keeps 50");
        h.succeed();
    }

    // ---- round 5: tools, bows, enchanting ----

    private static net.minecraft.world.item.Item btcf(String name) {
        return net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("btcf", name));
    }

    @GameTest(template = "empty")
    public static void steelToolsBlockAndMattockMinesBoth(GameTestHelper h) {
        var pick = new ItemStack(btcf("steel_pickaxe"));
        var mattock = new ItemStack(btcf("mattock"));
        var battle = new ItemStack(btcf("battleaxe"));
        var dirt = net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState();
        var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        var web = net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState();
        h.assertTrue(pick.getItem() instanceof io.github.neworangecatfish.btcf.item.BlockingTool, "steel pickaxe blocks");
        h.assertTrue(pick.getUseAnimation() == net.minecraft.world.item.UseAnim.BLOCK && pick.getUseDuration() == 72000, "block animation and 72000 ticks");
        h.assertTrue(pick.getDestroySpeed(dirt) <= 1.0F, "pickaxe is slow on dirt");
        h.assertTrue(mattock.getDestroySpeed(dirt) == 12.0F, "mattock digs dirt at steel speed, got " + mattock.getDestroySpeed(dirt));
        h.assertTrue(mattock.getDestroySpeed(stone) == 12.0F, "mattock mines stone at steel speed");
        h.assertTrue(mattock.isCorrectToolForDrops(dirt) && mattock.isCorrectToolForDrops(stone), "mattock harvests both");
        h.assertTrue(!pick.isCorrectToolForDrops(dirt) || dirt.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE), "pickaxe does not count dirt");
        h.assertTrue(battle.getDestroySpeed(web) == 15.0F && battle.isCorrectToolForDrops(web), "battle axe cuts cobwebs at 15");
        h.assertTrue(io.github.neworangecatfish.btcf.item.ToolBlocking.blocked(7.0F) == 4.0F, "7 damage blocked leaves 4");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void blockingHalvesDamageAndCostsDurability(GameTestHelper h) {
        var player = h.makeMockPlayer();
        var sword = new ItemStack(btcf("steel_sword"));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);
        player.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(io.github.neworangecatfish.btcf.item.ToolBlocking.isBlocking(player), "player is blocking");
        var attacker = new net.minecraft.world.entity.animal.Pig(net.minecraft.world.entity.EntityType.PIG, h.getLevel());
        var ev = new net.minecraftforge.event.entity.living.LivingHurtEvent(player, h.getLevel().damageSources().mobAttack(attacker), 7.0F);
        io.github.neworangecatfish.btcf.item.ToolBlocking.onHurt(ev);
        h.assertTrue(ev.getAmount() == 4.0F, "7 becomes (1+7)/2 = 4, got " + ev.getAmount());
        h.assertTrue(sword.getDamageValue() == 1, "1 durability lost");
        var bypass = new net.minecraftforge.event.entity.living.LivingHurtEvent(player, h.getLevel().damageSources().fellOutOfWorld(), 7.0F);
        io.github.neworangecatfish.btcf.item.ToolBlocking.onHurt(bypass);
        h.assertTrue(bypass.getAmount() == 7.0F, "damage that bypasses armor is not blocked");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void diamondShearsAreFasterAndEnchantable(GameTestHelper h) {
        var diamond = new ItemStack(btcf("diamond_shears"));
        var iron = new ItemStack(Items.SHEARS);
        var web = net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState();
        h.assertTrue(Math.abs(diamond.getDestroySpeed(web) - iron.getDestroySpeed(web) * 1.33F) < 0.01F, "diamond shears 1.33x");
        h.assertTrue(diamond.getMaxDamage() == 500, "500 uses");
        h.assertTrue(iron.getEnchantmentValue() == 14, "iron shears enchantability 14, got " + iron.getEnchantmentValue());
        h.assertTrue(diamond.getEnchantmentValue() > 0, "diamond shears enchantable");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void chiselDoesNotHurtMobsOrItself(GameTestHelper h) {
        var chisel = new ItemStack(btcf("iron_chisel"));
        var target = new net.minecraft.world.entity.animal.Pig(net.minecraft.world.entity.EntityType.PIG, h.getLevel());
        var attacker = h.makeMockPlayer();
        boolean r = chisel.getItem().hurtEnemy(chisel, target, attacker);
        h.assertTrue(!r && chisel.getDamageValue() == 0, "chisel hit does nothing");
        h.assertTrue(chisel.getMaxDamage() == 50, "iron chisel 50 uses");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void bowTakesArrowsFromHotbarOnly(GameTestHelper h) {
        var player = h.makeMockPlayer();
        var bow = new ItemStack(Items.BOW);
        player.getInventory().clearContent();
        player.getInventory().setItem(20, new ItemStack(Items.ARROW, 5)); // main inventory, not hotbar
        h.assertTrue(player.getProjectile(bow).isEmpty(), "arrow outside the hotbar is not found");
        player.getInventory().setItem(3, new ItemStack(Items.ARROW, 5));
        h.assertTrue(player.getProjectile(bow).is(Items.ARROW), "hotbar arrow is found");
        var composite = new ItemStack(btcf("composite_bow"));
        var broadhead = new ItemStack(btcf("broadhead_arrow"));
        player.getInventory().clearContent();
        player.getInventory().setItem(0, broadhead);
        h.assertTrue(player.getProjectile(bow).isEmpty(), "broadhead arrows do not fit the plain bow");
        h.assertTrue(player.getProjectile(composite).is(broadhead.getItem()), "broadhead arrows fit the composite bow");
        h.assertTrue(composite.getMaxDamage() == 576, "composite bow 576 uses");
        h.assertTrue(Items.BOW.getEnchantmentValue() == 0 && composite.getItem().getEnchantmentValue() == 0, "bows have enchantability 0");
        h.assertTrue(io.github.neworangecatfish.btcf.item.BowRules.velocityMultiplier((net.minecraft.world.item.BowItem) Items.BOW) == 2.0F
                && io.github.neworangecatfish.btcf.item.BowRules.velocityMultiplier((net.minecraft.world.item.BowItem) composite.getItem()) == 3.0F, "speed multipliers 2 and 3");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void bowShotLeavesAtBtwSpeed(GameTestHelper h) {
        var player = h.makeMockPlayer();
        player.getInventory().clearContent();
        player.setXRot(0.0F);
        player.setYRot(0.0F);
        var bow = new ItemStack(Items.BOW);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bow);
        player.getInventory().setItem(1, new ItemStack(Items.ARROW, 3));
        Items.BOW.releaseUsing(bow, h.getLevel(), player, Items.BOW.getUseDuration(bow) - 20); // 20 ticks: pull strength 1
        var arrows = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.AbstractArrow.class, player.getBoundingBox().inflate(3.0));
        h.assertTrue(arrows.size() == 1, "one arrow flew, got " + arrows.size());
        double speed = arrows.get(0).getDeltaMovement().length();
        h.assertTrue(speed > 1.9 && speed < 2.2, "arrow speed about 2 (pull 1 x 2), got " + speed);
        h.assertTrue(player.getInventory().getItem(1).getCount() == 2, "one arrow used");
        h.assertTrue(bow.getDamageValue() == 1, "bow lost 1 durability");
        arrows.get(0).discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void enchantingTableUsesBtwCubeAndCosts(GameTestHelper h) {
        var level = h.getLevel();
        var table = h.absolutePos(new net.minecraft.core.BlockPos(3, 2, 3));
        level.setBlock(table, net.minecraft.world.level.block.Blocks.ENCHANTING_TABLE.defaultBlockState(), 3);
        var shelfRel = new net.minecraft.core.BlockPos(3, 2, 0); // far corner of the BTW box, offset from the table
        var shelf = table.offset(shelfRel);
        level.setBlock(shelf, net.minecraft.world.level.block.Blocks.BOOKSHELF.defaultBlockState(), 3);
        h.assertTrue(net.minecraft.world.level.block.EnchantmentTableBlock.BOOKSHELF_OFFSETS.contains(shelfRel), "offset list holds (3,2,0)");
        h.assertTrue(net.minecraft.world.level.block.EnchantmentTableBlock.isValidBookShelf(level, table, shelfRel), "shelf with air next to it counts");
        // wall it in on all four sides: no longer valid
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) level.setBlock(shelf.relative(d), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
        h.assertTrue(!net.minecraft.world.level.block.EnchantmentTableBlock.isValidBookShelf(level, table, shelfRel), "shelf with no air next to it does not count");
        var rnd = net.minecraft.util.RandomSource.create(1L);
        var sword = new ItemStack(Items.IRON_SWORD);
        h.assertTrue(net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentCost(rnd, 0, 30, sword) == 1, "option 0 costs 1 level");
        h.assertTrue(net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentCost(rnd, 2, 30, sword) == 15, "option 2 costs 15 with 30 shelves");
        h.assertTrue(net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentCost(rnd, 2, 8, sword) == 4, "option 2 costs shelves / 2");
        h.assertTrue(net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentCost(rnd, 2, 30, new ItemStack(Items.BOW)) == 0, "bows cannot be enchanted at the table");
        h.succeed();
    }

    // ---- round 5b: log chewing ----

    private static net.minecraft.world.entity.player.Player chewPlayer(GameTestHelper h, ItemStack tool) {
        var player = h.makeMockPlayer();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool);
        return player;
    }

    private static boolean breakWith(GameTestHelper h, net.minecraft.core.BlockPos rel, ItemStack tool) {
        var player = chewPlayer(h, tool);
        var pos = h.absolutePos(rel);
        var ev = new net.minecraftforge.event.level.BlockEvent.BreakEvent(h.getLevel(), pos, h.getLevel().getBlockState(pos), player);
        io.github.neworangecatfish.btcf.log.LogChewing.onBreak(ev);
        return ev.isCanceled();
    }

    @GameTest(template = "empty")
    public static void logsHitWithoutAnAxeBecomeChewedLogs(GameTestHelper h) {
        var rel = new net.minecraft.core.BlockPos(1, 1, 1);
        h.setBlock(rel, net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.X));
        h.assertTrue(breakWith(h, rel, ItemStack.EMPTY), "breaking a log by hand is cancelled");
        var s = h.getBlockState(rel);
        h.assertTrue(s.getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("oak_chewed_log"), "it is a chewed oak log now");
        h.assertTrue(s.getValue(io.github.neworangecatfish.btcf.log.ChewedLogBlock.AXIS) == net.minecraft.core.Direction.Axis.X && s.getValue(io.github.neworangecatfish.btcf.log.ChewedLogBlock.DAMAGE) == 0, "axis kept, damage 0");
        var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(rel)).inflate(2));
        h.assertTrue(drops.stream().anyMatch(d -> d.getItem().getItem() == btcf("oak_bark")), "a bark was ejected");
        h.setBlock(new net.minecraft.core.BlockPos(2, 1, 1), net.minecraft.world.level.block.Blocks.BIRCH_LOG);
        h.assertTrue(!breakWith(h, new net.minecraft.core.BlockPos(2, 1, 1), new ItemStack(Items.IRON_AXE)), "an axe fells the log normally");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void chewedLogLosesOneStepPerBreakAndEndsAsSpike(GameTestHelper h) {
        var rel = new net.minecraft.core.BlockPos(1, 1, 1);
        var chewed = io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("spruce_chewed_log");
        h.setBlock(rel, chewed.defaultBlockState());
        h.setBlock(rel.below(), net.minecraft.world.level.block.Blocks.SPRUCE_LOG); // joined below, open above
        for (int step = 1; step <= 3; step++) {
            h.assertTrue(breakWith(h, rel, ItemStack.EMPTY), "chewed log break is converted");
            if (step < 3) {
                h.assertTrue(h.getBlockState(rel).getValue(io.github.neworangecatfish.btcf.log.ChewedLogBlock.DAMAGE) == step, "damage " + step);
            }
        }
        var s = h.getBlockState(rel);
        h.assertTrue(s.getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("spruce_log_spike"), "damage 3 with one open end is a spike, got " + s.getBlock());
        h.assertTrue(s.getValue(io.github.neworangecatfish.btcf.log.LogSpikeBlock.FACING) == net.minecraft.core.Direction.UP, "spike points at the open end");
        h.assertTrue(breakWith(h, rel, ItemStack.EMPTY) && h.getBlockState(rel).isAir(), "the spike breaks into saw dust");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void workStumpFinishesWithAnIronChisel(GameTestHelper h) {
        var rel = new net.minecraft.core.BlockPos(1, 1, 1);
        var stump = io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("work_stump");
        h.setBlock(rel, stump.defaultBlockState().setValue(io.github.neworangecatfish.btcf.log.WorkStumpBlock.FINISHED, false));
        h.assertTrue(breakWith(h, rel, new ItemStack(btcf("iron_chisel"))), "chisel break is converted");
        h.assertTrue(h.getBlockState(rel).getValue(io.github.neworangecatfish.btcf.log.WorkStumpBlock.FINISHED), "iron chisel finishes the work stump");
        h.assertTrue(breakWith(h, rel, ItemStack.EMPTY), "hand break is converted");
        var s = h.getBlockState(rel);
        h.assertTrue(s.getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("oak_chewed_log") && s.getValue(io.github.neworangecatfish.btcf.log.ChewedLogBlock.STUMP), "a finished stump broken by hand is a chewed stump");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void swordsBlockLikeBtwTools(GameTestHelper h) {
        var player = h.makeMockPlayer();
        var sword = new ItemStack(Items.IRON_SWORD);
        h.assertTrue(sword.getUseAnimation() == net.minecraft.world.item.UseAnim.BLOCK, "sword use animation is block");
        h.assertTrue(sword.getUseDuration() == 72000, "sword use time 72000");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, sword);
        sword.use(h.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(player.isUsingItem(), "right click raises the sword");
        var attacker = new net.minecraft.world.entity.animal.Pig(net.minecraft.world.entity.EntityType.PIG, h.getLevel());
        var ev = new net.minecraftforge.event.entity.living.LivingHurtEvent(player, h.getLevel().damageSources().mobAttack(attacker), 7.0F);
        io.github.neworangecatfish.btcf.item.ToolBlocking.onHurt(ev);
        h.assertTrue(ev.getAmount() == 4.0F && sword.getDamageValue() == 1, "sword block: 7 becomes 4 and costs 1 durability");
        h.assertTrue(new ItemStack(Items.IRON_PICKAXE).getUseDuration() == 0, "other items are untouched");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void statusEffectsWeakenBowPull(GameTestHelper h) {
        var player = h.makeMockPlayer();
        var data = io.github.neworangecatfish.btcf.player.BtcfPlayerData.get(player);
        var bow = new ItemStack(Items.BOW);
        var normal = new net.minecraftforge.event.entity.player.ArrowLooseEvent(player, bow, h.getLevel(), 20, true);
        io.github.neworangecatfish.btcf.item.ToolBlocking.onArrowLoose(normal);
        h.assertTrue(normal.getCharge() == 20, "no effect, charge unchanged, got " + normal.getCharge());
        // the starving ladder weakens attacks; find a level whose attack multiplier is below 1
        float m = 1.0F;
        for (var c : io.github.neworangecatfish.btcf.core.status.StatusCategory.values()) {
            for (int lvl = 3; lvl >= 1 && m >= 1.0F; lvl--) {
                java.util.Arrays.fill(data.levels, 0);
                data.levels[c.ordinal()] = lvl;
                m = io.github.neworangecatfish.btcf.core.status.StatusCombiner.combine(data.levels).attack();
            }
            if (m < 1.0F) break;
        }
        h.assertTrue(m < 1.0F, "some status level lowers the attack multiplier");
        var weak = new net.minecraftforge.event.entity.player.ArrowLooseEvent(player, bow, h.getLevel(), 20, true);
        io.github.neworangecatfish.btcf.item.ToolBlocking.onArrowLoose(weak);
        h.assertTrue(weak.getCharge() < 20, "the pull is weaker, got charge " + weak.getCharge());
        java.util.Arrays.fill(data.levels, 0);
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void grownTreesLeaveAStumpAndStumpsAreChewed(GameTestHelper h) {
        var rel = new net.minecraft.core.BlockPos(3, 1, 3);
        var log = net.minecraft.world.level.block.Blocks.BIRCH_LOG.defaultBlockState();
        h.setBlock(rel, log);
        h.setBlock(rel.above(), log);
        io.github.neworangecatfish.btcf.log.LogChewing.stumpBase(h.getLevel(), h.absolutePos(rel));
        var stumpBlock = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "birch_stump"));
        h.assertTrue(h.getBlockState(rel).getBlock() == stumpBlock, "the base log is a stump, got " + h.getBlockState(rel));
        h.assertTrue(h.getBlockState(rel.above()).is(net.minecraft.world.level.block.Blocks.BIRCH_LOG), "only the base changes");
        h.assertTrue(h.getBlockState(rel).is(net.minecraft.tags.BlockTags.LOGS), "a stump is a log for leaves");
        // an axe fells it and drops the log
        var axe = new ItemStack(Items.IRON_AXE);
        h.assertTrue(axe.isCorrectToolForDrops(h.getBlockState(rel)), "an axe harvests a stump");
        // a chisel shapes a work stump and loses 5 durability
        var chisel = new ItemStack(btcf("iron_chisel"));
        h.assertTrue(breakWith(h, rel, chisel), "chisel break is converted");
        h.assertTrue(h.getBlockState(rel).getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("work_stump")
                && !h.getBlockState(rel).getValue(io.github.neworangecatfish.btcf.log.WorkStumpBlock.FINISHED), "an unfinished work stump");
        h.assertTrue(chisel.getDamageValue() == 5, "5 durability lost, got " + chisel.getDamageValue());
        // by hand it is chewed, as a stump of its own wood
        h.setBlock(rel, stumpBlock.defaultBlockState());
        h.assertTrue(breakWith(h, rel, ItemStack.EMPTY), "hand break is converted");
        var s = h.getBlockState(rel);
        h.assertTrue(s.getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("birch_chewed_log") && s.getValue(io.github.neworangecatfish.btcf.log.ChewedLogBlock.STUMP), "a chewed birch stump");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void realTreeGrowthPlacesAStump(GameTestHelper h) {
        var rel = new net.minecraft.core.BlockPos(3, 1, 3);
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) h.setBlock(new net.minecraft.core.BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.DIRT);
        var level = h.getLevel();
        var feature = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE)
                .get(net.minecraft.data.worldgen.features.TreeFeatures.OAK);
        boolean placed = feature.place(level, level.getChunkSource().getGenerator(), level.getRandom(), h.absolutePos(rel));
        h.assertTrue(placed, "the oak grew");
        var stumpBlock = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "oak_stump"));
        h.assertTrue(h.getBlockState(rel).getBlock() == stumpBlock, "the real tree's base is a stump, got " + h.getBlockState(rel));
        h.assertTrue(h.getBlockState(rel.above()).is(net.minecraft.world.level.block.Blocks.OAK_LOG), "the rest of the trunk is plain log");
        h.succeed();
    }

    /** Calls FireBlock.tryCatchFire (private) with chance 1, so the block at pos is always eaten by fire. */
    private static void burn(GameTestHelper h, net.minecraft.core.BlockPos rel) {
        var fire = (net.minecraft.world.level.block.FireBlock) net.minecraft.world.level.block.Blocks.FIRE;
        for (var m : net.minecraft.world.level.block.FireBlock.class.getDeclaredMethods()) {
            var t = m.getParameterTypes();
            if (t.length == 6 && t[0] == net.minecraft.world.level.Level.class && t[1] == net.minecraft.core.BlockPos.class
                    && t[2] == int.class && t[4] == int.class && t[5] == net.minecraft.core.Direction.class && m.getReturnType() == void.class) {
                try {
                    m.setAccessible(true);
                    m.invoke(fire, h.getLevel(), h.absolutePos(rel), 1, h.getLevel().getRandom(), 0, net.minecraft.core.Direction.UP);
                    return;
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        throw new IllegalStateException("FireBlock.tryCatchFire not found");
    }

    @GameTest(template = "empty")
    public static void logsBurnIntoSmoulderingLogsAndStumpsKeepTheirFlag(GameTestHelper h) {
        var smoulder = io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("smoldering_log");
        var plain = new net.minecraft.core.BlockPos(1, 1, 1);
        h.setBlock(plain, net.minecraft.world.level.block.Blocks.SPRUCE_LOG);
        burn(h, plain);
        var s = h.getBlockState(plain);
        h.assertTrue(s.getBlock() == smoulder && !s.getValue(io.github.neworangecatfish.btcf.log.SmolderingLogBlock.STUMP), "a burnt log smoulders, got " + s);
        var stumpPos = new net.minecraft.core.BlockPos(3, 1, 1);
        h.setBlock(stumpPos, net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "oak_stump")));
        burn(h, stumpPos);
        s = h.getBlockState(stumpPos);
        h.assertTrue(s.getBlock() == smoulder && s.getValue(io.github.neworangecatfish.btcf.log.SmolderingLogBlock.STUMP), "a burnt stump log smoulders as a stump, got " + s);
        var chewedStump = new net.minecraft.core.BlockPos(5, 1, 1);
        h.setBlock(chewedStump, io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("jungle_chewed_log").defaultBlockState()
                .setValue(io.github.neworangecatfish.btcf.log.ChewedLogBlock.STUMP, true).setValue(io.github.neworangecatfish.btcf.log.ChewedLogBlock.DAMAGE, 2));
        burn(h, chewedStump);
        s = h.getBlockState(chewedStump);
        h.assertTrue(s.getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("charred_stump")
                && s.getValue(io.github.neworangecatfish.btcf.log.CharredStumpBlock.DAMAGE) == 2, "a burnt chewed stump is charred with the same damage, got " + s);
        var chewedLog = new net.minecraft.core.BlockPos(1, 1, 3);
        h.setBlock(chewedLog, io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("oak_chewed_log"));
        burn(h, chewedLog);
        h.assertTrue(h.getBlockState(chewedLog).getBlock() != smoulder && h.getBlockState(chewedLog).getBlock() != io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("charred_stump"), "an ordinary chewed log just burns");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void smolderingLogsBurnDownToCindersAndStumpsToCharredStumps(GameTestHelper h) {
        var rel = new net.minecraft.core.BlockPos(1, 1, 1);
        var smoulder = io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("smoldering_log");
        var rand = net.minecraft.util.RandomSource.create(7);
        h.setBlock(rel, smoulder);
        var abs = h.absolutePos(rel);
        smoulder.defaultBlockState().randomTick(h.getLevel(), abs, rand);
        h.assertTrue(h.getBlockState(rel).getValue(io.github.neworangecatfish.btcf.log.SmolderingLogBlock.BURN) == 1, "with nothing flammable around it starts to burn (level 1)");
        for (int i = 0; i < 400 && h.getBlockState(rel).getBlock() == smoulder; i++) h.getBlockState(rel).randomTick(h.getLevel(), abs, rand);
        var cinders = io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("wood_cinders");
        h.assertTrue(h.getBlockState(rel).getBlock() == cinders, "it ends as cinders, got " + h.getBlockState(rel));
        // water next to it ends it at once, and a stump stays a stump
        var wet = new net.minecraft.core.BlockPos(4, 1, 1);
        h.setBlock(wet, smoulder.defaultBlockState().setValue(io.github.neworangecatfish.btcf.log.SmolderingLogBlock.STUMP, true));
        h.setBlock(wet.north(), net.minecraft.world.level.block.Blocks.WATER);
        h.getBlockState(wet).tick(h.getLevel(), h.absolutePos(wet), rand);
        var c = h.getBlockState(wet);
        h.assertTrue(c.getBlock() == cinders && c.getValue(io.github.neworangecatfish.btcf.log.WoodCindersBlock.STUMP), "water turns a smouldering stump into stump cinders, got " + c);
        // a tool turns stump cinders into a charred stump, plain cinders just break
        h.assertTrue(breakWith(h, wet, ItemStack.EMPTY), "stump cinders convert");
        h.assertTrue(h.getBlockState(wet).getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("charred_stump"), "a charred stump, got " + h.getBlockState(wet));
        h.assertTrue(!breakWith(h, rel, ItemStack.EMPTY), "plain cinders break normally");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void breakingASmolderingLogExplodesAndSmolderingStumpsCharr(GameTestHelper h) {
        var smoulder = io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("smoldering_log");
        var plain = new net.minecraft.core.BlockPos(3, 1, 3);
        h.setBlock(plain, smoulder);
        h.assertTrue(breakWith(h, plain, new ItemStack(Items.IRON_AXE)), "no tool harvests it: conversion handles the break");
        h.assertTrue(h.getBlockState(plain).isAir(), "the smouldering log is gone (it exploded)");
        var stump = new net.minecraft.core.BlockPos(3, 1, 5);
        h.setBlock(stump, smoulder.defaultBlockState().setValue(io.github.neworangecatfish.btcf.log.SmolderingLogBlock.STUMP, true));
        h.assertTrue(breakWith(h, stump, new ItemStack(Items.IRON_AXE)), "stump conversion");
        h.assertTrue(h.getBlockState(stump).getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("charred_stump"), "a smouldering stump becomes a charred stump, got " + h.getBlockState(stump));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void charredStumpsWearOffOneStepPerBreak(GameTestHelper h) {
        var rel = new net.minecraft.core.BlockPos(1, 1, 1);
        h.setBlock(rel, io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("charred_stump").defaultBlockState()
                .setValue(io.github.neworangecatfish.btcf.log.CharredStumpBlock.DAMAGE, 2));
        h.assertTrue(breakWith(h, rel, ItemStack.EMPTY), "break 1 is a step");
        h.assertTrue(h.getBlockState(rel).getValue(io.github.neworangecatfish.btcf.log.CharredStumpBlock.DAMAGE) == 3, "damage 3");
        h.assertTrue(!breakWith(h, rel, new ItemStack(Items.IRON_PICKAXE)), "at damage 3 the break goes through");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void workStumpKeepsItsWoodAndChewsIntoThatWood(GameTestHelper h) {
        var rel = new net.minecraft.core.BlockPos(1, 1, 1);
        var stump = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "spruce_stump"));
        h.setBlock(rel, stump);
        h.assertTrue(breakWith(h, rel, new ItemStack(btcf("diamond_chisel"))), "diamond chisel converts the stump");
        var s = h.getBlockState(rel);
        h.assertTrue(s.getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("work_stump") && s.getValue(io.github.neworangecatfish.btcf.log.WorkStumpBlock.WOOD) == 1, "a spruce work stump, got " + s);
        h.assertTrue(breakWith(h, rel, new ItemStack(btcf("iron_chisel"))), "iron chisel finishes it");
        h.assertTrue(h.getBlockState(rel).getValue(io.github.neworangecatfish.btcf.log.WorkStumpBlock.FINISHED) && h.getBlockState(rel).getValue(io.github.neworangecatfish.btcf.log.WorkStumpBlock.WOOD) == 1, "finished, still spruce");
        h.assertTrue(breakWith(h, rel, ItemStack.EMPTY), "hand chews it");
        h.assertTrue(h.getBlockState(rel).getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("spruce_chewed_log"), "a spruce chewed stump, got " + h.getBlockState(rel));
        h.succeed();
    }

    // ---- round 9: ash, hard landings, lightning ----

    private static net.minecraft.world.entity.item.FallingBlockEntity dropFrom(GameTestHelper h, net.minecraft.core.BlockPos fromRel,
            net.minecraft.world.level.block.state.BlockState state, int startHeightAboveLanding) {
        var e = net.minecraft.world.entity.item.FallingBlockEntity.fall(h.getLevel(), h.absolutePos(fromRel), state);
        e.setStartPos(h.absolutePos(fromRel).below(2).above(startHeightAboveLanding));
        return e;
    }

    @GameTest(template = "arena")
    public static void ashNeedsASturdyFloorHasNoCollisionAndGoesWhenTheFloorGoes(GameTestHelper h) {
        var floor = new net.minecraft.core.BlockPos(3, 1, 3);
        var ashPos = floor.above();
        var level = h.getLevel();
        h.setBlock(floor, net.minecraft.world.level.block.Blocks.STONE);
        h.assertTrue(io.github.neworangecatfish.btcf.log.AshCoverBlock.attemptPlace(level, h.absolutePos(ashPos)), "ash goes on stone");
        var ash = h.getBlockState(ashPos);
        h.assertTrue(ash.getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("ash_cover_block"), "it is ash");
        h.assertTrue(ash.getCollisionShape(level, h.absolutePos(ashPos)).isEmpty(), "no collision");
        h.assertTrue(!io.github.neworangecatfish.btcf.log.AshCoverBlock.attemptPlace(level, h.absolutePos(ashPos)), "ash does not replace ash");
        var hanging = new net.minecraft.core.BlockPos(5, 4, 5);
        h.assertTrue(!io.github.neworangecatfish.btcf.log.AshCoverBlock.attemptPlace(level, h.absolutePos(hanging)), "no ash on air");
        h.setBlock(floor, net.minecraft.world.level.block.Blocks.AIR);
        h.assertTrue(h.getBlockState(ashPos).isAir(), "ash vanishes with its floor");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void landingCindersScatterAshInsteadOfStaying(GameTestHelper h) {
        var floor = new net.minecraft.core.BlockPos(3, 1, 3);
        var land = floor.above();
        h.setBlock(floor, net.minecraft.world.level.block.Blocks.STONE);
        var e = dropFrom(h, land.above(2), io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("wood_cinders").defaultBlockState(), 2);
        h.succeedWhen(() -> {
            h.assertTrue(e.isRemoved(), "the cinders have landed");
            h.assertTrue(h.getBlockState(land).getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("ash_cover_block"),
                    "ash lies where they landed, got " + h.getBlockState(land));
        });
    }

    @GameTest(template = "arena")
    public static void aLongFallExplodesASmolderingLogAndAShortOneDoesNot(GameTestHelper h) {
        var log = io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("smoldering_log").defaultBlockState()
                .setValue(io.github.neworangecatfish.btcf.log.SmolderingLogBlock.BURN, 1);
        var far = new net.minecraft.core.BlockPos(1, 1, 1);
        var near = new net.minecraft.core.BlockPos(5, 1, 5);
        h.setBlock(far.below(), net.minecraft.world.level.block.Blocks.STONE); // landing spots are y 1 .. a stone floor under each
        h.setBlock(near.below(), net.minecraft.world.level.block.Blocks.STONE);
        var eFar = dropFrom(h, far.above(2), log, 12); // 12 blocks: always explodes
        var eNear = dropFrom(h, near.above(2), log, 2);
        h.succeedWhen(() -> {
            h.assertTrue(eFar.isRemoved() && eNear.isRemoved(), "both have landed");
            h.assertTrue(h.getBlockState(near).getBlock() == log.getBlock(), "a short fall keeps the log, got " + h.getBlockState(near));
            h.assertTrue(h.getBlockState(far).getBlock() != log.getBlock(), "a long fall blew it up, got " + h.getBlockState(far));
        });
    }

    private static net.minecraft.world.entity.LightningBolt bolt(GameTestHelper h, net.minecraft.core.BlockPos rel) {
        var b = net.minecraft.world.entity.EntityType.LIGHTNING_BOLT.create(h.getLevel());
        var abs = h.absolutePos(rel);
        b.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5);
        return b;
    }

    private static void tree(GameTestHelper h, net.minecraft.world.level.block.Block log) {
        for (int y = 1; y <= 3; y++) h.setBlock(new net.minecraft.core.BlockPos(3, y, 3), log);
        h.setBlock(new net.minecraft.core.BlockPos(3, 4, 3), net.minecraft.world.level.block.Blocks.OAK_LEAVES);
        h.setBlock(new net.minecraft.core.BlockPos(3, 5, 3), net.minecraft.world.level.block.Blocks.OAK_LEAVES);
    }

    @GameTest(template = "arena")
    public static void lightningOnACanopyBurnsTheTrunkToSmolderingLogs(GameTestHelper h) {
        h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOFIRETICK).set(true, h.getLevel().getServer());
        tree(h, net.minecraft.world.level.block.Blocks.OAK_LOG);
        var event = new net.minecraftforge.event.entity.EntityJoinLevelEvent(bolt(h, new net.minecraft.core.BlockPos(3, 6, 3)), h.getLevel());
        io.github.neworangecatfish.btcf.log.LogLightning.onBoltJoins(event);
        var smoulder = io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("smoldering_log");
        for (int y = 1; y <= 3; y++) {
            h.assertTrue(h.getBlockState(new net.minecraft.core.BlockPos(3, y, 3)).getBlock() == smoulder, "log at y " + y + " smoulders, got " + h.getBlockState(new net.minecraft.core.BlockPos(3, y, 3)));
        }
        for (int y = 4; y <= 5; y++) {
            h.assertTrue(!h.getBlockState(new net.minecraft.core.BlockPos(3, y, 3)).is(net.minecraft.tags.BlockTags.LEAVES), "leaves at y " + y + " are burnt away");
        }
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void lightningLeavesJungleTreesAlone(GameTestHelper h) {
        h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOFIRETICK).set(true, h.getLevel().getServer());
        tree(h, net.minecraft.world.level.block.Blocks.JUNGLE_LOG);
        io.github.neworangecatfish.btcf.log.LogLightning.onBoltJoins(new net.minecraftforge.event.entity.EntityJoinLevelEvent(
                bolt(h, new net.minecraft.core.BlockPos(3, 6, 3)), h.getLevel()));
        for (int y = 1; y <= 3; y++) {
            h.assertTrue(h.getBlockState(new net.minecraft.core.BlockPos(3, y, 3)).is(net.minecraft.world.level.block.Blocks.JUNGLE_LOG), "jungle log at y " + y + " stays");
        }
        h.assertTrue(h.getBlockState(new net.minecraft.core.BlockPos(3, 5, 3)).is(net.minecraft.tags.BlockTags.LEAVES), "its leaves stay");
        h.succeed();
    }

    @GameTest(template = "arena")
    public static void fireSpreadsIntoAshButNotIntoStone(GameTestHelper h) {
        var level = h.getLevel();
        var floorBlock = net.minecraft.world.level.block.Blocks.STONE;
        for (int x = 1; x <= 4; x++) h.setBlock(new net.minecraft.core.BlockPos(x, 1, 3), floorBlock);
        h.setBlock(new net.minecraft.core.BlockPos(1, 2, 3), net.minecraft.world.level.block.Blocks.OAK_PLANKS);
        var ash = new net.minecraft.core.BlockPos(2, 2, 3);
        h.setBlock(ash, io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("ash_cover_block"));
        var fire = (net.minecraft.world.level.block.FireBlock) net.minecraft.world.level.block.Blocks.FIRE;
        java.lang.reflect.Method odds = null;
        for (var m : net.minecraft.world.level.block.FireBlock.class.getDeclaredMethods()) {
            var t = m.getParameterTypes();
            if (t.length == 2 && t[0] == net.minecraft.world.level.LevelReader.class && t[1] == net.minecraft.core.BlockPos.class && m.getReturnType() == int.class) odds = m;
        }
        h.assertTrue(odds != null, "FireBlock.getIgniteOdds(LevelReader, BlockPos) found");
        try {
            odds.setAccessible(true);
            int onAsh = (int) odds.invoke(fire, level, h.absolutePos(ash));
            h.assertTrue(onAsh > 0, "ash next to planks can catch fire, odds " + onAsh);
            h.setBlock(ash, net.minecraft.world.level.block.Blocks.STONE);
            int onStone = (int) odds.invoke(fire, level, h.absolutePos(ash));
            h.assertTrue(onStone == 0, "stone does not, odds " + onStone);
            int onAir = (int) odds.invoke(fire, level, h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 3).above()));
            h.assertTrue(onAir == 0, "air with nothing flammable next to it has odds 0, got " + onAir);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void dormantSoulforgeFacesAndIsTenSixteenthsThick(GameTestHelper h) {
        var rel = new net.minecraft.core.BlockPos(1, 1, 1);
        var block = io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("dormand_soulforge");
        h.assertTrue(block instanceof io.github.neworangecatfish.btcf.heat.block.DormantSoulforgeBlock, "behaviour class, got " + block);
        h.setBlock(rel, block.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.EAST));
        var box = h.getBlockState(rel).getShape(h.getLevel(), h.absolutePos(rel)).bounds();
        h.assertTrue(Math.abs(box.getXsize() - 1.0) < 1e-6 && Math.abs(box.getZsize() - 10.0 / 16.0) < 1e-6, "east facing is thin in z, got " + box);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void brownMushroomDropsTheBtcfItem(GameTestHelper h) {
        var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "brown_mushroom"));
        var table = h.getLevel().getServer().getLootData().getLootTable(new net.minecraft.resources.ResourceLocation("minecraft", "blocks/brown_mushroom"));
        var ctx = new net.minecraft.world.level.storage.loot.LootParams.Builder(h.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_STATE, net.minecraft.world.level.block.Blocks.BROWN_MUSHROOM.defaultBlockState())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, ItemStack.EMPTY)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.BLOCK);
        var drops = table.getRandomItems(ctx);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(item), "drops btcf:brown_mushroom, got " + drops);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void carrotItemPlantsTheCarrotCrop(GameTestHelper h) {
        var floor = new net.minecraft.core.BlockPos(2, 1, 2);
        h.setBlock(floor, net.minecraft.world.level.block.Blocks.FARMLAND);
        var player = h.makeMockPlayer();
        var stack = new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "carrot")));
        h.assertTrue(stack.getItem() instanceof net.minecraft.world.item.ItemNameBlockItem, "the carrot is a seed food item");
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(floor)), net.minecraft.core.Direction.UP, h.absolutePos(floor), false);
        var result = stack.useOn(new net.minecraft.world.item.context.UseOnContext(h.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, stack, hit));
        h.assertTrue(result.consumesAction(), "the click was used, got " + result);
        h.assertTrue(h.getBlockState(floor.above()).getBlock() == io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("carrot_crop"), "carrot crop planted, got " + h.getBlockState(floor.above()));
        h.succeed();
    }
}
