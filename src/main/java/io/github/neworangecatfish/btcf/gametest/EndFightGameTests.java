package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.endfight.Attack;
import io.github.neworangecatfish.btcf.core.endfight.Element;
import io.github.neworangecatfish.btcf.core.endfight.EndFightMachine;
import io.github.neworangecatfish.btcf.core.endfight.EndFightPhase;
import io.github.neworangecatfish.btcf.core.endfight.TrialRewards;
import io.github.neworangecatfish.btcf.endfight.DragonReturn;
import io.github.neworangecatfish.btcf.endfight.ElementalAttacks;
import io.github.neworangecatfish.btcf.endfight.EndFightController;
import io.github.neworangecatfish.btcf.endfight.EndFightData;
import io.github.neworangecatfish.btcf.endfight.EndFightGate;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Elemental Trial (docs/END_FIGHT.md) with allays as stand-ins for the three Ice and Fire dragons, in the real End
 * level. They share the End level and the world data, so each test has its own batch (batches run one after the other).
 * The real dragons are checked by {@link IceAndFireSpikeGameTests} (needs the optional jars).
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class EndFightGameTests {
    private static final ResourceLocation STAND_IN = new ResourceLocation("minecraft", "allay");

    /** Puts the shared world data and the controller into a known state; {@link #leave} restores them. */
    private static EndFightMachine enter(ServerLevel end) {
        EndFightData data = EndFightData.get(end.getServer());
        EndFightMachine before = data.machine();
        data.setMachine(new EndFightMachine());
        data.setCheckedLegacy(true);
        data.dragons().clear();
        EndFightController.forceEnabled(true);
        EndFightController.useRoster(e -> STAND_IN);
        EndFightController.enableTowers(false); // towers have their own test; they would build pillars in the shared End
        forceArena(end, true);
        return before;
    }

    private static void leave(ServerLevel end, EndFightMachine before) {
        EndFightData data = EndFightData.get(end.getServer());
        for (Entity e : trialEntities(end)) {
            e.discard();
        }
        data.dragons().clear();
        for (EnderDragon d : end.getDragons()) {
            d.discard(); // the release of the Ender Dragon creates a real one
        }
        data.setMachine(before);
        EndFightController.enableTowers(true);
        EndFightController.forceEnabled(null);
        EndFightController.resetRoster();
        // Unforce again: 121 to 289 forced End chunks left ticking slowed every later test down (CI: four timing tests failed).
        // Each test waits for its own arena to tick, so the next one is safe (ran).
        forceArena(end, false);
        unforceRadius(end, 8);
    }

    private static void unforceRadius(ServerLevel end, int r) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                end.setChunkForced(x, z, false);
            }
        }
    }

    /** The ring (radius 40) is centred on the mock players at 0,70,0. Forced chunks tick only away from the edge of the forced area, so force 5 chunks out and wait for 3. */
    private static void forceArena(ServerLevel end, boolean on) {
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                end.setChunkForced(x, z, on);
                if (on) {
                    end.getChunk(x, z);
                }
            }
        }
    }

    /** Every ring chunk accepts entities (a freshly forced chunk needs a few ticks; an entity added earlier is not found). */
    private static boolean arenaReady(ServerLevel end) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (!end.isPositionEntityTicking(new net.minecraft.core.BlockPos(x * 16 + 8, 90, z * 16 + 8))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static List<Entity> trialEntities(ServerLevel end) {
        List<Entity> out = new ArrayList<>();
        for (Entity e : end.getAllEntities()) {
            if (EndFightController.elementOf(e) != null && e.isAlive()) {
                out.add(e);
            }
        }
        return out;
    }

    private static String notTicking(ServerLevel end) {
        List<String> out = new ArrayList<>();
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                if (!end.isPositionEntityTicking(new net.minecraft.core.BlockPos(x * 16 + 8, 95, z * 16 + 8))) {
                    out.add(x + "," + z);
                }
            }
        }
        return out.toString();
    }

    private static String diagAllays(ServerLevel end) {
        List<String> out = new ArrayList<>();
        for (Entity e : end.getAllEntities()) {
            if (e.getType() == net.minecraft.world.entity.EntityType.ALLAY) {
                out.add(e.blockPosition() + (e.isAlive() ? "" : " dead") + " tag=" + e.getPersistentData().getString("btcf_trial_element"));
            }
        }
        return out.toString();
    }

    private static ServerLevel end(GameTestHelper h) {
        return h.getLevel().getServer().getLevel(Level.END);
    }

    @GameTest(template = "empty", batch = "endfight1")
    public static void trialSpawnsThreeDragonsAndEndsWhenTheyAreDead(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(arenaReady(end), "arena chunks tick")).thenExecute(() -> {
        try {
            EndFightData data = EndFightData.get(end.getServer());
            Player player = helper.makeMockPlayer();
            player.moveTo(0.5, 70, 0.5);
            List<Player> players = List.of(player);
            EndFightController.step(end, players);
            helper.assertTrue(data.machine().phase() == EndFightPhase.ELEMENTAL, "first player starts the trial");
            List<Entity> trial = trialEntities(end);
            helper.assertTrue(trial.size() == 3, "three trial dragons spawned, got " + trial.size() + " " + trial.stream().map(e -> EndFightController.elementOf(e) + "@" + e.blockPosition()).toList() + " tracked=" + data.dragons() + " allays=" + diagAllays(end) + " notTicking=" + notTicking(end) + " byUuid=" + data.dragons().values().stream().map(u -> { Entity x = end.getEntity(u); return x == null ? "null" : x.getType() + " removed=" + x.getRemovalReason() + " alive=" + x.isAlive(); }).toList());
            for (Element el : Element.values()) {
                helper.assertTrue(trial.stream().anyMatch(e -> EndFightController.elementOf(e) == el), "a " + el + " dragon exists");
            }
            for (Entity e : trial) {
                helper.assertTrue(e instanceof Mob m && m.isPersistenceRequired(), "dragons do not despawn");
            }
            helper.assertTrue(EndFightGate.holdsVanillaDragon(end), "vanilla dragon is held while the trial runs");
            EndFightController.step(end, players);
            for (Entity e : trialEntities(end)) {
                helper.assertTrue(((Mob) e).getTarget() == player, "dragons are told to attack the nearest player");
            }
            DamageSource kill = end.damageSources().genericKill();
            List<Entity> now = trialEntities(end);
            now.get(0).hurt(kill, Float.MAX_VALUE);
            now.get(1).hurt(kill, Float.MAX_VALUE);
            helper.assertTrue(data.machine().phase() == EndFightPhase.ELEMENTAL, "two kills do not end the trial");
            helper.assertTrue(Element.count(data.machine().killedMask()) == 2, "two kills counted");
            now.get(2).hurt(kill, Float.MAX_VALUE);
            helper.assertTrue(data.machine().phase() == EndFightPhase.INTERLUDE, "third kill starts the interlude");
            helper.assertTrue(EndFightGate.holdsVanillaDragon(end), "vanilla dragon still held during the interlude");
            for (int i = 0; i < EndFightMachine.INTERLUDE_TICKS / EndFightMachine.STEP; i++) {
                EndFightController.step(end, players);
            }
            helper.assertTrue(data.machine().phase() == EndFightPhase.EMPEROR, "interlude ends with the Ender Dragon released");
            helper.assertTrue(!EndFightGate.holdsVanillaDragon(end), "gate is open in the EMPEROR phase");
            helper.assertTrue(!end.getDragons().isEmpty(), "the release creates the Ender Dragon itself, it does not wait for vanilla");
            helper.getLevel().players().remove(player);
        } finally {
            leave(end, before);
        }
        }).thenSucceed();
    }

    private static Entity trialDragon(ServerLevel end, Element el) {
        return trialEntities(end).stream().filter(e -> EndFightController.elementOf(e) == el).findFirst().orElse(null);
    }

    /** A dragon under the island that no player can see comes back; one the player can see down there stays. */
    @GameTest(template = "empty", batch = "endfight_return")
    public static void dragonOutOfReachUnderTheIslandComesBack(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(arenaReady(end), "arena chunks tick")).thenExecute(() -> {
        try {
            Player player = helper.makeMockPlayer();
            player.moveTo(0.5, 70, 0.5);
            List<Player> players = List.of(player);
            EndFightController.step(end, players);
            trialEntities(end).forEach(e -> ((Mob) e).setNoAi(true));
            LivingEntity fire = (LivingEntity) trialDragon(end, Element.FIRE);
            helper.assertTrue(end.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0) > 30,
                    "the island is over the spot the test uses");
            fire.setHealth(10);
            fire.teleportTo(0.5, 5, 0.5);
            for (int i = 1; i < DragonReturn.LOST_STEPS; i++) {
                EndFightController.step(end, players);
            }
            helper.assertTrue(fire.getY() < 10, "not moved before " + DragonReturn.LOST_STEPS + " steps, y=" + fire.getY());
            EndFightController.step(end, players);
            helper.assertTrue(fire.getY() >= 70, "brought back over the island, y=" + fire.getY());
            helper.assertTrue(fire.getHealth() <= 12, "coming back does not heal it, hp=" + fire.getHealth());

            // the player went down there too and can see it: it stays
            fire.teleportTo(0.5, 5, 0.5);
            player.moveTo(0.5, 5, 6.5);
            for (int i = 0; i < DragonReturn.LOST_STEPS * 2; i++) {
                EndFightController.step(end, players);
            }
            helper.assertTrue(fire.getY() < 10, "a dragon in sight is left alone, y=" + fire.getY());

            // far down it is brought back at once, before Ice and Fire's take-off can sink it into void damage
            player.moveTo(0.5, 70, 0.5);
            fire.teleportTo(0.5, -20, 0.5);
            EndFightController.step(end, players);
            helper.assertTrue(fire.getY() >= 70, "brought back at once from under the floor, y=" + fire.getY());
        } finally {
            leave(end, before);
        }
        }).thenSucceed();
    }

    /** A dragon falling with nothing under it is stopped before it is under the island; over ground it may fall. */
    @GameTest(template = "empty", batch = "endfight_catch")
    public static void dragonFallingIntoTheVoidIsCaught(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(arenaReady(end), "arena chunks tick")).thenExecute(() -> {
        BlockPos floor = new BlockPos(0, 2, 0); // under the island, where the column below is void
        try {
            Player player = helper.makeMockPlayer();
            player.moveTo(0.5, 70, 0.5);
            EndFightController.step(end, List.of(player));
            Mob fire = (Mob) trialDragon(end, Element.FIRE);
            fire.setNoAi(true);
            fire.teleportTo(0.5, 8, 0.5);
            end.setBlockAndUpdate(floor, Blocks.END_STONE.defaultBlockState());
            fire.setDeltaMovement(0, -1, 0);
            EndFightController.catchFalling(end);
            helper.assertTrue(fire.getDeltaMovement().y == -1, "ground below: it may fall");
            end.setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
            EndFightController.catchFalling(end);
            helper.assertTrue(fire.getDeltaMovement().y == 0, "nothing below: the fall is stopped, v=" + fire.getDeltaMovement().y);
        } finally {
            end.setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
            leave(end, before);
        }
        }).thenSucceed();
    }

    /** XP a set of orbs next to the player is worth. */
    private static int xpAt(GameTestHelper h, Player player) {
        return h.getLevel().getEntitiesOfClass(ExperienceOrb.class, player.getBoundingBox().inflate(1.0)).stream()
                .mapToInt(ExperienceOrb::getValue).sum();
    }

    private static void clearXp(GameTestHelper h, Player player) {
        h.getLevel().getEntitiesOfClass(ExperienceOrb.class, player.getBoundingBox().inflate(1.0)).forEach(Entity::discard);
    }

    @GameTest(template = "empty", batch = "endfight_reward")
    public static void eachDragonPaysXpOnceAndTheThirdEarnsTheAdvancement(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(arenaReady(end), "arena chunks tick")).thenExecute(() -> {
        ServerPlayer player = EndgameGameTests.newPlayer(helper);
        player.setPos(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
        try {
            EndFightData data = EndFightData.get(end.getServer());
            data.clearXpPaid();
            EndFightController.useAudience(level -> List.of(player));
            // the dragons spawn around the players given to the step, so that one stands in the forced arena
            Player inEnd = helper.makeMockPlayer();
            inEnd.moveTo(0.5, 70, 0.5);
            EndFightController.step(end, List.of(inEnd));
            List<Entity> trial = trialEntities(end);
            helper.assertTrue(trial.size() == 3, "three trial dragons, got " + trial.size());
            DamageSource kill = end.damageSources().genericKill();
            for (int i = 0; i < 3; i++) {
                clearXp(helper, player);
                trial.get(i).hurt(kill, Float.MAX_VALUE);
                helper.assertTrue(xpAt(helper, player) == TrialRewards.XP_PER_DRAGON,
                        "dragon " + i + " pays " + TrialRewards.XP_PER_DRAGON + ", got " + xpAt(helper, player));
            }
            if (ModList.get().isLoaded("iceandfire")) { // the advancement is in the tech tree pack, which needs the mod
                Advancement won = end.getServer().getAdvancements().getAdvancement(new ResourceLocation("btcf_techtree", "iceandfire/elemental_trio"));
                helper.assertTrue(won != null, "the advancement is loaded");
                helper.assertTrue(player.getAdvancements().getOrStartProgress(won).isDone(), "the third kill earns it");
            }
            // an operator restarts the trial: the same dragons die again and pay nothing
            clearXp(helper, player);
            for (Entity e : trialEntities(end)) {
                e.discard();
            }
            data.dragons().clear();
            data.setMachine(new EndFightMachine());
            EndFightController.step(end, List.of(inEnd));
            List<Entity> again = trialEntities(end);
            helper.assertTrue(again.size() == 3, "three new dragons, got " + again.size());
            for (Entity e : again) {
                e.hurt(kill, Float.MAX_VALUE);
            }
            helper.assertTrue(data.machine().phase() == EndFightPhase.INTERLUDE, "the second trial is won too");
            helper.assertTrue(xpAt(helper, player) == 0, "no XP the second time, got " + xpAt(helper, player));
            helper.getLevel().players().remove(inEnd);
        } finally {
            clearXp(helper, player);
            EndFightData.get(end.getServer()).clearXpPaid();
            EndFightController.resetAudience();
            leave(end, before);
        }
        }).thenSucceed();
    }

    /** An attack announced just before the world is closed must not go off in the world opened next. */
    @GameTest(template = "empty", batch = "endfight20")
    public static void closingTheWorldDropsAttacksStillBeingAnnounced(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LivingEntity mark = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(1, 2, 1));
        ElementalAttacks.clear();
        ElementalAttacks.begin(level, Attack.SCORCHED_RING, List.of(mark), mark, List.of(mark));
        helper.assertTrue(ElementalAttacks.pendingCount() == 1, "the attack is announced");
        EndFightController.onServerStopped(new net.minecraftforge.event.server.ServerStoppedEvent(level.getServer()));
        helper.assertTrue(ElementalAttacks.pendingCount() == 0, "the closed world's attack is dropped");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "endfight2")
    public static void emptyEndResetsTheTrialButKeepsKills(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(arenaReady(end), "arena chunks tick")).thenExecute(() -> {
        try {
            EndFightData data = EndFightData.get(end.getServer());
            Player player = helper.makeMockPlayer();
            player.moveTo(0.5, 70, 0.5);
            EndFightController.step(end, List.of(player));
            Entity first = trialEntities(end).get(0);
            Element killed = EndFightController.elementOf(first);
            first.hurt(end.damageSources().genericKill(), Float.MAX_VALUE);
            for (int i = 0; i < EndFightMachine.EMPTY_RESET_TICKS / EndFightMachine.STEP; i++) {
                EndFightController.step(end, List.of());
            }
            helper.assertTrue(data.machine().phase() == EndFightPhase.NOT_STARTED, "phase is reset");
            helper.assertTrue(data.machine().isDead(killed), "the kill is remembered");
            helper.assertTrue(trialEntities(end).isEmpty(), "living dragons were removed, got " + trialEntities(end).size());
            EndFightController.step(end, List.of(player));
            helper.assertTrue(trialEntities(end).size() == 2, "only the two living elements come back, got " + trialEntities(end).stream().map(e -> EndFightController.elementOf(e) + "@" + e.blockPosition()).toList() + " killed=" + killed + " mask=" + data.machine().killedMask() + " phase=" + data.machine().phase());
            helper.assertTrue(trialEntities(end).stream().noneMatch(e -> EndFightController.elementOf(e) == killed), "the dead element does not respawn");
            helper.getLevel().players().remove(player);
        } finally {
            leave(end, before);
        }
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "endfight3")
    public static void gateIsOffWhenTheTrialIsOffOrTheModIsMissing(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        try {
            helper.assertTrue(EndFightGate.holdsVanillaDragon(end), "trial on and available: held");
            EndFightController.forceEnabled(false);
            helper.assertTrue(!EndFightGate.holdsVanillaDragon(end), "trial switched off: vanilla behaviour");
            EndFightController.forceEnabled(true);
            EndFightController.useRoster(e -> new ResourceLocation("iceandfire_missing_for_test", e.entityPath()));
            helper.assertTrue(!EndFightController.available(), "missing mod: trial not available");
            helper.assertTrue(!EndFightGate.holdsVanillaDragon(end), "missing mod: vanilla behaviour");
            helper.assertTrue(!EndFightGate.holdsVanillaDragon(helper.getLevel()), "only the End is gated");
        } finally {
            leave(end, before);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "endfight4")
    public static void worldThatAlreadyKilledTheDragonIsDone(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        WorldProgressData w = WorldProgressData.get(end.getServer());
        boolean old = w.dragonDefeated;
        try {
            EndFightData data = EndFightData.get(end.getServer());
            data.setCheckedLegacy(false);
            w.dragonDefeated = true;
            Player player = helper.makeMockPlayer();
            player.moveTo(0.5, 70, 0.5);
            EndFightController.step(end, List.of(player));
            helper.assertTrue(data.machine().phase() == EndFightPhase.DONE, "dragon already killed: trial is done");
            helper.assertTrue(trialEntities(end).isEmpty(), "nothing spawned");
            helper.assertTrue(!EndFightGate.holdsVanillaDragon(end), "vanilla respawn by crystals still works");
            helper.getLevel().players().remove(player);
        } finally {
            w.dragonDefeated = old;
            leave(end, before);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "endfight5")
    public static void trialDragonsDropNoLootUnlessConfigured(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(arenaReady(end), "arena chunks tick")).thenExecute(() -> {
        try {
            Player player = helper.makeMockPlayer();
            player.moveTo(0.5, 70, 0.5);
            EndFightController.step(end, List.of(player));
            Entity dragon = trialEntities(end).get(0);
            List<ItemEntity> drops = new ArrayList<>();
            drops.add(new ItemEntity(end, 0, 100, 0, new ItemStack(Items.DIAMOND)));
            LivingDropsEvent e = new LivingDropsEvent((LivingEntity) dragon, end.damageSources().generic(), drops, 0, false);
            EndFightController.onDrops(e);
            helper.assertTrue(e.isCanceled(), "trial dragon loot is cancelled by default");
            Entity other = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, new net.minecraft.core.BlockPos(0, 1, 0));
            LivingDropsEvent e2 = new LivingDropsEvent((LivingEntity) other, end.damageSources().generic(), new ArrayList<>(), 0, false);
            EndFightController.onDrops(e2);
            helper.assertTrue(!e2.isCanceled(), "other mobs keep their loot");
            helper.getLevel().players().remove(player);
        } finally {
            leave(end, before);
        }
        }).thenSucceed();
    }

    /** The owner's rule: double for each player after the first, a late joiner the same as one there from the start. */
    @GameTest(template = "empty", batch = "endfight6")
    public static void toughnessDoublesWithEachPlayerWhoJoins(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(arenaReady(end), "arena chunks tick")).thenExecute(() -> {
        try {
            helper.assertTrue(EndFightController.toughness(1) == 1 && EndFightController.toughness(2) == 2
                    && EndFightController.toughness(3) == 4 && EndFightController.toughness(4) == 8, "1x, 2x, 4x, 8x");
            EndFightData data = EndFightData.get(end.getServer());
            Player first = helper.makeMockPlayer();
            Player second = helper.makeMockPlayer();
            Player third = helper.makeMockPlayer();
            for (Player p : List.of(first, second, third)) {
                p.moveTo(0.5, 70, 0.5);
            }
            EndFightController.step(end, List.of(first));
            LivingEntity dragon = (LivingEntity) trialEntities(end).get(0);
            dragon.teleportTo(0.5, 175, 0.5); // out of reach of the 10 real pillar crystals
            float max = dragon.getMaxHealth();
            helper.assertTrue(lost(end, dragon, 8) == 8, "one player: the whole hit");
            EndFightController.step(end, List.of(first, second));
            helper.assertTrue(lost(end, dragon, 8) == 4, "a second player joins: half");
            helper.assertTrue(dragon.getMaxHealth() == max, "toughness is not in the maximum health, which the game caps");
            EndFightController.step(end, List.of(first, second));
            helper.assertTrue(data.fighterCount() == 2, "nobody is counted twice");
            dragon.setHealth(max);
            dragon.invulnerableTime = 0;
            dragon.hurt(end.damageSources().playerAttack(third), 8);
            helper.assertTrue(dragon.getHealth() == max - 2, "a third counts from their first hit: a quarter, got " + (max - dragon.getHealth()));
            EndFightController.step(end, List.of(first));
            helper.assertTrue(lost(end, dragon, 8) == 2, "leaving does not make the dragons weaker");
            dragon.setHealth(max / 2);
            net.minecraft.world.entity.boss.enderdragon.EndCrystal crystal = net.minecraft.world.entity.EntityType.END_CRYSTAL.create(end);
            crystal.moveTo(dragon.getX() + 10, dragon.getY(), dragon.getZ(), 0, 0);
            end.addFreshEntity(crystal);
            EndFightController.step(end, List.of(first));
            crystal.discard();
            helper.assertTrue(dragon.getHealth() == max / 2 + 0.5f, "crystals heal a quarter as fast, got " + (dragon.getHealth() - max / 2));
            EndFightData saved = EndFightData.load(data.save(new net.minecraft.nbt.CompoundTag()));
            helper.assertTrue(saved.fighterCount() == 3, "the count is saved with the world, got " + saved.fighterCount());
            dragon.setHealth(max);
            dragon.invulnerableTime = 0;
            dragon.hurt(end.damageSources().genericKill(), 8);
            helper.assertTrue(dragon.getHealth() == max - 8, "/kill is not made weaker");
            for (int i = 0; i <= EndFightMachine.EMPTY_RESET_TICKS / EndFightMachine.STEP; i++) {
                EndFightController.step(end, List.of());
            }
            helper.assertTrue(data.machine().phase() == EndFightPhase.NOT_STARTED && data.fighterCount() == 0,
                    "a reset trial counts afresh, got " + data.fighterCount());
        } finally {
            leave(end, before);
        }
        }).thenSucceed();
    }

    /** What a hit of this size takes off a dragon at full health. */
    private static float lost(ServerLevel end, LivingEntity dragon, float hit) {
        dragon.setHealth(dragon.getMaxHealth());
        dragon.invulnerableTime = 0;
        dragon.hurt(end.damageSources().generic(), hit);
        return dragon.getMaxHealth() - dragon.getHealth();
    }

    @GameTest(template = "empty", batch = "endfight7")
    public static void endCrystalsHealTrialDragonsAndTheyCarryTheKillTag(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(arenaReady(end), "arena chunks tick")).thenExecute(() -> {
        net.minecraft.world.entity.boss.enderdragon.EndCrystal crystal = null;
        try {
            EndFightData data = EndFightData.get(end.getServer());
            Player player = helper.makeMockPlayer();
            player.moveTo(0.5, 70, 0.5);
            List<Player> players = List.of(player);
            EndFightController.step(end, players);
            List<Entity> trial = trialEntities(end);
            helper.assertTrue(trial.size() == 3, "three trial dragons spawned");
            for (Entity e : trial) {
                helper.assertTrue(e.getTags().contains(EndFightController.KILL_TAG), "trial dragons carry the kill tag");
            }
            LivingEntity hurt = (LivingEntity) trial.get(0);
            hurt.teleportTo(0.5, 175, 0.5); // out of reach of the 10 real pillar crystals
            hurt.setHealth(hurt.getMaxHealth() / 2);
            float low = hurt.getHealth();
            EndFightController.step(end, players);
            helper.assertTrue(hurt.getHealth() == low, "no crystal near: no healing");
            crystal = net.minecraft.world.entity.EntityType.END_CRYSTAL.create(end);
            crystal.moveTo(hurt.getX() + 10, hurt.getY(), hurt.getZ(), 0, 0);
            end.addFreshEntity(crystal);
            EndFightController.step(end, players);
            helper.assertTrue(hurt.getHealth() > low, "a crystal within 32 blocks heals the dragon");
            helper.assertTrue(crystal.getBeamTarget() != null, "the crystal shows a beam to the dragon");
            helper.getLevel().players().remove(player);
        } finally {
            if (crystal != null) {
                crystal.discard();
            }
            leave(end, before);
        }
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "endfight8")
    public static void spawnPointAvoidsSolidBlocks(GameTestHelper helper) {
        ServerLevel end = end(helper);
        helper.startSequence().thenWaitUntil(() -> {
            forceArena(end, true);
            helper.assertTrue(arenaReady(end), "arena chunks tick");
        }).thenExecute(() -> {
        net.minecraft.world.phys.Vec3 center = new net.minecraft.world.phys.Vec3(0.5, 70, 0.5);
        net.minecraft.world.phys.Vec3 wanted = EndFightController.ringPoint(Element.FIRE, center);
        net.minecraft.core.BlockPos mid = net.minecraft.core.BlockPos.containing(wanted);
        List<net.minecraft.core.BlockPos> placed = new ArrayList<>();
        try {
            for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(mid.offset(-7, -7, -7), mid.offset(7, 7, 7))) {
                if (end.getBlockState(q).isAir()) {
                    end.setBlock(q, net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), 2);
                    placed.add(q.immutable());
                }
            }
            net.minecraft.world.phys.Vec3 p = EndFightController.freePoint(end, Element.FIRE, center);
            helper.assertTrue(end.noCollision(new net.minecraft.world.phys.AABB(p, p).inflate(4)), "the chosen point is free of blocks: " + p);
            helper.assertTrue(p.distanceTo(wanted) > 7, "the point moved away from the blocked one: " + p);
        } finally {
            forceArena(end, false);
            for (net.minecraft.core.BlockPos q : placed) {
                end.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
        }
        }).thenSucceed();
    }

    private static Object field(Object o, String srg) throws Exception {
        java.lang.reflect.Field f = net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(o.getClass(), srg);
        return f.get(o);
    }

    private static void setField(Object o, String srg, Object v) throws Exception {
        net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(o.getClass(), srg).set(o, v);
    }

    /** Drives the real vanilla fight like the server does: a player in the boss bar, the arena loaded, a few fight ticks. */
    private static boolean vanillaDragonAppears(ServerLevel end, net.minecraft.world.level.dimension.end.EndDragonFight fight) throws Exception {
        setField(fight, "f_64070_", null);       // dragonUUID
        setField(fight, "f_64068_", Boolean.FALSE); // dragonKilled
        setField(fight, "f_64071_", Boolean.FALSE); // needsStateScanning
        for (EnderDragon d : end.getDragons()) {
            d.discard();
        }
        net.minecraftforge.common.util.FakePlayer fake = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(end);
        fake.setPos(0.5, 70, 0.5);
        net.minecraft.server.level.ServerBossEvent bar = (net.minecraft.server.level.ServerBossEvent) field(fight, "f_64060_");
        for (int i = 0; i < 4; i++) {
            bar.addPlayer(fake);
            fight.tick();
        }
        bar.removePlayer(fake);
        boolean seen = !end.getDragons().isEmpty();
        for (EnderDragon d : end.getDragons()) {
            d.discard();
        }
        setField(fight, "f_64070_", null);
        return seen;
    }

    @GameTest(template = "empty", batch = "endfight9", timeoutTicks = 400)
    public static void vanillaDragonComesWhenTheTrialReleasesIt(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> {
            for (int x = -8; x <= 8; x++) {
                for (int z = -8; z <= 8; z++) {
                    end.setChunkForced(x, z, true);
                    end.getChunk(x, z);
                }
            }
            helper.assertTrue(end.isPositionEntityTicking(new net.minecraft.core.BlockPos(0, 90, 0)), "arena ticks");
        }).thenExecute(() -> {
        try {
            EndFightData data = EndFightData.get(end.getServer());
            var fight = end.getDragonFight();
            helper.assertTrue(fight != null, "the End has a dragon fight");
            // control: trial off, vanilla behaviour
            EndFightController.forceEnabled(false);
            helper.assertTrue(vanillaDragonAppears(end, fight), "control: with the trial off the vanilla dragon spawns");
            // gate closed: ELEMENTAL
            EndFightController.forceEnabled(true);
            EndFightController.useRoster(e -> STAND_IN);
            data.setMachine(EndFightMachine.restore(EndFightPhase.ELEMENTAL, 0, 0, 0));
            helper.assertTrue(!vanillaDragonAppears(end, fight), "trial running: no vanilla dragon");
            // released: EMPEROR
            data.setMachine(EndFightMachine.restore(EndFightPhase.EMPEROR, Element.ALL, 0, 0));
            helper.assertTrue(vanillaDragonAppears(end, fight), "after the release the vanilla dragon spawns");
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        } finally {
            leave(end, before);
        }
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "endfight10", timeoutTicks = 400)
    public static void extraCrystalTowersStandWithACrystalOnTop(GameTestHelper helper) {
        ServerLevel end = end(helper);
        helper.startSequence().thenWaitUntil(() -> {
            for (int x = -8; x <= 8; x++) {
                for (int z = -8; z <= 8; z++) {
                    end.setChunkForced(x, z, true);
                    end.getChunk(x, z);
                }
            }
            helper.assertTrue(end.isPositionEntityTicking(new net.minecraft.core.BlockPos(48, 90, 0)), "arena ticks");
        }).thenExecute(() -> {
        List<io.github.neworangecatfish.btcf.endfight.EndTowers.Tower> towers = io.github.neworangecatfish.btcf.endfight.EndTowers.place(end, 3);
        try {
            helper.assertTrue(towers.size() >= 2, "most of 3 towers were placed, got " + towers.size());
            for (var t : towers) {
                helper.assertTrue(end.getBlockState(new net.minecraft.core.BlockPos(t.x(), t.height(), t.z())).is(net.minecraft.world.level.block.Blocks.BEDROCK), "bedrock cap at " + t);
                helper.assertTrue(end.getBlockState(new net.minecraft.core.BlockPos(t.x(), t.height() - 1, t.z())).is(net.minecraft.world.level.block.Blocks.OBSIDIAN), "obsidian below the cap at " + t);
                helper.assertTrue(end.getBlockState(new net.minecraft.core.BlockPos(t.x(), t.height() - 30, t.z())).is(net.minecraft.world.level.block.Blocks.OBSIDIAN), "the tower goes down to the ground at " + t);
                helper.assertTrue(!end.getEntitiesOfClass(net.minecraft.world.entity.boss.enderdragon.EndCrystal.class,
                        new net.minecraft.world.phys.AABB(t.x(), t.height() + 1, t.z(), t.x() + 1, t.height() + 2, t.z() + 1)).isEmpty(), "a crystal on top of " + t);
                helper.assertTrue(t.height() >= 70 && t.height() <= 100, "height 70 to 100: " + t.height());
            }
            if (towers.size() >= 2) {
                var a = towers.get(0);
                var b = towers.get(1);
                helper.assertTrue(Math.hypot(a.x() - b.x(), a.z() - b.z()) >= io.github.neworangecatfish.btcf.endfight.EndTowers.MIN_GAP, "towers keep a gap");
            }
        } finally {
            towers.forEach(t -> t.remove(end));
            for (int x = -8; x <= 8; x++) {
                for (int z = -8; z <= 8; z++) {
                    end.setChunkForced(x, z, false);
                }
            }
        }
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "endfight15")
    public static void dragonsThatLostTheirTrackingAreFoundAgainAndGetBars(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(arenaReady(end), "arena chunks tick")).thenExecute(() -> {
        try {
            EndFightData data = EndFightData.get(end.getServer());
            Player player = helper.makeMockPlayer();
            player.moveTo(0.5, 70, 0.5);
            List<Player> players = List.of(player);
            EndFightController.step(end, players);
            helper.assertTrue(data.dragons().size() == 3, "three dragons tracked, got " + data.dragons());
            // the playtest bug: dragons existed but nobody tracked them
            data.dragons().clear();
            EndFightController.clearBars();
            EndFightController.step(end, players);
            helper.assertTrue(data.dragons().size() == 3, "untracked dragons are taken over, got " + data.dragons());
            helper.assertTrue(trialEntities(end).size() == 3, "no second set was spawned, got " + trialEntities(end).size());
            helper.assertTrue(EndFightController.barCount() == 3, "one boss bar per dragon, got " + EndFightController.barCount());
            // a spawn that did not take is retried after three steps
            Entity gone = trialEntities(end).get(0);
            Element goneEl = EndFightController.elementOf(gone);
            data.dragons().remove(goneEl);
            gone.discard();
            EndFightController.step(end, players);
            EndFightController.step(end, players);
            helper.assertTrue(!data.dragons().containsKey(goneEl), "not yet");
            EndFightController.step(end, players);
            helper.assertTrue(data.dragons().containsKey(goneEl), "the missing dragon was spawned again");
            helper.assertTrue(trialEntities(end).size() == 3, "three dragons again");
            // a corpse that nobody counted is counted
            LivingEntity corpse = (LivingEntity) trialEntities(end).get(0);
            Element corpseEl = EndFightController.elementOf(corpse);
            corpse.setHealth(0);
            EndFightController.step(end, players);
            helper.assertTrue(data.machine().isDead(corpseEl), "a dead dragon still in the level counts as killed");
            EndFightController.clearBars();
            helper.getLevel().players().remove(player);
        } finally {
            leave(end, before);
        }
        }).thenSucceed();
    }

    private static Object getField(Object o, String srg) throws Exception {
        return net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(o.getClass(), srg).get(o);
    }

    @GameTest(template = "empty", batch = "endfight16", timeoutTicks = 400)
    public static void releaseCreatesTheEnderDragonEvenIfVanillaThinksItIsKilled(GameTestHelper helper) {
        ServerLevel end = end(helper);
        helper.startSequence().thenWaitUntil(() -> {
            forceArena(end, true);
            helper.assertTrue(arenaReady(end), "arena chunks tick");
            helper.assertTrue(end.isPositionEntityTicking(new net.minecraft.core.BlockPos(0, 128, 0)), "the dragon's start chunk ticks");
        }).thenExecute(() -> {
        var fight = end.getDragonFight();
        helper.assertTrue(fight != null, "the End has a dragon fight");
        try {
            Object oldKilled = getField(fight, "f_64068_");
            Object oldUuid = getField(fight, "f_64070_");
            try {
                for (EnderDragon d : end.getDragons()) {
                    d.discard();
                }
                setField(fight, "f_64068_", Boolean.TRUE); // a world where the dragon was killed before
                setField(fight, "f_64070_", null);
                helper.assertTrue(EndFightGate.releaseEmperor(end), "release reports a dragon");
                helper.assertTrue(end.getDragons().size() == 1, "one Ender Dragon exists, got " + end.getDragons().size());
                helper.assertTrue(Boolean.FALSE.equals(getField(fight, "f_64068_")), "the stale killed flag was cleared");
                helper.assertTrue(end.getDragons().get(0).getUUID().equals(getField(fight, "f_64070_")), "the fight knows its dragon");
                helper.assertTrue(EndFightGate.releaseEmperor(end) && end.getDragons().size() == 1, "a second release does not add another dragon");
            } finally {
                for (EnderDragon d : end.getDragons()) {
                    d.discard();
                }
                setField(fight, "f_64068_", oldKilled);
                setField(fight, "f_64070_", oldUuid);
            }
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        } finally {
            forceArena(end, false);
            unforceRadius(end, 8);
        }
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "endfight17")
    public static void elementalDeathTurnsEndermenIntoEnderZombies(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(arenaReady(end), "arena chunks tick")).thenExecute(() -> {
        io.github.neworangecatfish.btcf.nightmare.NightmareState.forceEnabled(true);
        List<Entity> made = new ArrayList<>();
        try {
            EndFightData data = EndFightData.get(end.getServer());
            Player player = helper.makeMockPlayer();
            player.moveTo(0.5, 70, 0.5);
            List<Player> players = List.of(player);
            EndFightController.step(end, players);
            helper.assertTrue(!io.github.neworangecatfish.btcf.nightmare.EndRules.endermenGone(end.getServer()), "Endermen stay until a dragon dies");
            net.minecraft.world.entity.monster.EnderMan man = net.minecraft.world.entity.EntityType.ENDERMAN.create(end);
            man.moveTo(0.5, 70, 0.5, 0, 0);
            end.addFreshEntity(man);
            made.add(man);
            Entity first = trialEntities(end).get(0);
            first.hurt(end.damageSources().genericKill(), Float.MAX_VALUE);
            helper.assertTrue(io.github.neworangecatfish.btcf.nightmare.EndRules.endermenGone(end.getServer()), "after the first kill the End has no Endermen");
            helper.assertTrue(!man.isAlive(), "the Enderman was replaced");
            List<io.github.neworangecatfish.btcf.mob.ShadowZombie> zombies = end.getEntitiesOfClass(io.github.neworangecatfish.btcf.mob.ShadowZombie.class,
                    new net.minecraft.world.phys.AABB(-10, 60, -10, 10, 80, 10));
            made.addAll(zombies);
            helper.assertTrue(zombies.size() == 1, "a Shadow Zombie (Ender zombie) took its place, got " + zombies.size());
            helper.getLevel().players().remove(player);
        } finally {
            made.forEach(e -> {
                e.getPassengers().forEach(Entity::discard);
                e.discard();
            });
            io.github.neworangecatfish.btcf.nightmare.NightmareState.forceEnabled(null);
            leave(end, before);
        }
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "endfight18")
    public static void endGloomWorksForSurvivalPlayersAndNotForCreativeOrSpectacles(GameTestHelper helper) {
        ServerLevel end = end(helper);
        var mode = io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes.get().defaultMode();
        net.minecraftforge.common.util.FakePlayer p = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(end);
        boolean oldInvulnerable = p.getAbilities().invulnerable;
        try {
            io.github.neworangecatfish.btcf.nightmare.NightmareState.forceEnabled(true);
            p.setPos(0.5, 240, 0.5); // no light source up there, and the End has no sky light
            p.getAbilities().invulnerable = false;
            helper.assertTrue(io.github.neworangecatfish.btcf.player.PlayerRules.isInGloom(p, mode), "survival player in the dark End is in gloom");
            p.getAbilities().invulnerable = true;
            helper.assertTrue(!io.github.neworangecatfish.btcf.player.PlayerRules.isInGloom(p, mode), "creative players are exempt (BTW rule)");
        } finally {
            p.getAbilities().invulnerable = oldInvulnerable;
            io.github.neworangecatfish.btcf.nightmare.NightmareState.forceEnabled(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "endfight19")
    public static void crystalHeadZombieCarriesACrystalThatDiesWithIt(GameTestHelper helper) {
        var zombie = helper.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mob.BtcfMobs.SHADOW_ZOMBIE.get(), new net.minecraft.core.BlockPos(2, 1, 2));
        var crystal = io.github.neworangecatfish.btcf.nightmare.EndRules.mountCrystal(helper.getLevel(), zombie);
        helper.assertTrue(crystal != null && crystal.getVehicle() == zombie, "the crystal rides the zombie");
        zombie.hurt(helper.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        helper.assertTrue(crystal.isRemoved(), "the crystal does not outlive its zombie");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "endfight11")
    public static void specialAttacksHurtAndConvergenceIsBlockedByObsidian(GameTestHelper helper) {
        ServerLevel end = end(helper);
        helper.startSequence().thenWaitUntil(() -> {
            forceArena(end, true);
            helper.assertTrue(arenaReady(end), "arena chunks tick");
        }).thenExecute(() -> {
        List<Entity> made = new ArrayList<>();
        List<net.minecraft.core.BlockPos> placed = new ArrayList<>();
        try {
            net.minecraft.world.phys.Vec3 spot = new net.minecraft.world.phys.Vec3(0.5, 100, 0.5);
            net.minecraft.world.entity.animal.Sheep victim = net.minecraft.world.entity.EntityType.SHEEP.create(end);
            victim.setNoAi(true);
            victim.moveTo(spot.x, spot.y, spot.z);
            end.addFreshEntity(victim);
            made.add(victim);
            net.minecraft.world.entity.animal.Sheep dragon = net.minecraft.world.entity.EntityType.SHEEP.create(end);
            dragon.moveTo(spot.x + 20, spot.y, spot.z);
            end.addFreshEntity(dragon);
            made.add(dragon);
            List<Entity> src = List.of(dragon);
            io.github.neworangecatfish.btcf.endfight.ElementalAttacks.execute(end, io.github.neworangecatfish.btcf.core.endfight.Attack.FROST_NOVA, src, victim, spot, List.of(spot), List.of(victim));
            helper.assertTrue(victim.getHealth() < victim.getMaxHealth(), "Frost Nova hurts");
            helper.assertTrue(victim.getTicksFrozen() > 0, "Frost Nova freezes");
            victim.setHealth(victim.getMaxHealth());
            float hp = victim.getHealth();
            io.github.neworangecatfish.btcf.endfight.ElementalAttacks.execute(end, io.github.neworangecatfish.btcf.core.endfight.Attack.CONVERGENCE, src, victim, spot, List.of(spot), List.of(victim));
            helper.assertTrue(victim.getHealth() < hp, "an open Convergence beam hurts");
            // a wall of obsidian between the dragon and the target takes the beam
            victim.setHealth(victim.getMaxHealth());
            hp = victim.getHealth();
            for (int dy = -2; dy <= 3; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    net.minecraft.core.BlockPos q = net.minecraft.core.BlockPos.containing(spot.x + 8, spot.y + dy, spot.z + dz);
                    if (end.getBlockState(q).isAir()) {
                        end.setBlock(q, net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState(), 2);
                        placed.add(q);
                    }
                }
            }
            io.github.neworangecatfish.btcf.endfight.ElementalAttacks.execute(end, io.github.neworangecatfish.btcf.core.endfight.Attack.CONVERGENCE, src, victim, spot, List.of(spot), List.of(victim));
            helper.assertTrue(victim.getHealth() == hp, "obsidian cover absorbs the beam");
        } finally {
            made.forEach(Entity::discard);
            placed.forEach(q -> end.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2));
            forceArena(end, false);
        }
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "endfight12", timeoutTicks = 600)
    public static void livingDragonsStartAttacksOnTheirOwn(GameTestHelper helper) {
        ServerLevel end = end(helper);
        EndFightMachine before = enter(end);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(arenaReady(end), "arena chunks tick")).thenExecute(() -> {
        try {
            Player player = helper.makeMockPlayer();
            player.moveTo(0.5, 70, 0.5);
            List<Player> players = List.of(player);
            EndFightController.step(end, players);
            helper.assertTrue(trialEntities(end).size() == 3, "three dragons spawned");
            boolean started = false;
            for (int i = 0; i < 16 && !started; i++) {
                EndFightController.step(end, players);
                started = io.github.neworangecatfish.btcf.endfight.ElementalAttacks.pendingCount() > 0;
            }
            helper.assertTrue(started, "an attack began within 16 seconds");
            helper.getLevel().players().remove(player);
        } finally {
            io.github.neworangecatfish.btcf.endfight.ElementalAttacks.clear();
            leave(end, before);
        }
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "endfight13", timeoutTicks = 200)
    public static void emperorRulesCapHitsLaunchRiddenFireballsAndStrikeCrystalBreakers(GameTestHelper helper) {
        ServerLevel end = end(helper);
        helper.startSequence().thenWaitUntil(() -> {
            forceArena(end, true);
            helper.assertTrue(arenaReady(end), "arena chunks tick");
        }).thenExecute(() -> {
        List<Entity> made = new ArrayList<>();
        io.github.neworangecatfish.btcf.endfight.EmperorEvents.forceOn(true);
        try {
            EnderDragon dragon = net.minecraft.world.entity.EntityType.ENDER_DRAGON.create(end);
            dragon.moveTo(0.5, 140, 0.5);
            end.addFreshEntity(dragon);
            made.add(dragon);
            float before = dragon.getHealth();
            dragon.hurt(dragon.head, end.damageSources().explosion(null, null), 200f);
            float lost = before - dragon.getHealth();
            helper.assertTrue(lost > 40 && lost < 60, "a 200 damage hit counts 20 + 180/6 = 50, lost " + lost);

            net.minecraft.world.entity.animal.Sheep victim = net.minecraft.world.entity.EntityType.SHEEP.create(end);
            victim.setNoAi(true);
            victim.moveTo(0.5, 100, 0.5);
            end.addFreshEntity(victim);
            made.add(victim);
            int ridden = 0;
            for (int i = 0; i < 60; i++) {
                var fb = io.github.neworangecatfish.btcf.endfight.EmperorEvents.launchFireball(end, dragon, victim);
                made.add(fb);
                made.addAll(fb.getPassengers());
                ridden += fb.getPassengers().isEmpty() ? 0 : 1;
            }
            helper.assertTrue(ridden >= 15 && ridden <= 50, "about 63 percent of fireballs carry a rider, got " + ridden + " of 60");

            io.github.neworangecatfish.btcf.endfight.EmperorEvents.startCharge(dragon, victim);
            helper.assertTrue(dragon.getPhaseManager().getCurrentPhase().getPhase() == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.CHARGING_PLAYER, "the dragon charges");
            net.minecraftforge.common.util.FakePlayer fake = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(end);
            fake.setHealth(fake.getMaxHealth());
            io.github.neworangecatfish.btcf.endfight.EmperorEvents.crystalLightning(fake);
            // (Forge fake players are invulnerable, so only the effects can be checked; the damage number is unit tested)
            helper.assertTrue(fake.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN), "breaking a crystal slows the player");
            helper.assertTrue(fake.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "and weakens them");
            fake.removeAllEffects();
            fake.setHealth(fake.getMaxHealth());
        } finally {
            io.github.neworangecatfish.btcf.endfight.EmperorEvents.forceOn(null);
            made.forEach(Entity::discard);
            forceArena(end, false);
        }
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "endfight14")
    public static void trialDragonsDoNotHurtEachOther(GameTestHelper helper) {
        ServerLevel end = end(helper);
        helper.startSequence().thenWaitUntil(() -> {
            forceArena(end, true);
            helper.assertTrue(arenaReady(end), "arena chunks tick");
        }).thenExecute(() -> {
        List<Entity> made = new ArrayList<>();
        try {
            net.minecraft.world.entity.animal.Sheep a = net.minecraft.world.entity.EntityType.SHEEP.create(end);
            net.minecraft.world.entity.animal.Sheep b = net.minecraft.world.entity.EntityType.SHEEP.create(end);
            net.minecraft.world.entity.animal.Sheep outsider = net.minecraft.world.entity.EntityType.SHEEP.create(end);
            for (var m : List.of(a, b, outsider)) {
                m.setNoAi(true);
                m.moveTo(0.5, 100, 0.5);
                end.addFreshEntity(m);
                made.add(m);
            }
            a.getPersistentData().putString(EndFightController.TAG, "FIRE");
            b.getPersistentData().putString(EndFightController.TAG, "ICE");
            float hp = a.getHealth();
            a.hurt(end.damageSources().mobAttack(b), 3);
            helper.assertTrue(a.getHealth() == hp, "a trial dragon does not hurt another one");
            a.hurt(end.damageSources().mobAttack(outsider), 3);
            helper.assertTrue(a.getHealth() < hp, "others still hurt it");
            a.setTarget(b);
            helper.assertTrue(a.getTarget() == null, "it does not target another trial dragon");
            a.setTarget(outsider);
            helper.assertTrue(a.getTarget() == outsider, "it can target anyone else");
        } finally {
            made.forEach(Entity::discard);
            forceArena(end, false);
        }
        }).thenSucceed();
    }
}
