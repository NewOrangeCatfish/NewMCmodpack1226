package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.fishing.NightmareFishing;
import io.github.neworangecatfish.btcf.nightmare.NightmareBlocks;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Nightmare Mode's Steel Ore and special fishing catches. Each test has its own batch. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareSteelFishingGameTests {

    @GameTest(template = "empty", batch = "nmSteelOreMining")
    public static void steelOreNeedsSteelBeforeTheWitherAndDiamondAfter(GameTestHelper helper) {
        Player p = helper.makeMockPlayer();
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockState ore = NightmareBlocks.STEEL_ORE.get().defaultBlockState();
        Block block = ore.getBlock();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(!block.canHarvestBlock(ore, helper.getLevel(), at, p), "an iron pickaxe never mines it");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BtcfItems.get("steel_pickaxe")));
        helper.assertTrue(block.canHarvestBlock(ore, helper.getLevel(), at, p), "a steel pickaxe always mines it");
        boolean postWither = NightmareState.stage().progress() >= 2;
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        helper.assertTrue(block.canHarvestBlock(ore, helper.getLevel(), at, p) == postWither,
                "a diamond pickaxe mines it only after the Wither");

        helper.getLevel().setBlock(at, ore, 3);
        // the soulforged pickaxe: with the pickaxe ladder on, a diamond one is too low for this ore and drops nothing
        List<ItemStack> drops = Block.getDrops(ore, helper.getLevel(), at, null, p, new ItemStack(BtcfItems.get("steel_pickaxe")));
        int nuggets = drops.stream().filter(s -> s.getItem() == BtcfItems.get("steel_nugget")).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(nuggets >= 5 && nuggets <= 9, "5 to 9 steel nuggets, got " + nuggets);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmSteelOreWorldgen")
    public static void steelOreIsInTheOverworldOreStep(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var placed = access.registryOrThrow(Registries.PLACED_FEATURE);
        var biome = access.registryOrThrow(Registries.BIOME).getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
        for (String name : new String[] {"nm_steel_ore", "nm_steel_ore_exposed"}) {
            var key = ResourceKey.create(Registries.PLACED_FEATURE, new ResourceLocation(BtcfInfo.MOD_ID, name));
            var feature = placed.getOrThrow(key);
            boolean found = biome.getGenerationSettings().features().stream()
                    .anyMatch(step -> step.stream().anyMatch(h -> h.value() == feature));
            helper.assertTrue(found, "plains has " + name);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmFishingCatch")
    public static void aSpecialCatchComesUpInsteadOfTheFish(GameTestHelper helper) {
        NightmareState.forceEnabled(true);
        try {
            Player p = helper.makeMockPlayer();
            FishingHook hook = new FishingHook(p, helper.getLevel(), 0, 0);
            NightmareFishing.rollOverride = 16; // the first bone slot before the Wither and before Hardmode
            NightmareFishing.onBite(hook, helper.getLevel());
            ItemStack got = NightmareFishing.take(hook, p, 1);
            if (NightmareState.stage().progress() == 0) {
                helper.assertTrue(got.is(Items.BONE), "a bone, got " + got);
            }
            helper.assertTrue(NightmareFishing.take(hook, p, 1).isEmpty(), "a catch is given once");
            NightmareFishing.rollOverride = 100000;
            NightmareFishing.onBite(hook, helper.getLevel());
            helper.assertTrue(NightmareFishing.take(hook, p, 1).isEmpty(), "past the table: an ordinary fish");
        } finally {
            NightmareFishing.rollOverride = -1;
            NightmareState.forceEnabled(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "nmFishingItems")
    public static void everyFishingEntryIsARealItem(GameTestHelper helper) {
        for (int progress = 0; progress < 4; progress++) {
            for (var entry : io.github.neworangecatfish.btcf.core.nightmare.NightmareFishingRules.table(progress)) {
                if (entry.item().isEmpty()) continue;
                helper.assertTrue(net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(new ResourceLocation(entry.item())),
                        "no such item: " + entry.item());
            }
        }
        helper.succeed();
    }
}
