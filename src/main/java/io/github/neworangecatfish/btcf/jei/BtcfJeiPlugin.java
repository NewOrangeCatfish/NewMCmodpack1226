package io.github.neworangecatfish.btcf.jei;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyModes;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.recipe.logic.WoolColors;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipe;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipeTypes;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import io.github.neworangecatfish.btcf.recipe.BulkRecipe;
import io.github.neworangecatfish.btcf.recipe.BulkSystem;
import io.github.neworangecatfish.btcf.recipe.ConditionalRecipe;
import io.github.neworangecatfish.btcf.recipe.FishingRodBaitingRecipe;
import io.github.neworangecatfish.btcf.recipe.KnittingRecipe;
import io.github.neworangecatfish.btcf.recipe.WoolShapedRecipe;
import io.github.neworangecatfish.btcf.recipe.HopperFilteringRecipe;
import io.github.neworangecatfish.btcf.recipe.ItemRef;
import io.github.neworangecatfish.btcf.recipe.KilnRecipe;
import io.github.neworangecatfish.btcf.recipe.LogChoppingRecipe;
import io.github.neworangecatfish.btcf.recipe.PistonPackingRecipe;
import io.github.neworangecatfish.btcf.recipe.SawRecipe;
import io.github.neworangecatfish.btcf.recipe.SoulforgeRecipe;
import io.github.neworangecatfish.btcf.recipe.TurntableRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Shows all btcf recipe types in JEI. JEI is an OPTIONAL dependency (compileOnly): only JEI loads this class, so the mod
 * runs without JEI. Nothing else in the mod may reference mezz.jei.
 */
@JeiPlugin
public class BtcfJeiPlugin implements IModPlugin {
    private static final int SLOT = 18;
    private final List<Cat<?>> cats = new ArrayList<>();

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(BtcfInfo.MOD_ID, "recipes");
    }

    /** What a recipe looks like: input slots (each a list of alternatives), output stacks, input grid width. */
    record View(List<List<ItemStack>> inputs, List<ItemStack> outputs, int inputCols) {
    }

    private static List<ItemStack> alt(ItemRef r) {
        return r.displayStacks();
    }

    private <T extends BtcfRecipe> void add(IGuiHelper gui, String path, String title, ItemLike icon, Class<T> cls,
                                            net.minecraft.world.item.crafting.RecipeType<T> type, Function<T, View> view) {
        cats.add(new Cat<>(gui, RecipeType.create(BtcfInfo.MOD_ID, path, cls), title, icon, type, view));
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        IGuiHelper gui = reg.getJeiHelpers().getGuiHelper();
        cats.clear();
        addBulk(gui, BulkSystem.CAULDRON, "Cauldron", btcf("cauldron"));
        addBulk(gui, BulkSystem.STOKED_CAULDRON, "Stoked Cauldron", btcf("cauldron"));
        addBulk(gui, BulkSystem.CRUCIBLE, "Crucible", btcf("crucible"));
        addBulk(gui, BulkSystem.STOKED_CRUCIBLE, "Stoked Crucible", btcf("crucible"));
        addBulk(gui, BulkSystem.MILL_STONE, "Mill Stone", btcf("millstone"));
        addBulk(gui, BulkSystem.LOOM, "Loom", btcf("loom"));
        add(gui, "kiln", "Kiln", btcf("kiln"), KilnRecipe.class, BtcfRecipeTypes.KILN,
                r -> new View(List.of(r.input().displayStacks()), r.outputs(), 1));
        add(gui, "saw", "Saw", btcf("saw"), SawRecipe.class, BtcfRecipeTypes.SAW,
                r -> new View(List.of(r.input().displayStacks()), r.outputs(), 1));
        add(gui, "turntable", "Turntable", btcf("turntable"), TurntableRecipe.class, BtcfRecipeTypes.TURNTABLE,
                r -> new View(List.of(r.input().displayStacks()), r.outputs(), 1));
        add(gui, "piston_packing", "Piston Packing", Items.PISTON, PistonPackingRecipe.class, BtcfRecipeTypes.PISTON_PACKING,
                r -> new View(r.inputs().stream().map(BtcfJeiPlugin::alt).toList(), r.outputs(), 3));
        add(gui, "hopper_filtering", "Hopper Filtering", btcf("hopper"), HopperFilteringRecipe.class, BtcfRecipeTypes.HOPPER_FILTERING,
                r -> new View(List.of(alt(r.input()), r.filter().displayStacks()), r.outputs(), 2));
        add(gui, "soulforge", "Soulforge", btcf("soulforge"), SoulforgeRecipe.class, BtcfRecipeTypes.SOULFORGE, BtcfJeiPlugin::soulforgeView);
        add(gui, "log_chopping", "Log Chopping", Items.IRON_AXE, LogChoppingRecipe.class, BtcfRecipeTypes.LOG_CHOPPING,
                r -> new View(List.of(alt(r.input())), r.outputs(), 1));
        reg.addRecipeCategories(cats.toArray(new IRecipeCategory<?>[0]));
    }

    private void addBulk(IGuiHelper gui, BulkSystem s, String title, ItemLike icon) {
        add(gui, s.path(), title, icon, BulkRecipe.class, BtcfRecipeTypes.BULK.get(s),
                r -> new View(r.inputs().stream().map(BtcfJeiPlugin::alt).toList(), r.outputs(), 3));
    }

    /** A btcf block or item by id, for a page's tab and the "uses" key. */
    private static ItemLike btcf(String id) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, id));
        return item == null || item == Items.AIR ? Items.BARRIER : item;
    }

    /** Pressing "uses" on a machine opens its page, and the page lists the machine beside it. */
    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        for (Cat<?> c : cats) {
            if (!c.jeiType.getUid().getPath().equals("log_chopping")) {
                reg.addRecipeCatalyst(new ItemStack(c.station), c.jeiType);
            }
        }
    }

    private static View soulforgeView(SoulforgeRecipe r) {
        List<List<ItemStack>> in = new ArrayList<>();
        if (r.isShaped()) {
            for (int y = 0; y < SoulforgeRecipe.SIZE; y++) {
                for (int x = 0; x < SoulforgeRecipe.SIZE; x++) {
                    String row = y < r.pattern().size() ? r.pattern().get(y) : "";
                    char c = x < row.length() ? row.charAt(x) : ' ';
                    ItemRef ref = r.key().get(c);
                    in.add(c == ' ' || ref == null ? List.of() : alt(ref));
                }
            }
        } else {
            r.ingredients().forEach(i -> in.add(alt(i)));
        }
        return new View(in, r.outputs(), SoulforgeRecipe.SIZE);
    }

    /**
     * The crafting-table recipes with code (knitting, baiting, wool colours, conditional wrappers) are CraftingRecipes that
     * JEI cannot lay out by itself: some have no ingredient list, the wrappers hide a vanilla shaped recipe.
     */
    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration reg) {
        var crafting = reg.getCraftingCategory();
        crafting.addCategoryExtension(KnittingRecipe.class, r -> new GridView(r.getId(),
                List.of(alt(r.needles()), alt(r.wool()), alt(r.wool())), 0, 0, List.of(r.getResultItem(net.minecraft.core.RegistryAccess.EMPTY))));
        crafting.addCategoryExtension(FishingRodBaitingRecipe.class, r -> new GridView(r.getId(),
                List.of(alt(r.rod()), alt(r.bait())), 0, 0, List.of(r.getResultItem(net.minecraft.core.RegistryAccess.EMPTY))));
        crafting.addCategoryExtension(WoolShapedRecipe.class, BtcfJeiPlugin::woolView);
        crafting.addCategoryExtension(ConditionalRecipe.class, BtcfJeiPlugin::conditionalView);
    }

    /** JEI turns every slot with several items in step, so the result turns with the wool colours. */
    private static GridView woolView(WoolShapedRecipe r) {
        GridView plain = GridView.of(r.getId(), r.inner());
        int steps = plain.inputs().stream().mapToInt(List::size).max().orElse(1);
        List<ItemStack> outputs = new ArrayList<>();
        for (int k = 0; k < steps; k++) {
            int step = k;
            int[] wool = plain.inputs().stream().filter(slot -> !slot.isEmpty())
                    .mapToInt(slot -> WoolColors.indexOfWoolItemPath(
                            ForgeRegistries.ITEMS.getKey(slot.get(step % slot.size()).getItem()).getPath()))
                    .filter(colour -> colour >= 0).toArray();
            outputs.add(r.coloured(plain.outputs().get(0).copy(), wool));
        }
        return new GridView(plain.id(), plain.inputs(), plain.width(), plain.height(), outputs);
    }

    /** A wood that keeps its own vanilla recipe is left out, or the picture would promise the wrong result. */
    private static GridView conditionalView(ConditionalRecipe r) {
        GridView plain = GridView.of(r.getId(), r.inner());
        if (r.unlessOnly().isEmpty()) {
            return plain;
        }
        List<List<ItemStack>> inputs = plain.inputs().stream().map(slot -> {
            List<ItemStack> kept = slot.stream().filter(s -> !r.unlessOnly().contains(ForgeRegistries.ITEMS.getKey(s.getItem()))).toList();
            return kept.isEmpty() ? slot : kept;
        }).toList();
        return new GridView(plain.id(), inputs, plain.width(), plain.height(), plain.outputs());
    }

    /** Recipes the world's difficulty switches off are taken out of the list. */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        // a joined server's difficulty is not sent to the client, so there the default mode answers
        DifficultyMode mode = server == null ? DifficultyModes.get().defaultMode()
                : server.submit(() -> DifficultyData.current(server)).join();
        var recipes = runtime.getRecipeManager();
        List<CraftingRecipe> off = recipes.createRecipeLookup(RecipeTypes.CRAFTING).get()
                .filter(r -> r instanceof ConditionalRecipe c && c.parameter() != null
                        && (mode.booleanParamNames().contains(c.parameter()) && mode.getBool(c.parameter())) != c.mustBe())
                .toList();
        if (!off.isEmpty()) {
            recipes.hideRecipes(RecipeTypes.CRAFTING, off);
        }
    }

    /** A crafting grid for JEI: width and height 0 means shapeless. */
    private record GridView(ResourceLocation id, List<List<ItemStack>> inputs, int width, int height, List<ItemStack> outputs)
            implements ICraftingCategoryExtension {
        static GridView of(ResourceLocation id, CraftingRecipe r) {
            List<List<ItemStack>> in = new ArrayList<>();
            for (Ingredient i : r.getIngredients()) {
                in.add(List.of(i.getItems()));
            }
            boolean shaped = r instanceof ShapedRecipe;
            return new GridView(id, in, shaped ? ((ShapedRecipe) r).getWidth() : 0, shaped ? ((ShapedRecipe) r).getHeight() : 0,
                    List.of(r.getResultItem(net.minecraft.core.RegistryAccess.EMPTY)));
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, ICraftingGridHelper helper, IFocusGroup focuses) {
            var in = helper.createAndSetInputs(builder, inputs, width, height);
            var out = helper.createAndSetOutputs(builder, outputs);
            // wool: looking up one colour then shows that colour's wool, not all of them. The 9 slots are in grid order.
            if (outputs.size() > 1 && width == 3) {
                List<IIngredientAcceptor<?>> linked = new ArrayList<>(List.of(out));
                for (int i = 0; i < inputs.size(); i++) {
                    if (inputs.get(i).size() == outputs.size()) {
                        linked.add(in.get(i));
                    }
                }
                builder.createFocusLink(linked.toArray(new IIngredientAcceptor<?>[0]));
            }
        }

        @Override
        public ResourceLocation getRegistryName() {
            return id;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        for (Cat c : cats) {
            List<BtcfRecipe> list = (List) BtcfRecipes.ordered(level, c.type);
            reg.addRecipes(c.jeiType, list);
        }
    }

    /** One generic category: inputs on the left in a grid, an arrow, outputs on the right. */
    private static final class Cat<T extends BtcfRecipe> implements IRecipeCategory<T> {
        private final IGuiHelper gui;
        private final RecipeType<T> jeiType;
        private final Component title;
        private final IDrawable icon;
        private final ItemLike station;
        private final net.minecraft.world.item.crafting.RecipeType<T> type;
        private final Function<T, View> view;

        Cat(IGuiHelper gui, RecipeType<T> jeiType, String title, ItemLike icon, net.minecraft.world.item.crafting.RecipeType<T> type,
            Function<T, View> view) {
            this.gui = gui;
            this.jeiType = jeiType;
            this.title = Component.literal(title);
            this.icon = gui.createDrawableItemLike(icon);
            this.station = icon;
            this.type = type;
            this.view = view;
        }

        @Override
        public RecipeType<T> getRecipeType() {
            return jeiType;
        }

        @Override
        public Component getTitle() {
            return title;
        }

        @Override
        public int getWidth() {
            return 4 * SLOT + 30 + 3 * SLOT + 2;
        }

        @Override
        public int getHeight() {
            return 4 * SLOT + 4;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, T recipe, IFocusGroup focuses) {
            View v = view.apply(recipe);
            int cols = Math.max(1, v.inputCols());
            for (int i = 0; i < v.inputs().size(); i++) {
                List<ItemStack> alts = v.inputs().get(i);
                var slot = b.addSlot(RecipeIngredientRole.INPUT, 1 + (i % cols) * SLOT, 1 + (i / cols) * SLOT)
                        .setBackground(gui.getSlotDrawable(), -1, -1);
                if (!alts.isEmpty()) {
                    slot.addItemStacks(alts);
                }
            }
            int ox = 4 * SLOT + 30;
            for (int i = 0; i < v.outputs().size(); i++) {
                b.addSlot(RecipeIngredientRole.OUTPUT, 1 + ox + (i % 3) * SLOT, 1 + (i / 3) * SLOT)
                        .setBackground(gui.getSlotDrawable(), -1, -1).addItemStack(v.outputs().get(i));
            }
        }

        @Override
        public void draw(T recipe, mezz.jei.api.gui.ingredient.IRecipeSlotsView slots, net.minecraft.client.gui.GuiGraphics g, double mx,
                         double my) {
            gui.getRecipeArrow().draw(g, 4 * SLOT + 4, SLOT / 2);
        }

        @Override
        public ResourceLocation getRegistryName(T recipe) {
            return recipe.getId();
        }
    }
}
