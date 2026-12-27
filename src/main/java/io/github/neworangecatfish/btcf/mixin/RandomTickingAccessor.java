package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets setup give a vanilla block random ticks (BTW stone bricks age). */
@Mixin(BlockBehaviour.class)
public interface RandomTickingAccessor {
    @Mutable
    @Accessor("isRandomlyTicking")
    void btcf$setRandomlyTicking(boolean value);
}
