package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NightmareBlazes;
import net.minecraft.world.entity.monster.Blaze;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Nightmare Mode: an eclipsed blaze rests half as long between volleys. */
@Mixin(targets = "net.minecraft.world.entity.monster.Blaze$BlazeAttackGoal")
public abstract class BlazeVolleyMixin {
    @Shadow @Final private Blaze blaze;

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 100))
    private int btcf$rest(int vanilla) {
        return NightmareBlazes.volleyRest(blaze, vanilla);
    }
}
