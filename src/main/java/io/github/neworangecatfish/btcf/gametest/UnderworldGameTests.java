package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.underworld.RitualRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.underworld.PortalCoreBlockEntity;
import io.github.neworangecatfish.btcf.underworld.RiftEntity;
import io.github.neworangecatfish.btcf.underworld.UnderworldBlocks;
import io.github.neworangecatfish.btcf.underworld.UnderworldFeatures;
import io.github.neworangecatfish.btcf.underworld.UnderworldPlants;
import io.github.neworangecatfish.btcf.underworld.UnderworldTravel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

/**
 * The Underworld: its dimension and ground, the ritual at the altar, and the rift both ways. The altar is built high above
 * the test area, under open sky. Evidence level: server tick, no client.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class UnderworldGameTests {
    private static final BlockPos CORE = new BlockPos(1, 30, 1);

    private static final java.util.Set<BlockPos> ALTARS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static PortalCoreBlockEntity buildAltar(GameTestHelper h) {
        ALTARS.add(h.absolutePos(CORE));
        Block steel = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("btcf", "soulforged_steel_block"));
        for (int[] o : RitualRules.steelOffsets()) {
            h.setBlock(CORE.offset(o[0], o[1], o[2]), steel);
        }
        h.setBlock(CORE, UnderworldBlocks.PORTAL_CORE.get());
        return (PortalCoreBlockEntity) h.getBlockEntity(CORE);
    }

    /** A player the server can move between worlds: its connection takes the packets and drops them. */
    private static ServerPlayer join(ServerLevel level, String name) {
        var server = level.getServer();
        ServerPlayer player = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), name));
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var channel = new io.netty.channel.embedded.EmbeddedChannel();
        channel.pipeline().addLast("packet_handler", conn);
        channel.pipeline().fireChannelActive();
        channel.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, player);
        return player;
    }

    /**
     * Does a little of another world's chunk work. A test run never has time to spare between ticks, so the server would
     * otherwise leave a far chunk half loaded for a long while.
     */
    private static void pump(ServerLevel level) {
        for (int i = 0; i < 200 && level.getChunkSource().pollTask(); i++) {
            // each call runs one queued task
        }
        java.util.concurrent.locks.LockSupport.parkNanos(2_000_000L);
    }

    private static void clear(GameTestHelper h) {
        h.setBlock(CORE, Blocks.AIR);
        for (int[] o : RitualRules.steelOffsets()) {
            h.setBlock(CORE.offset(o[0], o[1], o[2]), Blocks.AIR);
        }
        AABB around = new AABB(h.absolutePos(CORE)).inflate(24.0);
        h.getLevel().getEntitiesOfClass(RiftEntity.class, around).forEach(Entity::discard);
        NightmareState.forceEnabled(null);
        calm(h.getLevel());
    }

    /** The ritual's storm does not end by itself here (the weather cycle is off) and would rain on later tests. */
    private static void calm(ServerLevel level) {
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0.0F);
        level.setThunderLevel(0.0F);
    }

    /** Also when a test failed half way: take the cores away, so no altar goes on calling storms. */
    private static void afterRitual(ServerLevel level) {
        ALTARS.forEach(core -> level.setBlock(core, Blocks.AIR.defaultBlockState(), 3));
        ALTARS.clear();
        NightmareState.forceEnabled(null);
        calm(level);
    }

    @net.minecraft.gametest.framework.AfterBatch(batch = "underworldRitual")
    public static void afterRitualBatch(ServerLevel level) {
        afterRitual(level);
    }

    @net.minecraft.gametest.framework.AfterBatch(batch = "underworldWaves")
    public static void afterWavesBatch(ServerLevel level) {
        afterRitual(level);
    }

    @net.minecraft.gametest.framework.AfterBatch(batch = "underworldBroken")
    public static void afterBrokenBatch(ServerLevel level) {
        afterRitual(level);
    }

    @net.minecraft.gametest.framework.AfterBatch(batch = "underworldRift")
    public static void afterRiftBatch(ServerLevel level) {
        afterRitual(level);
    }

    /** Waits for the altar to be seen, then puts the Wither Soul in. */
    private static void start(GameTestHelper h, PortalCoreBlockEntity core, Runnable then) {
        h.runAfterDelay(45, () -> {
            h.assertTrue(core.state() == PortalCoreBlockEntity.State.IDLE, "a whole altar waits, was " + core.state());
            NightmareState.forceEnabled(true);
            h.assertTrue(!core.insert(h.getLevel(), new ItemStack(NightmareItems.OBSIDIAN_SHARD.get())), "only a Wither Soul starts it");
            h.assertTrue(core.insert(h.getLevel(), new ItemStack(NightmareItems.WITHER_SOUL.get())), "the Wither Soul starts it");
            then.run();
        });
    }

    @GameTest(template = "empty", batch = "underworldGround")
    public static void theUnderworldHasItsOwnGround(GameTestHelper h) {
        ServerLevel under = h.getLevel().getServer().getLevel(UnderworldTravel.UNDERWORLD);
        h.assertTrue(under != null, "the Underworld dimension exists");
        BlockPos top = UnderworldTravel.surface(under, 3000, 3000);
        h.assertTrue(top.getY() > 40 && top.getY() < 240, "there is ground, at " + top.getY());
        h.assertTrue(under.getBlockState(top.below()).is(UnderworldBlocks.UNDER_GRASS.get()),
                "undergrass on top, was " + under.getBlockState(top.below()));
        h.assertTrue(under.getBlockState(top.below(2)).is(UnderworldBlocks.UNDER_DIRT.get()), "underdirt below it");
        h.assertTrue(under.getBlockState(new BlockPos(3000, 0, 3000)).is(Blocks.BEDROCK), "bedrock floor");
        h.assertTrue(under.getBlockState(new BlockPos(3000, 12, 3000)).is(UnderworldBlocks.UNDERROCK.get()), "underrock deep down");
        h.assertTrue(under.getBlockState(new BlockPos(3000, 60, 3000)).is(UnderworldBlocks.UNDERCOBBLE.get()), "undercobble above it");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "underworldRitual", timeoutTicks = 200)
    public static void aWitherSoulOpensARiftWhenTheTimeIsUp(GameTestHelper h) {
        PortalCoreBlockEntity core = buildAltar(h);
        start(h, core, () -> {
            h.assertTrue(core.state() == PortalCoreBlockEntity.State.ACTIVE, "the ritual runs");
            core.skipTo(RitualRules.DURATION - 3, RitualRules.waves());
            h.runAfterDelay(8, () -> {
                h.assertTrue(core.state() == PortalCoreBlockEntity.State.COMPLETE, "complete, was " + core.state());
                var rifts = h.getLevel().getEntitiesOfClass(RiftEntity.class, new AABB(h.absolutePos(CORE)).inflate(8.0));
                h.assertTrue(rifts.size() == 1, "one rift above the core, found " + rifts.size());
                clear(h);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "underworldWaves", timeoutTicks = 200)
    public static void theRitualWaitsForTheWaveToDie(GameTestHelper h) {
        PortalCoreBlockEntity core = buildAltar(h);
        start(h, core, () -> {
            core.skipTo(19, 0);
            h.runAfterDelay(2, () -> {
                var ids = core.waveMobs();
                h.assertTrue(ids.size() == RitualRules.waveSize(0), "the first wave has five mobs, had " + ids.size());
                core.skipTo(RitualRules.DURATION, RitualRules.waves());
                h.runAfterDelay(3, () -> {
                    h.assertTrue(core.state() == PortalCoreBlockEntity.State.ACTIVE, "living mobs hold the ritual open");
                    ids.forEach(id -> {
                        Entity mob = h.getLevel().getEntity(id);
                        if (mob != null) {
                            mob.discard();
                        }
                    });
                    h.runAfterDelay(3, () -> {
                        h.assertTrue(core.state() == PortalCoreBlockEntity.State.COMPLETE, "complete when they are gone");
                        clear(h);
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", batch = "underworldBroken", timeoutTicks = 200)
    public static void breakingTheAltarFailsTheRitual(GameTestHelper h) {
        PortalCoreBlockEntity core = buildAltar(h);
        start(h, core, () -> {
            h.setBlock(CORE.below(), Blocks.AIR);
            h.runAfterDelay(RitualRules.CHECK_INTERVAL + 2, () -> {
                h.assertTrue(core.state() == PortalCoreBlockEntity.State.FAILED, "failed, was " + core.state());
                h.assertTrue(h.getBlockState(CORE).is(UnderworldBlocks.PORTAL_CORE.get()), "the blast breaks no blocks");
                clear(h);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "underworldRift", timeoutTicks = 200)
    public static void aRiftCarriesAPlayerThereAndBack(GameTestHelper h) {
        ServerLevel over = h.getLevel();
        var server = over.getServer();
        ServerPlayer player = join(over, "btcf-rift");
        RiftEntity rift = UnderworldBlocks.RIFT.get().create(over);
        RiftEntity[] twin = new RiftEntity[1];
        Runnable cleanUp = () -> {
            server.getPlayerList().remove(player);
            rift.discard();
            if (twin[0] != null) {
                twin[0].discard();
            }
            h.setBlock(new BlockPos(3, 29, 1), Blocks.AIR);
        };
        Vec3 at = h.absoluteVec(new Vec3(1.5, 30.0, 1.5));
        rift.moveTo(at.x, at.y, at.z);
        over.addFreshEntity(rift);
        // a floor beside the rift to step out on when coming back
        h.setBlock(new BlockPos(3, 29, 1), Blocks.STONE);
        ServerLevel under = server.getLevel(UnderworldTravel.UNDERWORLD);
        h.startSequence().thenExecute(() -> {
            h.assertTrue(rift.cross(player), "the way down is open");
            h.assertTrue(player.level() == under, "the player is in the Underworld");
            h.assertTrue(UnderworldTravel.inBlightlands(under, player.getBlockX(), player.getBlockZ()), "in the Blightlands");
            h.assertTrue(under.getBlockState(player.blockPosition().below()).is(UnderworldBlocks.UNDERCOBBLE.get()),
                    "on the new landing");
        }).thenWaitUntil(() -> {
            // the far chunk shows its entities once it is fully there, which can take a few ticks
            pump(under);
            var twins = under.getEntitiesOfClass(RiftEntity.class, new AABB(rift.target()).inflate(8.0));
            h.assertTrue(twins.size() == 1 && twins.get(0).destination() == Level.OVERWORLD, "a twin leads back");
            twin[0] = twins.get(0);
        }).thenExecute(() -> {
            try {
                h.assertTrue(twin[0].link().equals(rift.link()) && twin[0].target().equals(rift.blockPosition()),
                        "to where the first one is");
                h.assertTrue(twin[0].cross(player), "the way back is open");
                h.assertTrue(player.level() == over && player.blockPosition().closerThan(rift.blockPosition(), 6.0),
                        "back beside the first rift");
            } finally {
                cleanUp.run();
            }
        }).thenSucceed();
    }

    private static final String[] BIOMES = {"blightlands", "highlands", "flower_fields", "shadow_realm", "underhell"};

    @GameTest(template = "empty", batch = "underworldLanding", timeoutTicks = 200)
    public static void aRiftFromAboveOnlyLandsInTheBlightlands(GameTestHelper h) {
        ServerLevel under = h.getLevel().getServer().getLevel(UnderworldTravel.UNDERWORLD);
        var found = findBiomes(under, new java.util.HashMap<>());
        for (String biome : new String[]{"shadow_realm", "underhell", "flower_fields"}) {
            int[] from = found.get(biome);
            h.assertTrue(from != null, "a column of " + biome);
            BlockPos at = UnderworldTravel.blightlandsLanding(under, from[0], from[1]);
            h.assertTrue(at != null, "a landing from " + biome);
            h.assertTrue(UnderworldTravel.inBlightlands(under, at.getX(), at.getZ()), "Blightlands from " + biome);
            var floor = under.getBlockState(at.below());
            h.assertTrue(floor.is(UnderworldBlocks.UNDER_GRASS.get()) || floor.is(UnderworldBlocks.FLOWER_DIRT.get())
                    || floor.is(UnderworldBlocks.UNDERCOBBLE.get()) || floor.is(UnderworldBlocks.UNDERSTONE.get()),
                    "on Underworld ground, not " + floor);
        }
        h.succeed();
    }

    /** A column of each Underworld biome, found by asking the biome source over a wide grid. */
    private static java.util.Map<String, int[]> findBiomes(ServerLevel under, java.util.Map<String, Integer> counts) {
        var source = under.getChunkSource().getGenerator().getBiomeSource();
        var sampler = under.getChunkSource().randomState().sampler();
        java.util.Map<String, int[]> found = new java.util.HashMap<>();
        for (int x = -12000; x <= 12000; x += 160) {
            for (int z = -12000; z <= 12000; z += 160) {
                String name = biomeName(source.getNoiseBiome(x >> 2, 25, z >> 2, sampler));
                counts.merge(name, 1, Integer::sum);
                if (!found.containsKey(name) && name.equals(biomeName(source.getNoiseBiome((x + 24) >> 2, 25, (z + 24) >> 2, sampler)))
                        && name.equals(biomeName(source.getNoiseBiome((x - 24) >> 2, 25, (z - 24) >> 2, sampler)))) {
                    found.put(name, new int[] {x, z});
                }
            }
        }
        return found;
    }

    private static String biomeName(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome) {
        return biome.unwrapKey().map(k -> k.location().getPath().replace("underworld_", "")).orElse("?");
    }

    @GameTest(template = "empty", batch = "underworldBiomes", timeoutTicks = 400)
    public static void theFiveBiomesHaveTheirOwnGround(GameTestHelper h) {
        ServerLevel under = h.getLevel().getServer().getLevel(UnderworldTravel.UNDERWORLD);
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        java.util.Map<String, int[]> found = findBiomes(under, counts);
        int all = counts.values().stream().mapToInt(Integer::intValue).sum();
        for (String name : BIOMES) {
            int share = 100 * counts.getOrDefault(name, 0) / all;
            h.assertTrue(share >= 8 && share <= 40, name + " takes a fair share of the land, was " + share + "% " + counts);
            h.assertTrue(found.containsKey(name), "a patch of " + name + " was found");
        }
        java.util.Map<String, Block> ground = java.util.Map.of("blightlands", UnderworldBlocks.UNDER_GRASS.get(),
                "highlands", UnderworldBlocks.UNDERCOBBLE.get(), "flower_fields", UnderworldBlocks.FLOWER_GRASS.get(),
                "shadow_realm", UnderworldBlocks.VOID_STONE.get(), "underhell", UnderworldBlocks.HELLSTONE.get());
        java.util.Map<String, Integer> heights = new java.util.HashMap<>();
        for (String name : BIOMES) {
            int[] at = found.get(name);
            var chunk = under.getChunk(at[0] >> 4, at[1] >> 4);
            int hits = 0;
            int top = 0;
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos((at[0] >> 4 << 4) + x, 255, (at[1] >> 4 << 4) + z);
                    while (p.getY() > 6 && !chunk.getBlockState(p).is(ground.get(name))) p.move(0, -1, 0);
                    if (p.getY() > 6) {
                        hits++;
                        top = Math.max(top, p.getY());
                    }
                }
            }
            h.assertTrue(hits > 100, name + " is covered in its own ground, " + hits + " of 256 columns");
            heights.put(name, top);
            var deep = chunk.getBlockState(new BlockPos(at[0], 30, at[1]));
            h.assertTrue(deep.is(UnderworldBlocks.UNDERROCK.get()) || deep.isAir() || !deep.getFluidState().isEmpty(),
                    "underrock below height 48 in " + name + ", was " + deep);
        }
        h.assertTrue(heights.get("highlands") > heights.get("flower_fields") + 20, "the highlands stand high: " + heights);
        h.succeed();
    }

    /** A patch of ground for a tree, high above the test area. */
    private static BlockPos plot(GameTestHelper h, Block ground) {
        BlockPos base = new BlockPos(1, 30, 1);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) h.setBlock(base.offset(x, -1, z), ground);
        }
        return base;
    }

    private static int count(GameTestHelper h, BlockPos around, Block block, boolean remove) {
        int found = 0;
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-7, -1, -7), around.offset(7, 24, 7))) {
            if (h.getLevel().getBlockState(p).is(block)) found++;
        }
        if (remove) {
            for (BlockPos p : BlockPos.betweenClosed(around.offset(-7, -1, -7), around.offset(7, 24, 7))) {
                h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        return found;
    }

    private static boolean grow(GameTestHelper h, net.minecraft.world.level.levelgen.feature.Feature<
            net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration> tree, BlockPos at) {
        return tree.place(net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.INSTANCE,
                h.getLevel(), h.getLevel().getChunkSource().getGenerator(), h.getLevel().getRandom(), h.absolutePos(at));
    }

    @GameTest(template = "empty", batch = "underworldTrees")
    public static void theUnderworldsTreesGrowOnTheirOwnGround(GameTestHelper h) {
        BlockPos at = plot(h, UnderworldBlocks.FLOWER_GRASS.get());
        h.assertTrue(grow(h, UnderworldFeatures.TULIP.get(), at), "a giant tulip grows on flower grass");
        h.assertTrue(count(h, h.absolutePos(at), UnderworldBlocks.PLANT_MATTER.get(), false) >= 7, "it has a stem");
        h.assertTrue(count(h, h.absolutePos(at), UnderworldBlocks.GOLD_LEAVES.get(), true) > 20, "and a golden head");

        plot(h, UnderworldBlocks.FLOWER_GRASS.get());
        h.assertTrue(grow(h, UnderworldFeatures.BULB.get(), at), "a giant bulb grows too");
        h.assertTrue(count(h, h.absolutePos(at), UnderworldBlocks.GOLD_LEAVES.get(), true) > 50, "with a ball of leaves");

        plot(h, UnderworldBlocks.VOID_STONE.get());
        h.assertTrue(grow(h, UnderworldFeatures.VOID_TREE.get(), at), "a void tree grows on void stone");
        h.assertTrue(count(h, h.absolutePos(at), UnderworldBlocks.VOID_LOG.get(), false) >= 11, "trunk and branches");
        h.assertTrue(count(h, h.absolutePos(at), UnderworldBlocks.SHADOW_LEAVES.get(), true) > 3, "tufts of shadow leaves");

        plot(h, UnderworldBlocks.HELLSTONE.get());
        h.assertTrue(grow(h, UnderworldFeatures.HELL_TREE.get(), at), "a hell tree grows on hellstone");
        Block bloodWood = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("btcf", "blood_wood_log"));
        h.assertTrue(count(h, h.absolutePos(at), bloodWood, true) >= 4, "of blood wood");

        plot(h, Blocks.STONE);
        h.assertTrue(!grow(h, UnderworldFeatures.TULIP.get(), at) && !grow(h, UnderworldFeatures.VOID_TREE.get(), at)
                && !grow(h, UnderworldFeatures.HELL_TREE.get(), at), "none of them grows on stone");
        count(h, h.absolutePos(at), Blocks.STONE, true);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "underworldPlants", timeoutTicks = 200)
    public static void blightFruitIsPickedAndTheBushStays(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 2, 1);
        h.setBlock(at.below(), UnderworldBlocks.UNDER_GRASS.get());
        h.setBlock(at, UnderworldBlocks.BLIGHT_FRUIT_BUSH.get().defaultBlockState()
                .setValue(UnderworldPlants.BlightFruitBushBlock.AGE, 3));
        net.minecraft.world.entity.player.Player player = h.makeMockPlayer();
        BlockPos abs = h.absolutePos(at);
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false);
        h.getLevel().getBlockState(abs).use(h.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        h.assertTrue(h.getBlockState(at).getValue(UnderworldPlants.BlightFruitBushBlock.AGE) == 0, "picking leaves a bare bush");
        h.assertItemEntityPresent(UnderworldBlocks.BLIGHT_FRUIT.get(), at, 2.0);
        h.assertTrue(UnderworldBlocks.BLIGHT_FRUIT.get().getDefaultInstance().isEdible(), "the fruit is food");
        h.assertTrue(UnderworldPlants.LucidBloomBlock.opens(12000) && !UnderworldPlants.LucidBloomBlock.opens(6000),
                "the lucid bloom opens at dusk");
        h.getEntities(net.minecraft.world.entity.EntityType.ITEM, at, 3.0).forEach(Entity::discard);
        h.setBlock(at.below(), Blocks.STONE);
        h.assertBlockPresent(Blocks.AIR, at);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "underworldShrub", timeoutTicks = 200)
    public static void aVoidShrubHurtsWhatStandsInIt(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 2, 1);
        h.setBlock(at.below(), UnderworldBlocks.UNDER_GRASS.get());
        h.setBlock(at, UnderworldBlocks.VOID_SHRUB.get());
        var pig = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, at);
        float before = pig.getHealth();
        h.succeedWhen(() -> {
            h.assertTrue(pig.getHealth() < before, "the shrub hurts");
            pig.discard();
        });
    }

    @GameTest(template = "empty", batch = "underworldSwaps")
    public static void theRitualsMobsAreNotSwappedForOtherKinds(GameTestHelper h) {
        NightmareState.forceEnabled(true);
        NightmareState.force(io.github.neworangecatfish.btcf.core.nightmare.NightmareStage.POST_DRAGON, true, false);
        int kept = 0;
        for (int i = 0; i < 60; i++) {
            net.minecraft.world.entity.EntityType<?>[] kinds = {net.minecraft.world.entity.EntityType.SKELETON,
                    net.minecraft.world.entity.EntityType.SPIDER, net.minecraft.world.entity.EntityType.ZOMBIE};
            Entity mob = kinds[i % 3].create(h.getLevel());
            mob.getPersistentData().putBoolean(PortalCoreBlockEntity.WAVE_TAG, true);
            mob.moveTo(Vec3.atCenterOf(h.absolutePos(new BlockPos(1, 30, 1))));
            if (h.getLevel().addFreshEntity(mob)) kept++;
            mob.discard();
        }
        NightmareState.force(io.github.neworangecatfish.btcf.core.nightmare.NightmareStage.PRE_HARDMODE, false, false);
        NightmareState.forceEnabled(null);
        h.assertTrue(kept == 60, "every ritual mob joins as itself, " + kept + " of 60 did");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "underworldFarRitual")
    public static void aRitualWaitsUntilItsMobsAreLoaded(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // far off, where the block loads at once and the entities only later
        BlockPos far = new BlockPos(204_800, 120, 204_800);
        level.getChunk(far.getX() >> 4, far.getZ() >> 4);
        level.setBlock(far, UnderworldBlocks.PORTAL_CORE.get().defaultBlockState(), 2);
        PortalCoreBlockEntity core = (PortalCoreBlockEntity) level.getBlockEntity(far);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("State", "ACTIVE");
        tag.putInt("RitualTicks", RitualRules.DURATION + 1);
        tag.putInt("Waves", RitualRules.waves());
        net.minecraft.nbt.ListTag mobs = new net.minecraft.nbt.ListTag();
        mobs.add(net.minecraft.nbt.NbtUtils.createUUID(UUID.randomUUID()));
        tag.put("WaveMobs", mobs);
        core.load(tag);
        core.tick(level);
        PortalCoreBlockEntity.State state = core.state();
        int ticks = core.ritualTicks();
        level.setBlock(far, Blocks.AIR.defaultBlockState(), 2);
        h.assertTrue(state == PortalCoreBlockEntity.State.ACTIVE && ticks == RitualRules.DURATION + 1,
                "the ritual waits: " + state + " at " + ticks);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "underworldFarRift", timeoutTicks = 400)
    public static void comingBackToAFarEndMakesNoSecondRift(GameTestHelper h) {
        ServerLevel over = h.getLevel();
        var server = over.getServer();
        ServerLevel under = server.getLevel(UnderworldTravel.UNDERWORLD);
        BlockPos.MutableBlockPos spot = new BlockPos.MutableBlockPos(204_801, 200, 204_801);
        // a stored end outside the Blightlands would be looked for again, so take one inside
        while (!UnderworldTravel.inBlightlands(under, spot.getX(), spot.getZ())) {
            spot.move(64, 0, 0);
        }
        BlockPos far = spot.immutable();
        under.getChunk(far.getX() >> 4, far.getZ() >> 4);
        under.setBlock(far.offset(2, -1, 0), Blocks.STONE.defaultBlockState(), 2);
        ServerPlayer player = join(over, "btcf-far-rift");
        RiftEntity rift = UnderworldBlocks.RIFT.get().create(over);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.putString("Destination", UnderworldTravel.UNDERWORLD.location().toString());
        tag.putLong("Target", far.asLong());
        tag.putUUID("Link", UUID.randomUUID());
        rift.load(tag);
        rift.moveTo(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 30, 1))));
        boolean crossed = rift.cross(player);
        under.setChunkForced(far.getX() >> 4, far.getZ() >> 4, true);
        h.succeedWhen(() -> {
            pump(under);
            h.assertTrue(under.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(far)), "the far end loads");
            int rifts = under.getEntitiesOfClass(RiftEntity.class, new AABB(far).inflate(8.0)).size();
            h.assertTrue(crossed, "the player crossed");
            h.assertTrue(rifts == 0, "no rift is added at an end that was not looked at yet, " + rifts);
            server.getPlayerList().remove(player);
            under.setChunkForced(far.getX() >> 4, far.getZ() >> 4, false);
            under.setBlock(far.offset(2, -1, 0), Blocks.AIR.defaultBlockState(), 2);
        });
    }
}
