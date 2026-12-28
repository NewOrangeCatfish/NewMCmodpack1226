package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endfight.EndFightGate;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The donkey egg, with real donkeys, the real End level and vanilla's own dragon-killed code. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class DonkeyEggGameTests {
    private static final String F_PREVIOUSLY_KILLED = "f_64069_";
    private static final String F_DRAGON_KILLED = "f_64068_";

    @GameTest(template = "empty", batch = "donkeyegg1")
    public static void donkeyIsRememberedWhenItEntersTheEnd(GameTestHelper helper) {
        ServerLevel end = end(helper);
        WorldProgressData w = WorldProgressData.get(end.getServer());
        boolean reached = w.donkeyReachedEnd;
        Entity donkey = null;
        Entity mule = null;
        try {
            w.donkeyReachedEnd = false;
            donkey = helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(0, 2, 0));
            helper.assertTrue(!w.donkeyReachedEnd, "a donkey in the overworld does not count");
            mule = EntityType.MULE.create(end);
            mule.moveTo(0.5, 80, 0.5);
            end.addFreshEntity(mule);
            helper.assertTrue(!w.donkeyReachedEnd, "a mule is not a donkey");
            donkey = donkey.changeDimension(end); // what an End portal does
            helper.assertTrue(donkey != null && donkey.level() == end, "the donkey arrived in the End");
            helper.assertTrue(w.donkeyReachedEnd, "a donkey that enters the End is remembered");
            w.donkeyEggLaid = true;
            WorldProgressData again = WorldProgressData.load(w.save(new CompoundTag()));
            helper.assertTrue(again.donkeyReachedEnd && again.donkeyEggLaid, "both flags survive a restart");
            w.donkeyEggLaid = false;
        } finally {
            w.donkeyReachedEnd = reached;
            if (donkey != null) {
                donkey.discard();
            }
            if (mule != null) {
                mule.discard();
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "donkeyegg2", timeoutTicks = 400)
    public static void killingTheDragonLaysOneMoreEggOnce(GameTestHelper helper) {
        ServerLevel end = end(helper);
        forceArena(end, true);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(
                end.isPositionEntityTicking(new BlockPos(0, 90, 0)), "the arena ticks")).thenExecute(() -> {
            WorldProgressData w = WorldProgressData.get(end.getServer());
            boolean reached = w.donkeyReachedEnd;
            boolean laid = w.donkeyEggLaid;
            boolean dragonDefeated = w.dragonDefeated;
            EndDragonFight fight = end.getDragonFight();
            boolean previously = fight.hasPreviouslyKilledDragon();
            try {
                w.donkeyReachedEnd = false;
                w.donkeyEggLaid = false;
                int eggs = killDragon(helper, end, false);
                helper.assertTrue(eggs == 1, "no donkey: vanilla's one egg, got " + eggs);

                w.donkeyReachedEnd = true;
                eggs = killDragon(helper, end, false);
                helper.assertTrue(eggs == 2, "first kill after a donkey: two eggs, got " + eggs);
                helper.assertTrue(w.donkeyEggLaid, "the extra egg is marked as laid");
                eggs = killDragon(helper, end, true);
                helper.assertTrue(eggs == 0, "a second kill lays nothing more, got " + eggs);

                w.donkeyEggLaid = false;
                eggs = killDragon(helper, end, true);
                helper.assertTrue(eggs == 1, "donkey after the first kill: the next dragon leaves the one extra egg, got " + eggs);
            } finally {
                w.donkeyReachedEnd = reached;
                w.donkeyEggLaid = laid;
                w.dragonDefeated = dragonDefeated;
                set(fight, F_PREVIOUSLY_KILLED, previously);
                set(fight, F_DRAGON_KILLED, previously);
                for (EnderDragon d : end.getDragons()) {
                    d.discard();
                }
                clearEggs(end);
                forceArena(end, false);
            }
        }).thenSucceed();
    }

    /** Releases a fresh fight dragon, runs vanilla's dragon-killed code on it and returns the eggs on the exit portal. */
    private static int killDragon(GameTestHelper helper, ServerLevel end, boolean killedBefore) {
        EndDragonFight fight = end.getDragonFight();
        for (EnderDragon d : end.getDragons()) {
            d.discard();
        }
        clearEggs(end);
        set(fight, F_PREVIOUSLY_KILLED, killedBefore);
        helper.assertTrue(fight.hasPreviouslyKilledDragon() == killedBefore, "test set the previously-killed flag");
        helper.assertTrue(EndFightGate.releaseEmperor(end) && !end.getDragons().isEmpty(), "a dragon to kill");
        EnderDragon dragon = end.getDragons().get(0);
        fight.setDragonKilled(dragon);
        dragon.discard();
        int eggs = 0;
        for (BlockPos pos : column()) {
            if (end.getBlockState(pos).is(Blocks.DRAGON_EGG)) {
                eggs++;
            }
        }
        return eggs;
    }

    private static Iterable<BlockPos> column() {
        return BlockPos.betweenClosed(0, 1, 0, 0, 120, 0);
    }

    private static void clearEggs(ServerLevel end) {
        for (BlockPos pos : column()) {
            if (end.getBlockState(pos).is(Blocks.DRAGON_EGG)) {
                end.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static void set(EndDragonFight fight, String srg, boolean value) {
        try {
            ObfuscationReflectionHelper.findField(EndDragonFight.class, srg).set(fight, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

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

    private static ServerLevel end(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(end != null, "the End level exists");
        return end;
    }
}
