package io.github.neworangecatfish.btcf.registry;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.sounds.SoundEvent;
import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The central registry holder for btcf. Other threads add their own entries here:
 * <ul>
 *   <li>a new block or item: {@code BtcfRegistries.BLOCKS.register("name", () -> ...)} (also fine in their own class,
 *       as long as the class is loaded before {@link #register(IEventBus)} runs, for example from the mod constructor);</li>
 *   <li>a new behaviour for a block that this registry already creates from the spec: call
 *       {@link BtcfBlocks#overrideFactory(String, java.util.function.Function)} from the mod constructor.</li>
 * </ul>
 */
public final class BtcfRegistries {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, BtcfInfo.MOD_ID);

    public static final DeferredRegister<net.minecraft.world.level.storage.loot.predicates.LootItemConditionType> LOOT_CONDITIONS =
            DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, BtcfInfo.MOD_ID);
    static {
        LOOT_CONDITIONS.register("correct_tool", () -> io.github.neworangecatfish.btcf.loot.CorrectToolCondition.TYPE);
        LOOT_CONDITIONS.register("tool_can_harvest", () -> io.github.neworangecatfish.btcf.loot.ToolCanHarvestCondition.TYPE);
    }

    private static final Logger LOGGER = LogUtils.getLogger();

    private BtcfRegistries() {}

    /** Called once from the mod constructor. Loads the spec-driven registrars first so they fill the registers. */
    public static void register(IEventBus bus) {
        BtcfSounds.init();
        BtcfBlocks.init();
        BtcfItems.init();
        BtcfCreativeTabs.init();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        SOUND_EVENTS.register(bus);
        CREATIVE_TABS.register(bus);
        LOOT_CONDITIONS.register(bus);
        io.github.neworangecatfish.btcf.worldgen_gate.Registration.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            io.github.neworangecatfish.btcf.laddertest.LadderTest.registerSorting(); // TEST BRANCH ONLY
            BtcfTiers.registerSorting();
            LOGGER.info("{} blocks got BTW fire chances", BtcfFlammability.apply());
        }));
        MinecraftForge.EVENT_BUS.addListener((FurnaceFuelBurnTimeEvent e) -> {
            int t = BtcfItems.burnTime(e.getItemStack().getItem());
            if (t >= 0) e.setBurnTime(t);
        });
        LOGGER.info("{} registry: {} blocks, {} items from the BTW spec", BtcfInfo.MOD_ID,
                RegistrySpec.blocks().blocks.size(), RegistrySpec.items().items.size());
    }
}
