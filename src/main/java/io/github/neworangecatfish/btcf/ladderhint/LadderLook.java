package io.github.neworangecatfish.btcf.ladderhint;

import io.github.neworangecatfish.btcf.automation.NaturalStone;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a look-at overlay (Jade, see {@code ladderhint.client.jade}) shows about the block the player is looking at: the head of the
 * tool that digs it, in the material needed, and one "Harvest Level" line. A block without a level shows neither. It says
 * nothing about the held item. Kept free of the overlay's classes so the rules are tested without it.
 *
 * @param tool the tool to draw, or {@link Tool#NONE} to draw none
 * @param rung the ladder rung to name, 1 to 12, or 0 with no tool: a block without a level
 */
public record LadderLook(Tool tool, int rung) {
    /**
     * The tools drawn. The pickaxe is the Tinkers pick head item. Tinkers has no shovel head and its axe head is a grey dot at
     * this size, so those two are pictures of our own, tinted with the level's colour.
     */
    public enum Tool {
        PICKAXE, SHOVEL, AXE, NONE
    }

    /** Tinkers material of each rung, rung 1 first. Rung 12 is BTW's own soulforged pickaxe and has no Tinkers head. */
    private static final String[] MATERIALS = {"tconstruct:flint", "tconstruct:copper", "tconstruct:bronze", "tconstruct:iron",
            "btcf:deep_iron", "tconstruct:steel", "tconstruct:cobalt", "btcf:mithril", "tconstruct:manyullyn", "btcf:netherite",
            "btcf:adamantium"};

    /**
     * What is drawn: for a pickaxe the item (the pick head, or BTW's soulforged pickaxe, whose registry name says steel, for
     * rung 12), for a shovel or axe the picture file.
     */
    public String icon() {
        return switch (tool) {
            case PICKAXE -> material().isEmpty() ? "btcf:steel_pickaxe" : "tconstruct:pick_head";
            case SHOVEL -> "btcf:textures/gui/shovel_head.png";
            case AXE -> "btcf:textures/gui/axe_head.png";
            case NONE -> "";
        };
    }

    /** The head material to draw: the named rung's, empty for rung 12. */
    public String material() {
        int i = Math.max(1, rung) - 1;
        return i < MATERIALS.length ? MATERIALS[i] : "";
    }

    /**
     * Null leaves the overlay's own tool display as it is; anything else replaces it. The overlay picks a vanilla tool by
     * tier, which is wrong twice here: with the ladder on the tiers mean other pickaxes, and BTW stone, which any pickaxe or
     * chisel works, sits in the iron tool tag.
     */
    public static LadderLook of(BlockState state, boolean ladder) {
        int strata = NaturalStone.strataOf(state);
        if (!ladder) {
            return strata == 0 ? new LadderLook(Tool.NONE, 0) : null;
        }
        boolean gated = state.is(LadderHints.LADDER_GATED);
        Tool tool = strata >= 0 || gated || state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? Tool.PICKAXE
                : state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? Tool.SHOVEL
                : state.is(BlockTags.MINEABLE_WITH_AXE) ? Tool.AXE
                : Tool.NONE;
        if (tool == Tool.NONE) {
            return new LadderLook(Tool.NONE, 0);
        }
        int rung = strata == 0 ? 1
                : gated || state.requiresCorrectToolForDrops() ? LadderHints.lowestRung(state)
                : 0;
        return new LadderLook(rung == 0 ? Tool.NONE : tool, rung);
    }
}
