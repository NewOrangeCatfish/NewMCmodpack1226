package io.github.neworangecatfish.btcf.recipe;

import com.google.gson.JsonObject;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Base of the btcf machine recipes. They are not used through a container by vanilla code: machines call the typed
 * finders in {@link BtcfRecipes}. The raw JSON is kept so the recipe can be sent to clients unchanged.
 */
public abstract class BtcfRecipe implements Recipe<Container> {
    protected final ResourceLocation id;
    protected final JsonObject json;
    protected final int order;

    protected BtcfRecipe(ResourceLocation id, JsonObject json) {
        this.id = id;
        this.json = json;
        this.order = json.has("order") ? json.get("order").getAsInt() : 0;
    }

    public JsonObject json() {
        return json;
    }

    /** Position in BTW's own list. For the bulk systems and piston packing the first match wins, so lower orders come first. */
    public int order() {
        return order;
    }

    /** What the recipe makes, for display and for JEI. */
    public abstract List<ItemStack> outputs();

    @Override
    public boolean matches(Container container, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(Container container, RegistryAccess access) {
        return getResultItem(access).copy();
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        List<ItemStack> o = outputs();
        return o.isEmpty() ? ItemStack.EMPTY : o.get(0);
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean isSpecial() {
        return true; // not shown in the vanilla recipe book
    }
}
