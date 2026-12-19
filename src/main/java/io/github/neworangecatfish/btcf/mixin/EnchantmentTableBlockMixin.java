package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.tool.EnchantRules;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantmentTableBlock;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BTW bookshelf rule: any bookshelf in the 7 x 5 x 7 box with an air neighbour counts (no ring, no air gap). */
@Mixin(EnchantmentTableBlock.class)
public abstract class EnchantmentTableBlockMixin {
    @Shadow
    @Final
    @Mutable
    public static List<BlockPos> BOOKSHELF_OFFSETS;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void btcf$cube(CallbackInfo ci) {
        List<BlockPos> cube = new ArrayList<>();
        for (int[] o : EnchantRules.cubeOffsets()) cube.add(new BlockPos(o[0], o[1], o[2]));
        BOOKSHELF_OFFSETS = List.copyOf(cube);
    }

    @Inject(method = "isValidBookShelf", at = @At("HEAD"), cancellable = true)
    private static void btcf$valid(Level level, BlockPos table, BlockPos offset, CallbackInfoReturnable<Boolean> cir) {
        BlockPos pos = table.offset(offset);
        boolean power = level.getBlockState(pos).getEnchantPowerBonus(level, pos) != 0;
        boolean air = false;
        if (power) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (level.isEmptyBlock(pos.relative(d))) {
                    air = true;
                    break;
                }
            }
        }
        cir.setReturnValue(power && air);
    }
}
