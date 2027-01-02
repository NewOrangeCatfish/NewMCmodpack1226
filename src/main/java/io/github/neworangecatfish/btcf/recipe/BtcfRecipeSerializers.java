package io.github.neworangecatfish.btcf.recipe;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

/** Serializers for the btcf recipe types. Same names as the types. Registered by {@link BtcfRecipeRegistration}. */
public final class BtcfRecipeSerializers {
    private static final Map<ResourceLocation, RecipeSerializer<?>> ALL = new LinkedHashMap<>();
    public static final Map<BulkSystem, RecipeSerializer<BulkRecipe>> BULK = new EnumMap<>(BulkSystem.class);
    public static final RecipeSerializer<KilnRecipe> KILN = add("kiln", new BtcfSerializer<>(KilnRecipe::new));
    public static final RecipeSerializer<SawRecipe> SAW = add("saw", new BtcfSerializer<>(SawRecipe::new));
    public static final RecipeSerializer<TurntableRecipe> TURNTABLE = add("turntable", new BtcfSerializer<>(TurntableRecipe::new));
    public static final RecipeSerializer<PistonPackingRecipe> PISTON_PACKING =
            add("piston_packing", new BtcfSerializer<>(PistonPackingRecipe::new));
    public static final RecipeSerializer<HopperFilteringRecipe> HOPPER_FILTERING =
            add("hopper_filtering", new BtcfSerializer<>(HopperFilteringRecipe::new));
    public static final RecipeSerializer<SoulforgeRecipe> SOULFORGE = add("soulforge", new BtcfSerializer<>(SoulforgeRecipe::new));
    public static final RecipeSerializer<LogChoppingRecipe> LOG_CHOPPING =
            add("log_chopping", new BtcfSerializer<>(LogChoppingRecipe::new));
    public static final RecipeSerializer<WoolShapedRecipe> WOOL_SHAPED =
            add("wool_shaped", new JsonGridSerializer<>(WoolShapedRecipe::new));
    public static final RecipeSerializer<KnittingRecipe> KNITTING = add("knitting", new JsonGridSerializer<>(KnittingRecipe::new));
    public static final RecipeSerializer<FishingRodBaitingRecipe> FISHING_ROD_BAITING =
            add("fishing_rod_baiting", new JsonGridSerializer<>(FishingRodBaitingRecipe::new));
    public static final RecipeSerializer<ConditionalRecipe> CONDITIONAL = add("conditional", new ConditionalRecipe.Serializer());
    public static final RecipeSerializer<SherdPotRecipe> SHERD_POT = add("sherd_pot", new SimpleCraftingRecipeSerializer<>(SherdPotRecipe::new));

    public static final RecipeSerializer<BottleReturnRecipe> BOTTLE_RETURN = add("bottle_return", new BottleReturnRecipe.Serializer());

    static {
        for (BulkSystem s : BulkSystem.values()) {
            BtcfSerializer<BulkRecipe> ser = new BtcfSerializer<>((id, json) -> new BulkRecipe(s, id, json));
            BULK.put(s, add(s.path(), ser));
        }
    }

    private BtcfRecipeSerializers() {
    }

    private static <T extends RecipeSerializer<?>> T add(String path, T s) {
        ALL.put(new ResourceLocation(BtcfInfo.MOD_ID, path), s);
        return s;
    }

    public static Map<ResourceLocation, RecipeSerializer<?>> all() {
        return ALL;
    }
}
