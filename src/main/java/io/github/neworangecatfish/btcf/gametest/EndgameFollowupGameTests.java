package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.SightEvents;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconEffects;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconKind;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconLocations;
import io.github.neworangecatfish.btcf.endgame.blight.BlightBlock;
import io.github.neworangecatfish.btcf.endgame.soul.Possession;
import io.github.neworangecatfish.btcf.endgame.soul.PossessionBehaviours;
import io.github.neworangecatfish.btcf.endgame.vessel.ArcaneVesselBlockEntity;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.EnderManAngerEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * End Game follow-up: per species possession (levels, chicken, pig, villager, sheep, wolf, cow and horse births),
 * hopper souls and experience, ender spectacles, the blight (blocks, spread rules, beacon roll) and ender antenna spawns.
 * Dice that decide a roll are scripted so no test depends on luck, except the births which loop until they happen.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class EndgameFollowupGameTests {
    private static final String B = "endgame2";

    /** nextInt(bound) answers the queued values in order (each reduced into the bound); then zeros. Everything else is a normal random. */
    static final class Scripted extends LegacyRandomSource {
        private final int[] values;
        private int next;

        Scripted(int... values) {
            super(1L);
            this.values = values;
        }

        @Override
        public int nextInt(int bound) {
            int v = next < values.length ? values[next++] : 0;
            return Math.floorMod(v, bound);
        }
    }

    private static <T extends Mob> T add(GameTestHelper h, EntityType<T> type, BlockPos rel) {
        T m = type.create(h.getLevel());
        BlockPos at = h.absolutePos(rel);
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        h.getLevel().addFreshEntity(m);
        return m;
    }

    private static void tick(Mob m) {
        Possession.tick(new LivingEvent.LivingTickEvent(m));
    }

    private static void fully(Mob m) {
        m.getPersistentData().putInt(Possession.LEVEL_TAG, 2);
        m.getPersistentData().putBoolean(Possession.TAG, true);
    }

    private static int items(GameTestHelper h, BlockPos rel, net.minecraft.world.item.Item item) {
        int n = 0;
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(rel)).inflate(6))) {
            if (e.getItem().is(item)) n += e.getItem().getCount();
        }
        return n;
    }

    // ---------------------------------------------------------------- possession by species

    @GameTest(template = "arena", batch = B)
    public static void onlyListedSpeciesCanBePossessed(GameTestHelper h) {
        Mob creeper = add(h, EntityType.CREEPER, new BlockPos(1, 1, 1));
        Mob cow = add(h, EntityType.COW, new BlockPos(3, 1, 1));
        Mob horse = add(h, EntityType.DONKEY, new BlockPos(5, 1, 1));
        h.assertTrue(!Possession.canSoulAffect(creeper) && !Possession.initiate(creeper, Possession.SRC_URN), "a creeper cannot be possessed");
        h.assertTrue(Possession.canSoulAffect(cow) && Possession.canSoulAffect(horse), "cow and donkey can");
        h.assertTrue(Possession.initiate(cow, Possession.SRC_URN), "cow takes the soul");
        h.assertTrue(!Possession.canSoulAffect(cow) && !Possession.initiate(cow, Possession.SRC_URN), "no second soul");
        creeper.discard(); cow.discard(); horse.discard();
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void possessionStartsAtLevelOneAndBecomesFullAfterTheTimer(GameTestHelper h) {
        Cow cow = add(h, EntityType.COW, new BlockPos(3, 1, 3));
        Possession.initiate(cow, Possession.SRC_URN);
        int timer = cow.getPersistentData().getInt(Possession.TIMER_TAG);
        h.assertTrue(Possession.level(cow) == 1 && !Possession.isFullyPossessed(cow), "level 1 at once");
        h.assertTrue(timer >= Possession.BASE_TIME && timer < Possession.BASE_TIME + Possession.TIME_SPREAD, "timer 2400 to 4799, was " + timer);
        tick(cow);
        h.assertTrue(cow.getPersistentData().getInt(Possession.TIMER_TAG) == timer - 1, "timer counts down");
        cow.getPersistentData().putInt(Possession.TIMER_TAG, 1);
        tick(cow);
        h.assertTrue(Possession.isFullyPossessed(cow), "level 2 when the timer ends");
        cow.discard();
        h.succeed();
    }

    // Its own batch: the soul goes to any possessable creature within 16 blocks, so a neighbour test's animal could take it.
    @GameTest(template = "arena", batch = "endgameSoulChicken")
    public static void fullyPossessedChickenBurstsIntoFeathersAndPassesTheSoul(GameTestHelper h) {
        Chicken chicken = add(h, EntityType.CHICKEN, new BlockPos(3, 1, 3));
        Cow cow = add(h, EntityType.COW, new BlockPos(5, 1, 3));
        h.getLevel().getEntitiesOfClass(Mob.class, chicken.getBoundingBox().inflate(Possession.SOUL_RANGE),
                m -> m != chicken && m != cow).forEach(Mob::discard);
        Possession.initiate(chicken, Possession.SRC_URN);
        chicken.getPersistentData().putInt(Possession.TIMER_TAG, 1);
        tick(chicken);
        h.assertTrue(chicken.isRemoved(), "chicken is gone");
        int feathers = items(h, new BlockPos(3, 1, 3), Items.FEATHER);
        h.assertTrue(feathers >= 3 && feathers <= 5, "3 to 5 feathers, was " + feathers);
        h.assertTrue(Possession.isPossessed(cow), "the soul jumped to the cow");
        cow.discard();
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void fullyPossessedPigBecomesAPigmanAndVillagerAWitch(GameTestHelper h) {
        Mob pig = add(h, EntityType.PIG, new BlockPos(2, 1, 2));
        Mob villager = add(h, EntityType.VILLAGER, new BlockPos(5, 1, 5));
        for (Mob m : List.of(pig, villager)) {
            Possession.initiate(m, Possession.SRC_URN);
            m.getPersistentData().putInt(Possession.TIMER_TAG, 1);
            tick(m);
        }
        ServerLevel level = h.getLevel();
        h.assertTrue(pig.isRemoved() && villager.isRemoved(), "both were replaced");
        h.assertTrue(!level.getEntitiesOfClass(net.minecraft.world.entity.monster.ZombifiedPiglin.class, new AABB(h.absolutePos(new BlockPos(2, 1, 2))).inflate(3)).isEmpty(), "a zombified piglin stands where the pig was");
        var witches = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Witch.class, new AABB(h.absolutePos(new BlockPos(5, 1, 5))).inflate(3));
        h.assertTrue(!witches.isEmpty() && witches.get(0).isPersistenceRequired(), "a persistent witch stands where the villager was");
        level.getEntitiesOfClass(Mob.class, new AABB(h.absolutePos(new BlockPos(3, 1, 3))).inflate(8)).forEach(Mob::discard);
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void fullyPossessedSheepRisesUntilShearedAndTakesNoFallDamage(GameTestHelper h) {
        Sheep sheep = add(h, EntityType.SHEEP, new BlockPos(3, 1, 3));
        fully(sheep);
        sheep.setDeltaMovement(0, 0, 0);
        tick(sheep);
        h.assertTrue(sheep.getDeltaMovement().y >= PossessionBehaviours.SHEEP_LIFT_LOW - 0.01, "lifted by " + sheep.getDeltaMovement().y);
        var fall = new LivingFallEvent(sheep, 12F, 1F);
        PossessionBehaviours.fall(fall);
        h.assertTrue(fall.isCanceled(), "no fall damage while possessed");
        sheep.setSheared(true);
        sheep.setDeltaMovement(0, 0, 0);
        tick(sheep);
        h.assertTrue(sheep.getDeltaMovement().y == 0, "a sheared sheep is not lifted");
        var fall2 = new LivingFallEvent(sheep, 12F, 1F);
        PossessionBehaviours.fall(fall2);
        h.assertTrue(!fall2.isCanceled(), "a sheared sheep takes fall damage");
        sheep.discard();
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void woolBombShearsTheSheepAndDropsWool(GameTestHelper h) {
        Sheep sheep = add(h, EntityType.SHEEP, new BlockPos(3, 1, 3));
        fully(sheep);
        PossessionBehaviours.initiateWolfBomb(sheep, h.getLevel());
        h.assertTrue(sheep.isSheared() && sheep.getPersistentData().getBoolean(PossessionBehaviours.BOMB_TAG), "sheared and marked");
        int dropped = 0;
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, sheep.getBoundingBox().inflate(4))) dropped += e.getItem().getCount();
        h.assertTrue(dropped >= 1 && dropped <= 3, "1 to 3 wool, was " + dropped);
        PossessionBehaviours.death(new LivingDeathEvent(sheep, h.getLevel().damageSources().fall()));
        sheep.discard();
        h.succeed();
    }

    // own batch: the soul reaches 16 blocks, so a neighbouring test's animal can take it
    @GameTest(template = "arena", batch = "endgame2_wolf_attempt")
    public static void fullyPossessedWolfTriesToPossessAfter200Ticks(GameTestHelper h) {
        Wolf wolf = add(h, EntityType.WOLF, new BlockPos(3, 1, 3));
        Cow cow = add(h, EntityType.COW, new BlockPos(6, 1, 3));
        // animals another batch left within the soul's reach would take it instead of the cow
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, wolf.getBoundingBox().inflate(20.0),
                m -> m != wolf && m != cow).forEach(net.minecraft.world.entity.Entity::discard);
        fully(wolf);
        // the soul takes the first animal it can reach, so any mob an earlier test left nearby has to go
        h.getLevel().getEntitiesOfClass(Mob.class, wolf.getBoundingBox().inflate(Possession.SOUL_RANGE + 1),
                other -> other != wolf && other != cow).forEach(Mob::discard);
        wolf.getPersistentData().putInt(PossessionBehaviours.ATTEMPT_TAG, PossessionBehaviours.ATTEMPT_TICKS);
        h.assertTrue(PossessionBehaviours.isEngagedInAttempt(wolf), "engaged");
        tick(wolf);
        h.assertTrue(wolf.getPersistentData().getInt(PossessionBehaviours.ATTEMPT_TAG) == PossessionBehaviours.ATTEMPT_TICKS - 1, "countdown runs");
        h.assertTrue(!Possession.isPossessed(cow), "not yet");
        wolf.getPersistentData().putInt(PossessionBehaviours.ATTEMPT_TAG, 1);
        tick(wolf);
        h.assertTrue(Possession.isPossessed(cow), "the cow within 16 blocks is possessed when the attempt ends");
        h.assertTrue(!PossessionBehaviours.isEngagedInAttempt(wolf), "attempt is over");
        wolf.discard(); cow.discard();
        h.succeed();
    }

    // own batch: the soul reaches 16 blocks, so a neighbouring test's animal can take it
    @GameTest(template = "arena", batch = "endgame2_soul_count")
    public static void deathPassesTheSoulOnAndHoppersPossessUpToTheirCount(GameTestHelper h) {
        Cow a = add(h, EntityType.COW, new BlockPos(2, 1, 2));
        Cow b = add(h, EntityType.COW, new BlockPos(4, 1, 2));
        Cow c = add(h, EntityType.COW, new BlockPos(6, 1, 2));
        Cow d = add(h, EntityType.COW, new BlockPos(8, 1, 2));
        int left = Possession.attemptAroundBlock(h.getLevel(), h.absolutePos(new BlockPos(5, 1, 5)), 3, 16, Possession.SRC_HOPPER_EXPLOSION);
        int possessed = 0;
        for (Cow k : List.of(a, b, c, d)) if (Possession.isPossessed(k)) possessed++;
        h.assertTrue(left == 0 && possessed == 3, "three of four possessed, left " + left + " possessed " + possessed);
        Cow host = null;
        for (Cow k : List.of(a, b, c, d)) if (Possession.isPossessed(k)) { host = k; break; }
        Cow free = List.of(a, b, c, d).stream().filter(k -> !Possession.isPossessed(k)).findFirst().get();
        Possession.died(new LivingDeathEvent(host, h.getLevel().damageSources().generic()));
        h.assertTrue(Possession.isPossessed(free), "the dying host's soul took the last cow");
        a.discard(); b.discard(); c.discard(); d.discard();
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void possessedCowAndHorseBirthsAreStillbornOrMutant(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Cow c1 = add(h, EntityType.COW, new BlockPos(3, 1, 3));
        Cow c2 = add(h, EntityType.COW, new BlockPos(4, 1, 3));
        for (int i = 0; i < 20; i++) {
            h.assertTrue(!MinecraftForge.EVENT_BUS.post(new BabyEntitySpawnEvent(c1, c2, null)), "normal parents breed normally");
        }
        fully(c1);
        int cancelled = 0;
        for (int i = 0; i < 60; i++) if (MinecraftForge.EVENT_BUS.post(new BabyEntitySpawnEvent(c1, c2, null))) cancelled++;
        h.assertTrue(cancelled >= 40, "about 7 in 8 births are taken over, was " + cancelled + " of 60");
        AABB box = new AABB(h.absolutePos(new BlockPos(3, 1, 3))).inflate(40);
        int mutants = 0;
        for (Mob m : level.getEntitiesOfClass(Mob.class, box)) {
            if (m.getType() == EntityType.BAT || m.getType() == EntityType.SILVERFISH || m.getType() == EntityType.CAVE_SPIDER || m.getType() == EntityType.SQUID) mutants++;
        }
        h.assertTrue(mutants > 0, "mutant animals appeared");
        level.getEntitiesOfClass(Mob.class, box).forEach(Mob::discard);
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void mutantBirthGivesBatsSilverfishSpiderOrSquid(GameTestHelper h) {
        Cow cow = add(h, EntityType.COW, new BlockPos(3, 1, 3));
        boolean bats = false, fish = false, squid = false;
        for (int i = 0; i < 200 && !(bats && fish && squid); i++) {
            Mob last = PossessionBehaviours.birthMutant(h.getLevel(), cow);
            h.assertTrue(last != null, "a mutant exists");
            if (last.getType() == EntityType.BAT) bats = true;
            if (last.getType() == EntityType.SILVERFISH) fish = true;
            if (last.getType() == EntityType.SQUID) squid = true;
        }
        h.assertTrue(bats && fish && squid, "bats " + bats + " silverfish " + fish + " squid " + squid);
        h.getLevel().getEntitiesOfClass(Mob.class, new AABB(h.absolutePos(new BlockPos(3, 1, 3))).inflate(40)).forEach(Mob::discard);
        h.succeed();
    }

    // ---------------------------------------------------------------- sight and vessel

    @GameTest(template = "empty", batch = B)
    public static void enderSpectaclesStopTheEndermanStare(GameTestHelper h) {
        ServerPlayer p = EndgameGameTests.newPlayer(h);
        EnderMan em = EntityType.ENDERMAN.create(h.getLevel());
        var plain = new EnderManAngerEvent(em, p);
        SightEvents.stare(plain);
        h.assertTrue(!plain.isCanceled(), "bare head: the stare angers");
        h.assertTrue(!SightEvents.seesSpawns(p), "bare head sees nothing");
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BtcfItems.get("ender_spectacles")));
        var worn = new EnderManAngerEvent(em, p);
        SightEvents.stare(worn);
        h.assertTrue(worn.isCanceled(), "spectacles: no anger");
        h.assertTrue(SightEvents.seesSpawns(p), "spectacles show spawns");
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(EndgameRegistry.TRUE_SIGHT.get(), 100));
        h.assertTrue(SightEvents.seesSpawns(p), "true sight shows spawns");
        h.succeed();
    }

    @GameTest(template = "empty", batch = B)
    public static void hopperXpGoesIntoTheVesselInTwentyPointSteps(GameTestHelper h) {
        BlockPos rel = new BlockPos(2, 1, 2);
        h.setBlock(rel, BtcfBlocks.get("dragon_vessel"));
        ArcaneVesselBlockEntity be = (ArcaneVesselBlockEntity) h.getBlockEntity(rel);
        h.assertTrue(be.insertRegularXp(50, false) == 20, "one step is 20 points");
        h.assertTrue(be.insertRegularXp(20, true) == 0, "nothing while powered");
        be.setRegularXp(990);
        h.assertTrue(be.insertRegularXp(20, false) == 10, "only the room left is taken");
        h.assertTrue(be.insertRegularXp(20, false) == 0, "full");
        h.assertTrue(be.dragonXp() == 0 && be.regularXp() == 1000, "hoppers add regular xp only");
        h.succeed();
    }

    // ---------------------------------------------------------------- blight

    @GameTest(template = "endgame_arena", batch = B)
    public static void blightPlantsOnGrassOnly(GameTestHelper h) {
        BlockPos g = new BlockPos(3, 2, 3);
        h.setBlock(g, Blocks.GRASS_BLOCK);
        h.setBlock(g.east(), Blocks.STONE);
        h.assertTrue(BeaconEffects.blightAt(h.getLevel(), h.absolutePos(g)), "grass becomes blight");
        h.assertTrue(h.getBlockState(g).is(EndgameRegistry.BLIGHT.get()) && h.getBlockState(g).getValue(BlightBlock.STAGE) == 0, "blight stage 0");
        h.assertTrue(!BeaconEffects.blightAt(h.getLevel(), h.absolutePos(g.east())), "stone is left alone");
        h.succeed();
    }

    @GameTest(template = "endgame_arena", batch = B)
    public static void spawnAnchorRollPlantsBlightAtTheRolledSpot(GameTestHelper h) {
        BlockPos anchor = new BlockPos(6, 8, 6);
        BlockPos target = new BlockPos(6, 3, 6);
        h.setBlock(target, Blocks.GRASS_BLOCK);
        ServerLevel level = h.getLevel();
        var point = new BeaconLocations.Point(h.absolutePos(anchor), BeaconKind.SPAWN_ANCHOR, 1);
        int range = io.github.neworangecatfish.btcf.endgame.logic.BeaconRules.BLIGHT_RANGE[1];
        // dice: roll 0 of 10000, x and z offset 0 (value = range), height = target y above the build floor
        boolean miss = BeaconEffects.blight(level, point, new Scripted(5));
        h.assertTrue(!miss && h.getBlockState(target).is(Blocks.GRASS_BLOCK), "a roll other than 0 does nothing");
        boolean hit = BeaconEffects.blight(level, point, new Scripted(0, range, range, h.absolutePos(target).getY() - level.getMinBuildHeight()));
        h.assertTrue(hit && h.getBlockState(target).is(EndgameRegistry.BLIGHT.get()), "the rolled grass block is blighted");
        h.succeed();
    }

    @GameTest(template = "endgame_arena", batch = B)
    public static void blightSpreadFollowsTheBtwLevels(GameTestHelper h) {
        BlightBlock blight = (BlightBlock) EndgameRegistry.BLIGHT.get();
        ServerLevel level = h.getLevel();
        BlockPos a = new BlockPos(3, 2, 3);
        // level 0 spreads to grass and dirt with open sky above (here: air above), not to mycelium or farmland
        h.setBlock(a, Blocks.GRASS_BLOCK);
        blight.spreadTo(level, h.absolutePos(a), 0);
        h.assertTrue(h.getBlockState(a).is(blight) && h.getBlockState(a).getValue(BlightBlock.STAGE) == 0, "grass -> stage 0");
        h.setBlock(a, Blocks.MYCELIUM);
        blight.spreadTo(level, h.absolutePos(a), 1);
        h.assertTrue(h.getBlockState(a).is(Blocks.MYCELIUM), "level 1 does not take mycelium");
        blight.spreadTo(level, h.absolutePos(a), 2);
        h.assertTrue(h.getBlockState(a).is(blight), "level 2 takes mycelium");
        h.setBlock(a, Blocks.FARMLAND);
        blight.spreadTo(level, h.absolutePos(a), 0);
        h.assertTrue(h.getBlockState(a).is(Blocks.FARMLAND), "level 0 does not take farmland");
        blight.spreadTo(level, h.absolutePos(a), 1);
        h.assertTrue(h.getBlockState(a).is(blight), "level 1 takes farmland");
        h.setBlock(a, Blocks.STONE);
        blight.spreadTo(level, h.absolutePos(a), 2);
        h.assertTrue(h.getBlockState(a).is(Blocks.STONE), "stone is safe");
        // a stronger blight raises a weaker one by a step; level 3 sets it to level 3
        h.setBlock(a, blight.withStage(0));
        blight.spreadTo(level, h.absolutePos(a), 2);
        h.assertTrue(h.getBlockState(a).getValue(BlightBlock.STAGE) == 1, "stage 0 -> 1 from level 2");
        blight.spreadTo(level, h.absolutePos(a), 4);
        h.assertTrue(h.getBlockState(a).getValue(BlightBlock.STAGE) == 4, "level 3 source makes level 3");
        h.setBlock(a, blight.withStage(3));
        blight.spreadTo(level, h.absolutePos(a), 4);
        h.assertTrue(h.getBlockState(a).getValue(BlightBlock.STAGE) == 5, "roots of level 2 become roots of level 3");
        // level 3 under cover plants roots
        h.setBlock(a, Blocks.DIRT);
        h.setBlock(a.above(), Blocks.STONE);
        blight.spreadTo(level, h.absolutePos(a), 4);
        h.assertTrue(h.getBlockState(a).getValue(BlightBlock.STAGE) == 5, "covered dirt gets level 3 roots");
        h.succeed();
    }

    @GameTest(template = "endgame_arena", batch = B)
    public static void blightCoveredAndUncoveredConversions(GameTestHelper h) {
        BlightBlock blight = (BlightBlock) EndgameRegistry.BLIGHT.get();
        ServerLevel level = h.getLevel();
        BlockPos a = new BlockPos(3, 2, 3);
        h.setBlock(a, blight.withStage(0));
        h.setBlock(a.above(), Blocks.STONE);
        blight.randomTick(h.getBlockState(a), level, h.absolutePos(a), new Scripted());
        h.assertTrue(h.getBlockState(a).is(Blocks.DIRT), "covered level 0 dies back to dirt");
        h.setBlock(a, blight.withStage(2));
        blight.randomTick(h.getBlockState(a), level, h.absolutePos(a), new Scripted());
        h.assertTrue(h.getBlockState(a).getValue(BlightBlock.STAGE) == 3, "covered level 2 turns into roots");
        h.setBlock(a.above(), Blocks.AIR);
        blight.randomTick(h.getBlockState(a), level, h.absolutePos(a), new Scripted());
        h.assertTrue(h.getBlockState(a).getValue(BlightBlock.STAGE) == 2, "uncovered roots grow back");
        h.setBlock(a, blight.withStage(4));
        h.setBlock(a.above(), Blocks.STONE);
        blight.randomTick(h.getBlockState(a), level, h.absolutePos(a), new Scripted());
        h.assertTrue(h.getBlockState(a).getValue(BlightBlock.STAGE) == 5, "covered level 3 turns into roots");
        h.succeed();
    }

    @GameTest(template = "endgame_arena", batch = B)
    public static void blightEvolvesBesideWaterAndLava(GameTestHelper h) {
        BlightBlock blight = (BlightBlock) EndgameRegistry.BLIGHT.get();
        ServerLevel level = h.getLevel();
        BlockPos a = new BlockPos(3, 2, 3);
        h.setBlock(a, blight.withStage(0));
        h.setBlock(a.east(), Blocks.WATER); // Direction.from3DDataValue: 0 down, 1 up, 2 north, 3 south, 4 west, 5 east
        // dice for stage 0: three spread offsets (1 = no move), then the evolution direction
        blight.randomTick(h.getBlockState(a), level, h.absolutePos(a), new Scripted(1, 1, 1, 5));
        h.assertTrue(h.getBlockState(a).getValue(BlightBlock.STAGE) == 1, "water beside level 0 makes level 1");
        h.setBlock(a.east(), Blocks.LAVA);
        // stage 1: kill leaves (4 rolls x 3 ints), spread (2 x 3 ints), evolve direction
        int[] script = new int[12 + 6 + 1];
        for (int i = 12; i < 18; i++) script[i] = i % 3 == 0 ? 1 : 1;
        script[18] = 5;
        blight.randomTick(h.getBlockState(a), level, h.absolutePos(a), new Scripted(script));
        h.assertTrue(h.getBlockState(a).getValue(BlightBlock.STAGE) == 2, "lava beside level 1 makes level 2, was " + h.getBlockState(a));
        h.succeed();
    }

    @GameTest(template = "endgame_arena", batch = B)
    public static void blightDropsDirtPilesAndHoesGiveLooseDirt(GameTestHelper h) {
        BlockPos a = new BlockPos(3, 2, 3);
        h.setBlock(a, ((BlightBlock) EndgameRegistry.BLIGHT.get()).withStage(1));
        var drops = net.minecraft.world.level.block.Block.getDrops(h.getBlockState(a), h.getLevel(), h.absolutePos(a), null);
        int piles = 0;
        for (ItemStack s : drops) if (net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem()).getPath().equals("dirt_pile")) piles += s.getCount();
        h.assertTrue(piles == BlightBlock.DIRT_PILES, "8 piles of dirt, was " + piles);
        h.succeed();
    }

    // ---------------------------------------------------------------- ender antenna

    /** The monster count of the level is passed in as 0: other tests leave hundreds of monsters standing and the antenna refuses above the cap. */
    @GameTest(template = "endgame_arena", batch = B)
    public static void enderAntennaRollSpawnsAnEndermanOnTheRolledSpot(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos spot = new BlockPos(3, 3, 3);
        h.setBlock(spot.below(), Blocks.STONE);
        // the antenna picks a height below the top block of the column, so the column needs a top above the spot
        h.setBlock(spot.above(5), Blocks.STONE);
        var point = new BeaconLocations.Point(h.absolutePos(new BlockPos(3, 9, 3)), BeaconKind.ENDER_ANTENNA, 1);
        int range = io.github.neworangecatfish.btcf.endgame.logic.BeaconRules.ENDER_SPAWN_RANGE[1];
        Mob none = BeaconEffects.enderAntenna(level, point, new Scripted(5, range, range, h.absolutePos(spot).getY() - level.getMinBuildHeight()), 0);
        h.assertTrue(none == null, "level 1 spawns only when the roll is 0 (1 in 1200), roll 5 does nothing");
        Mob spawned = BeaconEffects.enderAntenna(level, point, new Scripted(0, range, range, h.absolutePos(spot).getY() - level.getMinBuildHeight()), 0);
        h.assertTrue(spawned != null && spawned.getType() == EntityType.ENDERMAN, "an enderman spawned");
        h.assertTrue(spawned.blockPosition().equals(h.absolutePos(spot)), "on the rolled spot, was " + spawned.blockPosition());
        h.assertTrue(BeaconEffects.spawnAntennaMob(level, h.absolutePos(spot.above(5)).offset(0, 10, 0)) == null, "no spawn without a floor");
        spawned.discard();
        h.succeed();
    }

    // ---------------------------------------------------------------- nether portal soul hook

    @GameTest(template = "arena", batch = B)
    public static void netherPortalRandomTickPossessesACreatureNearby(GameTestHelper h) {
        Cow cow = add(h, EntityType.COW, new BlockPos(3, 1, 3));
        BlockPos portal = new BlockPos(1, 2, 1);
        h.setBlock(portal, Blocks.NETHER_PORTAL);
        var abs = h.absolutePos(portal);
        // roll 5 of 10: nothing happens
        Blocks.NETHER_PORTAL.randomTick(h.getBlockState(portal), h.getLevel(), abs, new Scripted(5, 5, 5, 5));
        h.assertTrue(Possession.level(cow) == 0, "roll 5 of 10 does nothing");
        // roll 0 of 10: one soul goes to a creature within 16 blocks (other tests may have left animals, so count them)
        AABB box = new AABB(abs).inflate(16);
        Blocks.NETHER_PORTAL.randomTick(h.getBlockState(portal), h.getLevel(), abs, new Scripted(0, 0, 0, 0));
        int taken = 0;
        for (Mob m : h.getLevel().getEntitiesOfClass(Mob.class, box)) if (Possession.level(m) == 1) taken++;
        h.assertTrue(taken == 1, "exactly one creature took the soul, was " + taken);
        for (Mob m : h.getLevel().getEntitiesOfClass(Mob.class, box)) m.discard();
        h.succeed();
    }

    // ---------------------------------------------------------------- dynamite, steel axe, soul flux

    @GameTest(template = "arena", batch = B)
    public static void litDynamiteExplodesAfterTheFuseAndBreaksBlocks(GameTestHelper h) {
        BlockPos c = new BlockPos(3, 2, 3);
        var d = new io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity(h.getLevel(),
                h.absolutePos(c).getX() + 0.5, h.absolutePos(c).getY() + 0.5, h.absolutePos(c).getZ() + 0.5);
        d.setDeltaMovement(0, 0, 0);
        d.light();
        h.assertTrue(d.isLit() && d.fuse() == io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity.FUSE_TICKS, "lit with a 100 tick fuse");
        h.getLevel().addFreshEntity(d);
        for (int i = 0; i < 98; i++) d.tick();
        h.assertTrue(d.isAlive() && d.fuse() == 2, "still burning, was " + d.fuse());
        // gravity has settled it on the floor by now: put dirt around where it lies, then let it go off
        BlockPos at = d.blockPosition();
        BlockPos[] ring = {at.north(), at.south(), at.east(), at.west()};
        for (BlockPos r : ring) h.getLevel().setBlockAndUpdate(r, Blocks.DIRT.defaultBlockState());
        d.tick();
        h.assertTrue(d.isAlive() && d.fuse() == 1, "1 tick left, was " + d.fuse());
        d.tick();
        h.assertTrue(!d.isAlive(), "gone after the fuse");
        int broken = 0;
        for (BlockPos r : ring) if (h.getLevel().getBlockState(r).isAir()) broken++;
        h.assertTrue(broken >= 1, "the blast broke dirt next to it, broken " + broken);
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void unlitDynamiteComingToRestTurnsBackIntoAnItem(GameTestHelper h) {
        BlockPos at = new BlockPos(5, 1, 5);
        var d = new io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity(h.getLevel(),
                h.absolutePos(at).getX() + 0.5, h.absolutePos(at).getY() + 0.2, h.absolutePos(at).getZ() + 0.5);
        d.setDeltaMovement(0, 0, 0);
        h.getLevel().addFreshEntity(d);
        for (int i = 0; i < 80 && d.isAlive(); i++) d.tick();
        h.assertTrue(!d.isAlive(), "an unlit stick that stopped is picked off the floor as an item");
        h.assertTrue(items(h, at, EndgameRegistry.dynamite()) >= 1, "a dynamite item lies there");
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(at)).inflate(6)).forEach(Entity::discard);
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void dynamiteLightsInFireAndThrowingTakesAFlintAndSteelDamage(GameTestHelper h) {
        BlockPos fire = new BlockPos(3, 1, 3);
        h.setBlock(fire.below(), Blocks.NETHERRACK);
        h.setBlock(fire, Blocks.FIRE);
        var d = new io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity(h.getLevel(),
                h.absolutePos(fire).getX() + 0.5, h.absolutePos(fire).getY() + 0.5, h.absolutePos(fire).getZ() + 0.5);
        d.setDeltaMovement(0, 0, 0);
        h.getLevel().addFreshEntity(d);
        d.tick();
        h.assertTrue(d.isLit(), "a stick in a fire block lights");
        d.discard();
        ServerPlayer p = EndgameGameTests.newPlayer(h);
        ItemStack fas = new ItemStack(Items.FLINT_AND_STEEL);
        p.getInventory().setItem(5, fas);
        ItemStack stick = new ItemStack(EndgameRegistry.dynamite(), 3);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stick);
        stick.getItem().use(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(fas.getDamageValue() == 1, "flint and steel lost 1 durability, was " + fas.getDamageValue());
        h.assertTrue(stick.getCount() == 2, "one stick thrown");
        var thrown = h.getLevel().getEntitiesOfClass(io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity.class, new AABB(p.blockPosition()).inflate(4));
        h.assertTrue(thrown.size() == 1 && thrown.get(0).isLit(), "the thrown stick is lit");
        thrown.forEach(Entity::discard);
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void steelAxeBlocksWhenUsedAndSoulFluxGlows(GameTestHelper h) {
        ItemStack axe = new ItemStack(BtcfItems.get("steel_axe"));
        h.assertTrue(axe.getUseAnimation() == net.minecraft.world.item.UseAnim.BLOCK && axe.getUseDuration() == 72000, "steel axe is held up like a sword");
        ServerPlayer p = EndgameGameTests.newPlayer(h);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, axe);
        axe.getItem().use(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(p.isUsingItem(), "using starts the block pose");
        p.stopUsingItem();
        p.setShiftKeyDown(true);
        axe.getItem().use(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(!p.isUsingItem(), "sneaking skips it");
        h.assertTrue(BtcfItems.get("soul_flux").isFoil(new ItemStack(BtcfItems.get("soul_flux"))), "soul flux glows");
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void infusedSkullIsMadeFromUrnFluxAndWitherSkullAndIsTheWitherHead(GameTestHelper h) {
        var id = new net.minecraft.resources.ResourceLocation(BtcfInfo.MOD_ID, "infused_skull");
        var recipe = h.getLevel().getRecipeManager().byKey(id);
        h.assertTrue(recipe.isPresent(), "recipe btcf:infused_skull is loaded");
        var r = recipe.get();
        h.assertTrue(r.getResultItem(h.getLevel().registryAccess()).is(EndgameRegistry.INFUSED_SKULL_ITEM.get()), "it makes the infused skull");
        var in = r.getIngredients();
        h.assertTrue(in.size() == 3 && in.stream().anyMatch(g -> g.test(new ItemStack(EndgameRegistry.soulUrn())))
                && in.stream().anyMatch(g -> g.test(new ItemStack(BtcfItems.get("soul_flux"))))
                && in.stream().anyMatch(g -> g.test(new ItemStack(Items.WITHER_SKELETON_SKULL))), "soul urn, soul flux and a wither skeleton skull");
        h.assertTrue(!in.stream().anyMatch(g -> g.test(new ItemStack(Items.SKELETON_SKULL))), "a plain skull does not do");
        h.setBlock(new BlockPos(2, 1, 2), EndgameRegistry.INFUSED_SKULL.get());
        h.assertBlock(new BlockPos(2, 1, 2), b -> b == EndgameRegistry.INFUSED_SKULL.get(), "placed");
        h.assertTrue(EndgameRegistry.INFUSED_SKULL_ITEM.get().isFoil(new ItemStack(EndgameRegistry.INFUSED_SKULL_ITEM.get())), "glows");
        // a plain wither skull row is no longer a wither head
        BlockPos mid = new BlockPos(3, 4, 5);
        for (int dz = -1; dz <= 1; dz++) {
            h.setBlock(mid.offset(0, -1, dz), Blocks.BONE_BLOCK);
            h.setBlock(mid.offset(0, 0, dz), Blocks.WITHER_SKELETON_SKULL);
        }
        h.setBlock(mid.offset(0, -2, 0), Blocks.BONE_BLOCK);
        h.assertTrue(!io.github.neworangecatfish.btcf.endgame.soul.SoulStructures.attempt(h.getLevel(), h.absolutePos(mid.offset(0, -2, 0))), "plain wither skulls do not build a wither");
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void wallInfusedSkullDropsTheItem(GameTestHelper h) {
        BlockPos wall = new BlockPos(6, 2, 6);
        h.setBlock(wall, EndgameRegistry.INFUSED_WALL_SKULL.get());
        var drops = net.minecraft.world.level.block.Block.getDrops(h.getBlockState(wall), h.getLevel(), h.absolutePos(wall), null);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(EndgameRegistry.INFUSED_SKULL_ITEM.get()), "the wall skull drops the infused skull item");
        h.succeed();
    }

    // ---------------------------------------------------------------- ender chests

    @GameTest(template = "endgame_arena", batch = B)
    public static void enderChestInventoryDependsOnTheAntennaLevel(GameTestHelper h) {
        var ender = BtcfBlocks.get("ender_block");
        BlockPos beacon = new BlockPos(4, 4, 4);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) h.setBlock(beacon.offset(x, -1, z), ender);
        h.setBlock(beacon, EndgameRegistry.BEACON.get());
        io.github.neworangecatfish.btcf.endgame.beacon.BtcfBeaconBlockEntity.forceSky(h.getLevel(), h.absolutePos(beacon), true);
        var be = (io.github.neworangecatfish.btcf.endgame.beacon.BtcfBeaconBlockEntity) h.getBlockEntity(beacon);
        be.updatePowerState(h.getLevel());
        h.assertTrue(be.getLevels() == 1, "level 1 ender antenna, was " + be.getLevels());
        BlockPos chest = beacon.east();
        h.setBlock(chest, Blocks.ENDER_CHEST);
        h.assertTrue(io.github.neworangecatfish.btcf.endgame.enderchest.EnderChests.antennaLevel(h.getLevel(), h.absolutePos(chest)) == 1, "chest on the ring sees level 1");
        BlockPos far = new BlockPos(8, 4, 8);
        h.setBlock(far.below(), ender);
        h.setBlock(far, Blocks.ENDER_CHEST);
        h.assertTrue(io.github.neworangecatfish.btcf.endgame.enderchest.EnderChests.antennaLevel(h.getLevel(), h.absolutePos(far)) == 0, "no beacon in reach: level 0");
        BlockPos plain = new BlockPos(2, 2, 8);
        h.setBlock(plain, Blocks.ENDER_CHEST);
        h.assertTrue(io.github.neworangecatfish.btcf.endgame.enderchest.EnderChests.antennaLevel(h.getLevel(), h.absolutePos(plain)) == 0, "no ender block below: level 0");
        var store = io.github.neworangecatfish.btcf.endgame.enderchest.EnderStore.get(h.getLevel().getServer());
        var low = store.container(io.github.neworangecatfish.btcf.endgame.enderchest.EnderStore.keyFor(1, h.getLevel(), h.absolutePos(chest)));
        var farLow = store.container(io.github.neworangecatfish.btcf.endgame.enderchest.EnderStore.keyFor(1, h.getLevel(), h.absolutePos(far)));
        h.assertTrue(low == farLow, "level 1 shares one inventory per dimension");
        var own = store.container(io.github.neworangecatfish.btcf.endgame.enderchest.EnderStore.keyFor(0, h.getLevel(), h.absolutePos(far)));
        var own2 = store.container(io.github.neworangecatfish.btcf.endgame.enderchest.EnderStore.keyFor(0, h.getLevel(), h.absolutePos(plain)));
        h.assertTrue(own != own2 && own != low, "level 0 chests have their own inventory");
        own.setItem(0, new ItemStack(Items.DIAMOND, 3));
        var saved = io.github.neworangecatfish.btcf.endgame.enderchest.EnderStore.load(store.save(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(saved.container(io.github.neworangecatfish.btcf.endgame.enderchest.EnderStore.keyFor(0, h.getLevel(), h.absolutePos(far))).getItem(0).getCount() == 3, "contents survive saving");
        store.remove(io.github.neworangecatfish.btcf.endgame.enderchest.EnderStore.keyFor(0, h.getLevel(), h.absolutePos(far)));
        store.remove(io.github.neworangecatfish.btcf.endgame.enderchest.EnderStore.keyFor(0, h.getLevel(), h.absolutePos(plain)));
        h.succeed();
    }

    // ---------------------------------------------------------------- soul sand pile

    @GameTest(template = "arena", batch = B)
    public static void spawnLocationListKeepsPointsOnceAndFindsTheClosest(GameTestHelper h) {
        var store = io.github.neworangecatfish.btcf.endgame.pile.SpawnLocations.get(h.getLevel().getServer());
        BlockPos near = h.absolutePos(new BlockPos(1, 1, 1)).offset(60, 0, 0);
        BlockPos far = h.absolutePos(new BlockPos(1, 1, 1)).offset(-3000, 0, 40);
        store.addIfNew(near);
        store.addIfNew(far);
        store.addIfNew(near);
        h.assertTrue(store.points().stream().filter(p -> p.equals(near)).count() == 1, "a point is stored once");
        BlockPos from = h.absolutePos(new BlockPos(2, 1, 2));
        h.assertTrue(near.equals(store.closest(from.getX(), from.getZ())), "closest by horizontal distance");
        var back = io.github.neworangecatfish.btcf.endgame.pile.SpawnLocations.load(store.save(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(back.points().contains(near) && back.points().contains(far), "points survive saving");
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void netherrackIsSofterToBreakThanVanillaAndNetherStarCraftingIsDetected(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, Blocks.NETHERRACK);
        float hardness = h.getBlockState(at).getDestroySpeed(h.getLevel(), h.absolutePos(at));
        h.assertTrue(Math.abs(hardness - 0.6F) < 1e-4, "BTW netherrack hardness 0.6, was " + hardness);
        net.minecraft.world.SimpleContainer grid = new net.minecraft.world.SimpleContainer(9);
        h.assertTrue(!io.github.neworangecatfish.btcf.endgame.NetherStarCrafting.usesNetherStar(grid), "empty grid");
        grid.setItem(4, new ItemStack(Items.NETHER_STAR));
        h.assertTrue(io.github.neworangecatfish.btcf.endgame.NetherStarCrafting.usesNetherStar(grid), "nether star in the grid");
        h.succeed();
    }

    // ---------------------------------------------------------------- small nether and end rows

    @GameTest(template = "arena", batch = B)
    public static void flintAndSteelStartsOneUseInFourAndEveryUseCostsDurability(GameTestHelper h) {
        ServerPlayer p = EndgameGameTests.newPlayer(h);
        BlockPos stone = new BlockPos(2, 1, 2);
        h.setBlock(stone, Blocks.STONE);
        ItemStack fas = new ItemStack(Items.FLINT_AND_STEEL);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, fas);
        int tries = 400, blocked = 0;
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(stone)), net.minecraft.core.Direction.UP, h.absolutePos(stone), false);
        for (int i = 0; i < tries; i++) {
            fas.setDamageValue(0);
            var e = new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(p, net.minecraft.world.InteractionHand.MAIN_HAND, h.absolutePos(stone), hit);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(e);
            if (e.isCanceled()) {
                blocked++;
                h.assertTrue(fas.getDamageValue() == 1, "a failed try still costs 1 durability");
            }
        }
        h.assertTrue(blocked > 250 && blocked < 340, "about 3 in 4 tries do nothing, was " + blocked + " of " + tries);
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void netherrackPlacedInTheOverworldIsTheFallingKindAndCaneStopsInTheEnd(GameTestHelper h) {
        BlockPos at = new BlockPos(3, 2, 3);
        h.setBlock(at, Blocks.NETHERRACK);
        h.assertTrue(io.github.neworangecatfish.btcf.endgame.NetherMisc.convertNetherrack(h.getLevel(), h.absolutePos(at)), "converted");
        h.assertTrue(h.getBlockState(at).is(BtcfBlocks.get("falling_netherrack")) || h.getBlockState(at).isAir(), "now falling netherrack (or already fallen)");
        h.assertTrue(io.github.neworangecatfish.btcf.endgame.NetherMisc.caneMayGrow(net.minecraft.world.level.Level.OVERWORLD), "cane grows in the overworld");
        h.assertTrue(!io.github.neworangecatfish.btcf.endgame.NetherMisc.caneMayGrow(net.minecraft.world.level.Level.END), "not in the End");
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void netherBricksDropTheLooseBlockAndEnderChestSpillsItsOwnItems(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, Blocks.NETHER_BRICKS);
        var drops = net.minecraft.world.level.block.Block.getDrops(h.getBlockState(at), h.getLevel(), h.absolutePos(at), null, null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.get(0).is(BtcfBlocks.get("loose_nether_brick").asItem()), "nether bricks drop the loose block, got " + drops);
        BlockPos chest = new BlockPos(5, 1, 5);
        h.setBlock(chest, Blocks.ENDER_CHEST);
        var store = io.github.neworangecatfish.btcf.endgame.enderchest.EnderStore.get(h.getLevel().getServer());
        store.container(io.github.neworangecatfish.btcf.endgame.enderchest.EnderStore.chestKey(h.getLevel(), h.absolutePos(chest))).setItem(3, new ItemStack(Items.EMERALD, 5));
        h.assertTrue(io.github.neworangecatfish.btcf.endgame.enderchest.EnderChests.ejectOwn(h.getLevel(), h.absolutePos(chest)), "contents spilled");
        h.assertTrue(items(h, chest, Items.EMERALD) == 5, "5 emeralds lie there");
        h.assertTrue(!io.github.neworangecatfish.btcf.endgame.enderchest.EnderChests.ejectOwn(h.getLevel(), h.absolutePos(chest)), "nothing left to spill");
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(chest)).inflate(6)).forEach(Entity::discard);
        h.succeed();
    }
    @GameTest(template = "arena", batch = B)
    public static void netherrackNeedsAnIronPickToBeDugQuickly(GameTestHelper h) {
        var state = Blocks.NETHERRACK.defaultBlockState();
        float base = 8.0F;
        float wood = io.github.neworangecatfish.btcf.endgame.NetherMisc.netherrackSpeed(base, new ItemStack(Items.WOODEN_PICKAXE), state);
        float stone = io.github.neworangecatfish.btcf.endgame.NetherMisc.netherrackSpeed(base, new ItemStack(Items.STONE_PICKAXE), state);
        float iron = io.github.neworangecatfish.btcf.endgame.NetherMisc.netherrackSpeed(base, new ItemStack(Items.IRON_PICKAXE), state);
        h.assertTrue(wood < base && stone < base, "wood and stone pickaxes lose their speed bonus on netherrack: " + wood + ", " + stone);
        h.assertTrue(iron == base, "an iron pickaxe keeps its speed");
        h.assertTrue(io.github.neworangecatfish.btcf.endgame.NetherMisc.netherrackSpeed(base, new ItemStack(Items.WOODEN_PICKAXE), Blocks.STONE.defaultBlockState()) == base, "other blocks are unchanged");
        ServerPlayer p = EndgameGameTests.newPlayer(h);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        float hand = state.getDestroyProgress(p, h.getLevel(), h.absolutePos(new BlockPos(3, 1, 3)));
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_PICKAXE));
        float withWood = state.getDestroyProgress(p, h.getLevel(), h.absolutePos(new BlockPos(3, 1, 3)));
        h.assertTrue(Math.abs(withWood - hand) < 0.02F * hand, "a wood pickaxe digs netherrack at hand speed: " + withWood + " vs " + hand);
        h.succeed();
    }

    @GameTest(template = "arena", batch = B)
    public static void flintAndSteelAttemptsStartleNearbyAnimals(GameTestHelper h) {
        ServerPlayer p = EndgameGameTests.newPlayer(h);
        var near = add(h, net.minecraft.world.entity.EntityType.COW, new BlockPos(3, 1, 3));
        var far = add(h, net.minecraft.world.entity.EntityType.COW, new BlockPos(3, 1, 3));
        far.setPos(p.getX() + 20, p.getY(), p.getZ());
        near.setPos(p.getX() + 3, p.getY(), p.getZ());
        h.assertTrue(near.getLastHurtByMob() == null, "calm cow");
        io.github.neworangecatfish.btcf.endgame.NetherMisc.startleNearbyAnimals(p);
        h.assertTrue(near.getLastHurtByMob() == p, "the cow within 6 blocks flees the player");
        h.assertTrue(far.getLastHurtByMob() == null, "the far cow does not care");
        near.discard();
        far.discard();
        h.succeed();
    }
}
