package io.github.neworangecatfish.btcf.create.kinetic;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.create.CreateNumbers;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * New blocks that only exist when Create is installed: the stone and the andesite hand crank and the kinetic dynamo.
 * This class touches Create types, so it is only ever loaded through {@code CreateBootstrap} behind a Create check.
 */
public final class CreateRegistry {
    private CreateRegistry() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);

    private static <B extends Block> RegistryObject<B> block(String name, Supplier<B> factory) {
        RegistryObject<B> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    public static final RegistryObject<BtcfCrankBlock> STONE_HAND_CRANK = block("stone_hand_crank", () -> new BtcfCrankBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.0F).sound(SoundType.STONE).noOcclusion(),
            CreateNumbers.STONE_CRANK_RPM, CreateNumbers.STONE_CRANK_EXHAUSTION, () -> CreateRegistry.CRANK_BE.get()));
    public static final RegistryObject<BtcfCrankBlock> ANDESITE_HAND_CRANK = block("andesite_hand_crank", () -> new BtcfCrankBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.0F).sound(SoundType.STONE).noOcclusion(),
            CreateNumbers.ANDESITE_CRANK_RPM, -1.0F, () -> CreateRegistry.CRANK_BE.get()));
    public static final RegistryObject<KineticDynamoBlock> KINETIC_DYNAMO = block("kinetic_dynamo", () -> new KineticDynamoBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion()));

    public static final RegistryObject<BlockEntityType<BtcfCrankBlockEntity>> CRANK_BE = BLOCK_ENTITIES.register("hand_crank_create",
            () -> BlockEntityType.Builder.of((pos, state) -> new BtcfCrankBlockEntity(CreateRegistry.CRANK_BE.get(), pos, state),
                    STONE_HAND_CRANK.get(), ANDESITE_HAND_CRANK.get()).build(null));
    public static final RegistryObject<BlockEntityType<KineticDynamoBlockEntity>> DYNAMO_BE = BLOCK_ENTITIES.register("kinetic_dynamo",
            () -> BlockEntityType.Builder.of((pos, state) -> new KineticDynamoBlockEntity(CreateRegistry.DYNAMO_BE.get(), pos, state),
                    KINETIC_DYNAMO.get()).build(null));

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        bus.addListener(CreateRegistry::fillTabs);
    }

    private static void fillTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(STONE_HAND_CRANK.get());
            event.accept(ANDESITE_HAND_CRANK.get());
            event.accept(KINETIC_DYNAMO.get());
        }
    }
}
