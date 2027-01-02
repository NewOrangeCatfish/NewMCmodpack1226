package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.machine.DispenserRules;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The ways around the pickaxe ladder that are closed (docs/threads/ladder-shortcuts.md). Everything lives in the Tinkers
 * pack, so without Tinkers each test passes at once (run with REAL_MODS=all to test it).
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class LadderShortcutGameTests {
    private static final String BATCH = "ladderShortcuts";
    private static final TagKey<Item> NO_LOOT = ItemTags.create(new ResourceLocation(BtcfInfo.MOD_ID, "ladder_no_loot"));

    private static boolean skip(GameTestHelper h) {
        if (ModList.get().isLoaded("tconstruct")) {
            return false;
        }
        h.succeed();
        return true;
    }

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (item == null || item == Items.AIR) {
            throw new GameTestAssertException("no item " + id);
        }
        return item;
    }

    private static Block block(String id) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        if (block == null || block == Blocks.AIR) {
            throw new GameTestAssertException("no block " + id);
        }
        return block;
    }

    private static String name(ItemStack stack) {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    /** True for loot that the ladder takes away: the tag, Tinkers pickaxes, plate armour and tool parts. */
    private static boolean shortcut(ItemStack stack) {
        String id = name(stack);
        return stack.is(NO_LOOT) || id.equals("tconstruct:war_pick") || id.startsWith("tconstruct:plate_")
                || id.equals("tconstruct:pick_head") || id.equals("tconstruct:hammer_head") || id.equals("tconstruct:adze_head")
                || id.equals("tconstruct:small_axe_head") || id.equals("tconstruct:broad_axe_head") || id.equals("tconstruct:large_plate")
                || id.equals("tconstruct:steel_shard") || id.equals("tconstruct:battlesign");
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void chestsMobsAndBarterGiveNoShortcut(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        ServerLevel level = h.getLevel();
        Vec3 at = Vec3.atCenterOf(h.absolutePos(new BlockPos(0, 1, 0)));
        h.assertTrue(new ItemStack(Items.IRON_INGOT).is(NO_LOOT) && new ItemStack(Items.IRON_PICKAXE).is(NO_LOOT),
                "the ladder_no_loot tag is not loaded");
        List<String> chests = new ArrayList<>(List.of("abandoned_mineshaft", "bastion_treasure", "bastion_other", "bastion_bridge",
                "bastion_hoglin_stable", "buried_treasure", "desert_pyramid", "end_city_treasure", "jungle_temple", "nether_bridge",
                "pillager_outpost", "ruined_portal", "shipwreck_treasure", "shipwreck_supply", "simple_dungeon", "stronghold_corridor",
                "village/village_toolsmith", "village/village_weaponsmith", "woodland_mansion"));
        List<String> tables = new ArrayList<>(chests.stream().map(c -> "minecraft:chests/" + c).toList());
        tables.add("minecraft:gameplay/piglin_bartering");
        tables.add("minecraft:gameplay/hero_of_the_village/weaponsmith_gift");
        if (ModList.get().isLoaded("iceandfire")) {
            tables.add("iceandfire:chest/fire_dragon_male_cave");
            tables.add("iceandfire:chest/graveyard");
        }
        Mob piglin = EntityType.PIGLIN.create(level);
        piglin.moveTo(at);
        int given = 0;
        for (String id : tables) {
            var table = level.getServer().getLootData().getLootTable(new ResourceLocation(id));
            for (int i = 0; i < 800; i++) {
                LootParams.Builder params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at);
                LootParams built = id.endsWith("bartering")
                        ? new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, piglin).create(LootContextParamSets.PIGLIN_BARTER)
                        : id.contains("hero_of_the_village")
                        ? params.withParameter(LootContextParams.THIS_ENTITY, piglin).create(LootContextParamSets.GIFT)
                        : params.create(LootContextParamSets.CHEST);
                for (ItemStack stack : table.getRandomItems(built)) {
                    given++;
                    h.assertTrue(!shortcut(stack), id + " still gives " + name(stack) + " " + stack.getTag());
                }
            }
        }
        piglin.discard();
        h.assertTrue(given > 5000, "the loot tables gave almost nothing (" + given + "), is the modifier taking too much?");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void placedIronStillDropsAsABlock(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        List<ItemStack> drops = Block.getDrops(Blocks.IRON_BLOCK.defaultBlockState(), h.getLevel(), pos, null);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(Items.IRON_BLOCK), "an iron block dropped " + drops);
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 400)
    public static void zombieVillagersAndVindicatorsHoldNoWarPick(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(0, 1, 0));
        for (EntityType<? extends Mob> type : List.of(EntityType.ZOMBIE_VILLAGER, EntityType.VINDICATOR)) {
            for (int i = 0; i < 1000; i++) {
                Mob mob = type.create(level);
                mob.moveTo(pos.getX(), pos.getY(), pos.getZ());
                ForgeEventFactory.onFinalizeSpawn(mob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
                String held = name(mob.getMainHandItem());
                mob.discard();
                h.assertTrue(!held.equals("tconstruct:war_pick"), EntityType.getKey(type) + " holds a war pick");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void foundIronDoesNotMeltBack(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        var manager = h.getLevel().getRecipeManager();
        for (String n : List.of("metal/iron/anvil", "metal/iron/bucket", "metal/iron/cauldron", "metal/iron/chain", "metal/iron/nugget_3",
                "metal/iron/ingot_5", "metal/iron/sword", "metal/iron/chestplate", "metal/iron/horse_armor", "btcf/rail")) {
            h.assertTrue(manager.byKey(new ResourceLocation("tconstruct", "smeltery/melting/" + n)).isEmpty(), "still melts: " + n);
        }
        // iron as a material still melts
        for (String n : List.of("metal/iron/ingot", "metal/iron/nugget", "metal/iron/raw", "metal/iron/block")) {
            h.assertTrue(manager.byKey(new ResourceLocation("tconstruct", "smeltery/melting/" + n)).isPresent(), "lost: " + n);
        }
        for (var recipe : manager.getAllRecipesFor(RecipeType.SMELTING)) {
            h.assertTrue(recipe.getIngredients().isEmpty() || !recipe.getIngredients().get(0).test(new ItemStack(Items.IRON_SWORD)),
                    "an oven still melts an iron sword: " + recipe.getId());
        }
        h.succeed();
    }

    private static String craft(GameTestHelper h, int size, String... cells) {
        TransientCraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return false;
            }
        }, size, size);
        for (int i = 0; i < cells.length; i++) {
            if (!cells[i].isEmpty()) {
                grid.setItem(i, new ItemStack(item(cells[i])));
            }
        }
        var recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel());
        return recipe.map(r -> name(r.assemble(grid, h.getLevel().registryAccess()))).orElse("nothing");
    }

    private static void gives(GameTestHelper h, String result, int size, String... cells) {
        String got = craft(h, size, cells);
        h.assertTrue(got.equals(result), "wanted " + result + " from " + String.join(",", cells) + ", got " + got);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theMelterAndAlloyerNeedNoIronAndNoNether(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        String b = "tconstruct:seared_brick";
        String s = "tconstruct:seared_bricks";
        gives(h, "tconstruct:seared_melter", 3, b, s, b, b, b, b);
        gives(h, "tconstruct:scorched_alloyer", 3, b, "", b, b, s, b, b, b, b);
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void bronzeDoesTheEarlyIronJobs(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        if (ModList.get().isLoaded("mekanism")) { // the bronze nuggets are Mekanism's
            String n = "mekanism:nugget_bronze";
            gives(h, "minecraft:bucket", 3, n, "", n, n, "", n, n, n, n);
            gives(h, "btcf:iron_chisel", 2, n, n, n, n);
        }
        String i = "btcf:iron_nugget";
        gives(h, "minecraft:bucket", 3, i, "", i, i, "", i, i, i, i);
        var bronze = ForgeRegistries.ITEMS.tags().getTag(ItemTags.create(new ResourceLocation("forge", "ingots/bronze")));
        h.assertTrue(!bronze.isEmpty(), "nothing is tagged as a bronze ingot");
        for (Item ingot : bronze) {
            String br = String.valueOf(ForgeRegistries.ITEMS.getKey(ingot));
            gives(h, "btcf:cauldron", 3, br, "minecraft:bone", br, br, "minecraft:water_bucket", br, br, br, br);
            // with Create the BTW saw stays switched off, as before
            gives(h, RealModTestSupport.create() ? "nothing" : "btcf:saw", 3, br, br, br, "btcf:gear", "btcf:belt", "btcf:gear",
                    "btcf:oak_siding", "btcf:gear", "btcf:oak_siding");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void soulforgedSteelIsNotOrdinarySteel(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        for (String[] pair : new String[][] {{"ingots/steel", "btcf:soulforged_steel_ingot"}, {"nuggets/steel", "btcf:steel_nugget"},
                {"storage_blocks/steel", "btcf:soulforged_steel_block"}}) {
            h.assertTrue(!new ItemStack(item(pair[1])).is(ItemTags.create(new ResourceLocation("forge", pair[0]))),
                    pair[1] + " still counts as forge:" + pair[0]);
        }
        h.succeed();
    }

    private static ItemStack head(String material) {
        ItemStack stack = new ItemStack(item("tconstruct:pick_head"));
        CompoundTag tag = new CompoundTag();
        tag.putString("Material", material);
        stack.setTag(tag);
        return stack;
    }

    private static String soulforge(GameTestHelper h, ItemStack head, String... rows) {
        List<ItemStack> cells = new ArrayList<>();
        for (String row : rows) {
            for (char c : row.toCharArray()) {
                cells.add(switch (c) {
                    case '#' -> new ItemStack(item("btcf:soulforged_steel_ingot"));
                    case 'X' -> new ItemStack(ForgeRegistries.ITEMS.tags()
                            .getTag(ItemTags.create(new ResourceLocation(BtcfInfo.MOD_ID, "tool_handles/high_quality"))).iterator().next());
                    case 'A' -> head.copy();
                    default -> ItemStack.EMPTY;
                });
            }
        }
        return BtcfRecipes.findSoulforge(h.getLevel(), cells).map(r -> name(r.outputs().get(0))).orElse("nothing");
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void soulforgedPicksTakeAnAdamantiumHead(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        String[][] tools = {{"btcf:steel_pickaxe", "###.", ".XA.", ".X..", ".X.."}, {"btcf:mattock", ".###", "#.XA", "..X.", "..X."}};
        for (String[] t : tools) {
            String got = soulforge(h, head("btcf:adamantium"), t[1], t[2], t[3], t[4]);
            h.assertTrue(got.equals(t[0]), "with an adamantium head: wanted " + t[0] + ", got " + got);
            for (ItemStack wrong : List.of(head("btcf:netherite"), ItemStack.EMPTY)) {
                got = soulforge(h, wrong, t[1], t[2], t[3], t[4]);
                h.assertTrue(got.equals("nothing"), t[0] + " crafts without an adamantium head: " + got);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theBlacksmithSellsNoLadderPickaxe(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        try (Reader in = h.getLevel().getServer().getResourceManager()
                .openAsReader(new ResourceLocation(BtcfInfo.MOD_ID, "btcf_trades/blacksmith.json"))) {
            JsonObject json = JsonParser.parseReader(in).getAsJsonObject();
            String text = json.get("trades").toString();
            for (String pick : List.of("minecraft:iron_pickaxe", "minecraft:diamond_pickaxe", "btcf:steel_pickaxe")) {
                h.assertTrue(!text.contains(pick), "the blacksmith still sells " + pick);
            }
            h.assertTrue(text.contains("minecraft:iron_helmet"), "the other trades are gone too");
        } catch (IOException e) {
            throw new GameTestAssertException(e.toString());
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theBlockDispenserLeavesLadderOres(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        BlockPos rel = new BlockPos(1, 1, 1);
        BlockPos pos = h.absolutePos(rel);
        for (String id : List.of("minecraft:iron_ore", "minecraft:deepslate_iron_ore", "minecraft:ancient_debris", "tconstruct:cobalt_ore",
                "btcf:nm_steel_ore")) {
            BlockState state = block(id).defaultBlockState();
            h.setBlock(rel, state);
            h.assertTrue(DispenserRules.retrieved(h.getLevel(), pos, state) == null, "the dispenser takes " + id);
        }
        h.setBlock(rel, Blocks.AIR);
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void nightmareSteelOreGivesNothingWithoutAPick(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        for (String id : List.of("btcf:nm_steel_ore", "btcf:nm_deepslate_steel_ore", "btcf:nm_deep_strata_steel_ore")) {
            BlockState state = block(id).defaultBlockState();
            for (ItemStack tool : List.of(ItemStack.EMPTY, new ItemStack(Items.IRON_PICKAXE))) {
                List<ItemStack> drops = Block.getDrops(state, h.getLevel(), pos, null, null, tool);
                h.assertTrue(drops.isEmpty(), id + " drops " + drops + " to " + tool);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void noSteelCrystalsAndNoSteelShards(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        var features = h.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, h.getLevel().registryAccess());
        for (String id : List.of("earth_geode", "sky_geode")) {
            var feature = features.get(new ResourceLocation("tconstruct", id));
            h.assertTrue(feature != null, "no feature " + id);
            String json = net.minecraft.world.level.levelgen.feature.ConfiguredFeature.DIRECT_CODEC.encodeStart(ops, feature)
                    .result().orElseThrow().toString();
            h.assertTrue(json.contains("crystal") && !json.contains("steel_cluster"), id + " still grows steel: " + json);
        }
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        BlockState cluster = block("tconstruct:steel_cluster").defaultBlockState();
        List<ItemStack> drops = Block.getDrops(cluster, h.getLevel(), pos, null, null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.isEmpty(), "a steel cluster drops " + drops);
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void noCobaltCrystalsAndNoIronFromZombiesOrGolems(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        var features = h.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, h.getLevel().registryAccess());
        var feature = features.get(new ResourceLocation("tconstruct", "ichor_geode"));
        h.assertTrue(feature != null, "no feature ichor_geode");
        String json = net.minecraft.world.level.levelgen.feature.ConfiguredFeature.DIRECT_CODEC.encodeStart(ops, feature)
                .result().orElseThrow().toString();
        h.assertTrue(json.contains("crystal") && !json.contains("cobalt_cluster"), "ichor geode still grows cobalt: " + json);
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        BlockState cluster = block("tconstruct:cobalt_cluster").defaultBlockState();
        List<ItemStack> drops = Block.getDrops(cluster, h.getLevel(), pos, null, null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.isEmpty(), "a cobalt cluster drops " + drops);
        var manager = h.getLevel().getRecipeManager();
        for (String n : List.of("zombie", "iron_golem", "heads/zombie")) {
            h.assertTrue(manager.byKey(new ResourceLocation("tconstruct", "smeltery/entity_melting/" + n)).isEmpty(), "still melts into iron: " + n);
        }
        // the rest of entity melting is left alone
        h.assertTrue(manager.byKey(new ResourceLocation("tconstruct", "smeltery/entity_melting/drowned")).isPresent(), "lost drowned melting");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void createDrillsStopAboveIron(GameTestHelper h) {
        if (skip(h) || !RealModTestSupport.create()) {
            h.succeed();
            return;
        }
        TagKey<Block> keeps = BlockTags.create(new ResourceLocation("create", "non_breakable"));
        for (String id : List.of("minecraft:ancient_debris", "minecraft:obsidian", "btcf:nm_steel_ore")) {
            h.assertTrue(block(id).defaultBlockState().is(keeps), "a drill may break " + id);
        }
        for (String id : List.of("minecraft:iron_ore", "minecraft:stone", "minecraft:oak_log")) {
            h.assertTrue(!block(id).defaultBlockState().is(keeps), "a drill may not break " + id);
        }
        h.succeed();
    }

    /** A real drill at full speed on ancient debris for half a minute: the ore stays. */
    @GameTest(template = "arena", batch = BATCH + "Drill", timeoutTicks = 700)
    public static void aRunningDrillLeavesAncientDebris(GameTestHelper h) {
        if (skip(h) || !RealModTestSupport.create()) {
            h.succeed();
            return;
        }
        BlockPos target = new BlockPos(2, 1, 2);
        BlockPos drill = target.above();
        h.setBlock(target.below(), Blocks.STONE);
        h.setBlock(target, Blocks.ANCIENT_DEBRIS);
        h.setBlock(drill, block("create:mechanical_drill").defaultBlockState().setValue(BlockStateProperties.FACING, net.minecraft.core.Direction.DOWN));
        h.setBlock(drill.above(), RealModTestSupport.motor(net.minecraft.core.Direction.DOWN));
        var motor = h.getBlockEntity(drill.above());
        CompoundTag nbt = motor.saveWithoutMetadata();
        nbt.putInt("ScrollValue", 256);
        motor.load(nbt);
        motor.setChanged();
        h.runAfterDelay(600, () -> {
            h.assertTrue(Math.abs(h.getBlockEntity(drill).saveWithoutMetadata().getFloat("Speed")) > 0, "the drill never turned");
            h.assertTrue(h.getBlockState(target).is(Blocks.ANCIENT_DEBRIS), "the drill mined the ancient debris");
            h.succeed();
        });
    }
}
