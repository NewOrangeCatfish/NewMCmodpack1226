package io.github.neworangecatfish.btcf.log;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW lightning on trees (read from LightningBolt.onStrikeBlock, hasHitTreeTrunk, burnTreeTrunk): a bolt that strikes a canopy or a
 * trunk walks down up to 6 blocks under the strike point. Leaves are burnt away (to fire where fire fits) and the first
 * oak, spruce or birch log it meets starts the burn: every log of that trunk below it turns into a smouldering log, down to the
 * first block that is neither log nor leaves. A jungle log stops the walk, so jungle trees are safe. If the block under the strike is
 * leaves but there is no trunk straight below, it tries 5 random spots within 2 blocks. Only with the doFireTick rule on.
 * Visual-only bolts (skeleton traps) are not told apart (1.20.1 has no getter for it).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LogLightning {
    private LogLightning() {}

    public static final int REACH = 6;

    @SubscribeEvent
    public static void onBoltJoins(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || !(e.getEntity() instanceof LightningBolt bolt) || !(e.getLevel() instanceof ServerLevel level)) return;
        strike(level, bolt.blockPosition(), level.random);
    }

    /** The BTW strike on a position (the air block the bolt ends in). */
    public static void strike(Level level, BlockPos pos, RandomSource random) {
        if (level.isClientSide || !level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) return;
        if (hitsTreeTrunk(level, pos)) {
            burnTrunk(level, pos);
        } else if (level.getBlockState(pos.below()).is(BlockTags.LEAVES)) {
            for (int i = 0; i < 5; i++) {
                BlockPos p = pos.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
                if (hitsTreeTrunk(level, p)) {
                    burnTrunk(level, p);
                    break;
                }
            }
        }
    }

    /** True for a non-jungle log; leaves are walked through; anything else (and a jungle log) is a miss. */
    static boolean hitsTreeTrunk(Level level, BlockPos pos) {
        for (int i = 1; i <= REACH; i++) {
            BlockState s = level.getBlockState(pos.below(i));
            int wood = LogChewing.burnableLog(s);
            if ((wood >= 0 && wood != 3) || s.getBlock() instanceof StumpBlock st && st.wood() != 3) return true;
            if (!s.is(BlockTags.LEAVES)) return false;
        }
        return false;
    }

    static void burnTrunk(Level level, BlockPos pos) {
        for (int i = 1; i <= REACH; i++) {
            BlockPos p = pos.below(i);
            BlockState s = level.getBlockState(p);
            int wood = LogChewing.burnableLog(s);
            boolean stump = s.getBlock() instanceof StumpBlock;
            if (wood == 3 || stump && ((StumpBlock) s.getBlock()).wood() == 3) return;
            if (wood >= 0 || stump) {
                Smoulder.toSmouldering(level, p, stump);
            } else if (s.is(BlockTags.LEAVES)) {
                BlockState fire = BaseFireBlock.getState(level, p);
                level.setBlock(p, fire.canSurvive(level, p) ? fire : Blocks.AIR.defaultBlockState(), 3);
            } else {
                return;
            }
        }
    }
}
