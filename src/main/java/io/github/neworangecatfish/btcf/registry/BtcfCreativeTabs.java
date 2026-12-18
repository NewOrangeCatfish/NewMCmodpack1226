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
                        return names.isEmpty() ? ItemStack.EMPTY : new ItemStack(BtcfItems.get(names.get(0)));
                    })
                    .displayItems((params, output) -> {
                        for (String n : content().get(tab)) output.accept(BtcfItems.get(n));
                    })
                    .build());
        }
    }
}
