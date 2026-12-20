package io.github.neworangecatfish.btcf.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Locked-recipe hints. Items whose recipe an era gate adds or moves (Create, Mekanism, Ice and Fire, the Gloom Lamp) get a
 * tooltip: "Recipe locked: Post-Wither", then what they need or what opens them. JEI shows item tooltips too, so it shows the
 * same lines. Data: assets/btcf/techtree_hints.json, written by tools/gen_tech_hints.py from techtree/spec/gates.json.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TechTreeHints {
    private TechTreeHints() {}

    private record Hint(String era, List<String> needs) {}

    private static final ResourceLocation FILE = new ResourceLocation(BtcfInfo.MOD_ID, "techtree_hints.json");
    private static Map<String, Hint> hints;

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Reload {
        private Reload() {}

        @SubscribeEvent
        public static void onRegister(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> hints = load(rm));
        }
    }

    static Map<String, Hint> load(ResourceManager rm) {
        Map<String, Hint> out = new HashMap<>();
        try (Reader r = new InputStreamReader(rm.getResourceOrThrow(FILE).open(), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            for (var e : root.entrySet()) {
                JsonObject o = e.getValue().getAsJsonObject();
                List<String> needs = new ArrayList<>();
                o.getAsJsonArray("needs").forEach(n -> needs.add(n.getAsString()));
                out.put(e.getKey(), new Hint(o.get("era").getAsString(), needs));
            }
        } catch (Exception ex) {
            // no file or a broken one: no hints, never a crash in a tooltip
        }
        return out;
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Item item = event.getItemStack().getItem();
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null) {
            return;
        }
        if (hints == null) {
            hints = load(Minecraft.getInstance().getResourceManager());
        }
        Hint hint = hints.get(id.toString());
        if (hint == null) {
            return;
        }
        event.getToolTip().add(Component.translatable("tooltip.btcf.locked", Component.translatable("tooltip.btcf.era." + hint.era()))
                .withStyle(ChatFormatting.RED));
        if (!hint.needs().isEmpty()) {
            MutableComponent names = Component.empty();
            for (int i = 0; i < hint.needs().size(); i++) {
                if (i > 0) {
                    names.append(", ");
                }
                names.append(nameOf(hint.needs().get(i)));
            }
            event.getToolTip().add(Component.translatable("tooltip.btcf.locked.needs", names).withStyle(ChatFormatting.GRAY));
        } else {
            event.getToolTip().add(Component.translatable("tooltip.btcf.locked.opens", Component.translatable("tooltip.btcf.era." + hint.era() + ".opens"))
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    private static Component nameOf(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return item == null ? Component.literal(id) : item.getDescription();
    }
}
