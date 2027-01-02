package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.PathPlayers.join;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.leave;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.brick.BrickRegistry;
import io.github.neworangecatfish.btcf.brick.CrudeBrickBlockEntity;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.hardmode.HardmodeRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareStage;
import io.github.neworangecatfish.btcf.core.nightmare.RandomEventRules;
import io.github.neworangecatfish.btcf.farm.BtcfCropBlock;
import io.github.neworangecatfish.btcf.farm.BtcfFarmlandBlock;
import io.github.neworangecatfish.btcf.mea.MeaState;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.GelCreeper;
import io.github.neworangecatfish.btcf.nightmare.EndRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.NightmareToggles;
import io.github.neworangecatfish.btcf.nightmare.SkeletonVariants;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.spawn.HardmodeCountdown;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * One test for each Nightmare Mode rule in docs/features/nightmare.tsv that had none. Every test has its own batch, because
 * most of them change world state (time, weather, world progress) for a moment and put it back.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareProofGameTests {
    private static final BlockPos POS = new BlockPos(3, 1, 3);

    private static void off() {
        NightmareState.witherSwapEnabled = true;
        NightmareState.skeletonVariantsEnabled = true;
        NightmareState.undergroundWitherEnabled = true;
        NightmareState.zombieVariantsEnabled = true;
        NightmareState.forceMoreVariants(null);
        NightmareState.forceChallenges(null, null);
        NightmareState.forceChallenges2(null, null);
        NightmareState.forceQol(null, null, null);
        NightmareToggles.force(null, null, null, null);
        NightmareState.forceEnabled(null);
        NightmareState.force(NightmareStage.PRE_HARDMODE, false, false);
    }

    private static void on(NightmareStage stage) {
        NightmareState.forceEnabled(true);
        NightmareState.forceChallenges2(false, false);
        NightmareState.forceQol(false, false, false);
        NightmareState.force(stage, false, false);
    }

    /** nm004, nm082: a new world starts at night, or in the morning under Dark Stormy Night, when the server has started. */
    @GameTest(template = "empty", batch = "nmpStart")
    public static void aNewNightmareWorldStartsAtNightWhenTheServerStarts(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel overworld = server.overworld();
        var data = server.getWorldData().overworldData();
        long game = data.getGameTime(), day = overworld.getDayTime();
        boolean mobs = server.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
        boolean grace = NightmareEvents.graceActive;
        try {
            on(NightmareStage.PRE_HARDMODE);
            data.setGameTime(0);
            overworld.setDayTime(0);
            NightmareEvents.onServerStarted(new ServerStartedEvent(server));
            h.assertTrue(overworld.getDayTime() == NightmareRules.START_TIME, "starts at night, day time " + overworld.getDayTime());
            h.assertTrue(!server.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING), "with a grace period without mob spawning");
            NightmareState.forceChallenges2(true, false);
            NightmareEvents.startAtNight(overworld);
            h.assertTrue(overworld.getDayTime() == 24000L, "Dark Stormy Night starts on the second morning, " + overworld.getDayTime());
        } finally {
            data.setGameTime(game);
            overworld.setDayTime(day);
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(mobs, server);
            NightmareEvents.graceActive = grace;
            off();
            NightmareEvents.keepWorldRules(server);
        }
        h.succeed();
    }

    /** nm082: without the challenge the sky is kept dry early on; a world with cheats or an old world is left alone. */
    @GameTest(template = "empty", batch = "nmpDrySky")
    public static void theSkyStaysDryEarlyInANightmareWorldWithoutCheats(GameTestHelper h) {
        ServerLevel overworld = h.getLevel().getServer().overworld();
        var data = h.getLevel().getServer().getWorldData().overworldData();
        long day = overworld.getDayTime();
        boolean rain = data.isRaining(), thunder = data.isThundering();
        try {
            on(NightmareStage.PRE_HARDMODE);
            overworld.setDayTime(30000L);
            overworld.setWeatherParameters(0, 6000, true, false);
            NightmareEvents.keepWeather(overworld, true);
            h.assertTrue(data.isRaining(), "a world with cheats keeps its rain");
            NightmareEvents.keepWeather(overworld, false);
            h.assertTrue(!data.isRaining(), "a world without cheats is dried");
            overworld.setDayTime(NightmareRules.DRY_SKY_UNTIL);
            overworld.setWeatherParameters(0, 6000, true, false);
            NightmareEvents.keepWeather(overworld, false);
            h.assertTrue(data.isRaining(), "from day time 140000 it may rain");
            NightmareState.forceEnabled(false);
            overworld.setDayTime(30000L);
            NightmareEvents.keepWeather(overworld, false);
            h.assertTrue(data.isRaining(), "outside Nightmare Mode nothing changes");
        } finally {
            overworld.setDayTime(day);
            overworld.setWeatherParameters(rain ? 0 : 6000, rain ? 6000 : 0, rain, thunder);
            off();
        }
        h.succeed();
    }

    /** nm082: the server tick keeps a thunderstorm up while Dark Stormy Night is on. */
    @GameTest(template = "empty", batch = "nmpStorm", timeoutTicks = 60)
    public static void darkStormyNightKeepsAThunderstormUp(GameTestHelper h) {
        ServerLevel overworld = h.getLevel().getServer().overworld();
        var data = h.getLevel().getServer().getWorldData().overworldData();
        boolean rain = data.isRaining(), thunder = data.isThundering();
        overworld.setWeatherParameters(6000, 0, false, false);
        on(NightmareStage.PRE_HARDMODE);
        NightmareState.forceChallenges2(true, false);
        h.runAfterDelay(3, () -> {
            boolean raining = data.isRaining(), thundering = data.isThundering();
            off();
            NightmareEvents.keepWorldRules(overworld.getServer());
            overworld.setWeatherParameters(rain ? 0 : 6000, rain ? 6000 : 0, rain, thunder);
            h.assertTrue(raining && thundering, "it rains and thunders, rain " + raining + " thunder " + thundering);
            h.succeed();
        });
    }

    /** nm082, nm018: unfired bricks still dry through a storm's daytime and during an eclipse, even without sky light. */
    @GameTest(template = "empty", batch = "nmpBrick", timeoutTicks = 200)
    public static void bricksDryUnderAStormAndDuringAnEclipse(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long day = level.getDayTime();
        h.setBlock(POS.below(), Blocks.STONE);
        h.setBlock(POS, BrickRegistry.PLACED_UNFIRED_CRUDE_BRICK.get().defaultBlockState());
        h.setBlock(POS.above(), Blocks.STONE);
        BlockPos abs = h.absolutePos(POS);
        for (BlockPos side : new BlockPos[] {POS.north(), POS.south(), POS.east(), POS.west()}) {
            h.setBlock(side, Blocks.STONE);
        }
        h.startSequence().thenWaitUntil(() -> h.assertTrue(level.getBrightness(LightLayer.SKY, abs) < 15, "waiting for the shade"))
                .thenExecute(() -> {
        CrudeBrickBlockEntity brick = (CrudeBrickBlockEntity) h.getBlockEntity(POS);
        try {
            on(NightmareStage.PRE_HARDMODE);
            level.setDayTime(6000L);
            brick.setCounter(100);
            CrudeBrickBlockEntity.serverTick(level, abs, level.getBlockState(abs), brick);
            h.assertTrue(brick.counter() <= 100, "no drying in the dark on an ordinary day, " + brick.counter());
            brick.setCounter(100);
            NightmareState.forceChallenges2(true, false);
            CrudeBrickBlockEntity.serverTick(level, abs, level.getBlockState(abs), brick);
            h.assertTrue(brick.counter() == 101, "dries in a stormy day, " + brick.counter());
            level.setDayTime(18000L);
            h.assertTrue(!CrudeBrickBlockEntity.driesInTheDark(level), "not at night");
            NightmareState.forceChallenges2(false, false);
            NightmareState.force(NightmareStage.POST_DRAGON, false, true);
            h.assertTrue(CrudeBrickBlockEntity.driesInTheDark(level), "an eclipse dries bricks too");
        } finally {
            level.setDayTime(day);
            off();
        }
                }).thenSucceed();
    }

    /** nm082, nm085: crops grow with no light under Dark Stormy Night, and in Real Time on their own clock. */
    @GameTest(template = "empty", batch = "nmpCrops", timeoutTicks = 200)
    public static void cropsGrowInTheDarkUnderAStormAndInRealTime(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos soil = POS, crop = POS.above();
        h.setBlock(soil.below(), Blocks.STONE);
        for (BlockPos side : new BlockPos[] {soil.north(), soil.south(), soil.east(), soil.west()}) {
            h.setBlock(side, Blocks.STONE);
        }
        h.setBlock(soil, Blocks.STONE);
        for (BlockPos side : new BlockPos[] {crop.north(), crop.south(), crop.east(), crop.west(), crop.above()}) {
            h.setBlock(side, Blocks.STONE);
        }
        h.startSequence().thenWaitUntil(() -> h.assertTrue(level.getRawBrightness(h.absolutePos(crop), 0) < 9, "waiting for the dark"))
                .thenExecute(() -> {
            var data = level.getServer().getWorldData().overworldData();
            long day = level.getDayTime(), game = data.getGameTime();
            try {
                on(NightmareStage.PRE_HARDMODE);
                level.setDayTime(6000L);
                data.setGameTime(6000L);
                h.assertTrue(grown(h, soil, crop) == 0, "no growth in the dark");
                NightmareState.forceChallenges2(true, false);
                h.assertTrue(grown(h, soil, crop) > 0, "grows in the dark under a storm");
                NightmareState.forceChallenges2(false, false);
                NightmareToggles.force(null, null, null, true);
                h.assertTrue(grown(h, soil, crop) > 0, "grows in the dark in Real Time");
                level.setDayTime(18000L);
                h.assertTrue(grown(h, soil, crop) > 0, "and by the world's age, not the slow clock");
            } finally {
                level.setDayTime(day);
                data.setGameTime(game);
                off();
            }
        }).thenSucceed();
    }

    private static int grown(GameTestHelper h, BlockPos soil, BlockPos crop) {
        ServerLevel level = h.getLevel();
        h.setBlock(soil, BtcfBlocks.get("farmland").defaultBlockState().setValue(BtcfFarmlandBlock.HYDRATED, true));
        h.setBlock(crop, BtcfBlocks.get("wheat_crop").defaultBlockState());
        BlockPos abs = h.absolutePos(crop);
        for (int i = 0; i < 100 && h.getBlockState(crop).getValue(BtcfCropBlock.AGE) == 0; i++) {
            level.getBlockState(abs).randomTick(level, abs, level.random);
        }
        return h.getBlockState(crop).getValue(BtcfCropBlock.AGE);
    }

    /** nm085: in Real Time the portal countdown is one day, and hardmode and the endgame come at their world times. */
    @GameTest(template = "empty", batch = "nmpRealTime")
    public static void realTimeShortensTheCountdownAndStartsTheStages(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel overworld = server.overworld();
        WorldProgressData w = WorldProgressData.get(server);
        Runnable restore = PathPlayers.keepWorldProgress(h);
        long day = overworld.getDayTime();
        try {
            on(NightmareStage.PRE_HARDMODE);
            NightmareToggles.force(null, null, null, true);
            w.netherReached = false;
            w.witherSummoned = false;
            w.hardmodeAt = -1L;
            HardmodeCountdown.start(server);
            h.assertTrue(w.hardmodeAt == HardmodeRules.startAt(day, 1), "one day in Real Time, " + (w.hardmodeAt - day));
            overworld.setDayTime(47700L);
            NightmareToggles.tickRealTime(overworld);
            h.assertTrue(w.netherReached && !w.witherSummoned, "hardmode after 47600");
            overworld.setDayTime(96100L);
            NightmareToggles.tickRealTime(overworld);
            h.assertTrue(w.witherSummoned, "the endgame after 96000");
        } finally {
            overworld.setDayTime(day);
            off();
            restore.run();
        }
        h.succeed();
    }

    /** nm001, nm002: the lit portal, the first Wither and the first visit to the End each raise the stage and M.E.A.'s level. */
    @GameTest(template = "empty", batch = "nmpMilestones")
    public static void portalWitherEndAndDragonRaiseTheWorld(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        WorldProgressData w = WorldProgressData.get(server);
        Runnable restore = PathPlayers.keepWorldProgress(h);
        try {
            w.netherReached = false;
            w.witherSummoned = false;
            w.endReached = false;
            w.dragonDefeated = false;
            w.hardmodeAt = -1L;
            stage(h, NightmareStage.PRE_HARDMODE, 0);
            HardmodeCountdown.start(server, 0);
            stage(h, NightmareStage.HARDMODE, 1);
            var wither = EntityType.WITHER.create(h.getLevel());
            wither.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 3, 3.5)));
            h.getLevel().addFreshEntity(wither);
            wither.discard();
            stage(h, NightmareStage.POST_WITHER, 2);
            ServerPlayer p = join(h, POS);
            try {
                io.github.neworangecatfish.btcf.spawn.HardcoreSpawn.onDimension(
                        new net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent(p, Level.OVERWORLD, Level.END));
            } finally {
                leave(p);
            }
            stage(h, NightmareStage.POST_WITHER, 3);
            var dragon = EntityType.ENDER_DRAGON.create(h.getLevel());
            NightmareEvents.onDeath(new net.minecraftforge.event.entity.living.LivingDeathEvent(dragon,
                    h.getLevel().damageSources().generic()));
            stage(h, NightmareStage.POST_DRAGON, 3);
        } finally {
            restore.run();
            MeaState.refresh(server);
        }
        h.succeed();
    }

    private static void stage(GameTestHelper h, NightmareStage nm, int mea) {
        MinecraftServer server = h.getLevel().getServer();
        MeaState.refresh(server);
        h.assertTrue(NightmareState.stageOf(server) == nm, "stage " + nm + ", was " + NightmareState.stageOf(server));
        h.assertTrue(MeaState.level() == mea, "M.E.A. level " + mea + ", was " + MeaState.level());
    }

    /** nm087: with Bloodmare on, the world clock check makes an ordinary hardmode night a Blood Moon. */
    @GameTest(template = "empty", batch = "nmpBloodmare")
    public static void bloodmareMakesAnOrdinaryNightABloodMoon(GameTestHelper h) throws Exception {
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel overworld = server.overworld();
        var data = server.getWorldData().overworldData();
        var field = BtcfConfig.class.getDeclaredField("NIGHTMARE_BLOODMARE");
        field.setAccessible(true);
        var bloodmare = (net.minecraftforge.common.ForgeConfigSpec.BooleanValue) field.get(null);
        boolean was = bloodmare.get();
        boolean rain = data.isRaining();
        long day = overworld.getDayTime();
        Runnable restore = PathPlayers.keepWorldProgress(h);
        try {
            on(NightmareStage.HARDMODE);
            WorldProgressData.get(server).netherReached = true;
            WorldProgressData.get(server).witherSummoned = false;
            WorldProgressData.get(server).endReached = false;
            WorldProgressData.get(server).dragonDefeated = false;
            overworld.setDayTime(2 * 24000L + 18000L); // no full moon
            bloodmare.set(false);
            NightmareState.refresh(server);
            h.assertTrue(!NightmareState.bloodMoon(), "an ordinary night");
            bloodmare.set(true);
            NightmareState.refresh(server);
            h.assertTrue(NightmareState.bloodMoon(), "Bloodmare makes it a Blood Moon");
        } finally {
            bloodmare.set(was);
            overworld.setDayTime(day);
            overworld.setWeatherParameters(rain ? 0 : 6000, rain ? 6000 : 0, rain, false);
            off();
            restore.run();
        }
        h.succeed();
    }

    /** nm013: the world clock check starts the Random Event of the day. */
    @GameTest(template = "empty", batch = "nmpEvents")
    public static void theWorldClockStartsTheDaysRandomEvent(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel overworld = server.overworld();
        var data = server.getWorldData().overworldData();
        boolean rain = data.isRaining();
        long day = overworld.getDayTime();
        Runnable restore = PathPlayers.keepWorldProgress(h);
        try {
            on(NightmareStage.HARDMODE);
            WorldProgressData.get(server).netherReached = true;
            overworld.setDayTime(36 * 24000L + 1000L);
            NightmareState.refresh(server);
            h.assertTrue(NightmareState.randomEvent() == RandomEventRules.Event.GREAT_HARVEST,
                    "day 37 is a Great Harvest, was " + NightmareState.randomEvent());
            overworld.setWeatherParameters(6000, 0, false, false);
            overworld.setDayTime(32 * 24000L + 1000L);
            NightmareState.refresh(server);
            h.assertTrue(NightmareState.randomEvent() == RandomEventRules.Event.SLIME_RAIN && data.isRaining(),
                    "day 33 is a Slime Rain and it rains, was " + NightmareState.randomEvent());
        } finally {
            overworld.setDayTime(day);
            overworld.setWeatherParameters(rain ? 0 : 6000, rain ? 6000 : 0, rain, false);
            off();
            restore.run();
            NightmareState.forceEvent(RandomEventRules.Event.NONE);
        }
        h.succeed();
    }

    /** nm014: the Crimson Bottle moves the clock only once every online player has drunk. */
    @GameTest(template = "arena", batch = "nmpBottle")
    public static void theCrimsonBottleWaitsForEveryOnlinePlayer(GameTestHelper h) {
        ServerLevel overworld = h.getLevel().getServer().overworld();
        long day = overworld.getDayTime();
        ServerPlayer first = join(h, new BlockPos(1, 1, 1));
        ServerPlayer second = join(h, new BlockPos(3, 1, 1));
        try {
            on(NightmareStage.HARDMODE);
            overworld.setDayTime(1000L);
            ItemStack bottle = new ItemStack(NightmareItems.CRIMSON_BOTTLE.get(), 2);
            bottle.getItem().finishUsingItem(bottle, h.getLevel(), first);
            h.assertTrue(overworld.getDayTime() == 1000L, "one of two drank: the clock stays, " + overworld.getDayTime());
            bottle.getItem().finishUsingItem(bottle, h.getLevel(), second);
            h.assertTrue(overworld.getDayTime() > 1000L, "both drank: the clock moves");
        } finally {
            overworld.setDayTime(day);
            leave(first);
            leave(second);
            off();
        }
        h.succeed();
    }

    /** nm062: a Nether spawner comes through an explosion that takes the rock around it. */
    @GameTest(template = "empty", batch = "nmpSpawner")
    public static void aNetherSpawnerSurvivesAnExplosion(GameTestHelper h) {
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        BlockPos spawner = new BlockPos(8, 100, 8);
        nether.getChunk(spawner);
        for (BlockPos p : BlockPos.betweenClosed(spawner.offset(-2, -2, -2), spawner.offset(2, 2, 2))) {
            nether.setBlock(p, Blocks.NETHERRACK.defaultBlockState(), 2);
        }
        nether.setBlock(spawner, Blocks.SPAWNER.defaultBlockState(), 2);
        nether.setBlock(spawner.east(), Blocks.AIR.defaultBlockState(), 2);
        try {
            on(NightmareStage.HARDMODE);
            nether.explode(null, spawner.getX() + 1.5, spawner.getY() + 0.5, spawner.getZ() + 0.5, 4.0F, Level.ExplosionInteraction.TNT);
            h.assertTrue(nether.getBlockState(spawner.east(2)).isAir(), "the blast broke the rock next to it");
            h.assertTrue(nether.getBlockState(spawner).is(Blocks.SPAWNER), "the spawner is still there");
        } finally {
            for (BlockPos p : BlockPos.betweenClosed(spawner.offset(-2, -2, -2), spawner.offset(2, 2, 2))) {
                nether.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
            off();
        }
        h.succeed();
    }

    /** nm063: a villager walks to a player holding a refined diamond ingot, and takes a diamond ingot as a breeding gift. */
    @GameTest(template = "arena", batch = "nmpLure", timeoutTicks = 200)
    public static void villagersFollowARefinedDiamondAndTakeItAsAGift(GameTestHelper h) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        on(NightmareStage.PRE_HARDMODE);
        var villager = h.spawn(io.github.neworangecatfish.btcf.villager.BtcfVillagers.VILLAGER.get(), new BlockPos(1, 1, 1));
        ServerPlayer p = join(h, new BlockPos(7, 1, 7));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "nm_refined_diamond_ingot")), 2));
        double before = villager.distanceTo(p);
        h.succeedWhen(() -> {
            h.assertTrue(villager.distanceTo(p) < before - 4.0, "the villager comes, " + before + " then " + villager.distanceTo(p));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "diamond_ingot"))));
            villager.setAge(0);
            villager.mobInteract(p, InteractionHand.MAIN_HAND);
            h.assertTrue(villager.inLove() > 0, "a diamond ingot puts it in the mood");
            off();
            leave(p);
        });
    }

    /** nm129, nm061: a bucket takes no milk from a mooshroom while Nightmare Mode is on. */
    @GameTest(template = "empty", batch = "nmpMooshroom")
    public static void aNightmareMooshroomCannotBeMilked(GameTestHelper h) {
        ServerPlayer p = join(h, POS);
        try {
            on(NightmareStage.PRE_HARDMODE);
            var cow = h.spawnWithNoFreeWill(EntityType.MOOSHROOM, POS.east());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            p.interactOn(cow, InteractionHand.MAIN_HAND);
            h.assertTrue(p.getMainHandItem().is(Items.BUCKET) && !p.getInventory().contains(new ItemStack(Items.MILK_BUCKET)),
                    "no milk, holding " + p.getMainHandItem());
        } finally {
            off();
            leave(p);
        }
        h.succeed();
    }

    /** nm047: lightning skeletons appear only in rain, and their arrows call lightning. */
    @GameTest(template = "empty", batch = "nmpLightning")
    public static void lightningSkeletonsComeWithRainAndTheirArrowsCallLightning(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        float rain = level.getRainLevel(1.0F);
        try {
            on(NightmareStage.POST_WITHER);
            NightmareState.forceMoreVariants(true);
            NightmareState.skeletonVariantsEnabled = false;
            NightmareState.witherSwapEnabled = false;
            Skeleton skeleton = EntityType.SKELETON.create(level);
            skeleton.moveTo(h.absoluteVec(net.minecraft.world.phys.Vec3.atBottomCenterOf(POS)));
            level.setRainLevel(0.0F);
            h.assertTrue(rolls(skeleton, 300) == 0, "no lightning skeleton in clear weather");
            level.setRainLevel(1.0F);
            h.assertTrue(rolls(skeleton, 300) > 0, "some in the rain");
            SkeletonVariants.set(skeleton, io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.LIGHTNING);
            var target = h.spawnWithNoFreeWill(EntityType.COW, POS.east(2));
            level.setRainLevel(0.0F);
            Arrow arrow = new Arrow(level, skeleton);
            target.hurt(level.damageSources().arrow(arrow, skeleton), 2.0F);
            AABB near = new AABB(h.absolutePos(POS)).inflate(6);
            h.assertTrue(!level.getEntitiesOfClass(LightningBolt.class, near).isEmpty(), "the hit calls lightning");
            level.getEntitiesOfClass(LightningBolt.class, near).forEach(LightningBolt::discard);
        } finally {
            level.setRainLevel(rain);
            off();
        }
        h.succeed();
    }

    private static int rolls(Skeleton skeleton, int times) {
        int lightning = 0;
        for (int i = 0; i < times; i++) {
            skeleton.getPersistentData().remove("btcf_nm_variant");
            if (SkeletonVariants.assign(skeleton, 3, false) == io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.LIGHTNING) {
                lightning++;
            }
        }
        return lightning;
    }

    /** nm045: hitting a Sticky (Gel) Creeper knocks the held item away and slows digging. */
    @GameTest(template = "empty", batch = "nmpGel")
    public static void hittingAStickyCreeperKnocksTheItemOutOfYourHand(GameTestHelper h) {
        ServerPlayer p = join(h, POS);
        try {
            on(NightmareStage.HARDMODE);
            GelCreeper gel = h.spawnWithNoFreeWill(BtcfMobs.GEL_CREEPER.get(), POS.east());
            h.assertTrue(gel.getMaxHealth() == 4.0F && !gel.isPowered(), "4 health and never charged, health " + gel.getMaxHealth());
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            gel.hurt(h.getLevel().damageSources().playerAttack(p), 1.0F);
            h.assertTrue(p.getMainHandItem().isEmpty(), "the sword is gone from the hand");
            h.assertTrue(p.hasEffect(MobEffects.DIG_SLOWDOWN), "and the player digs slowly");
        } finally {
            off();
            leave(p);
        }
        h.succeed();
    }

    /** nm053: a bitten player wakes the other spiders nearby, and spiders see further as the world goes on. */
    @GameTest(template = "arena", batch = "nmpSpiders")
    public static void aBiteWakesNearbySpidersAndTheySeeFurther(GameTestHelper h) {
        ServerPlayer p = join(h, new BlockPos(1, 1, 1));
        try {
            on(NightmareStage.PRE_HARDMODE);
            NightmareState.witherSwapEnabled = false;
            Spider biter = h.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(3, 1, 1));
            Spider other = h.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(7, 1, 7));
            double early = biter.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE);
            h.assertTrue(early == 16.0, "follow range 16 at the start, " + early);
            io.github.neworangecatfish.btcf.nightmare.SpiderRules.venom(biter, p, 0, true);
            h.assertTrue(other.getTarget() == p, "the other spider comes for the bitten player");
            NightmareState.force(NightmareStage.POST_WITHER, false, false);
            Spider late = h.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(5, 1, 1));
            double range = late.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE);
            h.assertTrue(range == 24.0, "16 + 4 a stage, " + range);
        } finally {
            off();
            leave(p);
        }
        h.succeed();
    }

    /** nm048: with More Variants some new zombies are babies; without it none are. */
    @GameTest(template = "empty", batch = "nmpBaby")
    public static void someZombiesSpawnAsBabiesWithMoreVariants(GameTestHelper h) {
        try {
            on(NightmareStage.PRE_HARDMODE);
            NightmareState.zombieVariantsEnabled = false;
            NightmareState.forceMoreVariants(false);
            h.assertTrue(babies(h, 200) == 0, "no babies without More Variants");
            NightmareState.forceMoreVariants(true);
            int n = babies(h, 300);
            h.assertTrue(n > 0 && n < 60, "about 1 in 32, got " + n + " of 300");
        } finally {
            off();
        }
        h.succeed();
    }

    private static int babies(GameTestHelper h, int count) {
        int n = 0;
        for (int i = 0; i < count; i++) {
            Zombie z = h.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
            if (z.isBaby()) {
                n++;
            }
            z.discard();
        }
        return n;
    }

    /** nm060: below Y 30 in the overworld some new skeletons are wither skeletons, more of them later. */
    @GameTest(template = "empty", batch = "nmpDeep")
    public static void deepSkeletonsTurnIntoWitherSkeletons(GameTestHelper h) {
        var random = h.getLevel().getRandom();
        int early = 0, late = 0;
        for (int i = 0; i < 2000; i++) {
            early += NightmareMobs.shouldBeUndergroundWither(random, 0, 20, true) ? 1 : 0;
            late += NightmareMobs.shouldBeUndergroundWither(random, 3, 20, true) ? 1 : 0;
            h.assertTrue(!NightmareMobs.shouldBeUndergroundWither(random, 3, 40, true), "never above Y 30");
            h.assertTrue(!NightmareMobs.shouldBeUndergroundWither(random, 3, 20, false), "never outside the overworld");
        }
        h.assertTrue(early > 100 && early < 240, "about 1 in 12 at the start, " + early);
        h.assertTrue(late > 550 && late < 800, "about 1 in 3 at the end, " + late);
        h.assertTrue(h.absolutePos(POS).getY() < 30, "the test area is deep");
        AABB area = new AABB(h.absolutePos(POS)).inflate(3);
        try {
            on(NightmareStage.POST_DRAGON);
            NightmareState.skeletonVariantsEnabled = false;
            for (int i = 0; i < 40; i++) {
                h.spawnWithNoFreeWill(EntityType.SKELETON, POS);
            }
            h.assertTrue(!h.getLevel().getEntitiesOfClass(WitherSkeleton.class, area).isEmpty(), "new deep skeletons are swapped");
        } finally {
            off();
            h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.AbstractSkeleton.class, area).forEach(net.minecraft.world.entity.Entity::discard);
        }
        h.succeed();
    }

    /** nm037: skeletons spawn in the open Nether only on a Blood Moon, and then as wither or fire skeletons. */
    @GameTest(template = "empty", batch = "nmpBloodSkeleton")
    public static void bloodMoonSkeletonsSpawnInTheNether(GameTestHelper h) {
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        BlockPos at = new BlockPos(40, 100, 40);
        nether.getChunk(at);
        Skeleton skeleton = EntityType.SKELETON.create(nether);
        skeleton.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        var biome = nether.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(net.minecraft.world.level.biome.Biomes.NETHER_WASTES);
        h.assertTrue(biome.value().getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER).unwrap().stream()
                .anyMatch(s -> s.type == EntityType.SKELETON), "Nether biomes list the skeleton");
        try {
            on(NightmareStage.HARDMODE);
            h.assertTrue(gate(nether, skeleton, at) == Event.Result.DENY, "not on an ordinary night");
            NightmareState.force(NightmareStage.HARDMODE, true, false);
            h.assertTrue(gate(nether, skeleton, at) == Event.Result.DEFAULT, "allowed on a Blood Moon");
            int wither = 0, fire = 0;
            for (int i = 0; i < 60; i++) {
                Skeleton s = EntityType.SKELETON.create(nether);
                NightmareEvents.onJoin(new net.minecraftforge.event.entity.EntityJoinLevelEvent(s, nether) {
                    @Override
                    public void setCanceled(boolean cancel) {
                        // the swapped skeleton was never added here; the event is only looked at
                    }
                });
                if (SkeletonVariants.of(s) == io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.FIRE) {
                    fire++;
                } else {
                    wither++;
                }
            }
            h.assertTrue(wither > 30 && fire > 3, "3 in 4 wither, 1 in 4 fire: " + wither + " and " + fire);
        } finally {
            off();
            nether.getEntitiesOfClass(WitherSkeleton.class, new AABB(at).inflate(8)).forEach(net.minecraft.world.entity.Entity::discard);
        }
        h.succeed();
    }

    private static Event.Result gate(ServerLevel level, Mob mob, BlockPos at) {
        var e = new MobSpawnEvent.PositionCheck(mob, level, MobSpawnType.NATURAL, null);
        EndRules.bloodMoonSkeletonGate(e);
        return e.getResult();
    }

    /** nm119: the End lists creepers, they arrive charged and take no fall damage there. */
    @GameTest(template = "empty", batch = "nmpEndCreeper")
    public static void endCreepersAreChargedAndDoNotFall(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        BlockPos at = new BlockPos(100, 60, 0);
        end.getChunk(at);
        var biome = end.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(net.minecraft.world.level.biome.Biomes.THE_END);
        h.assertTrue(biome.value().getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.MONSTER).unwrap().stream()
                .anyMatch(s -> s.type == EntityType.CREEPER && s.getWeight().asInt() == 1 && s.minCount == 1 && s.maxCount == 3),
                "the End lists creepers, weight 1, 1 to 3");
        try {
            on(NightmareStage.POST_WITHER);
            Creeper creeper = EntityType.CREEPER.create(end);
            creeper.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            NightmareEvents.onJoin(new net.minecraftforge.event.entity.EntityJoinLevelEvent(creeper, end));
            h.assertTrue(creeper.isPowered(), "charged");
            float health = creeper.getHealth();
            creeper.causeFallDamage(30.0F, 1.0F, end.damageSources().fall());
            h.assertTrue(creeper.getHealth() == health, "no fall damage in the End, " + creeper.getHealth());
            Skeleton skeleton = EntityType.SKELETON.create(end);
            skeleton.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            float bones = skeleton.getHealth();
            skeleton.causeFallDamage(30.0F, 1.0F, end.damageSources().fall());
            h.assertTrue(skeleton.getHealth() == bones, "nor for a skeleton, " + skeleton.getHealth());
        } finally {
            off();
        }
        h.succeed();
    }

    /** nm128: every overworld biome gets the three infested stone veins, more and larger with depth. */
    @GameTest(template = "empty", batch = "nmpSilverfishOre")
    public static void everyOverworldBiomeGetsInfestedStone(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        var biomes = access.registryOrThrow(Registries.BIOME);
        var placed = access.registryOrThrow(Registries.PLACED_FEATURE);
        String[] veins = {"silverfish_stone", "silverfish_deepslate", "silverfish_deep_strata"};
        int checked = 0;
        for (var biome : biomes.getTagOrEmpty(net.minecraft.tags.BiomeTags.IS_OVERWORLD)) {
            var step = biome.value().getGenerationSettings().features();
            var ores = step.get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal());
            for (String vein : veins) {
                h.assertTrue(ores.stream().anyMatch(f -> new ResourceLocation("btcf", vein).equals(placed.getKey(f.value()))),
                        biome.unwrapKey().orElseThrow().location() + " has " + vein);
            }
            checked++;
        }
        h.assertTrue(checked > 40, "checked " + checked + " biomes");
        h.succeed();
    }

    /** nm075: an arrow from an Infinity bow cannot be picked up, and no cauldron or crucible recipe melts arrows. */
    @GameTest(template = "empty", batch = "nmpArrows")
    public static void arrowsCannotBeCopiedWithInfinityOrMelting(GameTestHelper h) {
        ServerPlayer p = join(h, POS);
        try {
            ItemStack bow = new ItemStack(Items.BOW);
            bow.enchant(Enchantments.INFINITY_ARROWS, 1);
            p.setItemInHand(InteractionHand.MAIN_HAND, bow);
            p.getInventory().add(new ItemStack(Items.ARROW));
            bow.releaseUsing(h.getLevel(), p, bow.getUseDuration() - 20);
            var shot = h.getLevel().getEntitiesOfClass(AbstractArrow.class, new AABB(p.blockPosition()).inflate(4));
            h.assertTrue(!shot.isEmpty() && shot.stream().allMatch(a -> a.pickup == AbstractArrow.Pickup.CREATIVE_ONLY),
                    "the shot arrow is for creative players only");
            h.assertTrue(p.getInventory().countItem(Items.ARROW) == 1, "and the arrow stays in the pack");
            shot.forEach(net.minecraft.world.entity.Entity::discard);
            ItemStack arrow = new ItemStack(Items.ARROW);
            for (var recipe : h.getLevel().getRecipeManager().getRecipes()) {
                String type = String.valueOf(ForgeRegistries.RECIPE_TYPES.getKey(recipe.getType()));
                if (type.startsWith("btcf:") && (type.contains("crucible") || type.contains("cauldron"))) {
                    h.assertTrue(recipe.getIngredients().stream().noneMatch(i -> i.test(arrow)), recipe.getId() + " takes arrows");
                }
            }
        } finally {
            leave(p);
        }
        h.succeed();
    }

    /** nm100: with Fishing Alerts on (the default) a special catch is announced in chat. */
    @GameTest(template = "empty", batch = "nmpFishing")
    public static void aSpecialCatchIsAnnounced(GameTestHelper h) {
        ServerPlayer p = join(h, POS);
        EmbeddedChannel channel = (EmbeddedChannel) p.connection.connection.channel();
        try {
            on(NightmareStage.PRE_HARDMODE);
            var hook = new net.minecraft.world.entity.projectile.FishingHook(p, h.getLevel(), 0, 0);
            io.github.neworangecatfish.btcf.fishing.NightmareFishing.rollOverride = 16;
            io.github.neworangecatfish.btcf.fishing.NightmareFishing.onBite(hook, h.getLevel());
            channel.runPendingTasks();
            while (channel.readOutbound() != null) {
                // only what the catch sends is of interest
            }
            ItemStack got = io.github.neworangecatfish.btcf.fishing.NightmareFishing.take(hook, p, 1);
            h.assertTrue(!got.isEmpty(), "a special catch");
            channel.runPendingTasks();
            boolean told = false;
            for (Object o = channel.readOutbound(); o != null; o = channel.readOutbound()) {
                told |= o instanceof ClientboundSystemChatPacket chat && chat.content() != null
                        && chat.content().getContents() instanceof TranslatableContents t && t.getKey().equals("message.btcf.fishing_alert");
            }
            h.assertTrue(told, "the catch is announced");
        } finally {
            io.github.neworangecatfish.btcf.fishing.NightmareFishing.rollOverride = -1;
            off();
            leave(p);
        }
        h.succeed();
    }

    /** nm130: every /tick command runs, and step lets a frozen world run again for a while. */
    @GameTest(template = "empty", batch = "nmpTickCommands", timeoutTicks = 200)
    public static void everyMasterOfTimeCommandRuns(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        var src = server.createCommandSourceStack().withSuppressedOutput();
        var commands = server.getCommands();
        try {
            for (String c : new String[] {"tick query", "tick rate 2", "tick query", "tick reset", "tick freeze"}) {
                h.assertTrue(commands.performPrefixedCommand(src, c) > 0, c);
            }
            h.assertTrue(io.github.neworangecatfish.btcf.time.MasterOfTime.frozen(), "frozen");
            h.assertTrue(commands.performPrefixedCommand(src, "tick step 5") == 5, "tick step 5");
            h.assertTrue(!io.github.neworangecatfish.btcf.time.MasterOfTime.worldFrozen() || io.github.neworangecatfish.btcf.time.MasterOfTime.frozen(),
                    "steps are pending");
            for (String c : new String[] {"tick unfreeze", "tick speedtest"}) {
                h.assertTrue(commands.performPrefixedCommand(src, c) > 0, c);
            }
            h.assertTrue(io.github.neworangecatfish.btcf.time.MasterOfTime.isTesting(), "the speed test runs");
            io.github.neworangecatfish.btcf.time.MasterOfTime.clear();
            h.assertTrue(commands.performPrefixedCommand(src, "tick maxspeedtest") > 0, "tick maxspeedtest");
        } finally {
            io.github.neworangecatfish.btcf.time.MasterOfTime.clear();
            io.github.neworangecatfish.btcf.time.MasterOfTime.publish(server);
        }
        h.succeed();
    }

    /** Skeleton arrows sometimes fly alight, more often later, never an ice skeleton's; being hit by one is an achievement. */
    @GameTest(template = "empty", batch = "nmpBurningArrow")
    public static void skeletonArrowsSometimesBurn(GameTestHelper h) {
        ServerPlayer p = join(h, new BlockPos(1, 1, 1));
        try {
            on(NightmareStage.POST_DRAGON);
            Skeleton skeleton = EntityType.SKELETON.create(h.getLevel());
            skeleton.moveTo(h.absoluteVec(net.minecraft.world.phys.Vec3.atBottomCenterOf(POS)));
            int alight = shots(h, skeleton, 400);
            h.assertTrue(alight > 30 && alight < 100, "9 in 60 after the Dragon, " + alight + " of 400");
            SkeletonVariants.set(skeleton, io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.ICE);
            h.assertTrue(shots(h, skeleton, 100) == 0, "an ice skeleton shoots no fire");
            SkeletonVariants.set(skeleton, io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant.NONE);
            var advancement = h.getLevel().getServer().getAdvancements()
                    .getAdvancement(new ResourceLocation("btcf_nightmare", "getting_started/hit_burning_skeleton"));
            h.assertTrue(advancement != null, "the achievement exists");
            Arrow arrow = new Arrow(h.getLevel(), skeleton);
            io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.fire(p, "nm_morning_second_day");
            var cold = p.getAdvancements().getOrStartProgress(advancement);
            h.assertTrue(!cold.isDone(), "not yet");
            arrow.setSecondsOnFire(400);
            io.github.neworangecatfish.btcf.nightmare.NightmareAchievementHooks.onHurt(
                    new net.minecraftforge.event.entity.living.LivingHurtEvent(p, h.getLevel().damageSources().arrow(arrow, skeleton), 2.0F));
            h.assertTrue(p.getAdvancements().getOrStartProgress(advancement).isDone(), "hit by a flaming arrow");
        } finally {
            off();
            leave(p);
        }
        h.succeed();
    }

    private static int shots(GameTestHelper h, Skeleton skeleton, int count) {
        int alight = 0;
        for (int i = 0; i < count; i++) {
            Arrow arrow = new Arrow(h.getLevel(), skeleton);
            SkeletonVariants.onArrowShot(new net.minecraftforge.event.entity.EntityJoinLevelEvent(arrow, h.getLevel()));
            alight += arrow.isOnFire() || arrow.getRemainingFireTicks() > 0 ? 1 : 0;
        }
        return alight;
    }

    /** nm076: the 116 achievements in their five tabs all load, and each item one of them asks for exists. */
    @GameTest(template = "empty", batch = "nmpAchievements")
    public static void allNightmareAchievementsLoadWithRealTriggers(GameTestHelper h) throws Exception {
        var server = h.getLevel().getServer();
        var mine = server.getAdvancements().getAllAdvancements().stream()
                .filter(a -> a.getId().getNamespace().equals("btcf_nightmare")).toList();
        h.assertTrue(mine.size() == 116, "116 achievements, " + mine.size());
        java.util.Set<String> tabs = new java.util.TreeSet<>();
        for (var a : mine) {
            tabs.add(a.getId().getPath().substring(0, a.getId().getPath().indexOf('/')));
            var file = new ResourceLocation("btcf_nightmare", "advancements/" + a.getId().getPath() + ".json");
            try (var reader = server.getResourceManager().getResourceOrThrow(file).openAsReader()) {
                var criteria = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("criteria");
                for (var c : criteria.entrySet()) {
                    var conditions = c.getValue().getAsJsonObject().getAsJsonObject("conditions");
                    if (conditions.has("items")) {
                        for (var item : conditions.getAsJsonArray("items")) {
                            String id = item.isJsonObject() ? null : item.getAsString();
                            if (id != null && !id.startsWith("#")) {
                                h.assertTrue(ForgeRegistries.ITEMS.containsKey(new ResourceLocation(id)), a.getId() + " asks for " + id);
                            }
                        }
                    }
                }
            }
        }
        h.assertTrue(tabs.size() == 5, "five tabs, " + tabs);
        h.succeed();
    }

    /** nm086: with Total Eclipse on, the world clock check finds an eclipse all day and none at night. */
    @GameTest(template = "empty", batch = "nmpTotalEclipse")
    public static void totalEclipseCoversEveryDay(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel overworld = server.overworld();
        var data = server.getWorldData().overworldData();
        boolean rain = data.isRaining();
        long day = overworld.getDayTime();
        try {
            on(NightmareStage.PRE_HARDMODE);
            overworld.setDayTime(24000L + 6000L);
            NightmareState.refresh(server);
            h.assertTrue(!NightmareState.eclipse(), "no eclipse on an ordinary early day");
            NightmareState.forceQol(false, false, true);
            NightmareState.refresh(server);
            h.assertTrue(NightmareState.eclipse(), "Total Eclipse: it is one by day");
            overworld.setDayTime(24000L + 18000L);
            NightmareState.refresh(server);
            h.assertTrue(!NightmareState.eclipse(), "but not at night");
        } finally {
            overworld.setDayTime(day);
            overworld.setWeatherParameters(rain ? 0 : 6000, rain ? 6000 : 0, rain, false);
            off();
        }
        h.succeed();
    }
}
