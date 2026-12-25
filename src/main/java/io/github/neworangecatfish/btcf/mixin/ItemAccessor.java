package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets item setup change the stack size of a vanilla item (BTW bones stack to 16). */
@Mixin(Item.class)
public interface ItemAccessor {
    @Mutable
    @Accessor("maxStackSize")
    void btcf$setMaxStackSize(int value);
}
