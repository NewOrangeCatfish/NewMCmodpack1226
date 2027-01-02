package io.github.neworangecatfish.btcf.core.mite;

/** What an Earth Elemental is made of: the vanilla block it looks like and is mined like. */
public enum EarthKind {
    STONE("stone"),
    DEEPSLATE("deepslate"),
    NETHERRACK("netherrack"),
    CLAY("clay"),
    OBSIDIAN("obsidian");

    private final String block;

    EarthKind(String block) {
        this.block = block;
    }

    /** Path of the vanilla block. */
    public String block() {
        return block;
    }

    /** The kind that rises from ground of the vanilla block {@code path}; plain stone otherwise. */
    public static EarthKind of(String path) {
        for (EarthKind kind : values()) {
            if (kind.block.equals(path)) {
                return kind;
            }
        }
        return STONE;
    }

    public static EarthKind byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : STONE;
    }
}
