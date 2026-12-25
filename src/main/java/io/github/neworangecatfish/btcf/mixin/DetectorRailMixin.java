package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.rail.DetectorRails;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DetectorRailBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Which carts press a detector rail down ({@link DetectorRails}). */
@Mixin(DetectorRailBlock.class)
public abstract class DetectorRailMixin {
    @ModifyArg(method = "checkPressed", index = 3, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/DetectorRailBlock;getInteractingMinecartOfType(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Ljava/lang/Class;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private Predicate<Entity> btcf$whichCarts(Predicate<Entity> any) {
        Block rail = (Block) (Object) this;
        return entity -> DetectorRails.setsOff(rail, entity);
    }
}
