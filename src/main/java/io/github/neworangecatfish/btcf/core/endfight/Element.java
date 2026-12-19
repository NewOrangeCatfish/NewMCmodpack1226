package io.github.neworangecatfish.btcf.core.endfight;

/** The three elemental dragons of the Elemental Trial (docs/END_FIGHT.md). {@link #bit()} is its place in a kill mask. */
public enum Element {
    FIRE("fire_dragon", "red"),
    ICE("ice_dragon", "blue"),
    LIGHTNING("lightning_dragon", "amethyst");

    /** Mask with every element set. */
    public static final int ALL = (1 << values().length) - 1;

    private final String entityPath;
    private final String variant;

    Element(String entityPath, String variant) {
        this.entityPath = entityPath;
        this.variant = variant;
    }

    /** Ice and Fire colour (its {@code Variant} NBT string) so the three dragons look different: red, blue, amethyst. */
    public String variant() {
        return variant;
    }

    /** Registry path of the Ice and Fire entity (namespace {@code iceandfire}). */
    public String entityPath() {
        return entityPath;
    }

    public int bit() {
        return 1 << ordinal();
    }

    public static Element byName(String name) {
        for (Element e : values()) {
            if (e.name().equalsIgnoreCase(name)) {
                return e;
            }
        }
        return null;
    }

    public static int count(int mask) {
        return Integer.bitCount(mask & ALL);
    }
}
