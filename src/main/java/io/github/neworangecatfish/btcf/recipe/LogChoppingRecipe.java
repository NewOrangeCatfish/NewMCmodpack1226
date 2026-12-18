package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** Axe plus one item in the crafting grid. A low quality axe (tool level 1 or below) gives the "low quality" results. */
public final class LogChoppingRecipe extends BtcfRecipe {
    private final ItemRef input;
    private final ItemRef result;
    private final List<ItemRef> secondary;
    private final ItemRef resultLow;       // may be null
    private final List<ItemRef> secondaryLow;

    public LogChoppingRecipe(ResourceLocation id, JsonObject json) {
        super(id, json);
        this.input = ItemRef.fromJson(GsonHelper.getAsJsonObject(json, "input"));
        this.result = ItemRef.fromJson(GsonHelper.getAsJsonObject(json, "result"));
        this.secondary = ItemRef.listFromJson(json, "secondary_outputs");
        this.resultLow = json.has("result_low_quality") ? ItemRef.fromJson(json.get("result_low_quality")) : null;
        this.secondaryLow = json.has("secondary_outputs_low_quality")
                ? ItemRef.listFromJson(json, "secondary_outputs_low_quality") : List.of();
    }

    public boolean matches(ItemStack stack) {
        return input.accepts(stack);
    }

    public ItemRef input() {
        return input;
    }

    /** The results for this quality of axe: main result first, then the secondary items. */
    public List<ItemStack> results(boolean lowQualityAxe) {
        List<ItemStack> out = new ArrayList<>();
        ItemRef main = lowQualityAxe && resultLow != null ? resultLow : result;
        List<ItemRef> sec = lowQualityAxe && resultLow != null ? secondaryLow : secondary;
        ItemStack m = main.toStack();
        if (!m.isEmpty()) {
            out.add(m);
        }
        out.addAll(KilnRecipe.resolve(sec));
        return out;
    }

    @Override
    public List<ItemStack> outputs() {
        return results(false);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return BtcfRecipeSerializers.LOG_CHOPPING;
    }

    @Override
    public RecipeType<?> getType() {
        return BtcfRecipeTypes.LOG_CHOPPING;
    }
}
