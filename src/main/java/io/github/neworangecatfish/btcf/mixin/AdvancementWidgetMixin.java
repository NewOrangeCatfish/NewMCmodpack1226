package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.client.AdvancementTabs;
import io.github.neworangecatfish.btcf.client.BtcfWidgetView;
import java.util.List;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives the advancement screen helpers access to a widget, and skips the line from a node to its hidden tab root. */
@Mixin(AdvancementWidget.class)
public abstract class AdvancementWidgetMixin implements BtcfWidgetView {
    @Shadow
    @Final
    private Advancement advancement;
    @Shadow
    @Final
    private DisplayInfo display;
    @Shadow
    @Final
    private List<AdvancementWidget> children;
    @Shadow
    private AdvancementProgress progress;

    @Shadow
    public abstract int getX();

    @Shadow
    public abstract int getY();

    @Shadow
    public abstract void drawConnectivity(GuiGraphics graphics, int x, int y, boolean shadow);

    @Override
    public Advancement btcf$advancement() {
        return advancement;
    }

    @Override
    public boolean btcf$visible() {
        return !display.isHidden() || (progress != null && progress.isDone());
    }

    @Override
    public int btcf$x() {
        return getX();
    }

    @Override
    public int btcf$y() {
        return getY();
    }

    @Inject(method = "drawConnectivity", at = @At("HEAD"), cancellable = true)
    private void btcf$noRootLine(GuiGraphics graphics, int x, int y, boolean shadow, CallbackInfo ci) {
        Advancement parent = advancement.getParent();
        if (parent != null && AdvancementTabs.isHiddenRoot(parent)) {
            for (AdvancementWidget child : children) {
                child.drawConnectivity(graphics, x, y, shadow);
            }
            ci.cancel();
        }
    }
}
