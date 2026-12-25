package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareBlocks;
import io.github.neworangecatfish.btcf.nightmare.NightmareChestBlockEntity;
import io.github.neworangecatfish.btcf.underworld.UnderworldBlocks;
import io.github.neworangecatfish.btcf.underworld.UnderworldTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The Underworld's structures: ribcages on the highlands, giant mushrooms with loot in the flower fields. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class UnderworldStructureGameTests {

    private static ResourceLocation id(String path) {
        return new ResourceLocation(BtcfInfo.MOD_ID, path);
    }

    private static StructureTemplate template(GameTestHelper h, String name) {
        return h.getLevel().getStructureManager().get(id("underworld/" + name)).orElseThrow(
                () -> new AssertionError("no template " + name));
    }

    private static int count(StructureTemplate template, Block block) {
        return template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), block).size();
    }

    @GameTest(template = "empty", batch = "underworldStructureFiles")
    public static void theTemplatesHoldTheSourcesBlocks(GameTestHelper h) {
        Block bone = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(id("bone_block"));
        h.assertTrue(count(template(h, "ribcage_closed"), bone) == 17277, "the closed ribcage is all bone");
        h.assertTrue(count(template(h, "ribcage_open"), bone) == 6558, "the open ribcage is all bone");
        StructureTemplate mushroom = template(h, "giant_mushroom");
        h.assertTrue(mushroom.getSize().getX() == 33 && mushroom.getSize().getY() == 42, "33 by 42, was " + mushroom.getSize());
        h.assertTrue(count(mushroom, UnderworldBlocks.MUSH_STEM.get()) == 4876, "stem "
                + count(mushroom, UnderworldBlocks.MUSH_STEM.get()));
        h.assertTrue(count(mushroom, Blocks.SPAWNER) == 14, "spawners " + count(mushroom, Blocks.SPAWNER));
        h.assertTrue(count(mushroom, Blocks.AIR) == 0, "air is left to the land");
        var chests = mushroom.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), NightmareBlocks.BLOOD_CHEST.get());
        h.assertTrue(chests.size() == 5, "five blood chests, were " + chests.size());
        for (var chest : chests) {
            CompoundTag nbt = chest.nbt();
            h.assertTrue(nbt != null && nbt.getString("LootTable").startsWith("btcf:chests/underworld_mushroom"),
                    "a chest names its loot table");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "underworldStructureLoot")
    public static void aMushroomChestFillsWhenItIsFirstOpened(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 2, 1);
        for (String table : new String[] {"underworld_mushroom", "underworld_mushroom_top"}) {
            h.setBlock(at, Blocks.AIR);
            h.setBlock(at, NightmareBlocks.BLOOD_CHEST.get());
            NightmareChestBlockEntity chest = (NightmareChestBlockEntity) h.getBlockEntity(at);
            chest.setLootTable(id("chests/" + table), 1234L);
            CompoundTag saved = chest.saveWithoutMetadata();
            h.assertTrue(saved.getString("LootTable").equals("btcf:chests/" + table) && !saved.contains("Items"),
                    "an unopened chest saves its table, not items: " + saved);
            int stacks = 0;
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                ItemStack stack = chest.getItem(slot);
                if (!stack.isEmpty()) {
                    stacks++;
                }
            }
            h.assertTrue(stacks >= 4, table + " gave " + stacks + " stacks");
            h.assertTrue(chest.saveWithoutMetadata().contains("Items"), "an opened chest saves what is in it");
            chest.clearContent();
        }
        h.setBlock(at, Blocks.AIR);
        h.succeed();
    }

    /**
     * The test world has structures switched off, so nothing can be located in it. Instead the structure sets' own chunks are
     * walked and each structure is asked to start on one.
     */
    @GameTest(template = "empty", batch = "underworldStructurePlaces", timeoutTicks = 1200)
    public static void allThreeStructuresCanStartInTheUnderworld(GameTestHelper h) {
        ServerLevel under = h.getLevel().getServer().getLevel(UnderworldTravel.UNDERWORLD);
        var chunks = under.getChunkSource();
        var sets = under.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        var structures = under.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (String[] pair : new String[][] {{"giant_mushroom", "underworld_giant_mushroom", "28"},
                {"ribcage_closed", "underworld_ribcages", "12"}, {"ribcage_open", "underworld_ribcages", "12"}}) {
            var placement = (RandomSpreadStructurePlacement) sets.getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET,
                    id(pair[1]))).placement();
            h.assertTrue(placement.spacing() == Integer.parseInt(pair[2]), pair[0] + " spacing " + placement.spacing());
            var structure = structures.getOrThrow(ResourceKey.create(Registries.STRUCTURE, id("underworld_" + pair[0])));
            BoundingBox box = null;
            for (int region = 0; region < 400 && box == null; region++) {
                int rx = region % 20 - 10;
                int rz = region / 20 - 10;
                var chunk = placement.getPotentialStructureChunk(under.getSeed(), rx * placement.spacing(), rz * placement.spacing());
                var start = structure.generate(under.registryAccess(), chunks.getGenerator(), chunks.getGenerator().getBiomeSource(),
                        chunks.randomState(), under.getStructureManager(), under.getSeed(), chunk, 0, under,
                        structure.biomes()::contains);
                if (start.isValid()) {
                    box = start.getBoundingBox();
                }
            }
            h.assertTrue(box != null, pair[0] + " starts somewhere");
            h.assertTrue(box.minY() > 0 && box.maxY() < 256, pair[0] + " fits in the world: " + box);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "underworldInnards")
    public static void unstableInnardsBlowUpAndOrdinaryOnesDoNot(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // high up, so the blast and its fire touch no other test
        BlockPos dug = new BlockPos(1, 40, 1);
        BlockPos beside = dug.east();
        var player = FakePlayerFactory.getMinecraft(level);
        h.setBlock(beside, Blocks.GLASS);
        h.setBlock(dug, UnderworldBlocks.MUSH_INNARDS.get());
        var state = level.getBlockState(h.absolutePos(dug));
        state.onDestroyedByPlayer(level, h.absolutePos(dug), player, true, level.getFluidState(h.absolutePos(dug)));
        h.assertBlockPresent(Blocks.GLASS, beside);
        h.setBlock(dug, UnderworldBlocks.MUSH_INNARDS_EXPLOSIVE.get());
        state = level.getBlockState(h.absolutePos(dug));
        state.onDestroyedByPlayer(level, h.absolutePos(dug), player, true, level.getFluidState(h.absolutePos(dug)));
        h.assertTrue(!level.getBlockState(h.absolutePos(beside)).is(Blocks.GLASS), "the blast took the glass");

        h.setBlock(dug, UnderworldBlocks.MUSH_INNARDS_EXPLOSIVE.get());
        level.getBlockState(h.absolutePos(dug)).onBlockExploded(level, h.absolutePos(dug), new net.minecraft.world.level.Explosion(
                level, null, 0, 0, 0, 1.0F, false, net.minecraft.world.level.Explosion.BlockInteraction.DESTROY));
        AABB around = new AABB(h.absolutePos(dug)).inflate(3.0);
        var fish = level.getEntitiesOfClass(Silverfish.class, around);
        h.assertTrue(fish.size() == 1, "one silverfish crawls out, were " + fish.size());
        fish.forEach(net.minecraft.world.entity.Entity::discard);
        for (BlockPos p : BlockPos.betweenClosed(dug.offset(-4, -4, -4), dug.offset(4, 4, 4))) {
            h.setBlock(p, Blocks.AIR);
        }
        h.succeed();
    }
}
