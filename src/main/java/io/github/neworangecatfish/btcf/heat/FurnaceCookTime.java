package io.github.neworangecatfish.btcf.heat;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.logic.HeatMath;
import java.lang.reflect.Field;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW furnace change: cook time is 400 << shift instead of 200. Vanilla furnaces read the time from the recipe, and
 * 1.20.1 has no event for it, so after every recipe load this sets the time of the vanilla-namespace smelting recipes
 * (still at the vanilla default 200) to 400. Recipes of this mod already carry their own time (400 << shift) from the
 * recipe generator, so they are not touched. No mixin needed. The fix is idempotent: it only changes 200 to 400.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FurnaceCookTime {
    private FurnaceCookTime() {}

    private static final int VANILLA_DEFAULT = 200;

    /** AbstractCookingRecipe has exactly one int field: the cooking time (the others are objects, a String and a float). */
    private static Field cookingTimeField() throws ReflectiveOperationException {
        for (Field f : AbstractCookingRecipe.class.getDeclaredFields()) {
            if (f.getType() == int.class) {
                f.setAccessible(true);
                return f;
            }
        }
        throw new NoSuchFieldException("cooking time field of AbstractCookingRecipe");
    }

    /** @return how many recipes were changed */
    public static int apply(RecipeManager manager) {
        int changed = 0;
        try {
            Field f = cookingTimeField();
            for (SmeltingRecipe r : manager.getAllRecipesFor(RecipeType.SMELTING)) {
                if ("minecraft".equals(r.getId().getNamespace()) && r.getCookingTime() == VANILLA_DEFAULT) {
                    f.setInt(r, HeatMath.furnaceCookTime(0));
                    changed++;
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("cannot set furnace cook time", e);
        }
        return changed;
    }

    @SubscribeEvent
    public static void onAddReloadListener(AddReloadListenerEvent event) {
        RecipeManager manager = event.getServerResources().getRecipeManager();
        event.addListener(new SimplePreparableReloadListener<Void>() {
            @Override protected Void prepare(ResourceManager rm, ProfilerFiller profiler) { return null; }
            @Override protected void apply(Void nothing, ResourceManager rm, ProfilerFiller profiler) { FurnaceCookTime.apply(manager); }
        });
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        apply(event.getServer().getRecipeManager());
    }
}
