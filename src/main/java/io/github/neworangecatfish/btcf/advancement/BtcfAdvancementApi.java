package io.github.neworangecatfish.btcf.advancement;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The hook other threads call to report a BTW gameplay event for the achievements (advancements).
 * <pre>
 * BtcfAdvancementApi.fire(player, "villager_trade", BtcfAdvancementApi.facts("profession", "btcf:butcher", "level", "5"));
 * BtcfAdvancementApi.fire(player, "entity_killed", facts("entity", "minecraft:zombie"), player.getMainHandItem());
 * </pre>
 * The event names, the facts each one carries and who still has to fire them are listed in
 * docs/advancement-events.md (generated). Server side only; a null or non-server player is ignored by the caller.
 */
public final class BtcfAdvancementApi {
    private BtcfAdvancementApi() {}

    /** Builds a facts map from key, value pairs. Values are text: ids, "true"/"false", decimal numbers. */
    public static Map<String, String> facts(String... keyValuePairs) {
        if (keyValuePairs.length % 2 != 0) {
            throw new IllegalArgumentException("facts needs key, value pairs");
        }
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < keyValuePairs.length; i += 2) {
            m.put(keyValuePairs[i], keyValuePairs[i + 1]);
        }
        return m;
    }

    public static void fire(ServerPlayer player, String event) {
        fire(player, event, Map.of(), ItemStack.EMPTY);
    }

    public static void fire(ServerPlayer player, String event, Map<String, String> facts) {
        fire(player, event, facts, ItemStack.EMPTY);
    }

    public static void fire(ServerPlayer player, String event, Map<String, String> facts, ItemStack stack) {
        BtcfTriggers.EVENT.trigger(player, event, facts, stack);
    }

    /** Reports that this stack is in the player's inventory (used by the inventory scan; also fine to call on crafting). */
    public static void itemObtained(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty()) {
            BtcfTriggers.ITEM_OBTAINED.trigger(player, stack);
        }
    }
}
