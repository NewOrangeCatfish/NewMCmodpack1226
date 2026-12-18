package io.github.neworangecatfish.btcf.recipe;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeType;

/** The recipe types of the BTW crafting systems. Registered by {@link BtcfRecipeRegistration}. */
public final class BtcfRecipeTypes {
    private static final Map<ResourceLocation, RecipeType<?>> ALL = new LinkedHashMap<>();
    /** cauldron, stoked cauldron, crucible, stoked crucible, mill stone, loom */
    public static final Map<BulkSystem, RecipeType<BulkRecipe>> BULK = new EnumMap<>(BulkSystem.class);
    public static final RecipeType<KilnRecipe> KILN = type("kiln");
    public static final RecipeType<SawRecipe> SAW = type("saw");
    public static final RecipeType<TurntableRecipe> TURNTABLE = type("turntable");
    public static final RecipeType<PistonPackingRecipe> PISTON_PACKING = type("piston_packing");
    public static final RecipeType<HopperFilteringRecipe> HOPPER_FILTERING = type("hopper_filtering");
    public static final RecipeType<SoulforgeRecipe> SOULFORGE = type("soulforge");
    public static final RecipeType<LogChoppingRecipe> LOG_CHOPPING = type("log_chopping");

    static {
        for (BulkSystem s : BulkSystem.values()) {
            BULK.put(s, type(s.path()));
        }
    }

    private BtcfRecipeTypes() {
    }

    private static <T extends net.minecraft.world.item.crafting.Recipe<?>> RecipeType<T> type(String path) {
        ResourceLocation id = new ResourceLocation(BtcfInfo.MOD_ID, path);
        RecipeType<T> t = RecipeType.simple(id);
        ALL.put(id, t);
        return t;
    }

    public static Map<ResourceLocation, RecipeType<?>> all() {
        return ALL;
    }
}
