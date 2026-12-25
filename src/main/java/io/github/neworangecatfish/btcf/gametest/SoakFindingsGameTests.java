package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.ServerStateReset;
import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import io.github.neworangecatfish.btcf.music.JukeboxHook;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Tests for what the long soak run turned up (docs/threads/soak.md). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class SoakFindingsGameTests {
    @GameTest(template = "arena", batch = "soakSquidLeaves")
    public static void aSquidThatLeavesTakesItsStateWithIt(GameTestHelper h) {
        Squid squid = h.spawn(EntityType.SQUID, new BlockPos(3, 2, 3));
        h.runAfterDelay(5, () -> {
            h.assertTrue(SquidEvents.state(squid) != null, "a ticking squid has a state");
            squid.discard();
            h.assertTrue(SquidEvents.state(squid) == null, "the state goes with the squid");
            h.succeed();
        });
    }

    @GameTest(template = "arena", batch = "soakServerStop")
    public static void aStoppedServerForgetsItsWorld(GameTestHelper h) {
        Squid squid = h.spawn(EntityType.SQUID, new BlockPos(3, 2, 3));
        BlockPos jukebox = new BlockPos(1, 2, 1);
        h.setBlock(jukebox, Blocks.JUKEBOX);
        h.runAfterDelay(5, () -> {
            JukeboxHook.queue(h.getLevel(), h.absolutePos(jukebox));
            h.assertTrue(SquidEvents.stateCount() > 0 && JukeboxHook.pendingCount() > 0, "something is remembered");
            ServerStateReset.reset();
            h.assertTrue(SquidEvents.stateCount() == 0, "no squid state is kept");
            h.assertTrue(JukeboxHook.pendingCount() == 0, "no queued jukebox is kept");
            squid.discard();
            h.succeed();
        });
    }
}
