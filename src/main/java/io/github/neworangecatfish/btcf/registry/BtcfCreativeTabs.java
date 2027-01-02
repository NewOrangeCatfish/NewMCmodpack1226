package io.github.neworangecatfish.btcf.registry;

import io.github.neworangecatfish.btcf.registry.spec.RegistrySpec;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Creative tabs, from the BTW creative tab of each record (building, decoration, mechanical, transport, misc, food,
 * tools, combat, materials). Records without a tab go to misc, unless they are hidden in recipe viewers.
 */
public final class BtcfCreativeTabs {
    public static final List<String> TABS = List.of("building", "decoration", "mechanical", "transport", "misc",
            "food", "tools", "combat", "materials");
    private static final Map<String, List<String>> CONTENT = new LinkedHashMap<>();

    private BtcfCreativeTabs() {}

    /**
     * Items registered by feature code (power, heat, End Game, worldgen) rather than from the spec: they have no spec tab, so
     * nothing listed them in any creative tab. Names that are not registered are skipped. tab name -> item names.
     */
    private static final Map<String, List<String>> EXTERNAL = Map.of(
            "mechanical", List.of("hand_crank", "axle", "gear_box", "redstone_clutch", "gear", "windmill", "vertical_windmill",
                    "water_wheel", "pulley", "anchor", "platform", "rope", "mechanical_indicator", "hibachi", "bellows", "campfire",
                    "kiln", "loose_brick", "oven", "loose_oven", "grout_block", "cauldron", "crucible", "soulforge"),
            "transport", List.of("sail"),
            "building", List.of("deep_strata_coal_ore", "deep_strata_copper_ore", "deep_strata_diamond_ore", "deep_strata_emerald_ore",
                    "deep_strata_gold_ore", "deep_strata_iron_ore", "deep_strata_lapis_ore", "deep_strata_redstone_ore",
                    "tin_ore", "deepslate_tin_ore", "deep_iron_ore", "manganese_ore", "mithril_ore", "ardite_ore", "adamantium_ore"),
            "materials", List.of("hemp_fibers", "saw_dust", "raw_tin", "raw_deep_iron", "raw_manganese", "raw_mithril", "raw_ardite",
                    "raw_adamantium", "tin_ingot", "bronze_ingot", "deep_iron_ingot", "manganese_ingot", "mithril_ingot", "ardite_ingot",
                    "adamantium_ingot"),
            "misc", List.of("beacon", "infused_skull"));

    private static void acceptExternal(String tab, net.minecraft.world.item.CreativeModeTab.Output output) {
        for (String n : EXTERNAL.getOrDefault(tab, List.of())) {
            net.minecraft.world.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                    new net.minecraft.resources.ResourceLocation(io.github.neworangecatfish.btcf.BtcfInfo.MOD_ID, n));
            if (item != null && item != net.minecraft.world.item.Items.AIR) output.accept(item);
        }
    }

    /** Item names in a tab, blocks first. Pure spec data, so tests can call it. */
    public static synchronized Map<String, List<String>> content() {
        if (CONTENT.isEmpty()) {
            for (String t : TABS) CONTENT.put(t, new ArrayList<>());
            for (RegistrySpec.BlockSpec b : RegistrySpec.blocks().blocks) {
                if (b.hidden) continue;
                CONTENT.get(b.tab == null ? "misc" : b.tab).add(b.blockItem != null ? b.blockItem : b.name);
            }
            for (RegistrySpec.ItemSpec i : RegistrySpec.items().items) {
                if (RegistrySpec.blocks().blocks.stream().anyMatch(b -> i.name.equals(b.blockItem)) && i.tab == null) continue;
                List<String> list = CONTENT.get(i.tab == null ? "misc" : i.tab);
                if (!list.contains(i.name)) list.add(i.name);
            }
        }
        return CONTENT;
    }

    static void init() {
        for (String tab : TABS) {
            BtcfRegistries.CREATIVE_TABS.register(tab, () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.btcf." + tab))
                    .icon(() -> {
                        List<String> names = content().get(tab);
                        if (!names.isEmpty()) return new ItemStack(BtcfItems.get(names.get(0)));
                        for (String n : EXTERNAL.getOrDefault(tab, List.of())) {
                            net.minecraft.world.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                                    new net.minecraft.resources.ResourceLocation(io.github.neworangecatfish.btcf.BtcfInfo.MOD_ID, n));
                            if (item != null && item != net.minecraft.world.item.Items.AIR) return new ItemStack(item);
                        }
                        return ItemStack.EMPTY;
                    })
                    .displayItems((params, output) -> {
                        for (String n : content().get(tab)) output.accept(BtcfItems.get(n));
                        acceptExternal(tab, output);
                    })
                    .build());
        }
    }
}
