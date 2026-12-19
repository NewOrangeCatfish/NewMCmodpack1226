package io.github.neworangecatfish.btcf.log;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.function.Supplier;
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

    private static final MapColor[] COLORS = {MapColor.WOOD, MapColor.PODZOL, MapColor.SAND, MapColor.DIRT};

    @SuppressWarnings("unchecked")
    public static final RegistryObject<Block>[] STUMPS = new RegistryObject[LogChewing.WOODS.length];

    static {
        for (int i = 0; i < STUMPS.length; i++) {
            final int wood = i;
            Supplier<Block> s = () -> new StumpBlock(BlockBehaviour.Properties.of().mapColor(COLORS[wood]).strength(2.0F)
                    .sound(SoundType.WOOD).ignitedByLava().requiresCorrectToolForDrops(), wood);
            STUMPS[i] = BLOCKS.register(LogChewing.WOODS[i] + "_stump", s);
        }
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
