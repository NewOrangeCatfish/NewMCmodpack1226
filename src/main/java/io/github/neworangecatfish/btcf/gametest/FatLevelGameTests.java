package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.status.StatusCategory;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The limits the fat levels put on a player besides walking, mining and hitting. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FatLevelGameTests {
    private FatLevelGameTests() {}

    private static Player fat(GameTestHelper h, int level) {
        Player p = h.makeMockPlayer();
        BtcfPlayerData d = BtcfPlayerData.get(p);
        d.levels[StatusCategory.FAT.ordinal()] = level;
        return p;
    }

    @GameTest(template = "empty", batch = "fat_ladder")
    public static void anObesePlayerCannotClimbALadder(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 2, 1);
        h.setBlock(pos.south(), Blocks.STONE);
        h.setBlock(pos, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        BlockPos at = h.absolutePos(pos);
        for (int level = 0; level <= 4; level++) {
            Player p = fat(h, level);
            p.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            h.assertTrue(p.onClimbable() == (level < 4), "fat level " + level + " climbing: " + p.onClimbable());
        }
        h.succeed();
    }
}
