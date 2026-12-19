package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.item.BowRules;
import net.minecraft.world.item.BowItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** BTW arrow speed: pull strength times 2 for the bow and times 3 for the composite bow (vanilla 1.20.1 uses 3). */
@Mixin(BowItem.class)
public abstract class BowItemMixin {
    @ModifyConstant(method = "releaseUsing", constant = @Constant(floatValue = 3.0F))
    private float btcf$velocity(float vanilla) {
        return BowRules.isBtwBow((BowItem) (Object) this) ? BowRules.velocityMultiplier((BowItem) (Object) this) : vanilla;
    }
}
