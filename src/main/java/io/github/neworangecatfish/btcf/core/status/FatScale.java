package io.github.neworangecatfish.btcf.core.status;

/**
 * How much wider and deeper a fat player's body is drawn (BTW CE PlayerModel and PlayerArmorModel, read from the CE sources, own
 * numbers table). Level 0 is the normal body; levels 1 to 4 widen (x) and deepen (z) the torso, the height stays. Armor has its own,
 * smaller factors because the armor box is already bigger than the body. Level 4 and above use the level 4 row. Pure logic, no
 * Minecraft classes, so it is unit tested.
 */
public final class FatScale {
    private FatScale() {}

    /** Torso scale on the x (width) and z (depth) axes. */
    public record Scale(float x, float z) {}

    private static final Scale NONE = new Scale(1.0F, 1.0F);
    private static final Scale[] BODY = {
            new Scale(1.125F, 1.625F), new Scale(1.25F, 2.25F), new Scale(1.375F, 2.875F), new Scale(1.5F, 3.5F)};
    private static final Scale[] ARMOR = {
            new Scale(1.0625F, 1.4F), new Scale(1.125F, 1.8F), new Scale(1.1875F, 2.2F), new Scale(1.25F, 2.6F)};

    /** Torso of the player model. */
    public static Scale body(int fatLevel) {
        return pick(BODY, fatLevel);
    }

    /** Torso of the armor models worn over it. */
    public static Scale armor(int fatLevel) {
        return pick(ARMOR, fatLevel);
    }

    private static Scale pick(Scale[] table, int level) {
        if (level <= 0) {
            return NONE;
        }
        return table[Math.min(level, table.length) - 1];
    }
}
