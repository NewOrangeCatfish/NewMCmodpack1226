package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconEvents;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconKind;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconLocations;
import io.github.neworangecatfish.btcf.endgame.beacon.RespawnBeacons;
import io.github.neworangecatfish.btcf.endgame.enchant.InfernalEnchanterMenu;
import io.github.neworangecatfish.btcf.endgame.enchant.InfernalFits;
import io.github.neworangecatfish.btcf.endgame.logic.InfernalRules;
import io.github.neworangecatfish.btcf.endgame.soul.Possession;
import io.github.neworangecatfish.btcf.endgame.soul.UrnEntity;
import io.github.neworangecatfish.btcf.endgame.vessel.DragonXp;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.living.LootingLevelEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** What a line by line reading of BTW CE's endgame (beacons, enchanter, vessel, urns, steel) turned up. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class EndgameLineGameTests {
    @GameTest(template = "arena", batch = "endline_luck")
    public static void beaconLuckDoesNotAddToEnchantments(GameTestHelper h) {
        Player p = h.makeMockPlayer();
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 2, 2));
        p.addEffect(new MobEffectInstance(EndgameRegistry.LOOTING.get(), 200, 1));
        LootingLevelEvent high = new LootingLevelEvent(cow, h.getLevel().damageSources().playerAttack(p), 3);
        BeaconEvents.looting(high);
        h.assertTrue(high.getLootingLevel() == 3, "looting III and a level 2 potion stay 3, got " + high.getLootingLevel());
        LootingLevelEvent low = new LootingLevelEvent(cow, h.getLevel().damageSources().playerAttack(p), 1);
        BeaconEvents.looting(low);
        h.assertTrue(low.getLootingLevel() == 2, "the potion's 2 beats looting I, got " + low.getLootingLevel());
        cow.discard();
        h.succeed();
    }

    @GameTest(template = "arena", batch = "endline_books")
    public static void aShelfCountsOnlyWithAirBesideIt(GameTestHelper h) {
        BlockPos shelf = new BlockPos(3, 2, 3);
        h.setBlock(shelf, Blocks.BOOKSHELF);
        h.assertTrue(InfernalEnchanterMenu.isOpenBookshelf(h.getLevel(), h.absolutePos(shelf)), "an open shelf counts");
        for (BlockPos side : new BlockPos[]{shelf.north(), shelf.south(), shelf.east(), shelf.west()}) h.setBlock(side, Blocks.STONE);
        h.assertTrue(!InfernalEnchanterMenu.isOpenBookshelf(h.getLevel(), h.absolutePos(shelf)), "a walled in shelf does not");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "endline_enchant")
    public static void infernalEnchantsFollowBtw(GameTestHelper h) {
        h.assertTrue(!InfernalFits.conflicts(Enchantments.SHARPNESS, Enchantments.SMITE, true), "sharpness and smite stack");
        h.assertTrue(!InfernalFits.conflicts(Enchantments.ALL_DAMAGE_PROTECTION, Enchantments.FIRE_PROTECTION, false),
                "protections stack in BTW");
        h.assertTrue(InfernalFits.conflicts(Enchantments.ALL_DAMAGE_PROTECTION, Enchantments.FIRE_PROTECTION, true),
                "Nightmare Mode keeps one protection");
        h.assertTrue(!InfernalFits.conflicts(Enchantments.FALL_PROTECTION, Enchantments.FIRE_PROTECTION, true), "feather falling is free");
        h.assertTrue(InfernalFits.conflicts(Enchantments.SILK_TOUCH, Enchantments.BLOCK_FORTUNE, false), "silk touch or fortune");
        ItemStack battleaxe = new ItemStack(BtcfItems.get("battleaxe"));
        ItemStack chisel = new ItemStack(BtcfItems.get("iron_chisel"));
        h.assertTrue(InfernalFits.applies(Enchantments.SHARPNESS, battleaxe), "a battle axe takes sharpness");
        h.assertTrue(!InfernalFits.applies(Enchantments.SHARPNESS, new ItemStack(Items.IRON_AXE)), "a plain axe does not");
        h.assertTrue(InfernalFits.applies(Enchantments.BLOCK_EFFICIENCY, new ItemStack(Items.IRON_AXE)), "a plain axe takes efficiency");
        h.assertTrue(InfernalFits.applies(Enchantments.BLOCK_EFFICIENCY, chisel), "a chisel takes efficiency");
        h.assertTrue(InfernalFits.applies(Enchantments.SILK_TOUCH, new ItemStack(Items.SHEARS)), "shears take silk touch");
        h.assertTrue(InfernalRules.bloodLevelsTaken(30) == 12 && InfernalRules.bloodLevelsTaken(8) == 4
                && InfernalRules.bloodLevelsTaken(1) == 1, "blood gear takes four tenths, rounded up");
        h.assertTrue(((ArmorItem) BtcfItems.get("plate_helmet")).getEnchantmentValue() == 0, "plate takes nothing at a table");
        h.assertTrue(EnchantmentHelper.getEnchantmentCost(RandomSource.create(1), 2, 15, new ItemStack(BtcfItems.get("plate_breastplate"))) == 0,
                "the enchanting table offers plate nothing");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "endline_compass")
    public static void compassIsDrawnByBeacons(GameTestHelper h) {
        BeaconLocations loc = BeaconLocations.get(h.getLevel());
        BlockPos b = new BlockPos(3_000_000, 70, 3_000_000);
        loc.set(b, BeaconKind.MAGNETIC_POLE, 1); // iron, level 1: field level 2, range 20
        try {
            BlockPos farSpawn = b.offset(500, 0, 0);
            h.assertTrue(b.equals(loc.compassPull(b.getX() + 10, b.getZ(), false, farSpawn)), "in range it pulls");
            // another test's top level beacon reaches everywhere and may answer instead: only ours must not
            h.assertTrue(!b.equals(loc.compassPull(b.getX() + 25, b.getZ(), false, farSpawn)), "out of range it does not, outside the overworld");
            h.assertTrue(b.equals(loc.compassPull(b.getX() + 25, b.getZ(), true, farSpawn)), "in the overworld it has no range limit");
            h.assertTrue(loc.compassPull(b.getX() + 200, b.getZ(), true, b.offset(210, 0, 0)) == null, "the near world spawn pulls harder");
        } finally {
            loc.remove(b);
        }
        h.succeed();
    }

    @GameTest(template = "arena", batch = "endline_urn")
    public static void aThrownUrnIsFelt(GameTestHelper h) {
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 2, 3));
        float health = cow.getHealth();
        UrnEntity urn = new UrnEntity(h.getLevel(), cow.getX(), cow.getY() + 1, cow.getZ());
        urn.onHit(new EntityHitResult(cow));
        h.assertTrue(cow.getHealth() == health, "no damage");
        h.assertTrue(cow.getLastDamageSource() != null, "but the hit is felt");
        h.assertTrue(Possession.isPossessed(cow), "and possesses");
        cow.discard();
        h.succeed();
    }

    @GameTest(template = "arena", batch = "endline_young")
    public static void aYoungPossessedAnimalWaitsToGrow(GameTestHelper h) {
        Cow calf = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 2, 2));
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 2, 4));
        calf.setBaby(true);
        for (Cow c : new Cow[]{calf, cow}) {
            Possession.initiate(c, Possession.SRC_URN);
            c.getPersistentData().putInt(Possession.TIMER_TAG, 2);
        }
        h.runAfterDelay(10, () -> {
            h.assertTrue(Possession.level(cow) == 2, "the grown one is taken over, level " + Possession.level(cow));
            h.assertTrue(Possession.level(calf) == 1, "the calf waits, level " + Possession.level(calf));
            calf.discard();
            cow.discard();
            h.succeed();
        });
    }

    @GameTest(template = "arena", batch = "endline_spawnspot")
    public static void beaconRespawnStandsOnThePyramidStep(GameTestHelper h) {
        BlockPos beacon = new BlockPos(3, 3, 3);
        for (int x = 1; x <= 5; x++) for (int z = 1; z <= 5; z++) h.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
        h.setBlock(beacon, Blocks.STONE);
        BlockPos at = h.absolutePos(beacon);
        RandomSource rnd = RandomSource.create(7);
        for (int i = 0; i < 50; i++) {
            BlockPos p = RespawnBeacons.findSpot(h.getLevel(), at, 1, rnd);
            h.assertTrue(p != null && p.getY() == at.getY() && Math.abs(p.getX() - at.getX()) <= 1 && Math.abs(p.getZ() - at.getZ()) <= 1,
                    "next to the beacon on the first step, got " + p + " for " + at);
        }
        // the step covered: BTW tries no other height, the beacon is obstructed
        for (int x = 2; x <= 4; x++) for (int z = 2; z <= 4; z++) h.setBlock(new BlockPos(x, 4, z), Blocks.STONE);
        h.assertTrue(RespawnBeacons.findSpot(h.getLevel(), at, 1, rnd) == null, "no head room, no spot");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "endline_orbs")
    public static void dragonExperienceDoesNotMergeWithOther(GameTestHelper h) {
        ExperienceOrb plain = orb(h, new BlockPos(3, 2, 3));
        ExperienceOrb dragon = orb(h, new BlockPos(3, 2, 3));
        DragonXp.mark(dragon);
        h.runAfterDelay(45, () -> {
            h.assertTrue(plain.isAlive() && dragon.isAlive(), "both orbs are still there");
            plain.discard();
            dragon.discard();
            h.succeed();
        });
    }

    private static ExperienceOrb orb(GameTestHelper h, BlockPos at) {
        BlockPos p = h.absolutePos(at);
        ExperienceOrb orb = new ExperienceOrb(h.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 7);
        orb.setDeltaMovement(0, 0, 0);
        h.getLevel().addFreshEntity(orb);
        return orb;
    }
}
