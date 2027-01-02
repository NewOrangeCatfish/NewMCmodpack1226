package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonObject;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.automation.OreConversion;
import io.github.neworangecatfish.btcf.item.ToolKinds;
import io.github.neworangecatfish.btcf.mite.Unliving;
import io.github.neworangecatfish.btcf.tinkers.TinkersChecks;
import java.util.List;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Tinkers tools are the only tool line in the modpack, so what BTW asks of a tool has to hold for them (runs with
 * REAL_MODS=tinkers; without Tinkers every test passes at once).
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class RealTinkersGameTests {
    private static final String BATCH = "realtinkers";

    private static boolean skip(GameTestHelper h) {
        if (ModList.get().isLoaded("tconstruct")) {
            return false;
        }
        h.succeed();
        return true;
    }

    /** Ore conversion, the netherrack rule, snow, obsidian creepers and the companion all ask "is this a pickaxe, how good". */
    @GameTest(template = "empty", batch = BATCH)
    public static void btwRulesSeeTinkersTools(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        ItemStack flint = TinkersChecks.tool("tconstruct:pickaxe", "tconstruct:flint");
        ItemStack iron = TinkersChecks.tool("tconstruct:pickaxe", "tconstruct:iron");
        ItemStack shovel = TinkersChecks.tool("btcf:shovel", "tconstruct:flint");
        ItemStack sword = TinkersChecks.tool("tconstruct:sword", "tconstruct:flint");
        h.assertTrue(ToolKinds.isPickaxe(flint) && ToolKinds.isPickaxe(iron), "Tinkers pickaxes are pickaxes");
        h.assertTrue(!ToolKinds.isPickaxe(shovel) && ToolKinds.isShovel(shovel), "the Tinkers shovel is a shovel");
        h.assertTrue(ToolKinds.isSword(sword) && !ToolKinds.isPickaxe(sword), "the Tinkers sword is a sword");
        h.assertTrue(ToolKinds.level(iron) == 2, "iron pickaxe level " + ToolKinds.level(iron) + ", " + iron.getTag());
        h.assertTrue(ToolKinds.level(flint) < 2, "flint pickaxe level " + ToolKinds.level(flint));
        h.assertTrue(OreConversion.toolLevel(iron) == 2, "ore conversion sees the iron pickaxe: " + OreConversion.toolLevel(iron));
        h.assertTrue(OreConversion.toolLevel(shovel) == -1, "but not the shovel");
        h.succeed();
    }

    /** With Tinkers no vanilla tool can be crafted, so every achievement that asks for one must take the Tinkers tool. */
    @GameTest(template = "empty", batch = BATCH)
    public static void toolAchievementsTakeTinkersTools(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        String[][] expect = {
                {"btcf:getting_started/craft_stone_pickaxe", "tconstruct:pickaxe", "tconstruct:flint"},
                {"btcf:getting_started/craft_stone_axe", "tconstruct:hand_axe", "tconstruct:flint"},
                {"btcf:getting_started/craft_stone_shovel", "btcf:shovel", "tconstruct:flint"},
                {"btcf:getting_started/craft_stone_hoe", "tconstruct:kama", "tconstruct:flint"},
                {"btcf:iron_age/craft_iron_pickaxe", "tconstruct:pickaxe", "tconstruct:iron"},
                {"btcf:iron_age/craft_iron_axe", "tconstruct:hand_axe", "tconstruct:iron"},
                {"btcf:iron_age/craft_iron_hoe", "tconstruct:kama", "tconstruct:iron"},
                {"btcf:iron_age/craft_diamond_pickaxe", "tconstruct:pickaxe", "tconstruct:cobalt"},
                {"btcf_nightmare:iron_age/get_iron_sword", "tconstruct:sword", "tconstruct:iron"}};
        for (String[] e : expect) {
            Advancement adv = h.getLevel().getServer().getAdvancements().getAdvancement(new ResourceLocation(e[0]));
            h.assertTrue(adv != null, e[0] + " is missing");
            JsonObject cond = adv.getCriteria().get("unlock").getTrigger().serializeToJson(SerializationContext.INSTANCE);
            h.assertTrue(cond.getAsJsonArray("items").toString().contains("\"" + e[1] + "\""), e[0] + " does not take " + e[1] + ": " + cond);
            h.assertTrue(ForgeRegistries.ITEMS.containsKey(new ResourceLocation(e[1])), e[1] + " is not registered");
            ItemStack good = TinkersChecks.tool(e[1], e[2]);
            if (cond.has("min_tier")) {
                ResourceLocation min = new ResourceLocation(cond.get("min_tier").getAsString());
                h.assertTrue(ToolKinds.atLeast(good, min), e[0] + ": " + e[2] + " does not reach " + min + " " + good.getTag());
                h.assertTrue(!ToolKinds.atLeast(TinkersChecks.tool(e[1], "tconstruct:flint"), min), e[0] + ": flint passes as " + min);
            } else {
                h.assertTrue(e[0].contains("stone"), e[0] + " has no tier floor");
            }
        }
        h.succeed();
    }

    /**
     * The mobs after MITE and Tinkers tools: Smite is the special weapon, acid wears a tool without ever breaking it, and an
     * earth elemental takes a pickaxe that mines its rock.
     */
    @GameTest(template = "empty", batch = "realtinkers_mite")
    public static void miteMobsAndTinkersTools(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(2, 2, 2);
        var wight = h.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mite.MiteMobs.WIGHT.get(), at);
        ItemStack sword = TinkersChecks.tool("tconstruct:sword", "tconstruct:iron");
        ItemStack smite = TinkersChecks.withModifier(sword, "tconstruct:smite");
        h.assertTrue(!Unliving.isBane(sword), "a plain Tinkers sword: " + sword.getTag());
        h.assertTrue(Unliving.isBane(smite), "a Smite sword: " + smite.getTag());
        var player = h.makeMockPlayer();
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, sword);
        h.assertTrue(!wight.hurt(h.getLevel().damageSources().playerAttack(player), 4.0F), "passes through");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, smite);
        h.assertTrue(wight.hurt(h.getLevel().damageSources().playerAttack(player), 4.0F), "bites");

        var ooze = h.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mite.MiteMobs.OOZE.get(), at.east(2));
        ooze.setSize(4, true);
        player.getAbilities().instabuild = false;
        ItemStack worn = TinkersChecks.tool("tconstruct:sword", "tconstruct:flint");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, worn);
        h.assertTrue(ooze.eats(worn), "ooze eats a flint sword");
        for (int i = 0; i < worn.getMaxDamage(); i++) {
            ooze.invulnerableTime = 20;
            ooze.hurt(h.getLevel().damageSources().playerAttack(player), 1.0F);
        }
        ItemStack after = player.getMainHandItem();
        h.assertTrue(!after.isEmpty() && !TinkersChecks.broken(after) && after.getDamageValue() == after.getMaxDamage() - 1,
                "worn to its last point, not broken: " + after.getDamageValue() + "/" + after.getMaxDamage());

        var rock = h.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.mite.MiteMobs.EARTH_ELEMENTAL.get(), at.south(2));
        for (var kind : io.github.neworangecatfish.btcf.core.mite.EarthKind.values()) {
            rock.setKind(kind);
            StringBuilder hurts = new StringBuilder();
            for (String head : new String[] {"tconstruct:flint", "tconstruct:copper", "tconstruct:bronze", "tconstruct:iron",
                    "btcf:deep_iron", "tconstruct:cobalt"}) {
                if (rock.minedBy(TinkersChecks.tool("tconstruct:pickaxe", head))) {
                    hurts.append(head).append(' ');
                }
            }
            com.mojang.logging.LogUtils.getLogger().info("MITE elemental of {} is hurt by pickaxes: {}", kind.block(), hurts);
        }
        rock.setKind(io.github.neworangecatfish.btcf.core.mite.EarthKind.STONE);
        h.assertTrue(rock.minedBy(TinkersChecks.tool("tconstruct:pickaxe", "tconstruct:iron")), "iron mines a stone one");
        wight.discard();
        ooze.discard();
        rock.discard();
        h.succeed();
    }

    /**
     * Silver is the weapon between nothing and enchantment. With Ice and Fire's ingots in the game, a Tinkers' tool with a
     * silver part and Ice and Fire's own silver tools hurt every mob that a plain weapon passes through.
     */
    @GameTest(batch = "realtinkers_silver", template = "empty")
    public static void silverHurtsTheMiteSpirits(GameTestHelper h) {
        if (skip(h)) {
            return;
        }
        if (!ModList.get().isLoaded("iceandfire")) {
            h.succeed();
            return;
        }
        h.assertTrue(Unliving.silverExists(), "no silver ingots");
        var level = h.getLevel();
        var recipes = level.getRecipeManager();
        for (String id : new String[] {"iceandfire:silver_ingot_from_smelting_raw_silver", "tconstruct:tools/materials/casting/silver",
                "tconstruct:tools/materials/silver/ingot"}) {
            h.assertTrue(recipes.byKey(new net.minecraft.resources.ResourceLocation(id)).isPresent(), "no recipe " + id);
        }
        List<ItemStack> silver = new java.util.ArrayList<>();
        for (String tool : new String[] {"tconstruct:sword", "tconstruct:pickaxe", "tconstruct:hand_axe", "tconstruct:dagger"}) {
            silver.add(TinkersChecks.tool(tool, "tconstruct:silver"));
        }
        for (String tool : new String[] {"sword", "axe", "pickaxe", "shovel", "hoe"}) {
            var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                    new net.minecraft.resources.ResourceLocation("iceandfire:silver_" + tool));
            silver.add(new ItemStack(item));
        }
        net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(2, 2, 2);
        var player = h.makeMockPlayer();
        var spirits = List.of(io.github.neworangecatfish.btcf.mite.MiteMobs.WIGHT.get(),
                io.github.neworangecatfish.btcf.mite.MiteMobs.SHADOW.get(),
                io.github.neworangecatfish.btcf.mite.MiteMobs.FIRE_ELEMENTAL.get(),
                io.github.neworangecatfish.btcf.mite.MiteMobs.OOZE.get(), io.github.neworangecatfish.btcf.mite.MiteMobs.PUDDING.get());
        List<String> wrong = new java.util.ArrayList<>();
        for (var type : spirits) {
            var mob = h.spawnWithNoFreeWill(type, at);
            for (ItemStack weapon : silver) {
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, weapon.copy());
                mob.setHealth(mob.getMaxHealth());
                mob.invulnerableTime = 0;
                if (!mob.hurt(level.damageSources().playerAttack(player), 2.0F)) {
                    wrong.add(weapon.getItem() + " passes through " + type.toShortString());
                }
            }
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    TinkersChecks.tool("tconstruct:sword", "tconstruct:iron"));
            mob.setHealth(mob.getMaxHealth());
            mob.invulnerableTime = 0;
            if (mob.hurt(level.damageSources().playerAttack(player), 2.0F)) {
                wrong.add("an iron sword hurts " + type.toShortString());
            }
            mob.discard();
        }
        h.assertTrue(wrong.isEmpty(), wrong.toString());
        // an arrow counts by the bow in the shooter's hands
        ItemStack bow = TinkersChecks.tool("tconstruct:longbow", "tconstruct:silver");
        h.assertTrue(Unliving.isBane(bow), "a silver bow: " + bow.getTag());
        h.assertTrue(!Unliving.isSilver(TinkersChecks.tool("tconstruct:sword", "tconstruct:iron")), "iron is not silver");
        com.mojang.logging.LogUtils.getLogger().info("MITE silver checked with {} weapons", silver.size());
        h.succeed();
    }
}
