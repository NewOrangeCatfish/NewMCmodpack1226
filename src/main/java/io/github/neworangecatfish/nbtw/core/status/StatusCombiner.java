package io.github.neworangecatfish.nbtw.core.status;

/**
 * Combines the active level of each ladder into multipliers and blocks.
 * Rule (E7 data, other.status_effect_combination): for each of movement, mining speed and attack
 * damage, take the smallest multiplier among the active non-multiplicative effects that touch the
 * stat (start 1.0), then multiply by every active multiplicative effect (gloom) that touches it.
 * Sprinting is blocked by any active effect that prevents it, jumping likewise.
 */
public record StatusCombiner(float movement, float mining, float attack, boolean noSprint, boolean noJump) {

    public static final StatusCombiner NONE = new StatusCombiner(1f, 1f, 1f, false, false);

    /** Levels indexed by {@link StatusCategory#ordinal()}; 0 means no effect in that ladder. */
    public static StatusCombiner combine(int[] levels) {
        float minMove = 1f, minMine = 1f, minAtk = 1f;
        float mulMove = 1f, mulMine = 1f, mulAtk = 1f;
        boolean noSprint = false, noJump = false;
        for (StatusCategory c : StatusCategory.values()) {
            StatusEffectDef d = StatusLadders.def(c, levels[c.ordinal()]);
            if (d == null) {
                continue;
            }
            if (d.multiplicative()) {
                if (d.movement()) mulMove *= d.multiplier();
                if (d.mining()) mulMine *= d.multiplier();
                if (d.attack()) mulAtk *= d.multiplier();
            } else {
                if (d.movement()) minMove = Math.min(minMove, d.multiplier());
                if (d.mining()) minMine = Math.min(minMine, d.multiplier());
                if (d.attack()) minAtk = Math.min(minAtk, d.multiplier());
            }
            noSprint |= d.noSprint();
            noJump |= d.noJump();
        }
        return new StatusCombiner(minMove * mulMove, minMine * mulMine, minAtk * mulAtk, noSprint, noJump);
    }
}
