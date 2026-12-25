package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.heat.recipe.VesselMatch;
import io.github.neworangecatfish.btcf.heat.recipe.VesselRecipe;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.Optional;

/**
 * Nightmare Mode changes three stoked crucible recipes (ideas from Nightmare Mode by elmi2305, MIT): Soulforged Steel needs Ender Slag
 * where BTW uses Soul Flux (to force mining the Nether and End), an Ocular of Ender melts to 3 gold nuggets (BTW 5) and Ender Spectacles
 * to 5 (BTW 11). While Nightmare Mode is on, {@link io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes#findVessel} asks this class
 * first and drops the three BTW recipes.
 */
public final class NightmareRecipes {
    private NightmareRecipes() {}

    private static List<VesselRecipe> overrides;

    private static synchronized List<VesselRecipe> overrides() {
        if (overrides == null) {
            Item slag = BtcfItems.get("ender_slag");
            Item urn = BtcfItems.get("soul_urn");
            Item dust = BtcfItems.get("coal_dust");
            overrides = List.of(
                    new VesselRecipe(List.of(in(Items.IRON_INGOT), in(dust), in(urn), in(slag)),
                            List.of(new ItemStack(BtcfItems.get("soulforged_steel_ingot")))),
                    new VesselRecipe(List.of(in(BtcfItems.get("ocular_of_ender"))), List.of(new ItemStack(Items.GOLD_NUGGET, 3))),
                    new VesselRecipe(List.of(in(BtcfItems.get("ender_spectacles"))), List.of(new ItemStack(Items.GOLD_NUGGET, 5))),
                    new VesselRecipe(List.of(in(NightmareItems.IRON_FISHING_ROD.get())), List.of(new ItemStack(Items.IRON_NUGGET, 4))),
                    new VesselRecipe(List.of(in(NightmareItems.KNITTING_NEEDLES.get())), List.of(new ItemStack(Items.IRON_NUGGET, 2))),
                    new VesselRecipe(List.of(new VesselRecipe.Input(Ingredient.of(NightmareBlocks.IRON_LADDER_ITEM.get()), 4)),
                            List.of(new ItemStack(Items.IRON_NUGGET, 7))),
                    new VesselRecipe(List.of(in(NightmareBlocks.BLOOD_CHEST_ITEM.get())),
                            List.of(new ItemStack(NightmareItems.BLOOD_ORB.get(), 4))),
                    new VesselRecipe(List.of(in(NightmareBlocks.STEEL_LOCKER_ITEM.get())),
                            List.of(new ItemStack(NightmareItems.BLOOD_ORB.get(), 4), new ItemStack(BtcfItems.get("steel_nugget"), 32))));
        }
        return overrides;
    }

    private static VesselRecipe.Input in(Item item) {
        return new VesselRecipe.Input(Ingredient.of(item), 1);
    }

    /** The Nightmare Mode recipe for these crucible contents, if one matches. */
    public static Optional<VesselMatch> find(List<ItemStack> contents) {
        for (VesselRecipe r : overrides()) {
            if (r.matches(contents)) {
                return Optional.of(r);
            }
        }
        return Optional.empty();
    }

    /** True when a BTW recipe that Nightmare Mode removed matched: the Soul Flux steel ingot, the 5 nugget ocular or the 11 nugget spectacles. */
    public static boolean removed(List<ItemStack> contents, List<ItemStack> outputs) {
        if (outputs.size() != 1) {
            return false;
        }
        ItemStack out = outputs.get(0);
        if (out.getItem() == BtcfItems.get("soulforged_steel_ingot") && out.getCount() == 1) {
            return has(contents, "soul_flux") && has(contents, "soul_urn");
        }
        if (out.getItem() == Items.GOLD_NUGGET && out.getCount() == 5) {
            return has(contents, "ocular_of_ender");
        }
        if (out.getItem() == Items.GOLD_NUGGET && out.getCount() == 11) {
            return has(contents, "ender_spectacles");
        }
        return false;
    }

    private static boolean has(List<ItemStack> contents, String name) {
        Item item = BtcfItems.get(name);
        return contents.stream().anyMatch(s -> s.getItem() == item);
    }
}
