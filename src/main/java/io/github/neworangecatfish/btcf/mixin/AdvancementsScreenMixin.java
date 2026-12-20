package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.client.AdvancementTabs;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import net.minecraft.advancements.Advancement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BTW style tab bar: only this mod's tabs (client config {@code advancements-btw-tabs-only}), in BTW's fixed order. Vanilla puts
 * tabs in the order the server happened to send the roots, which is hash order.
 */
@Mixin(AdvancementsScreen.class)
public abstract class AdvancementsScreenMixin {
    @Shadow
    @Final
    private Map<Advancement, AdvancementTab> tabs;

    @Inject(method = "onAddAdvancementRoot", at = @At("HEAD"), cancellable = true)
    private void btcf$orderedTabs(Advancement root, CallbackInfo ci) {
        if (!AdvancementTabs.shown(root)) {
            ci.cancel();
            return;
        }
        int index = AdvancementTabs.tabIndex(root);
        if (index < 0) {
            if (AdvancementTabs.isOurs(root)) {
                return; // a tab of ours that is not in the order list: vanilla places it
            }
            long foreign = tabs.keySet().stream().filter(a -> !AdvancementTabs.isOurs(a)).count();
            index = AdvancementTabs.ownTabCount() + (int) foreign;
        }
        AdvancementTab tab = AdvancementTab.create(Minecraft.getInstance(), (AdvancementsScreen) (Object) this, index, root);
        if (tab != null) {
            tabs.put(root, tab);
            var sorted = new ArrayList<>(tabs.entrySet());
            sorted.sort(Comparator.comparingInt(e -> e.getValue().getPage() * 1000 + e.getValue().getIndex()));
            var copy = new ArrayList<Map.Entry<Advancement, AdvancementTab>>();
            sorted.forEach(e -> copy.add(Map.entry(e.getKey(), e.getValue())));
            tabs.clear();
            copy.forEach(e -> tabs.put(e.getKey(), e.getValue()));
        }
        ci.cancel();
    }
}
