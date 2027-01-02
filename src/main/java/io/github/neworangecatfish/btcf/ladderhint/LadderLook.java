package io.github.neworangecatfish.btcf.ladderhint;

import io.github.neworangecatfish.btcf.automation.NaturalStone;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;

/**
 * What a look-at overlay (Jade, see {@code ladderhint.jade}) says about the block the player is looking at, in the
 * ladder's own pickaxe names. Kept free of the overlay's classes so the rules are tested without it.
 *
 * @param rung    the pickaxe to name, 1 to 12, or 0 to name none
 * @param marked  whether to say if the held item is good enough (not in creative)
 * @param canTake whether the held item gets something out of the block
 */
public record LadderLook(int rung, boolean marked, boolean canTake) {
    /**
     * Null leaves the overlay's own tool display as it is; anything else replaces it. The overlay picks a vanilla pickaxe
     * by tool tier, which is wrong twice here: with the ladder on the tiers mean other pickaxes, and BTW stone, which any
     * pickaxe or chisel works, sits in the iron tool tag.
     */
    public static LadderLook of(Player player, BlockState state, boolean ladder) {
        int strata = NaturalStone.strataOf(state);
        if (!ladder) {
            return strata == 0 ? new LadderLook(0, false, false) : null;
        }
        if (strata < 0 && !state.is(LadderHints.LADDER_GATED)
                && !(state.requiresCorrectToolForDrops() && state.is(BlockTags.MINEABLE_WITH_PICKAXE))) {
            return null;
        }
        int rung = strata == 0 ? 1 : LadderHints.lowestRung(state);
        if (rung == 0) {
            return null;
        }
        boolean canTake = strata >= 0 ? NaturalStone.takes(player.getMainHandItem(), state)
                : ForgeHooks.isCorrectToolForDrops(state, player);
        return new LadderLook(rung, !player.getAbilities().instabuild, canTake);
    }
}
