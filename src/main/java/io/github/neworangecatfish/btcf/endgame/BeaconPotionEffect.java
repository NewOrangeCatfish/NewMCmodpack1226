package io.github.neworangecatfish.btcf.endgame;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** The three potions BTW adds for beacons: fortune, looting and true sight. They do nothing by themselves; the events read them. */
public class BeaconPotionEffect extends MobEffect {
    public BeaconPotionEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }
}
