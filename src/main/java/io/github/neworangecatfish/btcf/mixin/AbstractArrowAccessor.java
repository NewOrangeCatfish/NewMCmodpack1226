package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** What the BTW hopper needs to take an arrow that sticks in its top: whether it has stuck and what picking it up gives. */
@Mixin(AbstractArrow.class)
public interface AbstractArrowAccessor {
    @Accessor("inGround")
    boolean btcf$inGround();

    @Invoker("getPickupItem")
    ItemStack btcf$pickupItem();
}
