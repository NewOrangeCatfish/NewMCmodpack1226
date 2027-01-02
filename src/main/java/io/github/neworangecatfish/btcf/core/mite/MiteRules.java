package io.github.neworangecatfish.btcf.core.mite;

/**
 * Pure rules of the mobs added after MITE ("Minecraft Is Too Easy" by Avernite). Only the ideas are MITE's: it has no licence,
 * so nothing of it is copied or read from its jar, and every number here and in the mob classes is our own guess (inferred).
 */
public final class MiteRules {
    private MiteRules() {}

    /** What kind of damage reaches a mob that mundane weapons cannot hurt. */
    public enum Hit {
        /** A blow or a shot with an enchanted or otherwise special weapon. */
        SPECIAL_WEAPON,
        /** A blow or a shot with an ordinary weapon or a bare hand. */
        MUNDANE_WEAPON,
        /** Fire and burning. */
        FIRE,
        LAVA,
        /** Potions and other magic. */
        MAGIC,
        /** Water and rain. */
        WATER,
        /** Commands and the void: always reach. */
        VOID,
        /** Everything else: falls, explosions, cactus and the like. */
        OTHER
    }

    /** Which hits a mob with an immunity takes. */
    public enum Ward {
        /** Wight and Shadow: only mundane weapons are useless. */
        UNDEAD_SPIRIT,
        /** Fire Elemental: special weapons, water and magic only. */
        FIRE_ELEMENTAL,
        /** Ooze: immune to fire but not to lava; only special weapons besides. */
        OOZE,
        /** Pudding: only fire, lava and special weapons. */
        PUDDING;

        public boolean takes(Hit hit) {
            if (hit == Hit.VOID || hit == Hit.SPECIAL_WEAPON) {
                return true;
            }
            return switch (this) {
                case UNDEAD_SPIRIT -> hit != Hit.MUNDANE_WEAPON;
                case FIRE_ELEMENTAL -> hit == Hit.WATER || hit == Hit.MAGIC;
                case OOZE -> hit == Hit.LAVA;
                case PUDDING -> hit == Hit.LAVA || hit == Hit.FIRE;
            };
        }
    }

    /**
     * Durability damage after acid wears a piece of gear: never past the last point, so acid never destroys an item
     * (the owner's default while the question is open).
     */
    public static int worn(int damage, int maxDamage, int wear) {
        if (maxDamage <= 1 || damage >= maxDamage - 1) {
            return damage;
        }
        return Math.min(damage + wear, maxDamage - 1);
    }

    /** Durability one touch of an acid cube takes from a piece of armour. */
    public static final int ACID_TOUCH_WEAR = 4;
    /** Durability a blow against an ooze or pudding takes from the weapon. */
    public static final int ACID_BLOW_WEAR = 2;

    /** Most skeletons one Bone Lord ever calls, so it cannot be used as a bone farm. */
    public static final int BONE_LORD_SUMMONS = 8;
}
