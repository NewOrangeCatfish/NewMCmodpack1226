package io.github.neworangecatfish.btcf.player;

import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.hunger.ExhaustionRules;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;

/** Tops vanilla's movement exhaustion up to BTW's numbers; called with the same distances vanilla counts. */
public final class MovementExhaustion {
    private MovementExhaustion() {}

    public static void apply(ServerPlayer p, double dx, double dy, double dz) {
        if (p.isPassenger() || (dx == 0.0 && dy == 0.0 && dz == 0.0)) {
            return;
        }
        double intensive = DifficultyData.current(p.getServer()).getDouble(DifficultyMode.HUNGER_INTENSIVE_ACTION_COST_MULTIPLIER);
        if (p.isInWater() && !p.onGround() && dy > 0.0 && !p.getAbilities().flying) {
            p.causeFoodExhaustion(ExhaustionRules.swimUp(intensive));
        }
        ExhaustionRules.Move move;
        double distance;
        if (p.isSwimming() || p.isEyeInFluid(FluidTags.WATER)) {
            move = ExhaustionRules.Move.SUBMERGED;
            distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        } else if (p.isInWater()) {
            move = ExhaustionRules.Move.SURFACE;
            distance = Math.sqrt(dx * dx + dz * dz);
        } else if (p.onClimbable() || !p.onGround()) {
            return; // climbing and being in the air cost nothing
        } else {
            move = p.isSprinting() ? ExhaustionRules.Move.SPRINT : ExhaustionRules.Move.WALK;
            distance = Math.sqrt(dx * dx + dz * dz);
        }
        // whole centimetres, as vanilla and BTW count them
        int centimetres = (int) Math.round(distance * 100.0);
        if (centimetres > 0) {
            p.causeFoodExhaustion(ExhaustionRules.movementExtra(move, centimetres * 0.01f, intensive));
        }
    }
}
