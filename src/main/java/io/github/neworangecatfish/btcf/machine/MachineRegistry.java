package io.github.neworangecatfish.btcf.machine;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.machine.block.BlockDispenserBlock;
import io.github.neworangecatfish.btcf.machine.block.BuddyBlock;
import io.github.neworangecatfish.btcf.machine.block.DetectorBlock;
import io.github.neworangecatfish.btcf.machine.block.DetectorLogicBlock;
import io.github.neworangecatfish.btcf.machine.block.LensBlock;
import io.github.neworangecatfish.btcf.machine.block.LightBlock;
import io.github.neworangecatfish.btcf.machine.block.MechanicalHopperBlock;
import io.github.neworangecatfish.btcf.machine.block.MillstoneBlock;
import io.github.neworangecatfish.btcf.machine.block.SawBlock;
import io.github.neworangecatfish.btcf.machine.block.TurntableBlock;
import io.github.neworangecatfish.btcf.machine.entity.BlockDispenserBlockEntity;
import io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity;
import io.github.neworangecatfish.btcf.machine.entity.MillstoneBlockEntity;
import io.github.neworangecatfish.btcf.machine.entity.TurntableBlockEntity;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenu;
import io.github.neworangecatfish.btcf.machine.menu.MachineMenuKind;
import io.github.neworangecatfish.btcf.machine.recipe.MachineRecipe;
import io.github.neworangecatfish.btcf.machine.recipe.MachineRecipeKind;
import io.github.neworangecatfish.btcf.machine.recipe.MachineRecipeSerializer;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registry of the powered machines (blocks, items, block entities, menus, recipe types). Kept in one class so that the
 * other threads (block registry, recipes, power) can find what exists. Names follow BTW CE (snake_case).
 */
public final class MachineRegistry {
    private MachineRegistry() {
    }

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, BtcfInfo.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, BtcfInfo.MOD_ID);

    private static BlockBehaviour.Properties stone(float hardness) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(hardness).sound(SoundType.STONE);
    }

    private static BlockBehaviour.Properties wood(float hardness) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(hardness).sound(SoundType.WOOD);
    }

    private static <B extends Block> RegistryObject<B> block(String name, Supplier<B> factory) {
        RegistryObject<B> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    // Hardness values are the ones read from BTW CE (data/blocks.json): millstone 3.5, turntable 2.0, saw 2.0, hopper 2.0,
    // block dispenser 3.5, detector 3.5, lens 3.5, buddy 3.5, light block 0.4.
    public static final RegistryObject<MillstoneBlock> MILLSTONE = block("millstone", () -> new MillstoneBlock(stone(3.5F)));
    public static final RegistryObject<SawBlock> SAW = block("saw", () -> new SawBlock(wood(2.0F)));
    public static final RegistryObject<TurntableBlock> TURNTABLE = block("turntable", () -> new TurntableBlock(stone(2.0F)));
    public static final RegistryObject<MechanicalHopperBlock> HOPPER = block("hopper", () -> new MechanicalHopperBlock(wood(2.0F).noOcclusion()));
    public static final RegistryObject<BlockDispenserBlock> BLOCK_DISPENSER =
            block("block_dispenser", () -> new BlockDispenserBlock(stone(3.5F)));
    public static final RegistryObject<DetectorBlock> DETECTOR_BLOCK = block("detector_block", () -> new DetectorBlock(stone(3.5F)));
    public static final RegistryObject<LensBlock> LENS = block("lens", () -> new LensBlock(stone(3.5F)));
    public static final RegistryObject<BuddyBlock> BUDDY_BLOCK = block("buddy_block", () -> new BuddyBlock(stone(3.5F)));
    public static final RegistryObject<LightBlock> LIGHT_BLOCK = block("light_block", () -> new LightBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.4F).sound(SoundType.GLASS)
                    .lightLevel(s -> s.getValue(LightBlock.LIT) ? 15 : 0)));
    /** Invisible helper block, no item. Placed by detector blocks and lens beams. */
    public static final RegistryObject<DetectorLogicBlock> DETECTOR_LOGIC = BLOCKS.register("detector_logic",
            () -> new DetectorLogicBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).noCollission().noOcclusion()
                    .strength(0.0F).replaceable().noLootTable().pushReaction(PushReaction.DESTROY)
                    .lightLevel(s -> s.getValue(DetectorLogicBlock.LIT) ? 15 : 0)));

    public static final RegistryObject<BlockEntityType<MillstoneBlockEntity>> MILLSTONE_BE = BLOCK_ENTITIES.register("millstone",
            () -> BlockEntityType.Builder.of(MillstoneBlockEntity::new, MILLSTONE.get()).build(null));
    public static final RegistryObject<BlockEntityType<TurntableBlockEntity>> TURNTABLE_BE = BLOCK_ENTITIES.register("turntable",
            () -> BlockEntityType.Builder.of(TurntableBlockEntity::new, TURNTABLE.get()).build(null));
    public static final RegistryObject<BlockEntityType<MechanicalHopperBlockEntity>> HOPPER_BE = BLOCK_ENTITIES.register("hopper",
            () -> BlockEntityType.Builder.of(MechanicalHopperBlockEntity::new, HOPPER.get()).build(null));
    public static final RegistryObject<BlockEntityType<BlockDispenserBlockEntity>> BLOCK_DISPENSER_BE =
            BLOCK_ENTITIES.register("block_dispenser",
                    () -> BlockEntityType.Builder.of(BlockDispenserBlockEntity::new, BLOCK_DISPENSER.get()).build(null));

    private static final Map<MachineMenuKind, RegistryObject<MenuType<MachineMenu>>> MENU_TYPES = new EnumMap<>(MachineMenuKind.class);
    private static final Map<MachineRecipeKind, RegistryObject<RecipeType<MachineRecipe>>> TYPES = new EnumMap<>(MachineRecipeKind.class);
    private static final Map<MachineRecipeKind, RegistryObject<RecipeSerializer<MachineRecipe>>> SERIALIZERS =
            new EnumMap<>(MachineRecipeKind.class);

    static {
        for (MachineMenuKind kind : MachineMenuKind.values()) {
            MENU_TYPES.put(kind, MENUS.register(kind.id, () -> IForgeMenuType.create(
                    (id, inv, buf) -> new MachineMenu(menuType(kind), id, inv, kind))));
        }
        for (MachineRecipeKind kind : MachineRecipeKind.values()) {
            TYPES.put(kind, RECIPE_TYPES.register(kind.id, () -> new RecipeType<MachineRecipe>() {
                @Override
                public String toString() {
                    return BtcfInfo.MOD_ID + ":" + kind.id;
                }
            }));
            SERIALIZERS.put(kind, RECIPE_SERIALIZERS.register(kind.id, () -> new MachineRecipeSerializer(kind)));
        }
    }

    public static MenuType<MachineMenu> menuType(MachineMenuKind kind) {
        return MENU_TYPES.get(kind).get();
    }

    public static RecipeType<MachineRecipe> recipeType(MachineRecipeKind kind) {
        return TYPES.get(kind).get();
    }

    public static RecipeSerializer<MachineRecipe> serializer(MachineRecipeKind kind) {
        return SERIALIZERS.get(kind).get();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(BtcfInfo.MOD_ID, path);
    }

    /** Call once from the mod constructor. */
    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        modBus.addListener(MachineRegistry::fillTabs);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(PistonPacking::onPistonPost);
    }

    private static void fillTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(DETECTOR_BLOCK.get());
            event.accept(BUDDY_BLOCK.get());
            event.accept(LENS.get());
            event.accept(LIGHT_BLOCK.get());
            event.accept(BLOCK_DISPENSER.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MILLSTONE.get());
            event.accept(SAW.get());
            event.accept(TURNTABLE.get());
            event.accept(HOPPER.get());
        }
    }
}
