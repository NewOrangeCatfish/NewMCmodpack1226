package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.client.AdvancementLines;
import io.github.neworangecatfish.btcf.client.BtcfWidgetView;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.advancements.Advancement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws BTW's extra prerequisite lines (see {@link AdvancementLines}) under the nodes. */
@Mixin(AdvancementTab.class)
public abstract class AdvancementTabMixin {
    @Shadow
    @Final
    private Map<Advancement, AdvancementWidget> widgets;
    @Shadow
    private double scrollX;
    @Shadow
    private double scrollY;

    @Inject(method = "drawContents",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/advancements/AdvancementWidget;draw(Lnet/minecraft/client/gui/GuiGraphics;II)V"))
    private void btcf$extraLines(GuiGraphics graphics, int x, int y, CallbackInfo ci) {
        Map<Advancement, BtcfWidgetView> views = new HashMap<>();
        widgets.forEach((adv, w) -> views.put(adv, (BtcfWidgetView) (Object) w));
        AdvancementLines.draw(graphics, views, Mth.floor(scrollX), Mth.floor(scrollY));
    }
}
