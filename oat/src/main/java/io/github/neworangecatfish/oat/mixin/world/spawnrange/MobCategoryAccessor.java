package io.github.neworangecatfish.oat.mixin.world.spawnrange;

import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The game's own despawn distance of a category, before {@link MobCategoryMixin} shortens it. */
@Mixin(MobCategory.class)
public interface MobCategoryAccessor {
    @Accessor("despawnDistance")
    int oat$vanillaDespawnDistance();
}
