package io.github.neworangecatfish.btcf.tinkers;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;
import slimeknights.tconstruct.library.tools.part.PartCastItem;
import slimeknights.tconstruct.library.tools.part.ToolPartItem;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.tools.TinkerToolParts;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.stats.HeadMaterialStats;

import java.util.function.Consumer;

/**
 * Items btcf adds to Tinkers' Construct: the shovel head (a normal head part, so every material that has head stats
 * works), the shovel (head, handle, binding, like the pickaxe, NOT the mattock), and the gold, sand and red sand casts of
 * the shovel head. Tool stats are data: {@code data/btcf/tinkering/tool_definitions/shovel.json}. Materials are data too
 * (blood, dragon bone), see docs/TINKERS_JAVA.md. Only registered when Tinkers' Construct is loaded.
 */
final class TinkersRegistry {
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);

    /** Created at class load, before the tool data is read (Tinkers reads it on world load). */
    static final ToolDefinition SHOVEL_DEFINITION = ToolDefinition.create(new ResourceLocation(BtcfInfo.MOD_ID, "shovel"));

    static final RegistryObject<ToolPartItem> SHOVEL_HEAD = ITEMS.register("shovel_head",
            () -> new ToolPartItem(new Item.Properties(), HeadMaterialStats.ID));
    static final RegistryObject<ModifiableItem> SHOVEL = ITEMS.register("shovel",
            () -> new ModifiableItem(new Item.Properties().stacksTo(1), SHOVEL_DEFINITION));
    static final RegistryObject<Item> SHOVEL_HEAD_GOLD_CAST = ITEMS.register("shovel_head_cast",
            () -> new PartCastItem(new Item.Properties(), SHOVEL_HEAD::get));
    static final RegistryObject<Item> SHOVEL_HEAD_SAND_CAST = ITEMS.register("shovel_head_sand_cast",
            () -> new PartCastItem(new Item.Properties(), SHOVEL_HEAD::get));
    static final RegistryObject<Item> SHOVEL_HEAD_RED_SAND_CAST = ITEMS.register("shovel_head_red_sand_cast",
            () -> new PartCastItem(new Item.Properties(), SHOVEL_HEAD::get));

    private TinkersRegistry() {}

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        LadderFluids.register(bus);
        bus.addListener(TinkersRegistry::creativeTabs);
    }

    /** Puts the new items into the Tinkers tabs, next to their relatives (the tab content is built from the tab keys). */
    private static void creativeTabs(BuildCreativeModeTabContentsEvent event) {
        Consumer<ItemStack> out = event::accept;
        if (event.getTabKey() == TinkerToolParts.tabToolParts.getKey()) {
            SHOVEL_HEAD.get().addVariants(out, "");
        } else if (event.getTabKey() == TinkerTools.tabTools.getKey()) {
            ToolBuildHandler.addVariants(out, SHOVEL.get(), "");
        } else if (event.getTabKey() == TinkerSmeltery.tabSmeltery.getKey()) {
            event.accept(SHOVEL_HEAD_GOLD_CAST);
            event.accept(SHOVEL_HEAD_SAND_CAST);
            event.accept(SHOVEL_HEAD_RED_SAND_CAST);
        }
    }

}
