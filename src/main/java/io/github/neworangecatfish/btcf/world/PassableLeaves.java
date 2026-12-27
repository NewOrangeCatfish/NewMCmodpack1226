package io.github.neworangecatfish.btcf.world;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.JungleSpider;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Leaves have no collision, as in Better Than Wolves CE (the base game, not a Nightmare Mode addition: the Nightmare source
 * only touches leaf colour, apple drops and tick rate). Players, mobs, items and falling blocks drop through them, arrows
 * and bolts fly through them, so a tree house cannot be a safe base. Only the jungle spider (BTW
 * {@code canSpiderCollideWithLeavesBlock}) walks on them, which is how it spawns on a canopy. Selection and block support
 * still work: you can punch a leaf, a torch can sit on it. Owner, playtest 2 (2026-12-20).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class PassableLeaves {
    private PassableLeaves() {}

    /**
     * Counts the tag loads. Every collision lookup of every block asks "is this a leaf?", so BlockStateBaseMixin keeps the
     * answer on each block state and asks the tag again only after this number has moved.
     */
    private static volatile int tagsVersion = 1;

    public static int tagsVersion() {
        return tagsVersion;
    }

    /** Tags were loaded or reloaded (server start, /reload, joining a server), after they are bound. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        synchronized (PassableLeaves.class) {
            tagsVersion++;
        }
    }

    /** True when leaves have an empty collision box for this context. */
    public static boolean passableFor(CollisionContext context) {
        return !(context instanceof EntityCollisionContext ecc && ecc.getEntity() instanceof JungleSpider);
    }
}
