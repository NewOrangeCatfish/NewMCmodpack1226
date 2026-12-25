package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.hunger.ExhaustionRules;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareHunger;

/** What a jump, a hit and a crank turn cost right now: BTW's numbers, or Nightmare Mode's while it is on. */
public final class NightmareActionCosts {
    private NightmareActionCosts() {}

    private static boolean bloodmare() {
        return BtcfConfig.nightmareBloodmare();
    }

    /** Before the difficulty multiplier. */
    public static float jump(boolean sprinting) {
        if (!NightmareState.enabled()) {
            return sprinting ? 1.0F : 0.2F;
        }
        return sprinting ? NightmareHunger.sprintJump(NightmareState.noHit(), NightmareToggles.nite(), bloodmare())
                : NightmareHunger.jump(NightmareState.noHit(), NightmareToggles.nite(), bloodmare());
    }

    public static float attack() {
        return NightmareState.enabled()
                ? NightmareHunger.attack(NightmareState.noHit(), NightmareToggles.nite(), bloodmare())
                : ExhaustionRules.ATTACK;
    }

    /** What the BTW hand crank's cost is multiplied by. */
    public static float crankFactor() {
        return NightmareState.enabled() ? NightmareHunger.HAND_CRANK_FACTOR : 1.0F;
    }
}
