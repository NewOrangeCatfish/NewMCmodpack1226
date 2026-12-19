package io.github.neworangecatfish.btcf.core.endfight;

/** The special attacks of the Elemental Trial (docs/END_FIGHT.md section 5.4). Telegraph steps are seconds (one step is 20 ticks). */
public enum Attack {
    EMBER_RAIN(Element.FIRE, 2),
    SCORCHED_RING(Element.FIRE, 2),
    FROST_NOVA(Element.ICE, 2),
    GLACIER_SPIKES(Element.ICE, 2),
    CHAIN_LIGHTNING(Element.LIGHTNING, 2),
    /** All three dragons at once; no single owner. */
    CONVERGENCE(null, 5);

    private final Element element;
    private final int telegraphSteps;

    Attack(Element element, int telegraphSteps) {
        this.element = element;
        this.telegraphSteps = telegraphSteps;
    }

    /** The element that owns the attack, or null for Convergence. */
    public Element element() {
        return element;
    }

    public int telegraphSteps() {
        return telegraphSteps;
    }
}
