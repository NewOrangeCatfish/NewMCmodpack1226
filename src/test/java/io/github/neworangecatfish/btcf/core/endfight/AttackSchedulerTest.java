package io.github.neworangecatfish.btcf.core.endfight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class AttackSchedulerTest {
    private static List<AttackScheduler.Start> run(AttackScheduler s, int mask, int steps) {
        List<AttackScheduler.Start> all = new ArrayList<>();
        for (int i = 0; i < steps; i++) {
            all.addAll(s.step(mask));
        }
        return all;
    }

    @Test
    void nothingStartsBeforeTheFirstCooldown() {
        AttackScheduler s = new AttackScheduler(new Random(1)::nextInt);
        assertTrue(run(s, Element.ALL, AttackScheduler.FIRST_ATTACK - 1).isEmpty());
        assertTrue(!run(s, Element.ALL, 1).isEmpty());
    }

    @Test
    void aDragonUsesOnlyItsOwnElementWhileAllLive() {
        AttackScheduler s = new AttackScheduler(new Random(2)::nextInt);
        for (AttackScheduler.Start st : run(s, Element.ALL, 400)) {
            if (st.attack() != Attack.CONVERGENCE) {
                assertEquals(st.source(), st.attack().element());
            }
        }
    }

    @Test
    void convergenceNeedsAllThreeAndRepeats() {
        AttackScheduler s = new AttackScheduler(new Random(3)::nextInt);
        long conv = run(s, Element.ALL, 200).stream().filter(x -> x.attack() == Attack.CONVERGENCE).count();
        assertTrue(conv >= 3, "about every 45 s: " + conv);
        AttackScheduler two = new AttackScheduler(new Random(3)::nextInt);
        assertEquals(0, run(two, Element.FIRE.bit() | Element.ICE.bit(), 300).stream().filter(x -> x.attack() == Attack.CONVERGENCE).count());
    }

    @Test
    void survivorsInheritTheDeadElementsAttacks() {
        AttackScheduler s = new AttackScheduler(new Random(4)::nextInt);
        boolean sawIce = false;
        boolean sawLightning = false;
        for (AttackScheduler.Start st : run(s, Element.FIRE.bit(), 600)) {
            assertEquals(Element.FIRE, st.source());
            sawIce |= st.attack().element() == Element.ICE;
            sawLightning |= st.attack().element() == Element.LIGHTNING;
        }
        assertTrue(sawIce && sawLightning, "the last dragon uses all three elements");
    }

    @Test
    void cooldownsStayInRange() {
        AttackScheduler s = new AttackScheduler(new Random(5)::nextInt);
        run(s, Element.FIRE.bit(), AttackScheduler.FIRST_ATTACK);
        int c = s.cooldown(Element.FIRE);
        assertTrue(c >= AttackScheduler.COOLDOWN_MIN && c <= AttackScheduler.COOLDOWN_MAX, "cooldown " + c);
    }

    @Test
    void noDragonsNoAttacks() {
        AttackScheduler s = new AttackScheduler(new Random(6)::nextInt);
        assertTrue(run(s, 0, 100).isEmpty());
    }
}
