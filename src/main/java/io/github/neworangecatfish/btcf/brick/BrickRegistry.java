package io.github.neworangecatfish.btcf.brick;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Sun-baked bricks (Getting Started): {@code btcf:placed_unfired_crude_brick} (dries in sunlight) and
 * {@code btcf:placed_brick}. Their BTW names are in EXTERNAL_BLOCKS of tools/gen_registry.py. Assets come from
 * tools/gen_brick_assets.py. The item {@code unfired_crude_brick} (spec item) is overridden to place the block.
 */
public final class BrickRegistry {
    private BrickRegistry() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);

    private static BlockBehaviour.Properties props(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).instabreak().sound(sound).noOcclusion().noCollission()
                .pushReaction(PushReaction.DESTROY);
    }

    public static final RegistryObject<Block> PLACED_UNFIRED_CRUDE_BRICK = BLOCKS.register("placed_unfired_crude_brick",
            () -> new CrudeBrickBlock(props(MapColor.CLAY, SoundType.GRAVEL)));
    public static final RegistryObject<Block> PLACED_BRICK = BLOCKS.register("placed_brick",
            () -> new FiredBrickBlock(props(MapColor.COLOR_RED, SoundType.STONE)));
    public static final RegistryObject<BlockEntityType<CrudeBrickBlockEntity>> CRUDE_BRICK_BE = BLOCK_ENTITIES.register("crude_brick",
            () -> BlockEntityType.Builder.of(CrudeBrickBlockEntity::new, PLACED_UNFIRED_CRUDE_BRICK.get()).build(null));

    public static Item crudeBrickItem() {
        return BtcfItems.get("unfired_crude_brick");
    }

    /** Install the item override. Call from the mod constructor before the registry event. */
    public static void register(IEventBus bus) {
        BtcfItems.overrideFactory("unfired_crude_brick", p -> new BlockItem(PLACED_UNFIRED_CRUDE_BRICK.get(), p));
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
    }
}
