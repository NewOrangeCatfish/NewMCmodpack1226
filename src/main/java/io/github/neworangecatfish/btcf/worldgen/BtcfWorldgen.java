package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Registrations owned by the worldgen port: the third strata block and the two custom features. It listens to the
 * registry events itself so no shared file (BtcfMod) has to change. Worldgen JSON lives in
 * {@code data/btcf/worldgen} and {@code data/btcf/forge}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BtcfWorldgen {
    /**
     * The third strata block: deeper and harder than deepslate. Placeholder stats (inferred), see docs/threads/port-worldgen.md.
     * Created inside the registry event (a Block made earlier, at class load, hits a frozen registry); null before that.
     */
    public static Block DEEP_STRATA_STONE;
    public static Item DEEP_STRATA_STONE_ITEM;
    public static Feature<StrataConfig> STRATA_FEATURE;
    public static Feature<OreConfiguration> EXPOSED_ORE_FEATURE;

    private BtcfWorldgen() {}

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.BLOCKS, h -> {
            DEEP_STRATA_STONE = new Block(BlockBehaviour.Properties.copy(Blocks.DEEPSLATE)
                    .strength(5.0F, 8.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops());
            h.register(WorldgenIds.DEEP_STRATA_STONE, DEEP_STRATA_STONE);
        });
        event.register(ForgeRegistries.Keys.ITEMS, h -> {
            DEEP_STRATA_STONE_ITEM = new BlockItem(DEEP_STRATA_STONE, new Item.Properties());
            h.register(WorldgenIds.DEEP_STRATA_STONE, DEEP_STRATA_STONE_ITEM);
        });
        event.register(Registries.FEATURE, h -> {
            STRATA_FEATURE = new StrataFeature();
            EXPOSED_ORE_FEATURE = new ExposedOreFeature();
            h.register(WorldgenIds.STRATA_FEATURE, STRATA_FEATURE);
            h.register(WorldgenIds.EXPOSED_ORE_FEATURE, EXPOSED_ORE_FEATURE);
        });
    }

    @SubscribeEvent
    public static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(DEEP_STRATA_STONE_ITEM);
        }
    }
}
