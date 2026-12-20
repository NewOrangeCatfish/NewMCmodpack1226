package io.github.neworangecatfish.btcf.core.nightmare;

import static org.junit.jupiter.api.Assertions.*;

import io.github.neworangecatfish.btcf.core.nightmare.ZombieVariantRules.Loadout;
import io.github.neworangecatfish.btcf.core.nightmare.ZombieVariantRules.Rolls;
import io.github.neworangecatfish.btcf.core.nightmare.ZombieVariantRules.Special;
import io.github.neworangecatfish.btcf.core.nightmare.ZombieVariantRules.Weapon;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Zombie variant odds and numbers (Nightmare Mode 1.1.6 EntityZombieMixin, read). */
class ZombieVariantRulesTest {
    /** A roll source where every nextInt is 0 (all chances hit) or never 0 (nothing hits). */
    private static Rolls always() {
        return new Rolls() {
            public int nextInt(int bound) { return 0; }
            public float nextFloat() { return 0.0f; }
        };
    }

    private static Rolls never() {
        return new Rolls() {
            public int nextInt(int bound) { return bound - 1; }
            public float nextFloat() { return 0.99f; }
        };
    }

    private static final boolean[] FREE = {true, true, true, true};

    @Test
    void oddsFollowTheSourceFormula() {
        assertEquals(50, ZombieVariantRules.odds(50, false, 1.0));
        assertEquals(25, ZombieVariantRules.odds(50, true, 1.0));
        assertEquals(16, ZombieVariantRules.odds(16, false, 1.0));
        assertEquals(8, ZombieVariantRules.odds(16, true, 1.0));
        assertEquals(2, ZombieVariantRules.odds(2, true, 4.0), "never below 2");
        assertEquals(12, ZombieVariantRules.odds(50, false, 4.0), "NITE shrinks the odds");
        assertEquals(32, ZombieVariantRules.crystalHeadOdds(false, false, 1.0));
        assertEquals(16, ZombieVariantRules.crystalHeadOdds(true, false, 1.0));
        assertEquals(8, ZombieVariantRules.crystalHeadOdds(false, true, 1.0));
        assertEquals(4, ZombieVariantRules.crystalHeadOdds(true, true, 1.0), "32 / 2 / 4 = 4");
        assertEquals(4, ZombieVariantRules.shadowOdds(1.0));
    }

    @Test
    void swapsNeedTheirStage() {
        assertEquals(Special.NONE, ZombieVariantRules.special(0, false, false, false, 1.0, always()), "stage 0: nothing");
        assertEquals(Special.SHADOW, ZombieVariantRules.special(1, false, false, false, 1.0, always()), "hardmode: shadow zombies");
        assertEquals(Special.CRYSTAL_HEAD, ZombieVariantRules.special(2, false, false, false, 1.0, always()), "Wither: crystalheads first");
        assertEquals(Special.CRYSTAL_HEAD, ZombieVariantRules.special(0, false, false, true, 1.0, always()), "Evolved Mobs lifts the stage");
        assertEquals(Special.NONE, ZombieVariantRules.special(3, false, false, false, 1.0, never()));
    }

    @Test
    void weaponsAndNumbersByStage() {
        assertEquals(3.0, ZombieVariantRules.boneClubDamage(0));
        assertEquals(4.0, ZombieVariantRules.boneClubDamage(1));
        assertEquals(6.0, ZombieVariantRules.boneClubDamage(2));
        assertEquals(7.0, ZombieVariantRules.boneClubDamage(3));
        assertEquals(2.0, ZombieVariantRules.woodSwordDamage(0));
        assertEquals(5.0, ZombieVariantRules.woodSwordDamage(3));
        assertEquals(12.0, ZombieVariantRules.heavySwordDamage(2));
        assertEquals(15.0, ZombieVariantRules.heavySwordDamage(3));
        assertEquals(4.0, ZombieVariantRules.ironSwordDamage(0, false, 1.0));
        assertEquals(9.0, ZombieVariantRules.ironSwordDamage(3, false, 1.0));
        assertEquals(11.0, ZombieVariantRules.ironSwordDamage(3, true, 1.0));
    }

    @Test
    void hardmodeZombieRollsAPiglin() {
        Loadout l = ZombieVariantRules.loadout(1, false, false, false, 1.0, 70, FREE, always());
        // always() hits every roll: the later weapon wins, the piglin comes last at stage 1
        assertEquals(Weapon.GOLD_AXE, l.weapon);
        assertTrue(l.goldHelmet);
        assertEquals(6.0, l.damage);
        assertEquals(0.34, l.speed, 1e-9);
        assertEquals(32.0, l.follow);
        assertEquals("piglin", l.kind());
    }

    @Test
    void postWitherZombieRollsATank() {
        Loadout l = ZombieVariantRules.loadout(2, false, false, false, 1.0, 70, FREE, always());
        assertEquals(Weapon.DIAMOND_SWORD, l.weapon);
        assertEquals(36.0, l.health);
        assertEquals(12.0, l.damage);
        assertEquals("tank", l.kind());
        assertEquals(15.0, ZombieVariantRules.loadout(3, false, false, false, 1.0, 70, FREE, always()).damage);
    }

    @Test
    void caveRaiderNeedsDepth() {
        Rolls onlyFirstCaveRoll = new Rolls() {
            int n = 0;
            public int nextInt(int bound) { return (n++ == 2) ? 0 : bound - 1; } // 3rd draw: cave raider
            public float nextFloat() { return 0.99f; }
        };
        Loadout deep = ZombieVariantRules.loadout(0, false, false, false, 1.0, 40, FREE, onlyFirstCaveRoll);
        assertEquals(Weapon.STONE_PICKAXE, deep.weapon);
        assertTrue(deep.leatherArmour);
        assertEquals(32.0, deep.follow);
        assertEquals("cave_raider", deep.kind());
        Rolls again = new Rolls() {
            int n = 0;
            public int nextInt(int bound) { return (n++ == 2) ? 0 : bound - 1; }
            public float nextFloat() { return 0.99f; }
        };
        assertEquals(Weapon.NONE, ZombieVariantRules.loadout(0, false, false, false, 1.0, 64, FREE, again).weapon, "no cave raider above Y 50");
    }

    @Test
    void bloodMoonAddsSteelSwordAndDiamondArmour() {
        Loadout l = ZombieVariantRules.loadout(3, true, false, false, 1.0, 70, FREE, always());
        assertEquals(Weapon.STEEL_SWORD, l.weapon);
        assertEquals(15.0, l.damage);
        assertTrue(l.anyDiamond(), "with every float roll at 0 all four pieces are diamond");
        for (boolean b : l.diamond) {
            assertTrue(b);
        }
        Loadout none = ZombieVariantRules.loadout(3, true, false, false, 1.0, 70, FREE, never());
        assertFalse(none.anyDiamond());
        assertEquals("plain", none.kind());
    }

    @Test
    void pumpkinOnlyWhenNothingElseAndHeadFree() {
        Rolls pumpkinOnly = new Rolls() {
            public int nextInt(int bound) { return bound == 24 ? 0 : bound - 1; }
            public float nextFloat() { return 0.99f; }
        };
        Loadout l = ZombieVariantRules.loadout(0, false, false, false, 1.0, 70, FREE, pumpkinOnly);
        assertTrue(l.pumpkin);
        assertEquals(0.26, l.speed, 1e-9);
        assertEquals("pumpkin", l.kind());
        assertFalse(ZombieVariantRules.loadout(0, false, false, false, 1.0, 70, new boolean[] {true, true, true, false}, pumpkinOnly).pumpkin);
    }

    @Test
    void eclipseHasItsOwnTable() {
        Loadout l = ZombieVariantRules.loadout(0, false, true, false, 1.0, 40, FREE, always());
        assertEquals(Weapon.GOLD_AXE, l.weapon, "eclipse piglins come at any stage");
        Loadout cave = ZombieVariantRules.loadout(0, false, true, false, 1.0, 40, FREE, new Rolls() {
            int n = 0;
            public int nextInt(int bound) { return (n++ == 2) ? 0 : bound - 1; } // 3rd draw is the pickaxe roll
            public float nextFloat() { return 0.99f; }
        });
        assertEquals(Weapon.STONE_PICKAXE, cave.weapon);
        assertEquals(24.0, cave.follow);
    }

    @Test
    void anyRollGivesAConsistentLoadout() {
        Random rnd = new Random(7);
        Rolls r = new Rolls() {
            public int nextInt(int bound) { return rnd.nextInt(bound); }
            public float nextFloat() { return rnd.nextFloat(); }
        };
        int variants = 0;
        for (int i = 0; i < 20000; i++) {
            Loadout l = ZombieVariantRules.loadout(2, true, false, false, 1.0, 40, FREE, r);
            assertNotNull(l.kind());
            if (!"plain".equals(l.kind())) {
                variants++;
            }
            if (l.leatherArmour) {
                assertFalse(l.anyDiamond());
            }
        }
        assertTrue(variants > 1000 && variants < 19000, "a share of the zombies carry a loadout, was " + variants);
    }
}
