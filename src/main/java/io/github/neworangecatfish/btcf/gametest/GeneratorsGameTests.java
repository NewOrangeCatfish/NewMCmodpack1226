package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

/**
 * Mekanism Generators in the pack (owner, 2026-12-25): the add-on comes with Mekanism, its easy generators cannot be crafted
 * (power stays with Create until late), and the reactor and turbine can. Without Mekanism there is nothing to check.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class GeneratorsGameTests {
    private static final Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static final String MOD = "mekanismgenerators";

    private static final List<String> OFF = List.of("generator/heat", "generator/solar", "generator/advanced_solar",
            "generator/wind", "generator/bio", "generator/gas_burning", "module_geothermal_generator_unit",
            "module_solar_recharging_unit");
    private static final List<String> ON = List.of("reactor/frame", "fission_reactor/casing", "turbine/casing");

    @GameTest(template = "empty", batch = "mekanismGenerators")
    public static void onlyTheLateGeneratorsCanBeCrafted(GameTestHelper h) {
        if (!ModList.get().isLoaded("mekanism")) {
            h.succeed();
            return;
        }
        if (!ModList.get().isLoaded(MOD)) {
            h.fail("Mekanism is loaded without Mekanism Generators");
            return;
        }
        RecipeManager recipes = h.getLevel().getServer().getRecipeManager();
        List<String> problems = new ArrayList<>();
        for (String path : OFF) {
            if (recipes.byKey(new ResourceLocation(MOD, path)).isPresent()) {
                problems.add(path + " can be crafted");
            }
        }
        for (String path : ON) {
            if (recipes.byKey(new ResourceLocation(MOD, path)).isEmpty()) {
                problems.add(path + " is missing");
            }
        }
        if (!problems.isEmpty()) {
            h.fail(String.join("; ", problems));
            return;
        }
        LOG.info("Mekanism Generators: {} easy recipes off, {} late ones present", OFF.size(), ON.size());
        h.succeed();
    }
}
