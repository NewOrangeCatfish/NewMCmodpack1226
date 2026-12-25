package io.github.neworangecatfish.btcf.mixin;

import com.google.gson.JsonElement;
import io.github.neworangecatfish.btcf.core.create.CreateWoodCutting;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After the server has read every recipe, Nightmare-only and replaced BTW recipes are cut to the current mode ({@link NightmareRecipeSwap}). */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerNightmareMixin {
    /** Create's generated wood recipes never reach the manager (see {@link CreateWoodCutting}). */
    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("HEAD"))
    private void btcf$createWoodCutting(Map<ResourceLocation, JsonElement> map, ResourceManager resources, ProfilerFiller profiler, CallbackInfo ci) {
        map.keySet().removeIf(id -> CreateWoodCutting.replaced(id.getNamespace(), id.getPath()));
    }

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("RETURN"))
    private void btcf$nightmareRecipes(Map<ResourceLocation, JsonElement> map, ResourceManager resources, ProfilerFiller profiler, CallbackInfo ci) {
        NightmareRecipeSwap.loaded((RecipeManager) (Object) this);
    }
}
