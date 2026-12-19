package io.github.neworangecatfish.btcf.core.endfight;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * Decides when each living elemental dragon starts an attack. One call to {@link #step} is one second.
 * A dragon uses its own element's attacks plus those of every dead element (Enrage). While all three live, Convergence
 * comes every {@value #CONVERGENCE_EVERY} seconds. Numbers are first guesses for the balance pass (inferred).
 */
public final class AttackScheduler {
    public static final int FIRST_ATTACK = 10;
    public static final int COOLDOWN_MIN = 8;
    public static final int COOLDOWN_MAX = 14;
    public static final int CONVERGENCE_EVERY = 45;
    public static final int FIRST_CONVERGENCE = 30;
    /** After a Convergence starts nothing else starts for this long (wind-up plus a breath). */
    public static final int CONVERGENCE_QUIET = 7;

    /** One attack to start. {@code source} is null for Convergence. */
    public record Start(Element source, Attack attack) {
    }

    private final int[] cooldown = new int[Element.values().length];
    private int convergence = FIRST_CONVERGENCE;
    private final IntUnaryOperator rnd;

    /** @param rnd returns a number in [0, bound) */
    public AttackScheduler(IntUnaryOperator rnd) {
        this.rnd = rnd;
        java.util.Arrays.fill(cooldown, FIRST_ATTACK);
    }

    public int cooldown(Element e) {
        return cooldown[e.ordinal()];
    }

    public int convergenceLeft() {
        return convergence;
    }

    /** @param aliveMask bit set for each living element (see {@link Element#bit()}) */
    public List<Start> step(int aliveMask) {
        List<Start> out = new ArrayList<>();
        aliveMask &= Element.ALL;
        if (aliveMask == 0) {
            return out;
        }
        boolean all = aliveMask == Element.ALL;
        if (all) {
            convergence--;
            if (convergence <= 0) {
                out.add(new Start(null, Attack.CONVERGENCE));
                convergence = CONVERGENCE_EVERY;
                for (Element e : Element.values()) {
                    cooldown[e.ordinal()] = Math.max(cooldown[e.ordinal()], CONVERGENCE_QUIET);
                }
                return out;
            }
        }
        for (Element e : Element.values()) {
            if ((aliveMask & e.bit()) == 0) {
                continue;
            }
            if (--cooldown[e.ordinal()] > 0) {
                continue;
            }
            List<Attack> pool = new ArrayList<>();
            for (Attack a : Attack.values()) {
                Element owner = a.element();
                if (owner == null) {
                    continue;
                }
                if (owner == e || (aliveMask & owner.bit()) == 0) {
                    pool.add(a);
                }
            }
            out.add(new Start(e, pool.get(rnd.applyAsInt(pool.size()))));
            cooldown[e.ordinal()] = COOLDOWN_MIN + rnd.applyAsInt(COOLDOWN_MAX - COOLDOWN_MIN + 1);
        }
        return out;
    }
}
