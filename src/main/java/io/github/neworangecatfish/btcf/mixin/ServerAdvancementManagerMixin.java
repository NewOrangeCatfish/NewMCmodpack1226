package io.github.neworangecatfish.btcf.mixin;

import com.google.gson.JsonElement;
import io.github.neworangecatfish.btcf.advancement.AdvancementLayout;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After vanilla has built the advancement tree and laid it out, BTW's positions replace the automatic ones. */
@Mixin(ServerAdvancementManager.class)
public abstract class ServerAdvancementManagerMixin {
    @Shadow
    public abstract java.util.Collection<net.minecraft.advancements.Advancement> getAllAdvancements();

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("RETURN"))
    private void btcf$btwLayout(Map<ResourceLocation, JsonElement> map, ResourceManager resources, ProfilerFiller profiler, CallbackInfo ci) {
        AdvancementLayout.load(resources, getAllAdvancements());
    }
}
