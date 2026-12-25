package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * BTW EntityEgg patch: a thrown egg that hatches no chicken leaves a raw egg where it broke. The only source of
 * {@code btcf:raw_egg}. The first roll in {@code onHit} is the vanilla "one in eight hatches" roll.
 */
@Mixin(ThrownEgg.class)
public abstract class ThrownEggMixin {

    @Redirect(method = "onHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
    private int btcf$dropRawEgg(RandomSource random, int bound) {
        int roll = random.nextInt(bound);
        // bound 32 is the later "four chickens" roll
        if (bound == 8 && roll != 0) {
            ((ThrownEgg) (Object) this).spawnAtLocation(new ItemStack(BtcfItems.get("raw_egg")));
        }
        return roll;
    }
}
