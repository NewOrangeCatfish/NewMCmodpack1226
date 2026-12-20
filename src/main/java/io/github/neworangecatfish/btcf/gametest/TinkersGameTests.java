package io.github.neworangecatfish.btcf.gametest;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.techtree.TechTreeItems;
import io.github.neworangecatfish.btcf.tinkers.TinkersChecks;
import io.github.neworangecatfish.btcf.tinkers.TinkersCompat;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

/**
 * Tinkers' Construct side of the tech tree (package {@code btcf.tinkers}). Without Tinkers in {@code run/mods} every test
 * in the "tinkers" group only logs SKIPPED and passes, so a green run says nothing about Tinkers then: look for the
 * "TINKERS GAMETESTS RAN WITH THE MOD" line in the log. Tinkers 3.12.1.231 and Mantle 1.11.128 have no Mixins, so they load
 * in the dev runtime (ran, see docs/TINKERS_JAVA.md). The dragon bone club has no Tinkers part and is always tested.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class TinkersGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean skip(GameTestHelper h, String name) {
        if (TinkersCompat.loaded()) {
            LOGGER.info("TINKERS GAMETESTS RAN WITH THE MOD: {}", name);
            return false;
        }
        LOGGER.info("TINKERS GAMETEST SKIPPED (Tinkers' Construct is not in the run): {}", name);
        h.succeed();
        return true;
    }

    private static void check(GameTestHelper h, List<String> problems) {
        for (String m : TinkersChecks.MEASURED) LOGGER.info("TINKERS MEASURED: {}", m);
        TinkersChecks.MEASURED.clear();
        h.assertTrue(problems.isEmpty(), String.join("; ", problems));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "tinkers")
    public static void tinkersShovelItemsAreRegisteredAndTheToolDataLoads(GameTestHelper h) {
        if (skip(h, "registered")) return;
        check(h, TinkersChecks.registered());
    }

    @GameTest(template = "empty", batch = "tinkers")
    public static void tinkersShovelDigsDirtButNotStone(GameTestHelper h) {
        if (skip(h, "shovelStats")) return;
        check(h, TinkersChecks.shovelStats());
    }

    @GameTest(template = "empty", batch = "tinkers")
    public static void techTreeMaterialRulesHoldInRealTinkers(GameTestHelper h) {
        if (skip(h, "techTreeMaterialRules")) return;
        check(h, TinkersChecks.techTreeMaterialRules());
    }

    @GameTest(template = "empty", batch = "tinkers")
    public static void bloodIsATinkersMaterialWithTheOldBloodToolStats(GameTestHelper h) {
        if (skip(h, "blood")) return;
        check(h, TinkersChecks.bloodMaterial());
    }

    @GameTest(template = "empty", batch = "tinkers")
    public static void dragonBoneMaterialExistsOnlyWithIceAndFireAndBeatsBone(GameTestHelper h) {
        if (skip(h, "dragonBoneMaterial")) return;
        check(h, TinkersChecks.dragonBoneMaterial());
    }

    @GameTest(template = "empty", batch = "tinkers")
    public static void shovelHeadPartBuilderCastingAndMaterialRecipesLoad(GameTestHelper h) {
        if (skip(h, "recipes")) return;
        check(h, TinkersChecks.recipes(h.getLevel().getServer()));
    }

    @GameTest(template = "empty", batch = "tinkers")
    public static void searedSmelteryIsAllowedWithSlowLavaAndFoundryStaysOff(GameTestHelper h) {
        if (skip(h, "smelteryRules")) return;
        check(h, TinkersChecks.smelteryRules(h.getLevel().getServer()));
    }

    @GameTest(template = "empty", batch = "tinkers")
    public static void beginnerShovelRecipeCarriesItsMaterialList(GameTestHelper h) {
        if (skip(h, "beginnerShovel")) return;
        check(h, TinkersChecks.beginnerRecipes(h.getLevel(), "beginner_flint_shovel", Items.FLINT, "btcf:shovel", "tconstruct:flint"));
    }

    @GameTest(template = "empty", batch = "tinkers")
    public static void beginnerPickaxeRecipeCarriesItsMaterialList(GameTestHelper h) {
        if (skip(h, "beginnerPickaxe")) return;
        check(h, TinkersChecks.beginnerRecipes(h.getLevel(), "beginner_flint_pickaxe", Items.FLINT, "tconstruct:pickaxe", "tconstruct:flint"));
    }

    @GameTest(template = "empty")
    public static void dragonBoneClubIsAClubALittleBetterThanTheBoneClub(GameTestHelper h) {
        Item club = TechTreeItems.DRAGON_BONE_CLUB.get();
        ItemStack stack = new ItemStack(club);
        Item bone = io.github.neworangecatfish.btcf.registry.BtcfItems.get("bone_club");
        double dragon = stack.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND)
                .get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).iterator().next().getAmount();
        double boneDamage = new ItemStack(bone).getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND)
                .get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).iterator().next().getAmount();
        h.assertTrue(dragon > boneDamage && dragon < boneDamage + 1.5, "dragon club damage " + dragon + " vs bone club " + boneDamage + ": slightly better");
        h.assertTrue(stack.getMaxDamage() > new ItemStack(bone).getMaxDamage(), "dragon club lasts longer: " + stack.getMaxDamage());
        h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(new net.minecraft.resources.ResourceLocation("btcf:dragon_bone_club")).isPresent()
                == ModList.get().isLoaded("iceandfire"), "recipe exists exactly when Ice and Fire is loaded");
        h.succeed();
    }
}
