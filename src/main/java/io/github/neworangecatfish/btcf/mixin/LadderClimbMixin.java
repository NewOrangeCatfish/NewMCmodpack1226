package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NmLadderBlock;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Stone and iron ladders (Nightmare Mode) are climbed faster. Runs on both sides: a player moves on the client. */
@Mixin(LivingEntity.class)
public abstract class LadderClimbMixin {
    @ModifyConstant(method = "handleRelativeFrictionAndCalculateMovement", constant = @Constant(doubleValue = 0.2D))
    private double btcf$climbSpeed(double vanilla) {
        LivingEntity self = (LivingEntity) (Object) this;
        return self.getFeetBlockState().getBlock() instanceof NmLadderBlock ladder ? ladder.climbSpeed() : vanilla;
    }
}
