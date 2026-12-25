package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import io.github.neworangecatfish.btcf.techtree.TechTreeItems;
import io.github.neworangecatfish.btcf.techtree.TechTreePack;
import io.github.neworangecatfish.btcf.worldgen_gate.DragonGate;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Owner rules of 2026-12-19 that live in btcf itself and need none of the four mods: iron ore chunk counts by tool tier,
 * flint from gravel with a sharp stone, the dragon lair gate and the energy core blueprint.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class TechTreeRulesGameTests {
    private static Map<String, Integer> drops(GameTestHelper h, Block block, ItemStack tool) {
        var params = new LootParams.Builder(h.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(new BlockPos(1, 1, 1))))
                .withParameter(LootContextParams.TOOL, tool);
        Map<String, Integer> out = new TreeMap<>();
        for (ItemStack st : block.defaultBlockState().getDrops(params)) {
            out.merge(ForgeRegistries.ITEMS.getKey(st.getItem()).toString(), st.getCount(), Integer::sum);
        }
        return out;
    }

    private static int chunks(GameTestHelper h, Block ore, ItemStack tool) {
        return drops(h, ore, tool).getOrDefault("btcf:iron_ore_chunk", 0);
    }

    @GameTest(template = "empty")
    public static void stoneToolGetsOneIronChunk(GameTestHelper h) {
        for (Block ore : new Block[] {Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE}) {
            for (int i = 0; i < 40; i++) {
                int n = chunks(h, ore, new ItemStack(Items.STONE_PICKAXE));
                h.assertTrue(n == 1, "stone pickaxe on " + ore + " gave " + n);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void ironToolGetsTwoOrThreeChunksWithAQuarterChanceOfThree(GameTestHelper h) {
        int threes = 0;
        int total = 400;
        for (int i = 0; i < total; i++) {
            int n = chunks(h, Blocks.IRON_ORE, new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(n == 2 || n == 3, "iron pickaxe gave " + n);
            if (n == 3) threes++;
        }
        h.assertTrue(threes > total * 0.15 && threes < total * 0.35, "about 25 percent threes, got " + threes + " of " + total);
        h.assertTrue(chunks(h, Blocks.IRON_ORE, new ItemStack(Items.DIAMOND_PICKAXE)) >= 2, "diamond pickaxe counts as iron tier or better");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void fortuneThreeReachesNineChunksButNoMore(GameTestHelper h) {
        var lucky = new ItemStack(Items.IRON_PICKAXE);
        lucky.enchant(Enchantments.BLOCK_FORTUNE, 3);
        int most = 0;
        for (int i = 0; i < 1500; i++) {
            int n = chunks(h, Blocks.IRON_ORE, lucky);
            h.assertTrue(n >= 2 && n <= 9, "fortune III gave " + n);
            most = Math.max(most, n);
        }
        h.assertTrue(most == 9, "fortune III reached 9 in 1500 breaks, best was " + most);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void goldAndCoalFollowTheSameRule(GameTestHelper h) {
        Object[][] ores = {{Blocks.GOLD_ORE, "btcf:gold_ore_chunk"}, {Blocks.COAL_ORE, "minecraft:coal"}};
        for (Object[] o : ores) {
            for (int i = 0; i < 60; i++) {
                int n = drops(h, (Block) o[0], new ItemStack(Items.IRON_PICKAXE)).getOrDefault((String) o[1], 0);
                h.assertTrue(n == 2 || n == 3, o[0] + " gave " + n);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneGivesThreeToSixAndFortuneThreeReachesEighteen(GameTestHelper h) {
        var lucky = new ItemStack(Items.IRON_PICKAXE);
        lucky.enchant(Enchantments.BLOCK_FORTUNE, 3);
        int most = 0;
        for (int i = 0; i < 2000; i++) {
            int plain = drops(h, Blocks.REDSTONE_ORE, new ItemStack(Items.IRON_PICKAXE)).getOrDefault("minecraft:redstone", 0);
            h.assertTrue(plain >= 3 && plain <= 6, "redstone without fortune gave " + plain);
            int n = drops(h, Blocks.REDSTONE_ORE, lucky).getOrDefault("minecraft:redstone", 0);
            h.assertTrue(n >= 3 && n <= 18, "redstone with fortune III gave " + n);
            most = Math.max(most, n);
        }
        h.assertTrue(most == 18, "fortune III reached 18, best was " + most);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void silkTouchStillKeepsTheOre(GameTestHelper h) {
        var silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        h.assertTrue(drops(h, Blocks.IRON_ORE, silk).equals(Map.of("minecraft:iron_ore", 1)), "silk: " + drops(h, Blocks.IRON_ORE, silk));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void sharpStoneOnGravelSometimesGivesFlint(GameTestHelper h) {
        ItemStack sharp = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "sharp_stone")));
        int flints = 0;
        for (int i = 0; i < 400; i++) {
            Map<String, Integer> d = drops(h, Blocks.GRAVEL, sharp);
            h.assertTrue(d.getOrDefault("btcf:gravel_pile", 0) == 6, "still six gravel piles: " + d);
            flints += d.getOrDefault("minecraft:flint", 0);
        }
        h.assertTrue(flints > 400 * 0.15 && flints < 400 * 0.35, "about 25 percent flint, got " + flints + " of 400");
        for (int i = 0; i < 100; i++) {
            h.assertTrue(!drops(h, Blocks.GRAVEL, ItemStack.EMPTY).containsKey("minecraft:flint"), "a bare hand never gives flint");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void dragonLairPlacementFollowsTheDragonKill(GameTestHelper h) {
        var level = h.getLevel();
        h.assertTrue(BuiltInRegistries.STRUCTURE_PLACEMENT.containsKey(new ResourceLocation("btcf", "dragon_defeated_spread")), "placement type registered");
        // the pack JSON, with the mod's real field names, decodes into our placement
        com.google.gson.JsonObject j = new com.google.gson.JsonObject();
        j.addProperty("type", "btcf:dragon_defeated_spread");
        j.addProperty("salt", 9821379);
        j.addProperty("spacing", 4);
        j.addProperty("separation", 2);
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, level.registryAccess());
        var parsed = net.minecraft.world.level.levelgen.structure.placement.StructurePlacement.CODEC.parse(ops, j);
        var placement = parsed.result().orElse(null);
        h.assertTrue(placement instanceof io.github.neworangecatfish.btcf.worldgen_gate.DragonLairPlacement, "decodes to DragonLairPlacement: " + parsed);
        var gen = level.getChunkSource().getGeneratorState();
        int found = 0, foundBefore = 0;
        Boolean saved = DragonGate.forced;
        try {
            DragonGate.forced = false;
            for (int x = 0; x < 40; x++) for (int z = 0; z < 40; z++) if (placement.isStructureChunk(gen, x, z)) foundBefore++;
            DragonGate.forced = true;
            for (int x = 0; x < 40; x++) for (int z = 0; z < 40; z++) if (placement.isStructureChunk(gen, x, z)) found++;
        } finally {
            DragonGate.forced = saved;
        }
        h.assertTrue(foundBefore == 0, "no lair chunk before the dragon is dead, saw " + foundBefore);
        h.assertTrue(found > 0, "lair chunks appear after the dragon is dead");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void blueprintExistsAndTinkersPackIsAbsentWithoutTinkers(GameTestHelper h) {
        var item = TechTreeItems.ENERGY_CORE_BLUEPRINT.get();
        h.assertTrue(new ItemStack(item).getMaxStackSize() == 1, "blueprint does not stack");
        h.assertTrue(ForgeRegistries.ITEMS.containsKey(new ResourceLocation("btcf", "energy_core_blueprint")), "registered");
        var sel = h.getLevel().getServer().getPackRepository().getSelectedIds();
        h.assertTrue(sel.contains(TechTreePack.PACK_ID), "main pack selected");
        if (net.minecraftforge.fml.ModList.get().isLoaded("tconstruct")) {
            h.assertTrue(sel.contains(TechTreePack.TINKERS_PACK_ID), "tinkers pack selected with Tinkers");
            h.succeed(); // the tool recipes are checked in RealModsGameTests
            return;
        }
        h.assertTrue(!sel.contains(TechTreePack.TINKERS_PACK_ID), "tinkers-only pack not selected without Tinkers: " + sel);
        // btcf alone keeps its own tool recipes
        h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(new ResourceLocation("minecraft", "iron_pickaxe")).isPresent()
                || h.getLevel().getServer().getRecipeManager().getRecipes().stream().anyMatch(r -> r.getResultItem(h.getLevel().registryAccess()).is(Items.IRON_PICKAXE)),
                "iron pickaxe is still craftable without Tinkers");
        h.succeed();
    }
}
