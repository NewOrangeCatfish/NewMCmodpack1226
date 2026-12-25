package io.github.neworangecatfish.btcf.world;

import io.github.neworangecatfish.btcf.mob.JungleSpider;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;

/**
 * Leaves have no collision, as in Better Than Wolves CE (the base game, not a Nightmare Mode addition: the Nightmare source
 * only touches leaf colour, apple drops and tick rate). Players, mobs, items and falling blocks drop through them, arrows
 * and bolts fly through them, so a tree house cannot be a safe base. Only the jungle spider (BTW
 * {@code canSpiderCollideWithLeavesBlock}) walks on them, which is how it spawns on a canopy. Selection and block support
 * still work: you can punch a leaf, a torch can sit on it. Owner, playtest 2 (2026-12-20).
 */
public final class PassableLeaves {
    private PassableLeaves() {}

    /** True when the block should have an empty collision box for this context. */
    public static boolean passable(BlockBehaviour.BlockStateBase state, CollisionContext context) {
        if (!state.is(BlockTags.LEAVES)) {
            return false;
        }
        return !(context instanceof EntityCollisionContext ecc && ecc.getEntity() instanceof JungleSpider);
    }
}
