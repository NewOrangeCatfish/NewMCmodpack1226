package io.github.neworangecatfish.btcf.power;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.create.CreateCompat;
import io.github.neworangecatfish.btcf.create.kinetic.CreateMachines;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registry of everything the power package adds. Call {@link #register(IEventBus)} from the mod constructor. */
public final class PowerRegistry {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BtcfInfo.MOD_ID);

    private static BlockBehaviour.Properties wood(float hardness) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(hardness).sound(SoundType.WOOD).noOcclusion();
    }

    // Blocks (hardness 2.0 for all, from data/blocks.json)
    public static final RegistryObject<Block> AXLE = BLOCKS.register("axle", () -> new AxleBlock(wood(2.0f), false));
    public static final RegistryObject<Block> POWERED_AXLE = BLOCKS.register("powered_axle", () -> new AxleBlock(wood(2.0f), true));
    public static final RegistryObject<Block> GEAR_BOX = BLOCKS.register("gear_box", () -> new GearBoxBlock(wood(2.0f)));
    public static final RegistryObject<Block> REDSTONE_CLUTCH = BLOCKS.register("redstone_clutch", () -> new RedstoneClutchBlock(wood(2.0f)));
    public static final RegistryObject<Block> HAND_CRANK = BLOCKS.register("hand_crank", () -> new HandCrankBlock(wood(0.5f)));
    public static final RegistryObject<Block> MECHANICAL_INDICATOR = BLOCKS.register("mechanical_indicator",
            () -> new MechanicalIndicatorBlock(wood(2.0f).lightLevel(s -> s.getValue(MechanicalConsumerBlock.POWERED) ? 8 : 0)));

    public static final RegistryObject<Block> ROPE = BLOCKS.register("rope",
            () -> new RopeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.5f).sound(SoundType.WOOL).noOcclusion().noCollission()));
    public static final RegistryObject<Block> ANCHOR = BLOCKS.register("anchor",
            () -> new AnchorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0f).sound(SoundType.STONE)));
    public static final RegistryObject<Block> PLATFORM = BLOCKS.register("platform",
            () -> new PlatformBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0f).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> PULLEY = BLOCKS.register("pulley", () -> CreateCompat.loaded() ? CreateMachines.pulley(wood(2.0f)) : new PulleyBlock(wood(2.0f)));

    // Items
    public static final RegistryObject<Item> AXLE_ITEM = ITEMS.register("axle", () -> new BlockItem(AXLE.get(), new Item.Properties()));
    public static final RegistryObject<Item> GEAR_BOX_ITEM = ITEMS.register("gear_box", () -> new BlockItem(GEAR_BOX.get(), new Item.Properties()));
    public static final RegistryObject<Item> REDSTONE_CLUTCH_ITEM = ITEMS.register("redstone_clutch", () -> new BlockItem(REDSTONE_CLUTCH.get(), new Item.Properties()));
    public static final RegistryObject<Item> HAND_CRANK_ITEM = ITEMS.register("hand_crank", () -> new BlockItem(HAND_CRANK.get(), new Item.Properties()));
    public static final RegistryObject<Item> MECHANICAL_INDICATOR_ITEM = ITEMS.register("mechanical_indicator", () -> new BlockItem(MECHANICAL_INDICATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> PULLEY_ITEM = ITEMS.register("pulley", () -> new BlockItem(PULLEY.get(), new Item.Properties()));
    public static final RegistryObject<Item> ANCHOR_ITEM = ITEMS.register("anchor", () -> new BlockItem(ANCHOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> PLATFORM_ITEM = ITEMS.register("platform", () -> new BlockItem(PLATFORM.get(), new Item.Properties()));
    // Items the power rules need. If the items thread registers the same ids, keep one registration (delete these three lines).
    public static final RegistryObject<Item> ROPE_ITEM = ITEMS.register("rope", () -> new RopeItem(new Item.Properties()));
    public static final RegistryObject<Item> HEMP_FIBERS = ITEMS.register("hemp_fibers", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SAW_DUST = ITEMS.register("saw_dust", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GEAR = ITEMS.register("gear", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SAIL = ITEMS.register("sail", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WINDMILL = ITEMS.register("windmill", () -> new MillItem(new Item.Properties().stacksTo(1), MillItem.Kind.WIND));
    public static final RegistryObject<Item> VERTICAL_WINDMILL = ITEMS.register("vertical_windmill", () -> new MillItem(new Item.Properties().stacksTo(1), MillItem.Kind.VERTICAL_WIND));
    public static final RegistryObject<Item> WATER_WHEEL = ITEMS.register("water_wheel", () -> new MillItem(new Item.Properties().stacksTo(1), MillItem.Kind.WATER));

    // Entities
    public static final RegistryObject<EntityType<WindMillEntity>> WINDMILL_ENTITY = ENTITIES.register("windmill",
            () -> EntityType.Builder.<WindMillEntity>of(WindMillEntity::new, MobCategory.MISC).sized(12.8f, 12.8f)
                    .fireImmune().clientTrackingRange(10).updateInterval(20).build("windmill"));
    public static final RegistryObject<EntityType<VerticalWindMillEntity>> VERTICAL_WINDMILL_ENTITY = ENTITIES.register("vertical_windmill",
            () -> EntityType.Builder.<VerticalWindMillEntity>of(VerticalWindMillEntity::new, MobCategory.MISC).sized(8.8f, 6.8f)
                    .fireImmune().clientTrackingRange(10).updateInterval(20).build("vertical_windmill"));
    public static final RegistryObject<EntityType<WaterWheelEntity>> WATER_WHEEL_ENTITY = ENTITIES.register("water_wheel",
            () -> EntityType.Builder.<WaterWheelEntity>of(WaterWheelEntity::new, MobCategory.MISC).sized(4.8f, 4.8f)
                    .fireImmune().clientTrackingRange(10).updateInterval(20).build("water_wheel"));

    public static final RegistryObject<EntityType<MovingPlatformEntity>> MOVING_PLATFORM_ENTITY = ENTITIES.register("moving_platform",
            () -> EntityType.Builder.<MovingPlatformEntity>of(MovingPlatformEntity::new, MobCategory.MISC).sized(0.98f, 0.98f)
                    .fireImmune().clientTrackingRange(10).updateInterval(1).build("moving_platform"));

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);
    public static final RegistryObject<BlockEntityType<PulleyBlockEntity>> PULLEY_ENTITY_TYPE = BLOCK_ENTITIES.register("pulley",
            () -> CreateCompat.loaded() ? CreateMachines.<PulleyBlockEntity>pulleyType() : BlockEntityType.Builder.of(PulleyBlockEntity::new, PULLEY.get()).build(null));

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, BtcfInfo.MOD_ID);
    public static final RegistryObject<MenuType<PulleyMenu>> PULLEY_MENU = MENUS.register("pulley",
            () -> IForgeMenuType.create((id, inv, buf) -> new PulleyMenu(id, inv, buf.readBlockPos())));

    private PowerRegistry() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(PowerRegistry::onCreativeTab);
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent e) {
        // With Create the BTW axle network is replaced (recipes off, hidden here; the blocks stay registered for old worlds).
        boolean create = io.github.neworangecatfish.btcf.create.CreateCompat.loaded();
        if (e.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            if (!create) {
                e.accept(AXLE_ITEM);
                e.accept(GEAR_BOX_ITEM);
                e.accept(REDSTONE_CLUTCH_ITEM);
                e.accept(HAND_CRANK_ITEM);
            }
            e.accept(MECHANICAL_INDICATOR_ITEM);
            e.accept(PULLEY_ITEM);
            e.accept(ANCHOR_ITEM);
            e.accept(PLATFORM_ITEM);
        } else if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            e.accept(GEAR);
            e.accept(SAIL);
            e.accept(ROPE_ITEM);
            e.accept(HEMP_FIBERS);
            e.accept(SAW_DUST);
        } else if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            if (!create) {
                e.accept(WINDMILL);
                e.accept(VERTICAL_WINDMILL);
                e.accept(WATER_WHEEL);
            }
        }
    }
}
