package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.AdvancementHooks;
import io.github.neworangecatfish.btcf.ladderhint.LadderHints;
import io.github.neworangecatfish.btcf.ladderhint.LadderLook;
import net.minecraft.world.level.block.state.BlockState;
import io.github.neworangecatfish.btcf.tinkers.TinkersChecks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** The ladder's ores, Tinkers pickaxes and advancements together (REAL_MODS=tinkers; without Tinkers every test passes). */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class RealLadderHintGameTests {
    private static final String BATCH = "realladderhint";

    /** Pickaxe head per rung 1 to 11; rung 12 is BTW's soulforged pickaxe. */
    private static final String[] HEADS = {"tconstruct:flint", "tconstruct:copper", "tconstruct:bronze", "tconstruct:iron",
            "btcf:deep_iron", "tconstruct:steel", "tconstruct:cobalt", "btcf:mithril", "tconstruct:manyullyn", "btcf:netherite",
            "btcf:adamantium"};

    private static boolean skip(GameTestHelper h) {
        if (ModList.get().isLoaded("tconstruct")) {
            return false;
        }
        h.succeed();
        return true;
    }

    private static ItemStack pickaxe(int rung) {
        return TinkersChecks.tool("tconstruct:pickaxe", HEADS[rung - 1]);
    }

    /** Each ore names the pickaxe the ladder says, the one below leaves it in place in a real dig, the named one does not. */
    @GameTest(template = "empty", batch = BATCH)
    public static void oresNameTheirPickaxeAndStay(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        Object[][] ores = {
                {"btcf:tin_ore", 2}, {"minecraft:iron_ore", 3}, {"btcf:deep_iron_ore", 4}, {"btcf:manganese_ore", 5},
                {"tconstruct:cobalt_ore", 6}, {"btcf:mithril_ore", 7}, {"btcf:ardite_ore", 8}, {"minecraft:ancient_debris", 9},
                {"btcf:adamantium_ore", 10}};
        ServerPlayer p = EndgameGameTests.newPlayer(h);
        BlockPos pos = new BlockPos(1, 2, 1);
        List<String> bad = new ArrayList<>();
        for (Object[] row : ores) {
            Block ore = ForgeRegistries.BLOCKS.getValue(new ResourceLocation((String) row[0]));
            int want = (Integer) row[1];
            int got = LadderHints.rungFor(ore.defaultBlockState(), LadderHints.LADDER_GATED);
            if (got != want) {
                bad.add(row[0] + ": names rung " + got + ", the ladder says " + want);
                continue;
            }
            h.setBlock(pos, ore);
            p.setItemInHand(InteractionHand.MAIN_HAND, pickaxe(want - 1));
            p.gameMode.destroyBlock(h.absolutePos(pos));
            if (!h.getBlockState(pos).is(ore)) {
                bad.add(row[0] + ": rung " + (want - 1) + " took it");
                h.setBlock(pos, ore);
            }
            p.setItemInHand(InteractionHand.MAIN_HAND, pickaxe(want));
            p.gameMode.destroyBlock(h.absolutePos(pos));
            if (h.getBlockState(pos).is(ore)) {
                bad.add(row[0] + ": rung " + want + " did not mine it");
            }
        }
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }

    /** The look-at box draws the needed head and names the ladder's level; every head it draws is a real Tinkers part. */
    @GameTest(template = "empty", batch = BATCH)
    public static void lookAtBoxShowsTheLevel(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        Object[][] rows = {{"minecraft:stone", "PICKAXE", 1}, {"minecraft:iron_ore", "PICKAXE", 3},
                {"minecraft:deepslate", "PICKAXE", 3}, {"btcf:deep_strata_stone", "PICKAXE", 5},
                {"btcf:adamantium_ore", "PICKAXE", 10}, {"btcf:nm_undercobble", "PICKAXE", 12},
                {"minecraft:grass_block", "SHOVEL", 0}, {"minecraft:oak_log", "AXE", 0}, {"minecraft:glass", "NONE", 0}};
        List<String> bad = new ArrayList<>();
        for (Object[] row : rows) {
            BlockState state = ForgeRegistries.BLOCKS.getValue(new ResourceLocation((String) row[0])).defaultBlockState();
            LadderLook look = LadderLook.of(state, true);
            if (look == null || !look.tool().name().equals(row[1]) || look.rung() != (Integer) row[2]) {
                bad.add(row[0] + ": " + look);
            } else if (look.tool() == LadderLook.Tool.PICKAXE && (!ForgeRegistries.ITEMS.containsKey(new ResourceLocation(look.icon()))
                    || !look.material().isEmpty() && TinkersChecks.tool("tconstruct:pickaxe", look.material()).isEmpty())) {
                bad.add(row[0] + ": no " + look.icon() + " of " + look.material());
            }
        }
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }

    /** The locked rock names its pickaxe but a weaker one still breaks it: nobody is shut in a hole. */
    @GameTest(template = "empty", batch = BATCH)
    public static void weakPickaxeStillBreaksRock(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        Object[][] rocks = {{"minecraft:deepslate", 3}, {"btcf:deep_strata_stone", 5}, {"minecraft:obsidian", 6},
                {"btcf:nm_undercobble", 12}};
        ServerPlayer p = EndgameGameTests.newPlayer(h);
        BlockPos pos = new BlockPos(1, 2, 1);
        List<String> bad = new ArrayList<>();
        for (Object[] row : rocks) {
            Block rock = ForgeRegistries.BLOCKS.getValue(new ResourceLocation((String) row[0]));
            int want = (Integer) row[1];
            int got = LadderHints.rungFor(rock.defaultBlockState(), LadderHints.LADDER_GATED);
            if (got != want) {
                bad.add(row[0] + ": names rung " + got + ", the ladder says " + want);
                continue;
            }
            h.setBlock(pos, rock);
            p.setItemInHand(InteractionHand.MAIN_HAND, pickaxe(2));
            p.gameMode.destroyBlock(h.absolutePos(pos));
            if (h.getBlockState(pos).is(rock)) {
                bad.add(row[0] + ": a copper pickaxe could not break it");
            }
        }
        h.assertTrue(bad.isEmpty(), String.join("; ", bad));
        h.succeed();
    }

    /** Each pickaxe earns its advancement, even with an older pickaxe in an earlier slot. */
    @GameTest(template = "empty", batch = BATCH)
    public static void everyPickaxeHasItsAdvancement(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        String[] ids = {"btcf:getting_started/craft_stone_pickaxe", "btcf_ladder:getting_started/copper_pickaxe",
                "btcf_ladder:getting_started/bronze_pickaxe", "btcf:iron_age/craft_iron_pickaxe",
                "btcf_ladder:iron_age/deep_iron_pickaxe", "btcf:iron_age/craft_diamond_pickaxe",
                "btcf_ladder:iron_age/cobalt_pickaxe", "btcf_ladder:iron_age/mithril_pickaxe",
                "btcf_ladder:iron_age/manyullyn_pickaxe", "btcf_ladder:iron_age/netherite_pickaxe",
                "btcf_ladder:iron_age/adamantium_pickaxe", "btcf_ladder:end_game/soulforged_pickaxe"};
        MinecraftServer server = h.getLevel().getServer();
        ServerPlayer p = EndgameGameTests.newPlayer(h);
        // what BTW asks for beside the pickaxes
        award(server, p, "btcf:getting_started/make_work_stump");
        award(server, p, "btcf:iron_age/iron_age");
        p.getInventory().setItem(0, pickaxe(1));
        AdvancementHooks.scanInventory(p);
        h.assertTrue(done(server, p, ids[0]), ids[0] + " not earned with a flint pickaxe");
        h.assertTrue(!done(server, p, ids[1]), "a flint pickaxe earned the copper advancement");
        for (int rung = 2; rung <= 12; rung++) {
            String id = ids[rung - 1];
            h.assertTrue(!done(server, p, id), id + " was earned early");
            p.getInventory().setItem(1, rung < 12 ? pickaxe(rung)
                    : new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("btcf", "steel_pickaxe"))));
            AdvancementHooks.scanInventory(p);
            h.assertTrue(done(server, p, id), id + " not earned");
        }
        h.succeed();
    }

    private static boolean done(MinecraftServer server, ServerPlayer p, String id) {
        Advancement a = server.getAdvancements().getAdvancement(new ResourceLocation(id));
        return a != null && p.getAdvancements().getOrStartProgress(a).isDone();
    }

    private static void award(MinecraftServer server, ServerPlayer p, String id) {
        Advancement a = server.getAdvancements().getAdvancement(new ResourceLocation(id));
        p.getAdvancements().award(a, "unlock");
    }
}
