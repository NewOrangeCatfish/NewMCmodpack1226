package io.github.neworangecatfish.btcf.log;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Stump logs ({@code btcf:oak_stump} and so on): the base trunk block of grown trees. They have no item. */
public final class LogRegistry {
    private LogRegistry() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);

    private static final MapColor[] COLORS = {MapColor.WOOD, MapColor.PODZOL, MapColor.SAND, MapColor.DIRT,
            MapColor.COLOR_ORANGE, MapColor.COLOR_BROWN, MapColor.COLOR_RED, MapColor.TERRACOTTA_PINK};

    @SuppressWarnings("unchecked")
    public static final RegistryObject<Block>[] STUMPS = new RegistryObject[LogChewing.ALL_WOODS.length];

    static {
        for (int i = 0; i < STUMPS.length; i++) {
            final int wood = i;
            Supplier<Block> s = () -> new StumpBlock(BlockBehaviour.Properties.of().mapColor(COLORS[wood]).strength(2.0F)
                    .sound(SoundType.WOOD).ignitedByLava().requiresCorrectToolForDrops(), wood);
            STUMPS[i] = BLOCKS.register(LogChewing.ALL_WOODS[i] + "_stump", s);
        }
        // Chewed logs, log spikes and bark of the woods 1.7 to 1.20 added (the four BTW woods come from the spec, see BtcfBlocks).
        // These blocks have no item: a chewed log only comes from chewing, like the stumps.
        for (String w : LogChewing.MODERN_WOODS) {
            BLOCKS.register(w + "_chewed_log", () -> new ChewedLogBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(2.0F, 2.0F).sound(SoundType.WOOD).ignitedByLava().noOcclusion()));
            BLOCKS.register(w + "_log_spike", () -> new LogSpikeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(2.0F, 2.0F).sound(SoundType.WOOD).ignitedByLava().noOcclusion()));
            ITEMS.register(w + "_bark", () -> new Item(new Item.Properties()));
        }
    }

    /** Furnace burn time of a modern bark: kindling, like the BTW barks (25). */
    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.FORGE)
    public static final class BarkFuel {
        private BarkFuel() {}

        @net.minecraftforge.eventbus.api.SubscribeEvent
        public static void onBurnTime(net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent e) {
            var key = ForgeRegistries.ITEMS.getKey(e.getItemStack().getItem());
            if (key == null || !BtcfInfo.MOD_ID.equals(key.getNamespace())) return;
            for (String w : LogChewing.MODERN_WOODS) if (key.getPath().equals(w + "_bark")) e.setBurnTime(25);
        }
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
