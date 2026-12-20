package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.advancement.AdvancementLayout;
import java.util.function.Predicate;
import net.minecraft.advancements.Advancement;
import net.minecraft.server.advancements.AdvancementVisibilityEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** BTW shows the whole achievement tab from the start; vanilla only shows nodes next to finished ones. */
@Mixin(AdvancementVisibilityEvaluator.class)
public abstract class AdvancementVisibilityMixin {
    @Inject(method = "evaluateVisibility(Lnet/minecraft/advancements/Advancement;Ljava/util/function/Predicate;Lnet/minecraft/server/advancements/AdvancementVisibilityEvaluator$Output;)V",
            at = @At("HEAD"), cancellable = true)
    private static void btcf$wholeTab(Advancement any, Predicate<Advancement> done, AdvancementVisibilityEvaluator.Output out, CallbackInfo ci) {
        if (AdvancementLayout.isBtcfTree(any)) {
            AdvancementLayout.showTree(any.getRoot(), done, out::accept);
            ci.cancel();
        }
    }
}
