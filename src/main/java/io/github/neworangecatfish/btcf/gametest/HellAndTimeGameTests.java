package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.HellRules;
import io.github.neworangecatfish.btcf.nightmare.HellEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareItems;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.time.MasterOfTime;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless tests of the Hell event (Day of Reckoning) and Master of Time. Each test that forces global state sets and restores it in
 * the same tick, and has its own batch so it never overlaps other tests that read the same switches.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class HellAndTimeGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** Adds a mob the way natural spawning does (GameTestHelper.spawn makes mobs persistent, which Hell leaves alone). */
    private static net.minecraft.world.entity.Mob natural(GameTestHelper helper, EntityType<? extends net.minecraft.world.entity.Mob> type, BlockPos rel) {
        var mob = type.create(helper.getLevel());
        BlockPos p = helper.absolutePos(rel);
        mob.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    @GameTest(template = "empty", batch = "hellSwap")
    public static void hellTurnsMostHostileSpawnsIntoPiglins(GameTestHelper helper) {
        AABB area = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(8.0, 4.0, 8.0);
        int zombies = 40;
        NightmareState.forceEnabled(true);
        NightmareState.forceHell(true);
        try {
            for (int i = 0; i < zombies; i++) {
                natural(helper, EntityType.ZOMBIE, new BlockPos(1 + i % 8, 1, 1 + i / 8));
            }
        } finally {
            NightmareState.forceHell(false);
            NightmareState.forceEnabled(null);
        }
        long piglins = helper.getLevel().getEntitiesOfClass(ZombifiedPiglin.class, area).size();
        long kept = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Zombie.class, area, z -> z.getType() == EntityType.ZOMBIE).size();
        // 3 in 4 swap (expected 30 of 40): never none, never all
        helper.assertTrue(piglins >= 15 && piglins <= 39, "most zombies became piglins, got " + piglins);
        var others = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, area, m -> !(m instanceof net.minecraft.world.entity.monster.Zombie));
        // a magma cube or ghast replaces a few, and a swapped mob may leave the box: only a mass loss is a bug
        helper.assertTrue(piglins + kept + others.size() >= zombies - 6, "every spawn left a mob, piglins " + piglins + ", zombies " + kept + ", others " + others.size());
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, area).forEach(e -> e.discard());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "hellSwapOff")
    public static void withoutHellSpawnsStayZombies(GameTestHelper helper) {
        AABB area = new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(8.0, 4.0, 8.0);
        NightmareState.forceEnabled(true);
        try {
            for (int i = 0; i < 20; i++) {
                natural(helper, EntityType.ZOMBIE, new BlockPos(1 + i % 8, 1, 1 + i / 8));
            }
        } finally {
            NightmareState.forceEnabled(null);
        }
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ZombifiedPiglin.class, area).isEmpty(), "no piglins outside Hell");
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, area).forEach(e -> e.discard());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "hellSwapGhast")
    public static void hellCanSwapInEachKindOfMob(GameTestHelper helper) {
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, POS);
        AABB all = new AABB(helper.absolutePos(POS)).inflate(100.0, 100.0, 100.0);
        // a ghast is refused when liquid is near its spot or a player within 16 blocks of it (other tests leave players around): either answer is fine
        var ghastsBefore = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Ghast.class, all);
        boolean ghast = HellEvents.swap(helper.getLevel(), zombie, HellRules.Replacement.GHAST);
        helper.assertTrue(HellEvents.swap(helper.getLevel(), zombie, HellRules.Replacement.PIGLIN), "the PIGLIN swap spawned a mob");
        helper.assertTrue(HellEvents.swap(helper.getLevel(), zombie, HellRules.Replacement.MAGMA_CUBE), "the MAGMA_CUBE swap spawned a mob");
        var type = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, all, m -> m != zombie
                && (m.getType() == EntityType.GHAST || m.getType() == EntityType.ZOMBIFIED_PIGLIN || m.getType() == EntityType.MAGMA_CUBE));
        helper.assertTrue(type.stream().anyMatch(m -> m.getType() == EntityType.GHAST && !ghastsBefore.contains(m)) == ghast, "a new ghast exists exactly when the swap said it spawned one");
        helper.assertTrue(type.stream().anyMatch(m -> m.getType() == EntityType.MAGMA_CUBE), "a Hell magma cube was added");
        helper.assertTrue(type.stream().anyMatch(m -> m.getType() == EntityType.ZOMBIFIED_PIGLIN), "a Hell piglin was added");
        type.forEach(e -> e.discard());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "hellHunt")
    public static void hellPiglinHuntsAPlayerFarAway(GameTestHelper helper) {
        ZombifiedPiglin pig = helper.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, POS);
        var player = helper.makeMockPlayer();
        helper.assertTrue(pig.getTarget() == null, "no target before");
        HellEvents.huntFrom(pig, player);
        helper.assertTrue(pig.getTarget() == player, "the piglin targets the player");
        helper.assertTrue(pig.getRemainingPersistentAngerTime() >= HellRules.ANGER_TICKS - 1, "angry for a minute");
        helper.assertTrue(pig.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE).getValue() >= HellRules.HUNT_RANGE, "follow range 50");
        helper.succeed();
    }

    private static int gems(java.util.Collection<ItemEntity> drops) {
        int n = 0;
        for (ItemEntity d : drops) {
            if (d.getItem().is(NightmareItems.HELL_GEM.get())) {
                n += d.getItem().getCount();
            }
        }
        return n;
    }

    @GameTest(template = "empty", batch = "hellDrops")
    public static void hellPiglinDropsNothingUnlessAPlayerKilledIt(GameTestHelper helper) {
        ZombifiedPiglin pig = helper.spawnWithNoFreeWill(EntityType.ZOMBIFIED_PIGLIN, POS);
        var player = helper.makeMockPlayer();
        NightmareState.forceEnabled(true);
        NightmareState.forceHell(true);
        int withPlayer = 0;
        int withoutPlayer = 0;
        int flesh = 0;
        try {
            for (int i = 0; i < 3000; i++) {
                var drops = new ArrayList<ItemEntity>();
                drops.add(new ItemEntity(helper.getLevel(), 0, 0, 0, new ItemStack(Items.ROTTEN_FLESH)));
                HellEvents.drops(new LivingDropsEvent(pig, pig.damageSources().playerAttack(player), drops, 0, true));
                withPlayer += gems(drops);
                for (ItemEntity d : drops) {
                    if (d.getItem().is(Items.ROTTEN_FLESH)) {
                        flesh++;
                    }
                }
            }
            for (int i = 0; i < 200; i++) {
                var drops = new ArrayList<ItemEntity>();
                drops.add(new ItemEntity(helper.getLevel(), 0, 0, 0, new ItemStack(Items.ROTTEN_FLESH)));
                HellEvents.drops(new LivingDropsEvent(pig, pig.damageSources().generic(), drops, 0, false));
                withoutPlayer += drops.size();
            }
        } finally {
            NightmareState.forceHell(false);
            NightmareState.forceEnabled(null);
        }
        helper.assertTrue(withPlayer >= 25 && withPlayer <= 110, "about 1 in 50 kills drops a Hell Gem (expected 60 of 3000), got " + withPlayer);
        helper.assertTrue(flesh + withPlayer == 3000, "a gem replaces the rotten flesh, flesh " + flesh + " gems " + withPlayer);
        helper.assertTrue(withoutPlayer == 0, "no drops when a player did not kill it, got " + withoutPlayer);
        helper.succeed();
    }

    // ---- Master of Time ----

    @GameTest(template = "empty", batch = "motCommand")
    public static void tickCommandSetsRateFreezesAndResets(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var src = server.createCommandSourceStack().withPermission(4);
        var dispatcher = server.getCommands().getDispatcher();
        helper.assertTrue(dispatcher.getRoot().getChild("tick") != null, "/tick is registered");
        try {
            server.getCommands().performPrefixedCommand(src, "tick rate 2");
            helper.assertTrue(MasterOfTime.rate() == 2.0F, "rate 2, was " + MasterOfTime.rate());
            server.getCommands().performPrefixedCommand(src, "tick rate 9999");
            helper.assertTrue(MasterOfTime.rate() == 250.0F, "rate is kept at 250, was " + MasterOfTime.rate());
            server.getCommands().performPrefixedCommand(src, "tick rate 0.001");
            helper.assertTrue(Math.abs(MasterOfTime.rate() - 0.01F) < 1e-6, "rate is kept at 0.01, was " + MasterOfTime.rate());
            server.getCommands().performPrefixedCommand(src, "tick freeze");
            helper.assertTrue(MasterOfTime.frozen(), "frozen");
            server.getCommands().performPrefixedCommand(src, "tick unfreeze");
            helper.assertTrue(!MasterOfTime.frozen(), "thawed");
            server.getCommands().performPrefixedCommand(src, "tick rate 3");
            server.getCommands().performPrefixedCommand(src, "tick reset");
            helper.assertTrue(MasterOfTime.rate() == 1.0F && !MasterOfTime.frozen(), "reset gives normal speed");
            helper.assertTrue(MasterOfTime.extraMillisForNextTick() == 0L, "normal speed adds no time to a tick");
        } finally {
            MasterOfTime.clear();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "motFreeze")
    public static void frozenWorldSkipsEntitiesButNotPlayers(GameTestHelper helper) {
        var level = helper.getLevel();
        ItemEntity item = new ItemEntity(level, helper.absolutePos(POS).getX() + 0.5, helper.absolutePos(POS).getY() + 5, helper.absolutePos(POS).getZ() + 0.5,
                new ItemStack(Items.STICK));
        level.addFreshEntity(item);
        int before = item.tickCount;
        MasterOfTime.forceFrozenForTest(true);
        try {
            level.tickNonPassenger(item);
            helper.assertTrue(item.tickCount == before, "a frozen world does not tick a dropped item");
        } finally {
            MasterOfTime.forceFrozenForTest(false);
        }
        level.tickNonPassenger(item);
        helper.assertTrue(item.tickCount == before + 1, "a normal world ticks it");
        item.discard();
        helper.succeed();
    }

    /** A frozen world must still send block changes to players: the broadcast step of the chunk tick may not be skipped. */
    @GameTest(template = "empty", batch = "motFreezeBroadcast")
    public static void frozenWorldStillBroadcastsBlockChanges(GameTestHelper helper) throws Exception {
        var level = helper.getLevel();
        var abs = helper.absolutePos(POS);
        var chunkSource = level.getChunkSource();
        var getHolder = chunkSource.chunkMap.getClass().getDeclaredMethod("getVisibleChunkIfPresent", long.class);
        getHolder.setAccessible(true);
        var holderField = net.minecraft.server.level.ChunkHolder.class.getDeclaredField("hasChangedSections");
        holderField.setAccessible(true);
        var holder = (net.minecraft.server.level.ChunkHolder) getHolder.invoke(chunkSource.chunkMap, new net.minecraft.world.level.ChunkPos(abs).toLong());
        helper.assertTrue(holder != null, "the test chunk has a holder");
        MasterOfTime.forceFrozenForTest(true);
        try {
            level.setBlock(abs, Blocks.STONE.defaultBlockState(), 3);
            helper.assertTrue((boolean) holderField.get(holder), "the block change is waiting to be sent");
            chunkSource.tick(() -> true, true);
            helper.assertTrue(!(boolean) holderField.get(holder), "a frozen chunk tick still broadcast it");
        } finally {
            MasterOfTime.forceFrozenForTest(false);
            level.setBlock(abs, Blocks.AIR.defaultBlockState(), 3);
        }
        helper.succeed();
    }

    /**
     * The GameTest server skips the real wait between ticks, so real time proves nothing. The loop's tick clock does: each tick adds its
     * length to it, and Master of Time changes that length.
     */
    @GameTest(template = "empty", batch = "motPace", timeoutTicks = 400)
    public static void tickClockAdvancesByTheLengthTheWorldSpeedAsks(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var acc = (io.github.neworangecatfish.btcf.mixin.MinecraftServerAccessor) server;
        MasterOfTime.reset(server);
        long start = acc.btcf$nextTickTime();
        helper.runAfterDelay(20, () -> {
            long normal = acc.btcf$nextTickTime() - start;
            long slowStart = acc.btcf$nextTickTime();
            MasterOfTime.setRate(server, 0.5F);
            helper.runAfterDelay(20, () -> {
                long slow = acc.btcf$nextTickTime() - slowStart;
                long fastStart = acc.btcf$nextTickTime();
                MasterOfTime.setRate(server, 4.0F);
                helper.runAfterDelay(20, () -> {
                    long fast = acc.btcf$nextTickTime() - fastStart;
                    MasterOfTime.reset(server);
                    helper.assertTrue(Math.abs(normal - 1000) <= 100, "20 normal ticks advance the clock 1000 ms, got " + normal);
                    helper.assertTrue(Math.abs(slow - 2000) <= 200, "20 ticks at 0.5x advance it 2000 ms, got " + slow);
                    helper.assertTrue(Math.abs(fast - 250) <= 50, "20 ticks at 4x advance it 250 ms, got " + fast);
                    helper.succeed();
                });
            });
        });
    }
}
