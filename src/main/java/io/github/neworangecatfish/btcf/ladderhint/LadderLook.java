package io.github.neworangecatfish.btcf.ladderhint;

import io.github.neworangecatfish.btcf.automation.NaturalStone;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a look-at overlay (Jade, see {@code ladderhint.client.jade}) adds for the block the player is looking at: for a block that
 * needs a pickaxe, the head of that pickaxe and one "Harvest Level" line. Every other block gets nothing, whatever tool digs it
 * (owner's ask: no shovel or axe icons). It says nothing about the held item. Kept free of the overlay's classes so the rules are
 * tested without it.
 *
 * @param rung the ladder rung to draw and name, 1 to 12
 */
public record LadderLook(int rung) {
    /** Tinkers material of each rung, rung 1 first. Rung 12 is BTW's own soulforged pickaxe and has no Tinkers head. */
    private static final String[] MATERIALS = {"tconstruct:flint", "tconstruct:copper", "tconstruct:bronze", "tconstruct:iron",
            "btcf:deep_iron", "tconstruct:steel", "tconstruct:cobalt", "btcf:mithril", "tconstruct:manyullyn", "btcf:netherite",
            "btcf:adamantium"};

    /** The item drawn: the Tinkers pick head, or for rung 12 BTW's soulforged pickaxe, whose registry name says steel. */
    public String icon() {
        return material().isEmpty() ? "btcf:steel_pickaxe" : "tconstruct:pick_head";
    }

    /** The head material to draw: the rung's, empty for rung 12. */
    public String material() {
        return rung - 1 < MATERIALS.length ? MATERIALS[rung - 1] : "";
    }

    /**
     * Null adds nothing: the ladder is off, or the block needs no pickaxe. The overlay's own tool icons are taken out in every
     * case, because it picks a vanilla tool by tier, and with the ladder on the tiers mean other pickaxes.
     */
    public static LadderLook of(BlockState state, boolean ladder) {
        if (!ladder) {
            return null;
        }
        int strata = NaturalStone.strataOf(state);
        boolean gated = state.is(LadderHints.LADDER_GATED);
        if (strata < 0 && !gated && !state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            return null;
        }
        int rung = strata == 0 ? 1
                : gated || state.requiresCorrectToolForDrops() ? LadderHints.lowestRung(state)
                : 0;
        return rung == 0 ? null : new LadderLook(rung);
    }
}
