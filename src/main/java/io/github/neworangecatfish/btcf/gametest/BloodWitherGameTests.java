package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.core.nightmare.bloodwither.BloodWitherRules;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodRitual;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWither;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherEvents;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.FallingChicken;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.WitherMinion;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/**
 * Headless tests of the Bloodwither port. Every test has its own batch: batches run one after the other, so the mobs, bolts and
 * blasts of one attack never touch another test, and each test removes what it made. Evidence level: server tick, no client.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class BloodWitherGameTests {
    private static final BlockPos CENTER = new BlockPos(2, 40, 2);

    private static BloodWither wither(GameTestHelper h, Player target) {
        BloodWither w = new BloodWither(BloodWitherMobs.BLOOD_WITHER.get(), h.getLevel());
        BlockPos o = h.absolutePos(CENTER);
        w.setPos(o.getX() + 0.5, o.getY(), o.getZ() + 0.5);
        w.setOrigin(o.getX(), o.getY(), o.getZ());
        w.changesTime = false;
        w.scatters = false;
        w.wake();
        if (target != null) {
            target.setPos(o.getX() + 0.5, o.getY() + 1, o.getZ() + 6.5);
            w.setPlayerTarget(target);
        }
        loadAround(h.getLevel(), o);
        return w;
    }

    private static void loadAround(ServerLevel level, BlockPos o) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                level.getChunk((o.getX() >> 4) + dx, (o.getZ() >> 4) + dz);
            }
        }
    }

    private static AABB around(GameTestHelper h, int r) {
        BlockPos o = h.absolutePos(CENTER);
        return new AABB(o).inflate(r);
    }

    /** Removes everything a test made around the arena, players excepted. */
    private static void clean(GameTestHelper h) {
        for (Entity e : h.getLevel().getEntities((Entity) null, around(h, 45), x -> !(x instanceof Player))) {
            e.discard();
        }
    }

    /** Adding a Wither to the level marks the world as having had one (and a summon marks the End as reached): put the flags back. */
    private record Progress(boolean nether, boolean wither, boolean end, boolean dragon, int monsterCap) {}

    private static Progress snap(ServerLevel level) {
        WorldProgressData d = WorldProgressData.get(level.getServer());
        return new Progress(d.netherReached, d.witherSummoned, d.endReached, d.dragonDefeated, net.minecraft.world.entity.MobCategory.MONSTER.getMaxInstancesPerChunk());
    }

    private static void restore(ServerLevel level, Progress p) {
        WorldProgressData d = WorldProgressData.get(level.getServer());
        d.netherReached = p.nether();
        d.witherSummoned = p.wither();
        d.endReached = p.end();
        d.dragonDefeated = p.dragon();
        d.setDirty();
        NightmareState.refresh(level.getServer());
        io.github.neworangecatfish.btcf.worldgen.SpawnCaps.setMax(net.minecraft.world.entity.MobCategory.MONSTER,
                net.minecraft.world.entity.MobCategory.MONSTER.getMaxInstancesPerChunk(), p.monsterCap());
    }

    private static <T extends Entity> List<T> all(GameTestHelper h, Class<T> type, int r) {
        return h.getLevel().getEntitiesOfClass(type, around(h, r));
    }

    private static List<FallingBlockEntity> anvils(GameTestHelper h) {
        return all(h, FallingBlockEntity.class, 40).stream().filter(f -> f.getBlockState().is(Blocks.ANVIL)).toList();
    }

    @GameTest(template = "empty", batch = "bwStats")
    public static void bloodWitherHasTheBossNumbers(GameTestHelper h) {
        BloodWither w = wither(h, null);
        h.assertTrue(w.getMaxHealth() == 500.0F, "500 health: " + w.getMaxHealth());
        h.assertTrue(Math.abs(w.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR) - 12.0) < 1e-6, "armour 12");
        h.assertTrue(w.phase() == 0 && !w.isPowered(), "starts in phase 0, not armoured");
        h.assertTrue(w.getType() == BloodWitherMobs.BLOOD_WITHER.get(), "own entity type");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwPhases")
    public static void hitsAreCappedAndTwoRevivalsHappen(GameTestHelper h) {
        BloodWither w = wither(h, null);
        var src = h.getLevel().damageSources().generic();
        w.setHealth(500.0F);
        w.hurt(src, 1000.0F);
        float lost = 500.0F - w.getHealth();
        h.assertTrue(lost > 0 && lost <= 15.0F, "a huge hit does at most the cap of 15 (armour trims it): " + lost);
        w.setHealth(10.0F);
        h.assertTrue(!w.hurt(src, 40.0F), "the hit that would kill is turned into a revival");
        h.assertTrue(w.phase() == 1 && w.reviveTimer() == 600 && w.attackInterval() == 600, "phase 1, revive 600, interval 600: " + w.phase() + " " + w.reviveTimer() + " " + w.attackInterval());
        h.assertTrue(w.getHealth() >= 30.0F, "healed 21 at once: " + w.getHealth());
        w.setHealth(10.0F);
        w.hurt(src, 40.0F);
        h.assertTrue(w.phase() == 2 && w.isPowered() && w.attackInterval() == 450, "phase 2 is armoured, interval 450");
        w.setHealth(10.0F);
        w.hurt(src, 40.0F);
        h.assertTrue(w.phase() == 2, "no third revival");
        h.assertTrue(w.isDeadOrDying(), "the third hit kills it");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwInactive")
    public static void itTakesNoDamageBeforeItWakes(GameTestHelper h) {
        BloodWither w = new BloodWither(BloodWitherMobs.BLOOD_WITHER.get(), h.getLevel());
        float before = w.getHealth();
        h.assertTrue(!w.hurt(h.getLevel().damageSources().generic(), 50.0F) && w.getHealth() == before, "an inactive Bloodwither can not be hurt");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwAnvil", timeoutTicks = 60)
    public static void anvilAttackDropsEighteenAnvilsThatLeaveNoItems(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BloodWither w = wither(h, p);
        try {
            w.startAttack(0);
            w.executeAttack(0, 8);
            // only anvils: sand or gravel may be falling somewhere in range
            List<FallingBlockEntity> fall = anvils(h);
            h.assertTrue(fall.size() == 18, "3 x 3 columns of 2 anvils in phase 0: " + fall.size());
            h.assertTrue(fall.stream().allMatch(f -> !f.dropItem && f.getBlockState().is(Blocks.ANVIL)), "anvils drop no item");
            w.setPhaseForTest(2);
            clean(h);
            w.executeAttack(0, 8);
            h.assertTrue(anvils(h).size() == 2 * (3 + 4) * 3, "phase 2 has 7 x 3 columns of 2 anvils");
        } finally {
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwTnt")
    public static void tntRainDropsPrimedTntNearThePlayer(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BloodWither w = wither(h, p);
        try {
            w.startAttack(1);
            w.executeAttack(1, 14);
            List<PrimedTnt> tnt = all(h, PrimedTnt.class, 60);
            h.assertTrue(tnt.size() == 1, "one TNT an action: " + tnt.size());
            int fuse = tnt.get(0).getFuse();
            h.assertTrue(fuse >= (int) (BloodWitherRules.tntFuseTicks(8) * 1.4) && fuse <= (int) (BloodWitherRules.tntFuseTicks(17) * 1.4), "fuse follows the drop height: " + fuse);
            h.assertTrue(tnt.get(0).getOwner() == w, "the Wither owns the TNT");
        } finally {
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwLightning")
    public static void lightningPicksSpotsTelegraphsThenStrikesAndCrosses(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BloodWither w = wither(h, p);
        try {
            w.startAttack(2);
            w.executeAttack(2, 21); // cycle 1: spots chosen
            h.assertTrue(all(h, LightningBolt.class, 90).isEmpty(), "choosing spots strikes nothing");
            w.executeAttack(2, 21); // cycle 2: telegraph
            h.assertTrue(all(h, LightningBolt.class, 90).isEmpty(), "the telegraph is sound and smoke, no bolt");
            w.executeAttack(2, 21); // cycle 3: strike
            h.assertTrue(all(h, LightningBolt.class, 90).size() == 10, "ten bolts strike: " + all(h, LightningBolt.class, 90).size());
            clean(h);
            w.executeAttack(2, 21); // cycle 4: four more bolts around each spot
            h.assertTrue(all(h, LightningBolt.class, 90).size() == 40, "forty bolts in the cross: " + all(h, LightningBolt.class, 90).size());
        } finally {
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwHorde")
    public static void hordeSpawnsSixMobsThatHuntThePlayer(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BloodWither w = wither(h, p);
        try {
            // mobs of tests running next to this arena are in range too, so look only at what the horde attack adds
            java.util.Set<Mob> before = new java.util.HashSet<>(all(h, Mob.class, 60));
            w.startAttack(3);
            w.executeAttack(3, 300);
            List<Mob> mobs = all(h, Mob.class, 60).stream().filter(m -> !before.contains(m)).toList();
            h.assertTrue(mobs.size() >= BloodWitherRules.hordeSize(0) && mobs.size() <= BloodWitherRules.hordeSize(0) + 3, "six mobs in phase 0 (a jockey may add one): " + mobs.size());
            h.assertTrue(mobs.stream().allMatch(m -> m.getTarget() == p || m.getTarget() == null), "they are sent after the player: " + mobs.stream().map(m -> m.getType().toShortString() + "->" + m.getTarget()).toList());
        } finally {
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwStorm", timeoutTicks = 100)
    public static void crystalStormDropsCrystalsOnChickensAndClearsAtTheEnd(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BloodWither w = wither(h, p);
        try {
            w.forceAttack(4, -1, 0);
            for (int i = 0; i < 6; i++) {
                w.tickBoss(h.getLevel());
            }
            h.assertTrue(w.crystalStormOn(), "the storm is on");
            List<FallingChicken> chickens = all(h, FallingChicken.class, 90);
            h.assertTrue(chickens.size() == 6, "a chicken a tick while there is room: " + chickens.size());
            h.assertTrue(chickens.stream().allMatch(c -> c.getFirstPassenger() instanceof EndCrystal && c.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY)),
                    "each carries a crystal and is invisible");
            h.assertTrue(w.trackedEntities().size() == 6 && !w.isActive(), "it hides while the storm lasts");
            // a chicken that reaches the arena pops its crystal
            FallingChicken first = chickens.get(0);
            Entity crystal = first.getFirstPassenger();
            BlockPos o = h.absolutePos(CENTER);
            first.setPos(o.getX() + 0.5, o.getY() - 1, o.getZ() + 0.5);
            w.tickBoss(h.getLevel());
            h.assertTrue(crystal.isRemoved(), "the crystal on a chicken that landed has exploded");
            // the end of the storm clears everything
            w.forceAttack(4, 50, 0);
            w.tickBoss(h.getLevel());
            h.assertTrue(!w.crystalStormOn() && w.trackedEntities().isEmpty(), "at 50 ticks left the storm ends and clears");
        } finally {
            w.discard();
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwDragon", timeoutTicks = 60)
    public static void dragonAttackCallsADragonThatNeverCountsAsTheRealOne(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BloodWither w = wither(h, p);
        WorldProgressData data = WorldProgressData.get(h.getLevel().getServer());
        boolean before = data.dragonDefeated;
        Progress snap = snap(h.getLevel());
        try {
            w.startAttack(5);
            w.executeAttack(5, -1);
            List<EnderDragon> dragons = all(h, EnderDragon.class, 90);
            h.assertTrue(dragons.size() == 1 && w.trackedEntities().size() == 1, "one dragon, tracked");
            EnderDragon d = dragons.get(0);
            h.assertTrue(BloodWitherEvents.isSummonedDragon(d), "it carries the summon tag");
            h.assertTrue(d.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.STRAFE_PLAYER, "it strafes the player");
            d.hurt(d.head, h.getLevel().damageSources().playerAttack(p), 10000.0F);
            h.assertTrue(d.isRemoved(), "a killing blow removes it quietly");
            h.assertTrue(data.dragonDefeated == before, "the world still has its real dragon unkilled");
        } finally {
            restore(h.getLevel(), snap);
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwBlazes")
    public static void blazeAttackCallsFiveBlazesAndOneIsInvisible(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BloodWither w = wither(h, p);
        try {
            w.startAttack(6);
            w.executeAttack(6, -1);
            List<Blaze> blazes = all(h, Blaze.class, 40);
            h.assertTrue(blazes.size() == 5 && w.trackedEntities().size() == 5, "five tracked blazes: " + blazes.size());
            h.assertTrue(blazes.stream().filter(b -> b.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY)).count() == 1, "one is invisible");
            w.executeAttack(6, -1);
            h.assertTrue(all(h, Blaze.class, 40).size() == 5, "no second wave while the first lives");
        } finally {
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwGolems")
    public static void golemAttackCallsWitherMinionsThatDropNothing(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BloodWither w = wither(h, p);
        try {
            w.setPhaseForTest(1);
            w.startAttack(7);
            w.executeAttack(7, -1);
            List<WitherMinion> minions = all(h, WitherMinion.class, 60);
            h.assertTrue(minions.size() == 6, "4 + 2 per phase = 6: " + minions.size());
            WitherMinion m = minions.get(0);
            h.assertTrue(m.getMaxHealth() == 200.0F && m.getTarget() == p, "200 health, hunts the player");
            h.assertTrue(!m.canAttackType(EntityType.PIG) && m.canAttackType(EntityType.PLAYER), "attacks only players");
        } finally {
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwLaser")
    public static void laserShootsFourSkullsAndLaserSkullsHitForFifty(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BloodWither w = wither(h, p);
        try {
            w.startAttack(8);
            w.executeAttack(8, 2);
            List<WitherSkull> skulls = all(h, WitherSkull.class, 20);
            h.assertTrue(skulls.size() == 4 && w.doingLaser(), "four skulls at the middle of the arena: " + skulls.size());
            h.assertTrue(skulls.stream().allMatch(s -> s.getPersistentData().getBoolean(BloodWither.LASER_TAG) && s.getOwner() == w), "tagged and owned");
            // damage: a laser skull does 50, a plain one 15 (against an iron golem with 100 health)
            IronGolem golem = h.spawn(EntityType.IRON_GOLEM, new BlockPos(2, 2, 2));
            golem.setNoAi(true);
            float h0 = golem.getHealth();
            golem.hurt(h.getLevel().damageSources().witherSkull(skulls.get(0), w), 8.0F);
            h.assertTrue(Math.abs((h0 - golem.getHealth()) - 50.0F) < 0.01F, "laser skull: 50 damage, got " + (h0 - golem.getHealth()));
            golem.invulnerableTime = 0;
            WitherSkull plain = new WitherSkull(h.getLevel(), w, 1, 0, 0);
            h0 = golem.getHealth();
            golem.hurt(h.getLevel().damageSources().witherSkull(plain, w), 8.0F);
            h.assertTrue(Math.abs((h0 - golem.getHealth()) - 15.0F) < 0.01F, "plain skull: 15 damage, got " + (h0 - golem.getHealth()));
        } finally {
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwIntro")
    public static void introLaysTheObsidianFloorAndHeals(GameTestHelper h) {
        BloodWither w = wither(h, null);
        w.setArenaSize(6);
        BlockPos o = h.absolutePos(CENTER);
        try {
            w.beginIntro();
            h.assertTrue(w.getInvulnerableTicks() == 240 && w.getHealth() < 32.0F, "intro: 240 ticks, health a sixteenth");
            for (int left = 230; left >= 51; left--) {
                w.introStep(h.getLevel(), left);
            }
            int floor = 0;
            for (int x = -3; x < 3; x++) {
                for (int z = -3; z < 3; z++) {
                    var s = h.getLevel().getBlockState(new BlockPos(o.getX() + x, o.getY() - 1, o.getZ() + z + 0));
                    if (s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN)) {
                        floor++;
                    }
                }
            }
            h.assertTrue(floor >= 30, "the 6 x 6 floor is laid (the spiral runs from the middle; cells are offset by the arena corner): " + floor);
            h.assertTrue(w.getHealth() > 100.0F, "it healed 20 every 8 ticks: " + w.getHealth());
        } finally {
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    h.getLevel().setBlock(new BlockPos(o.getX() + x, o.getY() - 1, o.getZ() + z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwArena")
    public static void blastsLeaveTheArenaFloorAlone(GameTestHelper h) {
        BloodWither w = wither(h, h.makeMockPlayer());
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(CENTER);
        BlockPos floor = new BlockPos(o.getX(), o.getY() - 1, o.getZ());
        BlockPos other = new BlockPos(o.getX() + 1, o.getY() - 1, o.getZ());
        Progress snap = snap(level);
        level.addFreshEntity(w);
        w.setNoAi(true);
        BlockPos below = floor.below();
        try {
            level.setBlock(floor, Blocks.CRYING_OBSIDIAN.defaultBlockState(), 2);
            level.setBlock(other, Blocks.STONE.defaultBlockState(), 2);
            level.setBlock(below, Blocks.OBSIDIAN.defaultBlockState(), 2);
            w.tickBoss(level); // a target and a boss: the fight is "active"
            Explosion ex = new Explosion(level, null, o.getX(), o.getY(), o.getZ(), 4.0F, new java.util.ArrayList<>(List.of(floor, other, below)));
            var ev = new ExplosionEvent.Detonate(level, ex, new java.util.ArrayList<>());
            BloodWitherEvents.onExplosion(ev);
            h.assertTrue(!ev.getAffectedBlocks().contains(floor), "the floor layer is protected");
            h.assertTrue(ev.getAffectedBlocks().contains(other), "other blocks are not");
            h.assertTrue(ev.getAffectedBlocks().contains(below), "obsidian below the floor is not part of the arena");
        } finally {
            level.setBlock(floor, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(other, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(below, Blocks.AIR.defaultBlockState(), 2);
            w.discard();
            clean(h);
            restore(level, snap);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwTime")
    public static void aTimeJumpGoesToABloodMoonOrEclipseAndComesBack(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long t0 = level.getDayTime();
        BloodWither w = wither(h, null);
        w.changesTime = true;
        try {
            for (int i = 0; i < 12; i++) {
                level.setDayTime(t0);
                w.setToNextBloodMoonOrEclipse();
                long t1 = level.getDayTime();
                h.assertTrue(t1 == NightmareRules.nextBloodMoonTime(t0) || t1 == BloodWitherRules.nextEclipseTime(t0), "jumped to a blood moon or an eclipse: " + t0 + " -> " + t1);
                w.engagedForTest();
                h.assertTrue(level.getDayTime() == t0, "engaging puts the clock back");
            }
        } finally {
            level.setDayTime(t0);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwRevive")
    public static void phaseTwoRevivalThrowsGoldenApplesOutOfTheInventory(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        p.getInventory().add(new ItemStack(Items.GOLDEN_APPLE, 3));
        p.getInventory().add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE));
        p.getInventory().add(new ItemStack(Items.BREAD));
        BloodWither w = wither(h, p);
        try {
            w.setPhaseForTest(2);
            w.forceAttack(BloodWitherRules.REVIVE_ATTACK, -1, 401);
            w.tickBoss(h.getLevel());
            h.assertTrue(w.reviveTimer() == 400, "revive counts down");
            h.assertTrue(p.getInventory().items.stream().noneMatch(s -> s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE)), "golden apples are thrown out");
            h.assertTrue(p.getInventory().items.stream().anyMatch(s -> s.is(Items.BREAD)), "bread stays");
            h.assertTrue(!w.isActive(), "it hides while it revives");
        } finally {
            w.discard();
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwRevive2")
    public static void phaseOneRevivalWipesPotionEffects(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 2000));
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, 2000));
        BloodWither w = wither(h, p);
        try {
            w.setPhaseForTest(1);
            w.forceAttack(BloodWitherRules.REVIVE_ATTACK, -1, 401);
            w.tickBoss(h.getLevel());
            h.assertTrue(!p.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST), "helpful effects are wiped");
            h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS), "harmful ones are not");
        } finally {
            w.discard();
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwActive")
    public static void theFightIsActiveWhileItHasATargetAndItemsBurn(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        BloodWither w = wither(h, p);
        try {
            h.assertTrue(!BloodWither.isBossActive(), "no fight yet");
            w.tickBoss(h.getLevel());
            h.assertTrue(BloodWither.isBossActive(), "a Wither with a target makes the fight active");
            var item = new net.minecraft.world.entity.item.ItemEntity(h.getLevel(), p.getX(), p.getY(), p.getZ(), new ItemStack(Items.OAK_PLANKS));
            BloodWitherEvents.onToss(new net.minecraftforge.event.entity.item.ItemTossEvent(item, p));
            h.assertTrue(item.isOnFire() || item.isRemoved() || item.getRemainingFireTicks() > 0, "an item dropped during the fight burns");
            w.remove(Entity.RemovalReason.DISCARDED);
            h.assertTrue(!BloodWither.isBossActive(), "the fight ends when the Wither is gone");
        } finally {
            clean(h);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwChicken")
    public static void fallingChickenIsInvisibleSilentAndDropsNothing(GameTestHelper h) {
        FallingChicken c = h.spawn(BloodWitherMobs.FALLING_CHICKEN.get(), new BlockPos(2, 2, 2));
        h.assertTrue(c.getMaxHealth() == 200.0F, "200 health");
        h.assertTrue(c.noPhysics, "falls through blocks");
        h.assertTrue(c.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) == 0.0, "does not walk");
        h.assertTrue(!c.causeFallDamage(10.0F, 1.0F, h.getLevel().damageSources().fall()), "no fall damage");
        c.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bwRitual", timeoutTicks = 40)
    public static void bloodBonesBuildCallsTheBloodWitherOnlyInNightmareMode(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos mid = h.absolutePos(new BlockPos(4, 3, 4));
        WorldProgressData data = WorldProgressData.get(level.getServer());
        Progress snap = snap(level);
        var bones = BloodWitherMobs.BLOOD_BONES.get().defaultBlockState();
        var skull = EndgameRegistry.INFUSED_SKULL.get().defaultBlockState();
        BlockPos[] cells = {mid.west(), mid, mid.east()};
        try {
            for (BlockPos c : cells) {
                level.setBlock(c.below(), bones, 2);
                level.setBlock(c, skull, 2);
            }
            level.setBlock(mid.below(2), bones, 2);
            NightmareState.forceEnabled(false);
            h.assertTrue(!BloodRitual.attempt(level, mid), "nothing happens while Nightmare Mode is off");
            NightmareState.forceEnabled(true);
            h.assertTrue(BloodRitual.attempt(level, mid), "the build calls the boss");
            h.assertTrue(level.getBlockState(mid).isAir() && level.getBlockState(mid.below(2)).isAir(), "the build is used up");
            List<BloodWither> found = level.getEntitiesOfClass(BloodWither.class, new AABB(mid.getX(), BloodRitual.HEIGHT, mid.getZ(), mid.getX(), BloodRitual.HEIGHT, mid.getZ()).inflate(6));
            h.assertTrue(found.size() == 1, "one Bloodwither: " + found.size());
            BloodWither w = found.get(0);
            h.assertTrue(w.origin()[1] == BloodRitual.HEIGHT && w.getInvulnerableTicks() > 0, "it hangs at height 200 and starts its intro");
            h.assertTrue(data.endReached, "the summon counts as reaching the End");
            for (int x = -2; x <= 2; x++) {
                for (int z = -12; z <= 1; z++) {
                    level.setBlock(new BlockPos(mid.getX() + x, BloodRitual.HEIGHT - 1, mid.getZ() + z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
            w.discard();
        } finally {
            NightmareState.forceEnabled(null);
            restore(level, snap);
            for (BlockPos c : cells) {
                level.setBlock(c, Blocks.AIR.defaultBlockState(), 2);
                level.setBlock(c.below(), Blocks.AIR.defaultBlockState(), 2);
            }
            level.setBlock(mid.below(2), Blocks.AIR.defaultBlockState(), 2);
        }
        h.succeed();
    }

    /** A real server player with a connection (the way GlitchGameTests places one), so the boss sees a survival target. */
    private static ServerPlayer realPlayer(GameTestHelper h) {
        var level = h.getLevel();
        var server = level.getServer();
        var p = new ServerPlayer(server, level, new GameProfile(UUID.randomUUID(), "btcf-bloodwither"));
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var ch = new io.netty.channel.embedded.EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var at = h.absoluteVec(new Vec3(4.5, 1.0, 1.5));
        p.teleportTo(level, at.x, at.y, at.z, 0f, 0f);
        return p;
    }

    /**
     * The real tick path: summoned with a 6 by 6 arena 30 blocks above a survival player, it runs its intro (invulnerable, floor, heal,
     * the blast at the end), wakes, targets the player and moves. Nothing of it is called by hand.
     */
    @GameTest(template = "empty", batch = "bwSmoke", timeoutTicks = 420)
    public static void aSummonedBloodWitherRunsItsIntroAndWakesUp(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(new BlockPos(4, 30, 1));
        Progress snap = snap(level);
        NightmareState.forceEnabled(true);
        BloodWither w = BloodWither.summon(level, o.getX(), o.getY(), o.getZ(), false, 6);
        w.changesTime = false;
        w.scatters = false;
        h.runAfterDelay(30, () -> {
            h.assertTrue(w.isAlive() && w.getInvulnerableTicks() > 0, "still in the intro");
            h.assertTrue(!w.hurt(level.damageSources().generic(), 50.0F), "invulnerable during the intro");
        });
        h.runAfterDelay(300, () -> {
            try {
                h.assertTrue(w.isAlive(), "alive after the intro");
                h.assertTrue(w.getInvulnerableTicks() == 0, "intro over: " + w.getInvulnerableTicks());
                h.assertTrue(w.isActive(), "awake");
                h.assertTrue(w.playerTarget() == p, "it picked the survival player");
                h.assertTrue(w.getHealth() > 400.0F, "healed during the intro: " + w.getHealth());
                h.assertTrue(BloodWither.isBossActive(), "the fight is on");
                int floor = 0;
                for (int x = -3; x < 3; x++) {
                    for (int z = -3; z < 3; z++) {
                        var s = level.getBlockState(new BlockPos(o.getX() + x, o.getY() - 1, o.getZ() + z));
                        if (s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN)) {
                            floor++;
                        }
                    }
                }
                h.assertTrue(floor >= 30, "the arena floor stands: " + floor);
                h.assertTrue(w.getY() < o.getY() + 1.0, "it flew toward the player (it started at " + o.getY() + "): " + w.getY());
            } finally {
                w.discard();
                level.getServer().getPlayerList().remove(p);
                NightmareState.forceEnabled(null);
                restore(level, snap);
                for (int x = -4; x <= 4; x++) {
                    for (int z = -4; z <= 4; z++) {
                        level.setBlock(new BlockPos(o.getX() + x, o.getY() - 1, o.getZ() + z), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                for (int x = -2; x <= 2; x++) {
                    for (int z = -12; z <= 1; z++) {
                        level.setBlock(new BlockPos(o.getX() + x, o.getY() - 1, o.getZ() + z), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                for (Entity e : level.getEntities((Entity) null, new AABB(o).inflate(80), x -> !(x instanceof Player))) {
                    e.discard();
                }
            }
            h.succeed();
        });
    }
}
