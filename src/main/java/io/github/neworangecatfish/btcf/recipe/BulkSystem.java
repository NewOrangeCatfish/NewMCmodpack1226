package io.github.neworangecatfish.btcf.recipe;

/** The six BTW systems that share the bulk recipe engine ("all inputs together, first match wins"). */
public enum BulkSystem {
    CAULDRON("cauldron"),
    STOKED_CAULDRON("stoked_cauldron"),
    CRUCIBLE("crucible"),
    STOKED_CRUCIBLE("stoked_crucible"),
    MILL_STONE("mill_stone"),
    LOOM("loom");

    private final String path;

    BulkSystem(String path) {
        this.path = path;
    }

    /** Recipe type and serializer name under the mod namespace, for example "stoked_cauldron". */
    public String path() {
        return path;
    }
}
