package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.ArrayList;
import java.util.List;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.endgame.vessel.ArcaneVesselBlockEntity;
import io.github.neworangecatfish.btcf.heat.MortarApplication;
import io.github.neworangecatfish.btcf.worldgen.BrickAging;
import io.github.neworangecatfish.btcf.worldgen.SpawnerMoss;
import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareBlazes;
import io.github.neworangecatfish.btcf.nightmare.NightmareDrops;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.DesertPyramidPiece;
import net.minecraft.world.level.levelgen.structure.structures.SwampHutPiece;
import net.minecraft.world.level.levelgen.structure.structures.JungleTemplePiece;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Sources the obtainability check found missing: the fortress soulforge, the raw egg, dung and the later Nightmare ones. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ObtainSourceGameTests {
    private static final String BATCH = "obtainSources";

    @GameTest(template = "empty", batch = BATCH)
    public static void aFortressEntranceHoldsADormantSoulforge(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // the hall is 13 x 14 x 13: build it high above the test area and clear it again in the same tick
        BlockPos at = h.absolutePos(new BlockPos(0, 100, 0));
        BoundingBox box = new BoundingBox(at.getX(), at.getY(), at.getZ(), at.getX() + 12, at.getY() + 13, at.getZ() + 12);
        NetherFortressPieces.CastleEntrance hall =
                new NetherFortressPieces.CastleEntrance(0, level.random, box, Direction.SOUTH);
        hall.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.random, box,
                new ChunkPos(at), at);
        boolean forge = level.getBlockState(at.offset(5, 6, 6)).is(BtcfBlocks.get("dormand_soulforge"));
        boolean lava = level.getBlockState(at.offset(6, 5, 6)).is(Blocks.LAVA);
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        h.assertTrue(lava, "the lava well is where BTW's layout expects it");
        h.assertTrue(forge, "no dormant soulforge beside the lava well");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aBrokenThrownEggLeavesARawEgg(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos floor = new BlockPos(1, 0, 1);
        h.setBlock(floor, Blocks.STONE);
        Vec3 above = Vec3.atBottomCenterOf(h.absolutePos(floor.above(2)));
        // one in eight hatches, so all thirty hatching is practically impossible
        for (int i = 0; i < 30; i++) {
            level.addFreshEntity(new ThrownEgg(level, above.x, above.y, above.z));
        }
        AABB near = new AABB(h.absolutePos(floor)).inflate(3);
        h.succeedWhen(() -> {
            h.assertTrue(level.getEntitiesOfClass(ThrownEgg.class, near).isEmpty(), "eggs still falling");
            boolean raw = level.getEntitiesOfClass(ItemEntity.class, near).stream()
                    .anyMatch(e -> e.getItem().is(BtcfItems.get("raw_egg")));
            h.assertTrue(raw, "no raw egg was left");
            level.getEntitiesOfClass(Chicken.class, near).forEach(Entity::discard);
            level.getEntitiesOfClass(ItemEntity.class, near).forEach(Entity::discard);
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aWolfLeavesDungBehindIt(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 0, 1), Blocks.STONE);
        Wolf wolf = h.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(1, 1, 1));
        wolf.yBodyRot = 0.0F;
        h.assertTrue(AnimalEvents.dropDung(wolf), "nothing was in the way");
        h.assertItemEntityPresent(BtcfItems.get("dung"), new BlockPos(1, 1, 0), 1.5D);
        h.killAllEntitiesOfClass(ItemEntity.class);
        wolf.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "obtainTemple")
    public static void aDesertTempleHoldsAnEnchantingTable(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // far from every other test: the temple settles on the ground and is 21 blocks wide
        BlockPos at = h.absolutePos(BlockPos.ZERO).offset(4000, 0, 4000);
        // load the ground first: a chunk that is not there yet reports height -64 and the temple can end up under the world
        for (int cx = (at.getX() - 1) >> 4; cx <= (at.getX() + 21) >> 4; cx++) {
            for (int cz = (at.getZ() - 1) >> 4; cz <= (at.getZ() + 21) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        DesertPyramidPiece temple = new DesertPyramidPiece(level.random, at.getX(), at.getZ());
        BoundingBox box = new BoundingBox(at.getX() - 1, level.getMinBuildHeight(), at.getZ() - 1,
                at.getX() + 21, level.getMaxBuildHeight() - 1, at.getZ() + 21);
        temple.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.random, box,
                new ChunkPos(at), at);
        BoundingBox built = temple.getBoundingBox();
        BlockPos middle = new BlockPos(built.minX() + 10, built.minY() + 1, built.minZ() + 10);
        h.assertTrue(level.getBlockState(middle).is(Blocks.ENCHANTING_TABLE), "no enchanting table at " + middle);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "obtainHut")
    public static void aWitchHutHoldsABrewingStand(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(BlockPos.ZERO).offset(4800, 0, 4800);
        for (int cx = (at.getX() - 1) >> 4; cx <= (at.getX() + 10) >> 4; cx++) {
            for (int cz = (at.getZ() - 1) >> 4; cz <= (at.getZ() + 10) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        SwampHutPiece hut = new SwampHutPiece(level.random, at.getX(), at.getZ());
        BoundingBox box = new BoundingBox(at.getX() - 1, level.getMinBuildHeight(), at.getZ() - 1,
                at.getX() + 10, level.getMaxBuildHeight() - 1, at.getZ() + 10);
        hut.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.random, box,
                new ChunkPos(at), at);
        BoundingBox built = hut.getBoundingBox();
        boolean stand = BlockPos.betweenClosedStream(built).anyMatch(p -> level.getBlockState(p).is(Blocks.BREWING_STAND));
        h.assertTrue(stand, "no brewing stand in " + built);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "obtainJungle")
    public static void aJungleTempleHoldsAVesselAndACrank(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(BlockPos.ZERO).offset(4400, 0, 4400);
        for (int cx = (at.getX() - 1) >> 4; cx <= (at.getX() + 16) >> 4; cx++) {
            for (int cz = (at.getZ() - 1) >> 4; cz <= (at.getZ() + 16) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        JungleTemplePiece temple = new JungleTemplePiece(level.random, at.getX(), at.getZ());
        BoundingBox box = new BoundingBox(at.getX() - 1, level.getMinBuildHeight(), at.getZ() - 1,
                at.getX() + 16, level.getMaxBuildHeight() - 1, at.getZ() + 16);
        temple.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.random, box,
                new ChunkPos(at), at);
        BoundingBox built = temple.getBoundingBox();
        ArcaneVesselBlockEntity vessel = null;
        int cranks = 0;
        for (BlockPos p : BlockPos.betweenClosed(built.minX(), built.minY(), built.minZ(), built.maxX(), built.maxY(), built.maxZ())) {
            if (level.getBlockEntity(p) instanceof ArcaneVesselBlockEntity v) vessel = v;
            if (level.getBlockState(p).is(BtcfBlocks.get("hand_crank"))) cranks++;
        }
        h.assertTrue(vessel != null, "no vessel in the temple");
        h.assertTrue(cranks == 1, "expected one hand crank, found " + cranks);
        h.assertTrue(vessel.regularXp() >= 200 && vessel.regularXp() < 256, "vessel holds " + vessel.regularXp());
        h.succeed();
    }

    @GameTest(template = "empty", batch = "obtainStrata")
    public static void aSpawnerTurnsCobblestoneMossy(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        h.assertTrue(SpawnerMoss.map().size() == 8, "pairs that resolve: " + SpawnerMoss.map().size());
        // high above the test area, a room of cobblestone around a spawner, all cleared again in the same tick
        BlockPos spawner = h.absolutePos(new BlockPos(0, 60, 0));
        level.setBlock(spawner, Blocks.SPAWNER.defaultBlockState(), 2);
        List<BlockPos> room = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(spawner.offset(-4, -1, -4), spawner.offset(4, 4, 4))) {
            if (p.equals(spawner)) continue;
            room.add(p.immutable());
            level.setBlock(p, Blocks.COBBLESTONE.defaultBlockState(), 2);
        }
        SpawnerBlockEntity be = (SpawnerBlockEntity) level.getBlockEntity(spawner);
        // 40000 ticks make about 33 tries, so finding none is practically impossible
        for (int i = 0; i < 40000; i++) {
            SpawnerBlockEntity.serverTick(level, spawner, level.getBlockState(spawner), be);
        }
        boolean mossy = room.stream().anyMatch(p -> level.getBlockState(p).is(Blocks.MOSSY_COBBLESTONE));
        room.forEach(p -> level.setBlock(p, Blocks.AIR.defaultBlockState(), 2));
        level.setBlock(spawner, Blocks.AIR.defaultBlockState(), 2);
        h.assertTrue(mossy, "no cobblestone turned mossy");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "obtainStrata")
    public static void stoneBricksAgeUnderWaterAndLava(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        h.assertTrue(BrickAging.map().size() == 4, "kinds that resolve: " + BrickAging.map().size());
        BlockPos at = h.absolutePos(new BlockPos(0, 60, 0));
        int y = 0;
        for (Block brick : BrickAging.map().keySet()) {
            BlockPos pos = at.above(y += 4);
            BlockState state = brick.defaultBlockState();
            h.assertTrue(state.isRandomlyTicking(), brick + " does not tick");
            level.setBlock(pos, state, 2);
            Block[] aged = BrickAging.map().get(brick);
            for (int liquid = 0; liquid < 2; liquid++) {
                level.setBlock(pos.above(), (liquid == 0 ? Blocks.WATER : Blocks.LAVA).defaultBlockState(), 2);
                BlockState to = BrickAging.aged(level, pos, state);
                h.assertTrue(to != null && to.is(aged[liquid]), brick + " under liquid " + liquid + " gives " + to);
                // a solid block underneath holds it together
                level.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 2);
                h.assertTrue(BrickAging.aged(level, pos, state) == null, brick + " ages on solid ground");
                level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), 2);
            }
            // the random tick itself, 1 in 15: 600 goes make a miss practically impossible
            for (int i = 0; i < 600 && level.getBlockState(pos).is(brick); i++) {
                level.getBlockState(pos).randomTick(level, pos, level.random);
            }
            boolean cracked = level.getBlockState(pos).is(aged[1]);
            level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            h.assertTrue(cracked, brick + " never cracked under lava");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "obtainStrata")
    public static void mortarKnowsTheDeepslateLooseBlocks(GameTestHelper h) {
        for (String name : new String[] {"loose_cobbled_deepslate", "loose_cobbled_deepslate_slab", "loose_cobbled_deepslate_stairs",
                "loose_deepslate_brick", "loose_deepslate_brick_slab", "loose_deepslate_brick_stairs"}) {
            h.assertTrue(MortarApplication.map().containsKey(BtcfBlocks.get(name)), "mortar does nothing to " + name);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "obtainNightmare")
    public static void shadowRodsWitherSoulsAndRefinedDiamondHaveASource(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        try {
            NightmareState.forceEnabled(true);
            NightmareState.force(NightmareStage.POST_DRAGON, false, false);
            for (String name : new String[] {"nightmare_refined_diamond_ingot", "nightmare_elemental_rod"}) {
                h.assertTrue(NightmareRecipeSwap.visibleRecipes(true).stream()
                        .anyMatch(r -> r.getId().equals(new ResourceLocation(BtcfInfo.MOD_ID, name))), "no recipe " + name);
            }
            // a Shadow Blaze from before the eclipse, still alive during it
            var blaze = EntityType.BLAZE.create(level);
            NightmareBlazes.become(blaze, NightmareBlazes.SHADOW);
            NightmareState.force(NightmareStage.POST_DRAGON, false, true);
            boolean rod = false;
            for (int i = 0; i < 100 && !rod; i++) {
                rod = NightmareDrops.eclipseDrops(blaze, 3).stream().anyMatch(s -> s.is(NightmareItems.SHADOW_ROD.get()));
            }
            h.assertTrue(rod, "a shadow blaze never dropped its rod");
            // never added to the level: a real Wither would move the world on
            var drops = new ArrayList<ItemEntity>();
            var wither = EntityType.WITHER.create(level);
            NightmareDrops.witherSoulDrop(new LivingDropsEvent(wither, level.damageSources().generic(), drops, 0, false));
            h.assertTrue(drops.size() == 1 && drops.get(0).getItem().is(NightmareItems.WITHER_SOUL.get()), "no wither soul");
        } finally {
            NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
            NightmareState.forceEnabled(null);
        }
        h.succeed();
    }

    /** Owner, 2026-12-25: the Eye of Ender comes from the librarian, so no recipe (a Tinkers cast, for one) makes it. */
    @GameTest(template = "empty", batch = "obtainEye")
    public static void noRecipeMakesAnEyeOfEnder(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        var making = h.getLevel().getRecipeManager().getRecipes().stream()
                .filter(r -> r.getResultItem(access).is(net.minecraft.world.item.Items.ENDER_EYE))
                .map(r -> r.getId().toString()).toList();
        h.assertTrue(making.isEmpty(), "recipes that make an Eye of Ender: " + making);
        h.assertTrue(h.getLevel().getRecipeManager()
                .byKey(new ResourceLocation("tconstruct", "smeltery/casting/ender/eye")).isEmpty(), "the Tinkers cast is back");
        h.succeed();
    }
}
