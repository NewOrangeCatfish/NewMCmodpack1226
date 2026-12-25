package io.github.neworangecatfish.btcf.mob;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Food values per species list from {@code btcf_data/animal_foods.json} (read from BTW CE: herbivore wheat 6400 and straw 1600,
 * pig and chicken basic foods 6400). The value of an item for an animal is this value times the species multiplier.
 */
public final class AnimalFoods {
    private AnimalFoods() {}

    private static Map<String, Map<String, Integer>> lists;
    private static Map<String, Integer> wolfHeal;

    private static synchronized void load() {
        if (lists != null) {
            return;
        }
        Map<String, Map<String, Integer>> out = new HashMap<>();
        try (InputStream in = AnimalFoods.class.getResourceAsStream("/btcf_data/animal_foods.json")) {
            if (in == null) {
                throw new IllegalStateException("btcf_data/animal_foods.json missing");
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (String list : new String[] {"herbivore", "pig", "chicken", "wolf"}) {
                Map<String, Integer> m = new HashMap<>();
                root.getAsJsonObject(list).entrySet().forEach(e -> m.put(e.getKey(), e.getValue().getAsInt()));
                out.put(list, m);
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        wolfHeal = out.get("wolf");
        lists = out;
    }

    /** Raw value of an item in a list (0 when it is not on it). */
    public static int rawValue(String list, ResourceLocation item) {
        load();
        Map<String, Integer> m = lists.get(list);
        return m == null ? 0 : m.getOrDefault(item.toString(), 0);
    }

    public static int rawValue(String list, ItemStack stack) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key == null ? 0 : rawValue(list, key);
    }

    /** Hunger food value of a stack for a species (value x multiplier). Wolves use the heal table instead and return 0 here. */
    public static int foodValue(AnimalSpecies species, ItemStack stack) {
        if (species.foodList.equals("none") || species.foodList.equals("wolf")) {
            return 0;
        }
        return rawValue(species.foodList, stack) * species.multiplier;
    }

    /** Health a wolf regains from a food item (0 = not a wolf food). */
    public static int wolfHeal(ItemStack stack) {
        return rawValue("wolf", stack);
    }

    public static boolean isWolfFood(ItemStack stack) { return wolfHeal(stack) > 0; }

    public static Item item(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl != null && ForgeRegistries.ITEMS.containsKey(rl) ? ForgeRegistries.ITEMS.getValue(rl) : null;
    }
}
