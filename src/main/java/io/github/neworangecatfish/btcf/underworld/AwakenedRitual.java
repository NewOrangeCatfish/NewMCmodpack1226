package io.github.neworangecatfish.btcf.underworld;

import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.underworld.mob.AwakenedWither;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * The Awakened Wither's build: the Wither's T of void stone (the Shadow Realm's own ground, so the skulls can simply be set
 * down on it) with three infused skulls, in the Underworld's Shadow Realm, started by a soul urn like the Wither's own.
 */
public final class AwakenedRitual {
    private static final ResourceLocation SHADOW_REALM = new ResourceLocation("btcf", "underworld_shadow_realm");

    private AwakenedRitual() {
    }

    private static boolean stone(Level l, BlockPos p) {
        return l.getBlockState(p).is(UnderworldBlocks.VOID_STONE.get());
    }

    private static boolean head(Level l, BlockPos p) {
        return l.getBlockState(p).is(EndgameRegistry.INFUSED_SKULL.get()) || l.getBlockState(p).is(EndgameRegistry.INFUSED_WALL_SKULL.get());
    }

    public static boolean rightPlace(ServerLevel level, BlockPos pos) {
        return level.dimension() == UnderworldTravel.UNDERWORLD && level.getBiome(pos).is(SHADOW_REALM);
    }

    /** True when the build stands at {@code headPos} and was turned into the boss. */
    public static boolean attempt(ServerLevel level, BlockPos headPos) {
        return NightmareState.enabled() && rightPlace(level, headPos) && build(level, headPos);
    }

    /** The same without asking where: the build itself. */
    public static boolean build(ServerLevel level, BlockPos headPos) {
        if (headPos.getY() < level.getMinBuildHeight() + 2) {
            return false;
        }
        for (int axis = 0; axis < 2; axis++) {
            for (int off = -2; off <= 0; off++) {
                BlockPos h0 = axis == 0 ? headPos.offset(0, 0, off) : headPos.offset(off, 0, 0);
                BlockPos step = axis == 0 ? new BlockPos(0, 0, 1) : new BlockPos(1, 0, 0);
                BlockPos h1 = h0.offset(step);
                BlockPos h2 = h1.offset(step);
                if (head(level, h0) && head(level, h1) && head(level, h2)
                        && stone(level, h0.below()) && stone(level, h1.below()) && stone(level, h2.below()) && stone(level, h1.below(2))) {
                    for (BlockPos p : new BlockPos[] {h0, h1, h2, h0.below(), h1.below(), h2.below(), h1.below(2)}) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
                    AwakenedWither.summon(level, h1.getX() + 0.5, h1.getY() - 1.45, h1.getZ() + 0.5);
                    return true;
                }
            }
        }
        return false;
    }
}
