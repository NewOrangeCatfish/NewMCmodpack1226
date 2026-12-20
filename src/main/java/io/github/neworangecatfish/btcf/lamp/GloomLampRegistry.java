package io.github.neworangecatfish.btcf.lamp;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.lamp.GloomLampRules;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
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
 * {@code btcf:gloom_lamp}. The block is always registered (so worlds never lose it); its recipe exists only with Mekanism
 * (data pack {@code btcf_techtree}, condition mod_loaded mekanism). Assets are hand written in assets/btcf.
 */
public final class GloomLampRegistry {
    private GloomLampRegistry() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);

    public static final RegistryObject<GloomLampBlock> GLOOM_LAMP = BLOCKS.register("gloom_lamp", () -> new GloomLampBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL)
                    .lightLevel(s -> s.getValue(GloomLampBlock.LIT) ? GloomLampRules.LIGHT_LEVEL : 0)));
    public static final RegistryObject<Item> GLOOM_LAMP_ITEM = ITEMS.register("gloom_lamp",
            () -> new BlockItem(GLOOM_LAMP.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<GloomLampBlockEntity>> LAMP_BE = BLOCK_ENTITIES.register("gloom_lamp",
            () -> BlockEntityType.Builder.of(GloomLampBlockEntity::new, GLOOM_LAMP.get()).build(null));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        bus.addListener(GloomLampRegistry::fillTabs);
        MinecraftForge.EVENT_BUS.register(new GloomLampEvents());
    }

    private static void fillTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(GLOOM_LAMP.get());
        }
    }
}
