package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.config.ConfigRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Config {@code client.use-hardcore-hearts-in-survival}: the heart row uses the hardcore sprite in survival play too. */
@Mixin(Gui.class)
public abstract class GuiHeartsMixin {
    @Redirect(method = "renderHearts", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/LevelData;isHardcore()Z"))
    private boolean btcf$hardcoreHearts(LevelData data) {
        var mode = Minecraft.getInstance().gameMode;
        boolean survival = mode != null && (mode.getPlayerMode() == GameType.SURVIVAL || mode.getPlayerMode() == GameType.ADVENTURE);
        return ConfigRules.hardcoreHearts(data.isHardcore(), BtcfConfig.useHardcoreHeartsInSurvival(), survival);
    }
}
