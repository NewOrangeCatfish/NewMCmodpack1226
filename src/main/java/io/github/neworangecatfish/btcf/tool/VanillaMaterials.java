package io.github.neworangecatfish.btcf.tool;

/**
 * BTW CE 3.1.1 numbers for the vanilla tool and armor materials (data/items.json "tool_materials", "armor_materials",
 * "armor_base_durability_by_slot"; (read) from the tables inside BTW's patch). Pure data, no Minecraft classes, so
 * JUnit can compare it with the data file. The mixins in {@code btcf.mixin} apply it to {@code Tiers} and
 * {@code ArmorMaterials}. Netherite and turtle have no BTW row and stay vanilla.
 */
public final class VanillaMaterials {
    private VanillaMaterials() {}

    /** Tool tier numbers: uses, speed, attack damage bonus, enchantability. Harvest levels equal vanilla (0, 1, 2, 3, 0). */
    public record Tool(String name, int uses, float speed, float damageBonus, int enchantability) {}

    public static final Tool[] TOOLS = {
            new Tool("WOOD", 10, 1.01F, 0.0F, 0),
            new Tool("STONE", 50, 1.01F, 1.0F, 5),
            new Tool("IRON", 500, 6.0F, 2.0F, 14),
            new Tool("DIAMOND", 1561, 8.0F, 3.0F, 14), // BTW calls it EMERALD
            new Tool("GOLD", 32, 12.0F, 0.0F, 22),
    };

    /** Armor: durability factor and enchantability. Every slot has the same base durability 16 in BTW. */
    public record Armor(String name, int durabilityFactor, int enchantability) {}

    public static final int ARMOR_BASE_DURABILITY = 16;

    public static final Armor[] ARMOR = {
            new Armor("LEATHER", 10, 15), // BTW CLOTH
            new Armor("CHAIN", 20, 12),
            new Armor("IRON", 20, 10),
            new Armor("GOLD", 7, 25),
            new Armor("DIAMOND", 33, 10),
    };

    public static Tool tool(String name) {
        for (Tool t : TOOLS) if (t.name.equals(name)) return t;
        return null;
    }

    public static Armor armor(String name) {
        for (Armor a : ARMOR) if (a.name.equals(name)) return a;
        return null;
    }
}
