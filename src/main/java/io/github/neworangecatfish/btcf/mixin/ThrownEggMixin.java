package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * BTW EntityEgg patch: a thrown egg that hatches no chicken leaves a raw egg where it broke. The only source of
 * {@code btcf:raw_egg}. The first roll in {@code onHit} is the vanilla "one in eight hatches" roll.
 *
 * <p>Nightmare Mode (1.1.6 by elmi2305, MIT; new code): one egg in four hatches, one hatch in four gives more than one
 * chick (two, or three one time in ten, instead of four), and the chicks grow up twice as fast.
 */
@Mixin(ThrownEgg.class)
public abstract class ThrownEggMixin {

    @Redirect(method = "onHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
    private int btcf$dropRawEgg(RandomSource random, int bound) {
        // bound 8 is the "does it hatch" roll, bound 32 the later "four chickens" roll
        int roll = random.nextInt(NightmareState.enabled() ? 4 : bound);
        if (bound == 8 && roll != 0) {
            ((ThrownEgg) (Object) this).spawnAtLocation(new ItemStack(BtcfItems.get("raw_egg")));
        }
        return roll;
    }

    @ModifyConstant(method = "onHit", constant = @Constant(intValue = 4))
    private int btcf$chickCount(int four) {
        return NightmareState.enabled() ? (((ThrownEgg) (Object) this).level().getRandom().nextInt(10) == 0 ? 3 : 2) : four;
    }

    @ModifyConstant(method = "onHit", constant = @Constant(intValue = -24000))
    private int btcf$chickAge(int age) {
        return NightmareState.enabled() ? age / 2 : age;
    }
}
