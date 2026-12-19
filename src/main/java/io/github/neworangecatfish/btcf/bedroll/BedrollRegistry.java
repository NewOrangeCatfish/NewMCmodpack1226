package io.github.neworangecatfish.btcf.bedroll;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The bedroll: block {@code btcf:bedroll_block} (BTW name bedroll, in EXTERNAL_BLOCKS of tools/gen_registry.py,
 * assets from tools/gen_bedroll_assets.py) and the item {@code btcf:bedroll}, overridden to a vanilla BedItem so it
 * lays both halves.
 */
public final class BedrollRegistry {
    private BedrollRegistry() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);

    public static final RegistryObject<Block> BEDROLL = BLOCKS.register("bedroll_block", () -> new BedrollBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).sound(SoundType.WOOL).strength(0.1F).noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));

    public static void register(IEventBus bus) {
        BtcfItems.overrideFactory("bedroll", p -> new BedItem(BEDROLL.get(), p));
        BLOCKS.register(bus);
    }
}
