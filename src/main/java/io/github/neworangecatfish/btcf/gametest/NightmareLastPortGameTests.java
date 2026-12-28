package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRecipeRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareRecipeSwap;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.villager.TradeData;
import io.github.neworangecatfish.btcf.villager.TradeManager;
import io.github.neworangecatfish.btcf.villager.TradeRules;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.player.PassengerSync;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The last Nightmare Mode changes to recipes, villager trades and gear. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class NightmareLastPortGameTests {
    private static final String[] BTW_PROFESSIONS = {"farmer", "librarian", "priest", "blacksmith", "butcher"};

    private static Set<String> ids(boolean nightmare) {
        return NightmareRecipeSwap.visibleRecipes(nightmare).stream().map(r -> r.getId().toString()).collect(Collectors.toSet());
    }

    /** Every recipe Nightmare hides exists (so no typo hides nothing), and the mode switches the sets over. */
    @GameTest(template = "empty", batch = "lastPortRecipes")
    public static void nightmareSwapsItsRecipes(GameTestHelper h) {
        Set<String> all = NightmareRecipeSwap.fullRecipes().stream().map(r -> r.getId().toString()).collect(Collectors.toSet());
        for (String hidden : NightmareRecipeRules.HIDDEN_IN_NIGHTMARE) {
            h.assertTrue(all.contains(hidden), "a hidden recipe that does not exist: " + hidden);
        }
        Set<String> on = ids(true);
        Set<String> off = ids(false);
        for (String name : new String[] {"nightmare_golden_apple", "nightmare_chest", "nightmare_tnt", "nightmare_book",
                "nightmare_carrot_seeds"}) {
            h.assertTrue(on.contains("btcf:" + name), "with Nightmare: " + name);
            h.assertTrue(!off.contains("btcf:" + name), "not without it: " + name);
        }
        h.assertTrue(off.contains("minecraft:golden_apple") && !on.contains("minecraft:golden_apple"), "the golden apple changes");
        h.succeed();
    }

    /** Every Nightmare trade can be offered, the taken ones leave the pool, and each level can still be left. */
    @GameTest(template = "empty", batch = "lastPortTrades")
    public static void nightmareChangesTheTrades(GameTestHelper h) {
        for (String name : BTW_PROFESSIONS) {
            TradeData.Profession p = TradeManager.INSTANCE.profession(name);
            h.assertTrue(!p.nightmareTrades.isEmpty(), name + " has Nightmare trades");
            for (TradeData.Trade t : p.nightmareTrades) {
                h.assertTrue(t.playable(), name + ": items of " + t.id() + " exist");
            }
            var pool = p.playablePool(true);
            for (int level = 1; level < TradeRules.MAX_LEVEL; level++) {
                int at = level;
                h.assertTrue(pool.stream().filter(e -> e.levelUp() && e.level() == at).count() == 1,
                        name + " has one level-up trade at level " + level + " with Nightmare");
                h.assertTrue(p.playablePool(false).stream().filter(e -> e.levelUp() && e.level() == at).count() == 1,
                        name + " has one level-up trade at level " + level + " without");
            }
        }
        TradeData.Profession farmer = TradeManager.INSTANCE.profession("farmer");
        h.assertTrue(farmer.playablePool(true).stream().noneMatch(e -> e.id().equals("sell_looting_scroll")), "looting scroll gone");
        h.assertTrue(farmer.playablePool(false).stream().anyMatch(e -> e.id().equals("sell_looting_scroll")), "still there without");

        TradeData.Profession librarian = TradeManager.INSTANCE.profession("librarian");
        var nightmare = librarian.playablePool(true);
        h.assertTrue(nightmare.stream().anyMatch(e -> e.id().equals("nm_convert_eye_of_ender") && e.level() == 5 && e.mandatory())
                && nightmare.stream().noneMatch(e -> e.id().equals("convert_eyes_of_ender")), "Eye of Ender now costs a corpse eye");
        h.assertTrue(librarian.playablePool(false).stream().anyMatch(e -> e.id().equals("convert_eyes_of_ender"))
                && librarian.playablePool(false).stream().noneMatch(e -> e.id().equals("nm_convert_eye_of_ender")), "ender pearl without Nightmare");
        TradeData.Trade eye = librarian.nightmareTrades.stream().filter(t -> t.id().equals("nm_convert_eye_of_ender")).findFirst().orElseThrow();
        h.assertTrue(eye.input().item().equals("btcf:corpse_eye") && eye.input2().item().equals("btcf:nm_blood_orb")
                && eye.output().item().equals("minecraft:ender_eye"), "corpse eye and Blood Orbs for an eye, got " + eye);

        TradeData.Trade wool = farmer.leaf("buy_brown_wool");
        TradeData.Trade changed = farmer.offered(wool, true);
        h.assertTrue(changed.input().min() == 1 && changed.input().max() == 2 && changed.output().min() == 2
                && changed.output().max() == 3, "brown wool: 1 to 2 for 2 to 3 emeralds, got " + changed);
        h.assertTrue(farmer.offered(wool, false) == wool, "unchanged without Nightmare");
        h.assertTrue(farmer.offered(farmer.leaf("buy_bone_meal"), false).input().item().equals("minecraft:bone_meal"),
                "the farmer buys bone meal, not ink");
        h.succeed();
    }

    /** Nightmare's plate armour lasts longer. */
    @GameTest(template = "empty", batch = "lastPortPlate")
    public static void plateLastsLongerInNightmare(GameTestHelper h) {
        ItemStack plate = new ItemStack(BtcfItems.get("plate_helmet"));
        try {
            NightmareState.forceEnabled(false);
            int plain = plate.getMaxDamage();
            NightmareState.forceEnabled(true);
            h.assertTrue(plate.getMaxDamage() == BtcfItems.NIGHTMARE_PLATE_DURABILITY && plain < plate.getMaxDamage(),
                    "729 in Nightmare, " + plain + " without");
        } finally {
            NightmareState.forceEnabled(null);
        }
        h.succeed();
    }

    /** The Underworld achievements unlock from their events, after their parents. */
    @GameTest(template = "empty", batch = "lastPortUnderworld")
    public static void underworldAchievementsUnlock(GameTestHelper h) {
        ServerPlayer p = PathPlayers.join(h, new BlockPos(1, 1, 1));
        try {
            String tab = "btcf_nightmare:automation/";
            BtcfAdvancementApi.fire(p, "nm_enter_underworld");
            h.assertTrue(!PathPlayers.done(p, tab + "enter_underworld"), "not before the portal core");
            PathPlayers.award(p, tab + "build_portal_core");
            BtcfAdvancementApi.fire(p, "nm_enter_underworld");
            h.assertTrue(PathPlayers.done(p, tab + "enter_underworld"), "going below unlocks it");
            BtcfAdvancementApi.fire(p, "nm_verdant_heart");
            h.assertTrue(PathPlayers.done(p, tab + "verdant_heart"), "the Verdant Heart unlocks too");
        } finally {
            PathPlayers.leave(p);
        }
        h.succeed();
    }

    /** A player is told when something starts or stops riding them (a squid on the head). */
    @GameTest(template = "empty", batch = "lastPortPassengers")
    public static void playerHearsAboutItsPassengers(GameTestHelper h) {
        ServerPlayer p = PathPlayers.join(h, new BlockPos(1, 1, 1));
        try {
            Pig pig = EntityType.PIG.create(h.getLevel());
            pig.moveTo(p.getX(), p.getY(), p.getZ());
            h.getLevel().addFreshEntity(pig);
            PassengerSync.changed(p);
            h.assertTrue(!PassengerSync.changed(p), "nothing to tell");
            h.assertTrue(pig.startRiding(p, true), "the pig gets on");
            h.assertTrue(PassengerSync.changed(p), "told once");
            h.assertTrue(!PassengerSync.changed(p), "and only once");
            pig.stopRiding();
            h.assertTrue(PassengerSync.changed(p), "told when it gets off");
            pig.discard();
        } finally {
            PathPlayers.leave(p);
        }
        h.succeed();
    }

    /** A respawned player has the old body's entity id; what was told to the old body must not count for the new one. */
    @GameTest(template = "empty", batch = "lastPortPassengersRespawn")
    public static void aRespawnedPlayerStartsWithNoPassengersToForget(GameTestHelper h) {
        ServerPlayer p = PathPlayers.join(h, new BlockPos(1, 1, 1));
        try {
            Pig pig = EntityType.PIG.create(h.getLevel());
            pig.moveTo(p.getX(), p.getY(), p.getZ());
            h.getLevel().addFreshEntity(pig);
            h.assertTrue(pig.startRiding(p, true), "the pig gets on");
            h.assertTrue(PassengerSync.changed(p), "the old body is told");
            ServerPlayer again = p.server.getPlayerList().respawn(p, false);
            h.assertTrue(again.getId() == p.getId(), "vanilla keeps the id over a respawn");
            h.assertTrue(!PassengerSync.changed(again), "the new body has nothing to hear about");
            pig.discard();
        } finally {
            PathPlayers.leave(p);
        }
        h.succeed();
    }
}
