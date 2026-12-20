package io.github.neworangecatfish.btcf.core.nightmare;

/**
 * Nightmare Mode zombie variants (loadouts of a new plain zombie): bone club, wooden sword, cave raider, piglin, tank, steel sword,
 * diamond armour, pumpkin head, and the two swaps crystalhead and shadow zombie. Numbers and odds follow Nightmare Mode 1.1.6
 * by elmi2305 (MIT, {@code EntityZombieMixin}); new code. All numbers are for hostile difficulty, as everywhere in the port.
 * Pure: random draws come in through {@link Rolls}, so JUnit can replay them.
 */
public final class ZombieVariantRules {
    private ZombieVariantRules() {}

    /** Random draws a roll needs ({@code nextInt(n)} is 0 to n - 1). */
    public interface Rolls {
        int nextInt(int bound);

        float nextFloat();
    }

    public enum Weapon { NONE, BONE_CLUB, WOOD_SWORD, STONE_PICKAXE, STONE_SWORD, GOLD_AXE, DIAMOND_SWORD, STEEL_SWORD }

    public enum Special { NONE, CRYSTAL_HEAD, SHADOW }

    /** Cave raiders spawn at or below this Y (45 in an eclipse). */
    public static final double CAVE_RAIDER_MAX_Y = 50.0;
    public static final double ECLIPSE_CAVE_MAX_Y = 45.0;
    public static final double CAVE_RAIDER_FOLLOW = 32.0;
    public static final double ECLIPSE_PICKAXE_FOLLOW = 24.0;
    public static final double PIGLIN_DAMAGE = 6.0;
    public static final double PIGLIN_SPEED = 0.34;
    public static final double PIGLIN_FOLLOW = 32.0;
    public static final double TANK_HEALTH = 36.0;
    public static final double PUMPKIN_SPEED = 0.26;
    public static final double PUMPKIN_ARMOR = 2.0;
    public static final double CRYSTAL_HEAD_SPEED = 0.35;
    /** The crystalhead looks for a player this far away. */
    public static final double CRYSTAL_HEAD_TARGET_RANGE = 100.0;

    /** What a rolled zombie gets. NaN means "leave the stat alone". Armour order is boots, legs, chest, helmet (source slots 1 to 4). */
    public static final class Loadout {
        public Weapon weapon = Weapon.NONE;
        public boolean leatherArmour;
        public boolean goldHelmet;
        public boolean pumpkin;
        public final boolean[] diamond = new boolean[4];
        public double damage = Double.NaN;
        public double health = Double.NaN;
        public double speed = Double.NaN;
        public double follow = Double.NaN;
        public double armor = Double.NaN;
        /** Set by bone club, wooden sword, cave raider, piglin, tank and steel sword (they stop the pumpkin roll). */
        public boolean variantSelected;

        public boolean anyDiamond() {
            for (boolean b : diamond) {
                if (b) {
                    return true;
                }
            }
            return false;
        }

        /** The most notable trait, for the name tag the port keeps on the zombie and for the tests. */
        public String kind() {
            if (weapon == Weapon.DIAMOND_SWORD && health == TANK_HEALTH) {
                return "tank";
            } else if (weapon == Weapon.GOLD_AXE) {
                return "piglin";
            } else if (weapon == Weapon.STONE_PICKAXE || weapon == Weapon.STONE_SWORD) {
                return leatherArmour ? "cave_raider" : weapon == Weapon.STONE_PICKAXE ? "cave_raider_eclipse" : "stone_sword";
            } else if (weapon == Weapon.STEEL_SWORD) {
                return "steel_sword";
            } else if (weapon == Weapon.BONE_CLUB) {
                return "bone_club";
            } else if (weapon == Weapon.WOOD_SWORD) {
                return "wood_sword";
            } else if (pumpkin) {
                return "pumpkin";
            } else if (anyDiamond()) {
                return "diamond_armour";
            }
            return "plain";
        }
    }

    /** One chance in {@code max(floor(base x blood moon factor / nite), 2)}; the blood moon factor is 0.5 and NITE only shrinks the number. */
    public static int odds(int base, boolean bloodMoon, double nite) {
        return Math.max((int) Math.floor(base * (bloodMoon ? 0.5 : 1.0) * (1.0 / nite)), 2);
    }

    /** Odds of a crystalhead: 32, halved on a Blood Moon, quartered in an eclipse (integer steps), over NITE, at least 4. */
    public static int crystalHeadOdds(boolean bloodMoon, boolean eclipse, double nite) {
        int chance = 32;
        if (bloodMoon) {
            chance /= 2;
        }
        if (eclipse) {
            chance /= 4;
        }
        return (int) Math.max(chance * (1.0 / nite), 4);
    }

    /** Odds of a shadow zombie swap once the Nether is reached: 1 in 4 (NITE makes it likelier, never below 1 in 2). */
    public static int shadowOdds(double nite) {
        return (int) Math.max(4 * (1.0 / nite), 2);
    }

    /**
     * The swap a brand new zombie may get: a crystalhead from the Wither on, else a Shadow Zombie from hardmode on
     * (Evolved Mobs lifts the stage conditions).
     */
    public static Special special(int p, boolean bloodMoon, boolean eclipse, boolean evolved, double nite, Rolls r) {
        if ((p >= 2 || evolved) && r.nextInt(crystalHeadOdds(bloodMoon, eclipse, nite)) == 0) {
            return Special.CRYSTAL_HEAD;
        }
        if ((p >= 1 || evolved) && r.nextInt(shadowOdds(nite)) == 0) {
            return Special.SHADOW;
        }
        return Special.NONE;
    }

    public static double boneClubDamage(int p) {
        return Math.floor(3.0 + p * 1.5);
    }

    public static double woodSwordDamage(int p) {
        return 2.0 + p;
    }

    /** Diamond sword (tank) and steel sword damage: 12 at stage 2, 3 more per stage. */
    public static double heavySwordDamage(int p) {
        return Math.floor(12.0 + (p - 2) * 3);
    }

    /** Damage of a zombie holding an iron sword: 4 plus 1.75 per stage (2.5 on a Blood Moon), floored, times NITE. */
    public static double ironSwordDamage(int p, boolean bloodMoon, double nite) {
        return Math.floor(4.0 + p * (bloodMoon ? 2.5 : 1.75)) * nite;
    }

    /**
     * Rolls the loadout of a plain zombie ({@code y} is its height; {@code headFree} and {@code slotFree} say which armour slots
     * are still empty, boots, legs, chest, helmet).
     */
    public static Loadout loadout(int p, boolean bloodMoon, boolean eclipse, boolean evolved, double nite, double y,
                                  boolean[] slotFree, Rolls r) {
        Loadout l = new Loadout();
        if (!eclipse) {
            if (r.nextInt(odds(50, bloodMoon, nite)) == 0) {
                l.weapon = Weapon.BONE_CLUB;
                l.damage = boneClubDamage(p);
                l.variantSelected = true;
            } else if (r.nextInt(odds(18, bloodMoon, nite)) == 0) {
                l.weapon = Weapon.WOOD_SWORD;
                l.damage = woodSwordDamage(p);
                l.variantSelected = true;
            }
            if (r.nextInt(odds(16, bloodMoon, nite)) == 0 && y <= CAVE_RAIDER_MAX_Y) {
                l.weapon = Weapon.STONE_PICKAXE;
                l.leatherArmour = true;
                l.follow = CAVE_RAIDER_FOLLOW;
                l.variantSelected = true;
            }
            if (p == 1 || evolved) {
                if (r.nextInt(odds(18, bloodMoon, nite)) == 0) {
                    piglin(l, nite);
                }
            } else if (r.nextInt(odds(22, bloodMoon, nite)) == 0 && p > 1) {
                l.weapon = Weapon.DIAMOND_SWORD;
                l.health = TANK_HEALTH;
                l.damage = heavySwordDamage(p);
                l.variantSelected = true;
            }
            if (bloodMoon || evolved) {
                if (r.nextInt((int) Math.max(50 * (1.0 / nite), 2)) == 0) {
                    l.weapon = Weapon.STEEL_SWORD;
                    l.damage = heavySwordDamage(p);
                    l.variantSelected = true;
                }
                float streak = 0.0f;
                for (int i = 0; i < 4; i++) {
                    if (slotFree[i] && !(l.leatherArmour) && r.nextFloat() < 0.07f + streak) {
                        streak += 0.01f;
                        streak += (float) (nite - 1);
                        l.diamond[i] = true;
                    }
                }
            }
            if (!l.variantSelected && slotFree[3] && r.nextInt(24) == 0) {
                l.pumpkin = true;
                l.speed = PUMPKIN_SPEED;
                l.armor = PUMPKIN_ARMOR;
            }
        } else {
            if (r.nextInt((int) Math.max(8 * (1.0 / nite), 2)) == 0) {
                l.weapon = Weapon.BONE_CLUB;
                l.damage = boneClubDamage(p);
            } else if (r.nextInt((int) Math.max(8 * (1.0 / nite), 2)) == 0) {
                l.weapon = Weapon.WOOD_SWORD;
                l.damage = woodSwordDamage(p);
            }
            if (r.nextInt((int) Math.max(8 * (1.0 / nite), 2)) == 0) {
                if (y <= ECLIPSE_CAVE_MAX_Y) {
                    l.weapon = Weapon.STONE_PICKAXE;
                    l.follow = ECLIPSE_PICKAXE_FOLLOW;
                } else {
                    l.weapon = Weapon.STONE_SWORD;
                }
            }
            if (r.nextInt((int) Math.max(10 * (1.0 / nite), 2)) == 0) {
                piglin(l, 1.0);
                l.speed = PIGLIN_SPEED;
            }
        }
        return l;
    }

    private static void piglin(Loadout l, double nite) {
        l.weapon = Weapon.GOLD_AXE;
        l.goldHelmet = true;
        l.damage = PIGLIN_DAMAGE;
        l.speed = PIGLIN_SPEED * ((nite - 1) / 20 + 1);
        l.follow = PIGLIN_FOLLOW;
        l.variantSelected = true;
    }
}
