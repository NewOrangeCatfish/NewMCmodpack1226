package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.player.BtcfPlayerData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Create's stone hand crank costs what the BTW crank costs: once per turn, however often the held button repeats, and
 * three times that with Nightmare Mode. Without Create the test passes at once.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class CreateCrankGameTests {
    private static final BlockPos CRANK = new BlockPos(3, 2, 3);

    private static float exhaustion(ServerPlayer p) {
        return BtcfPlayerData.get(p).hunger.exhaustion();
    }

    /** One right click, or one repeat of the held button; returns the exhaustion it cost. */
    private static float use(GameTestHelper h, ServerPlayer p) {
        BtcfPlayerData.get(p).hunger.setExhaustion(0F);
        BlockPos at = h.absolutePos(CRANK);
        h.getBlockState(CRANK).use(h.getLevel(), p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        return exhaustion(p);
    }

    @GameTest(template = "arena", batch = "createCrankHunger", timeoutTicks = 200)
    public static void theStoneCrankCostsABtwTurn(GameTestHelper h) {
        if (!RealModTestSupport.create()) {
            h.succeed();
            return;
        }
        Block crank = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("btcf", "stone_hand_crank"));
        h.setBlock(CRANK.below(), Blocks.STONE);
        h.setBlock(CRANK, crank);
        ServerPlayer p = PathPlayers.join(h, new BlockPos(1, 2, 1));
        NightmareState.forceEnabled(false);
        float plain;
        try {
            plain = use(h, p);
            h.assertTrue(plain > 0.5F, "a turn costs hunger: " + plain);
            float again = use(h, p);
            h.assertTrue(again == 0F, "the held button does not pay twice for one turn: " + again);
        } catch (RuntimeException e) {
            PathPlayers.leave(p);
            throw e;
        } finally {
            NightmareState.forceEnabled(null);
        }
        h.runAfterDelay(60, () -> {
            NightmareState.forceEnabled(true);
            try {
                float nightmare = use(h, p);
                h.assertTrue(Math.abs(nightmare - 3F * plain) < 1.0e-4F, "tripled with Nightmare: " + nightmare + " vs " + plain);
            } finally {
                NightmareState.forceEnabled(null);
                PathPlayers.leave(p);
            }
            h.succeed();
        });
    }
}
