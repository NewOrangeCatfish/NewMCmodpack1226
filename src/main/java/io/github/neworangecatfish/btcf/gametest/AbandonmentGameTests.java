package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.villager.VillageZombies;
import io.github.neworangecatfish.btcf.worldgen.Abandonment;
import io.github.neworangecatfish.btcf.worldgen.VillageProcessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * BTW's abandoned villages, looted temples and carved pumpkins near the spawn, placed for real far from the test area (the
 * same way /place does it). The mode is switched only for the moment of the placement.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class AbandonmentGameTests {
    private static final String BATCH = "abandonment";

    /** Places a structure with its start chunk at this block offset from the world spawn, under a mode's abandonment rules. */
    private static StructureStart place(ServerLevel level, ResourceKey<Structure> key, int dx, int dz, String mode,
            Consumer<BoundingBox> prepare) {
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(key);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        BlockPos at = level.getSharedSpawnPos().offset(dx, 0, dz);
        StructureStart start = structure.generate(level.registryAccess(), generator, generator.getBiomeSource(),
                level.getChunkSource().randomState(), level.getStructureManager(), level.getSeed(), new ChunkPos(at), 0,
                level, biome -> true);
        BoundingBox box = start.getBoundingBox();
        chunks(box).forEach(c -> {
            level.setChunkForced(c.x, c.z, true);
            level.getChunk(c.x, c.z);
        });
        prepare.accept(box);
        Abandonment.update(DifficultyModes.get().byIdOrDefault(mode));
        try {
            RandomSource random = RandomSource.create(7);
            chunks(box).forEach(c -> start.placeInChunk(level, level.structureManager(), generator, random,
                    new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(),
                            level.getMaxBuildHeight(), c.getMaxBlockZ()), c));
        } finally {
            Abandonment.update(DifficultyData.current(level.getServer()));
        }
        return start;
    }

    private static List<ChunkPos> chunks(BoundingBox box) {
        return ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4))
                .toList();
    }

    private static void release(ServerLevel level, BoundingBox box) {
        level.getEntities((net.minecraft.world.entity.Entity) null, aabb(box),
                e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(net.minecraft.world.entity.Entity::discard);
        chunks(box).forEach(c -> level.setChunkForced(c.x, c.z, false));
    }

    private static AABB aabb(BoundingBox box) {
        return new AABB(box.minX() - 8, box.minY() - 30, box.minZ() - 8, box.maxX() + 9, box.maxY() + 30, box.maxZ() + 9);
    }

    private static Map<String, Integer> count(ServerLevel level, BoundingBox box) {
        Map<String, Integer> out = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY() - 20, box.minZ(), box.maxX(), box.maxY() + 10, box.maxZ())) {
            BlockState s = level.getBlockState(pos);
            Block b = s.getBlock();
            if (b instanceof DoorBlock) out.merge("door", 1, Integer::sum);
            if (b instanceof TorchBlock) out.merge("torch", 1, Integer::sum);
            if (s.is(Tags.Blocks.GLASS_PANES)) out.merge("pane", 1, Integer::sum);
            if (b instanceof ChestBlock) out.merge("chest", 1, Integer::sum);
            if (b instanceof FarmBlock) out.merge("farmland", 1, Integer::sum);
            if (b instanceof CropBlock) out.merge("crop", 1, Integer::sum);
            if (b instanceof CropBlock && b != Blocks.WHEAT) out.merge("other crop", 1, Integer::sum);
            if (b == BtcfBlocks.get("loose_dirt")) out.merge("loose dirt", 1, Integer::sum);
            if (b == Blocks.COBBLESTONE || b == Blocks.OAK_PLANKS) out.merge("wall", 1, Integer::sum);
            if (b == Blocks.TNT) out.merge("tnt", 1, Integer::sum);
            if (b == Blocks.LADDER) out.merge("ladder", 1, Integer::sum);
            if (b == Blocks.ENCHANTING_TABLE) out.merge("table", 1, Integer::sum);
            if (b == BtcfBlocks.get("dragon_vessel")) out.merge("vessel", 1, Integer::sum);
        }
        return out;
    }

    private static int entities(ServerLevel level, BoundingBox box, Class<? extends net.minecraft.world.entity.Entity> type) {
        return level.getEntitiesOfClass(type, aabb(box)).size();
    }

    /** Hostile reaches 1500 blocks abandoned and 2000 partly; Standard has no abandoned villages at all. */
    @GameTest(batch = BATCH, template = "power_arena", timeoutTicks = 400)
    public static void villagesNearTheSpawnAreAbandonedInHostileOnly(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Consumer<BoundingBox> none = box -> {};
        BoundingBox lived = place(level, BuiltinStructures.VILLAGE_PLAINS, 700, -700, "btw:standard", none).getBoundingBox();
        BoundingBox partly = place(level, BuiltinStructures.VILLAGE_PLAINS, 1250, 1250, "btw:hostile", none).getBoundingBox();
        BoundingBox empty = place(level, BuiltinStructures.VILLAGE_PLAINS, -700, 700, "btw:hostile", none).getBoundingBox();
        h.runAfterDelay(60, () -> {
            try {
                Map<String, Integer> a = count(level, lived), b = count(level, partly), c = count(level, empty);
                String all = "lived in " + a + ", partly " + b + ", abandoned " + c;
                int aPeople = entities(level, lived, Villager.class), aZombies = entities(level, lived, ZombieVillager.class);
                int bPeople = entities(level, partly, Villager.class), bZombies = entities(level, partly, ZombieVillager.class);
                int cPeople = entities(level, empty, Villager.class), cZombies = entities(level, empty, ZombieVillager.class);
                System.out.println("[abandonment] " + all + "; villagers " + aPeople + "/" + bPeople + "/" + cPeople
                        + ", zombie villagers " + aZombies + "/" + bZombies + "/" + cZombies);
                for (String key : new String[] {"door", "torch", "farmland", "crop", "loose dirt"}) {
                    h.assertTrue(a.getOrDefault(key, 0) > 0, "a village far enough in Standard has " + key + ": " + all);
                }
                for (Map<String, Integer> fields : List.of(a, b)) {
                    h.assertTrue(fields.getOrDefault("loose dirt", 0) > fields.getOrDefault("farmland", 0),
                            "most plots are bare: " + all);
                    h.assertTrue(fields.getOrDefault("crop", 0) <= fields.getOrDefault("farmland", 0),
                            "no crop without its soil: " + all);
                }
                h.assertTrue(aPeople == 0 && aZombies > 0, "lived in by zombie villagers only: " + aPeople + " villagers, " + aZombies);
                h.assertTrue(level.getEntitiesOfClass(ZombieVillager.class, aabb(lived)).stream().allMatch(z ->
                        z.isPersistenceRequired() && VillageZombies.isFromVillage(z) && z.hasRestriction()
                                && BtcfInfo.MOD_ID.equals(BuiltInRegistries.VILLAGER_PROFESSION
                                        .getKey(z.getVillagerData().getProfession()).getNamespace())),
                        "who stay, keep to home and have a job each");
                h.assertTrue(b.getOrDefault("door", 0) > 0 && b.getOrDefault("crop", 0) > 0, "partly: doors and crops stay: " + all);
                for (String key : new String[] {"pane", "chest", "other crop"}) {
                    h.assertTrue(b.getOrDefault(key, 0) == 0, "partly: no " + key + ": " + all);
                }
                h.assertTrue(bPeople == 0 && bZombies > 0, "partly: zombie villagers, " + bPeople + " villagers, " + bZombies);
                for (String key : new String[] {"door", "torch", "pane", "chest", "farmland", "crop"}) {
                    h.assertTrue(c.getOrDefault(key, 0) == 0, "abandoned: no " + key + ": " + all);
                }
                h.assertTrue(c.getOrDefault("loose dirt", 0) > 0 && c.getOrDefault("wall", 0) > 0, "walls stand, fields are loose dirt: " + all);
                h.assertTrue(cPeople == 0 && cZombies < bZombies, "abandoned: hardly anyone, " + cPeople + " villagers, " + cZombies);
                h.assertTrue(entities(level, lived, IronGolem.class) + entities(level, partly, IronGolem.class) + entities(level, empty, IronGolem.class) == 0, "no golem");
            } finally {
                release(level, lived);
                release(level, partly);
                release(level, empty);
            }
            h.succeed();
        });
    }

    /** The flat test world is too low for a temple's shaft, so the temple gets a floor at y 0 to stand on. */
    private static Consumer<BoundingBox> raise(ServerLevel level) {
        return box -> {
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), 0, box.minZ(), box.maxX(), 0, box.maxZ())) {
                level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        };
    }

    /** A temple piece moves down onto the ground while it is placed; the start still remembers where it was planned. */
    private static BoundingBox temple(StructureStart start) {
        return start.getPieces().get(0).getBoundingBox();
    }

    private static List<ChestBlockEntity> chests(ServerLevel level, BoundingBox box) {
        return chunks(box).stream().flatMap(c -> level.getChunk(c.x, c.z).getBlockEntities().values().stream())
                .filter(e -> e instanceof ChestBlockEntity && box.inflatedBy(4).isInside(e.getBlockPos().atY(box.getCenter().getY())))
                .map(e -> (ChestBlockEntity) e).toList();
    }

    @GameTest(batch = BATCH, template = "power_arena", timeoutTicks = 100)
    public static void aDesertTempleNearTheSpawnIsLooted(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // 2000 * 0.6666 = 1333 blocks
        BoundingBox near = temple(place(level, BuiltinStructures.DESERT_PYRAMID, -640, -640, "btw:hostile", raise(level)));
        BoundingBox far = temple(place(level, BuiltinStructures.DESERT_PYRAMID, -1100, -1100, "btw:hostile", raise(level)));
        try {
            Map<String, Integer> a = count(level, near), b = count(level, far);
            h.assertTrue(a.getOrDefault("tnt", 0) == 0 && a.getOrDefault("table", 0) == 0, "looted: no TNT or table: " + a);
            h.assertTrue(a.getOrDefault("ladder", 0) == 14, "a ladder down the shaft: " + a);
            h.assertTrue(b.getOrDefault("tnt", 0) == 9 && b.getOrDefault("table", 0) == 1 && b.getOrDefault("ladder", 0) == 0,
                    "a far one is whole: " + b);
            List<ChestBlockEntity> looted = chests(level, near), whole = chests(level, far);
            h.assertTrue(looted.size() == 4 && whole.size() == 4, "four chests each: " + looted.size() + " " + whole.size());
            int items = 0;
            for (ChestBlockEntity chest : looted) {
                h.assertTrue(!chest.saveWithoutMetadata().contains("LootTable"), "already filled");
                int stacks = 0;
                for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                    ItemStack s = chest.getItem(slot);
                    if (s.isEmpty()) continue;
                    stacks++;
                    h.assertTrue(s.is(Items.BONE) || s.is(Items.ROTTEN_FLESH) || s.is(Items.SKELETON_SKULL) || s.is(Items.ENCHANTED_BOOK),
                            "only leftovers, found " + s);
                }
                h.assertTrue(stacks >= 1 && stacks <= 3, "one to three picks, " + stacks);
                items += stacks;
            }
            h.assertTrue(items >= 4, "something is left");
            for (ChestBlockEntity chest : whole) {
                h.assertTrue(chest.saveWithoutMetadata().getString("LootTable").equals("minecraft:chests/desert_pyramid"), "untouched");
            }
        } finally {
            release(level, near);
            release(level, far);
        }
        h.succeed();
    }

    @GameTest(batch = BATCH, template = "power_arena", timeoutTicks = 100)
    public static void aJungleTempleNearTheSpawnIsLooted(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BoundingBox near = temple(place(level, BuiltinStructures.JUNGLE_TEMPLE, 640, 640, "btw:hostile", raise(level)));
        BoundingBox far = temple(place(level, BuiltinStructures.JUNGLE_TEMPLE, 1100, -1100, "btw:hostile", raise(level)));
        try {
            Map<String, Integer> a = count(level, near), b = count(level, far);
            h.assertTrue(a.getOrDefault("vessel", 0) == 0, "looted: no vessel: " + a);
            h.assertTrue(b.getOrDefault("vessel", 0) == 1, "a far one has it: " + b);
            List<ChestBlockEntity> looted = chests(level, near);
            h.assertTrue(looted.size() == 2, "two chests, " + looted.size());
            for (ChestBlockEntity chest : looted) {
                for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                    ItemStack s = chest.getItem(slot);
                    h.assertTrue(s.isEmpty() || s.is(Items.BOWL) || s.is(Items.BOOK) || s.is(Items.ENCHANTED_BOOK),
                            "only leftovers, found " + s);
                }
                h.assertTrue(!chest.isEmpty(), "something is left");
            }
        } finally {
            release(level, near);
            release(level, far);
        }
        h.succeed();
    }

    @GameTest(batch = BATCH, template = "power_arena")
    public static void pumpkinsNearTheSpawnAreCarvedInHostileOnly(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        SimpleBlockConfiguration pumpkin = new SimpleBlockConfiguration(BlockStateProvider.simple(Blocks.PUMPKIN));
        BlockPos at = new BlockPos(2, 2, 2);
        try {
            for (String mode : new String[] {"btw:standard", "btw:hostile"}) {
                h.setBlock(at.below(), Blocks.GRASS_BLOCK);
                h.setBlock(at, Blocks.AIR);
                Abandonment.update(DifficultyModes.get().byIdOrDefault(mode));
                Feature.SIMPLE_BLOCK.place(pumpkin, level, level.getChunkSource().getGenerator(), RandomSource.create(1),
                        h.absolutePos(at));
                Block expected = mode.equals("btw:hostile") ? BtcfBlocks.get("carved_pumpkin") : Blocks.PUMPKIN;
                h.assertTrue(h.getBlockState(at).is(expected), mode + " places " + h.getBlockState(at));
            }
        } finally {
            Abandonment.update(DifficultyData.current(level.getServer()));
        }
        h.succeed();
    }

    /** BTW's temple lists, in vanilla's tables: gold gear, worn, and no diamonds, not even in the sand. */
    @GameTest(batch = BATCH, template = "power_arena")
    public static void templesHoldBtwLoot(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        Set<Item> desert = Set.of(Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS,
                Items.GOLDEN_SWORD, Items.EMERALD, Items.BONE, Items.ROTTEN_FLESH, Items.SKELETON_SKULL, Items.GOLDEN_HORSE_ARMOR,
                Items.ENCHANTED_BOOK, Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE);
        Set<Item> jungle = Set.of(Items.GOLDEN_PICKAXE, Items.GOLDEN_SHOVEL, Items.GOLDEN_AXE, Items.GOLDEN_HOE,
                BtcfItems.get("lightning_rod"), Items.EMERALD, Items.BOWL, Items.BOOK, Items.GOLDEN_HORSE_ARMOR, Items.ENCHANTED_BOOK,
                Items.WILD_ARMOR_TRIM_SMITHING_TEMPLATE);
        Map<String, Set<Item>> expected = Map.of("chests/desert_pyramid", desert, "chests/jungle_temple", jungle);
        expected.forEach((id, items) -> {
            LootTable table = level.getServer().getLootData().getLootTable(new ResourceLocation("minecraft", id));
            Set<Item> seen = new java.util.HashSet<>();
            int worn = 0;
            for (int i = 0; i < 600; i++) {
                for (ItemStack s : table.getRandomItems(params, i + 1L)) {
                    seen.add(s.getItem());
                    if (s.isDamaged()) worn++;
                }
            }
            h.assertTrue(seen.equals(items), id + " gives " + seen);
            h.assertTrue(worn > 0, id + " gear is used");
        });
        LootParams sand = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        LootTable dig = level.getServer().getLootData().getLootTable(new ResourceLocation("minecraft", "archaeology/desert_pyramid"));
        for (int i = 0; i < 300; i++) {
            for (ItemStack s : dig.getRandomItems(sand, i + 1L)) {
                h.assertTrue(!s.is(Items.DIAMOND), "no diamonds in the temple's sand");
            }
        }
        h.succeed();
    }

    @GameTest(batch = BATCH, template = "power_arena")
    public static void theRadiiFollowTheMode(GameTestHelper h) {
        double hostile = Abandonment.multiplierOf(DifficultyModes.get().byIdOrDefault("btw:hostile"));
        for (String mode : new String[] {"btw:standard", "btw:relaxed", "btw:classic"}) {
            h.assertTrue(Abandonment.multiplierOf(DifficultyModes.get().byIdOrDefault(mode)) == 0, mode + " has none");
        }
        h.assertTrue(Abandonment.villageLevel(1499, 0, hostile) == Abandonment.ABANDONED, "inside 1500");
        h.assertTrue(Abandonment.villageLevel(1501, 0, hostile) == Abandonment.PARTLY_ABANDONED, "inside 2000");
        h.assertTrue(Abandonment.villageLevel(0, 2001, hostile) == Abandonment.LIVED_IN, "outside");
        VillageProcessor lived = new VillageProcessor(Abandonment.LIVED_IN, true, 42);
        VillageProcessor partly = new VillageProcessor(Abandonment.PARTLY_ABANDONED, true, 42);
        BlockState carrots = ((CropBlock) Blocks.CARROTS).getStateForAge(3);
        int planted = 0;
        Map<Integer, Integer> ages = new HashMap<>();
        for (int x = 0; x < 2000; x++) {
            BlockPos cell = new BlockPos(x, 64, 3 * x);
            boolean soil = lived.change(Blocks.FARMLAND.defaultBlockState(), cell).is(Blocks.FARMLAND);
            BlockState kept = lived.change(carrots, cell.above());
            h.assertTrue(soil != kept.isAir(), "soil and crop agree at " + cell);
            if (!soil) continue;
            planted++;
            h.assertTrue(kept.is(Blocks.CARROTS), "the second crop stays in a lived in village");
            h.assertTrue(partly.change(carrots, cell.above()).is(Blocks.WHEAT), "and is wheat in a partly abandoned one");
            ages.merge(((CropBlock) Blocks.CARROTS).getAge(kept), 1, Integer::sum);
        }
        h.assertTrue(planted > 420 && planted < 580, "one plot in four, " + planted + " of 2000");
        h.assertTrue(ages.keySet().equals(java.util.Set.of(0, 5, 6, 7)), "BTW's growth stages: " + ages);
        h.assertTrue(lived.change(Blocks.GLASS_PANE.defaultBlockState(), BlockPos.ZERO).is(Blocks.GLASS_PANE), "windows stay");
        h.assertTrue(new VillageProcessor(Abandonment.ABANDONED, false, 0).change(Blocks.WATER.defaultBlockState(), BlockPos.ZERO)
                .is(Blocks.WATER), "only farm pieces lose their water");
        h.assertTrue(new VillageProcessor(Abandonment.ABANDONED, true, 0).change(Blocks.WATER.defaultBlockState(), BlockPos.ZERO)
                .isAir(), "a dry field");
        h.succeed();
    }
}
