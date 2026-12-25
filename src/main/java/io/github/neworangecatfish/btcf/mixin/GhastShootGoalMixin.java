package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.GhastRules;
import net.minecraft.world.entity.monster.Ghast;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Nightmare Mode: ghast fire rate by dimension and world stage. */
@Mixin(targets = "net.minecraft.world.entity.monster.Ghast$GhastShootFireballGoal")
public abstract class GhastShootGoalMixin {
    @Shadow @Final private Ghast ghast;

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 20))
    private int btcf$fireThreshold(int vanilla) {
        return GhastRules.fireThreshold(ghast, vanilla);
    }
}
