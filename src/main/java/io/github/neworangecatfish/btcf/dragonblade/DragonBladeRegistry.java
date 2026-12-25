package io.github.neworangecatfish.btcf.dragonblade;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The element dragon bone blades (owner, 2026-12-25) and what they are made of. Items and the Storm Capacitor are always
 * registered; their recipes are in the data pack {@code btcf_techtree} and need both Mekanism and Ice and Fire.
 */
public final class DragonBladeRegistry {
    private DragonBladeRegistry() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);

    public static final RegistryObject<Item> CONDENSED_DRAGON_BONE = ITEMS.register("condensed_dragon_bone", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SPARK_CHARGE = ITEMS.register("spark_charge", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> EMBER_CHARGE = ITEMS.register("ember_charge", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> RIME_CHARGE = ITEMS.register("rime_charge", () -> new Item(new Item.Properties()));

    public static final RegistryObject<DragonBladeItem> SPARK_BLADE = registerBlade("spark_dragon_blade", BladeElement.SPARK);
    public static final RegistryObject<DragonBladeItem> EMBER_BLADE = registerBlade("ember_dragon_blade", BladeElement.EMBER);
    public static final RegistryObject<DragonBladeItem> RIME_BLADE = registerBlade("rime_dragon_blade", BladeElement.RIME);

    public static final RegistryObject<StormCapacitorBlock> STORM_CAPACITOR = BLOCKS.register("storm_capacitor", () -> new StormCapacitorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL)
                    .lightLevel(s -> s.getValue(StormCapacitorBlock.CHARGED) ? 7 : 0)));
    public static final RegistryObject<Item> STORM_CAPACITOR_ITEM = ITEMS.register("storm_capacitor",
            () -> new BlockItem(STORM_CAPACITOR.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<StormCapacitorBlockEntity>> CAPACITOR_BE = BLOCK_ENTITIES.register("storm_capacitor",
            () -> BlockEntityType.Builder.of(StormCapacitorBlockEntity::new, STORM_CAPACITOR.get()).build(null));

    private static RegistryObject<DragonBladeItem> registerBlade(String name, BladeElement element) {
        return ITEMS.register(name, () -> new DragonBladeItem(element, new Item.Properties().rarity(Rarity.RARE)));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        bus.addListener(DragonBladeRegistry::fillTabs);
        MinecraftForge.EVENT_BUS.register(new DragonBladeEvents());
        MinecraftForge.EVENT_BUS.register(new StormStrikes());
    }

    private static void fillTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(SPARK_BLADE);
            event.accept(EMBER_BLADE);
            event.accept(RIME_BLADE);
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(CONDENSED_DRAGON_BONE);
            event.accept(SPARK_CHARGE);
            event.accept(EMBER_CHARGE);
            event.accept(RIME_CHARGE);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(STORM_CAPACITOR_ITEM);
        }
    }
}
