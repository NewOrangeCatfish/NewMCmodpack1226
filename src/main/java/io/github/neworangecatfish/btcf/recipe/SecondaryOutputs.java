package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Grid recipes that hand extra items back (BTW's secondary output, e.g. a bow takes apart into string and a stick). The generator
 * writes {@code data/btcf/crafting_secondary.json} (recipe id to stacks) from the {@code secondary_output_indicator} rows; both
 * sides read it from the jar. The server gives the items when the result is taken; the client draws a "+" next to the result.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class SecondaryOutputs {
    private SecondaryOutputs() {}

    private static Map<ResourceLocation, List<ItemStack>> table;

    public static synchronized Map<ResourceLocation, List<ItemStack>> table() {
        if (table == null) {
            Map<ResourceLocation, List<ItemStack>> m = new HashMap<>();
            try (var in = SecondaryOutputs.class.getResourceAsStream("/data/btcf/crafting_secondary.json")) {
                if (in != null) {
                    JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                    for (var e : root.entrySet()) {
                        m.put(new ResourceLocation(e.getKey()), parse(e.getValue().getAsJsonArray().asList()));
                    }
                }
            } catch (Exception e) {
                throw new IllegalStateException("crafting_secondary.json", e);
            }
            table = m;
        }
        return table;
    }

    static List<ItemStack> parse(List<JsonElement> list) {
        List<ItemStack> out = new ArrayList<>();
        for (JsonElement el : list) {
            JsonObject o = el.getAsJsonObject();
            var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(o.get("item").getAsString()));
            if (item != null && item != net.minecraft.world.item.Items.AIR) {
                out.add(new ItemStack(item, o.has("count") ? o.get("count").getAsInt() : 1));
            }
        }
        return out;
    }

    /** The extra items of the recipe that matches this grid, empty when there are none. */
    public static List<ItemStack> forGrid(Level level, CraftingContainer grid) {
        Optional<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
        if (recipe.isEmpty()) {
            return List.of();
        }
        return table().getOrDefault(recipe.get().getId(), List.of());
    }

    /** Fires before the grid is used up, so the recipe still matches. */
    @SubscribeEvent
    public static void crafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getInventory() instanceof CraftingContainer grid)) {
            return;
        }
        for (ItemStack extra : forGrid(player.level(), grid)) {
            ItemStack give = extra.copy();
            if (!player.getInventory().add(give)) {
                player.drop(give, false);
            }
        }
    }
}
