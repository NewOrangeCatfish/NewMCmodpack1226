package io.github.neworangecatfish.oat.mixin.startup.models;

import java.util.Collection;
import java.util.function.Consumer;

import io.github.neworangecatfish.oat.startup.EachOnce;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.UnbakedModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * At the end of model loading the game asks every block state's model to find its parent models. A block built from parts
 * (fences, walls, pipes, cables) uses one model object for all of its states, so that object did the same search once per
 * state. Once per object gives the same result.
 */
@Mixin(ModelBakery.class)
public class ModelBakeryMixin {
    // require = 0: if another mod has taken this call over, leave it to that mod instead of stopping the game
    @Redirect(method = "<init>", require = 0, at = @At(value = "INVOKE",
            target = "Ljava/util/Collection;forEach(Ljava/util/function/Consumer;)V", remap = false))
    private void oat$resolveParentsOnce(Collection<UnbakedModel> models, Consumer<UnbakedModel> resolveParents) {
        EachOnce.run(models, resolveParents);
    }
}
