package io.github.neworangecatfish.btcf.advancement;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

/**
 * The two custom criterion triggers of the mod:
 * <ul>
 *   <li>{@code btcf:item_obtained}: an item (or an item of a tag) is in the player's inventory.</li>
 *   <li>{@code btcf:event}: a named gameplay event happened, with string facts and an optional item.</li>
 * </ul>
 * Both take {@code requires}: advancement ids that must already be done. That keeps BTW's rule that an achievement
 * cannot be earned before all its prerequisites (a vanilla advancement has one parent and no such rule).
 * Fire them through {@link BtcfAdvancementApi}, not directly.
 */
public final class BtcfTriggers {
    public static final ResourceLocation EVENT_ID = new ResourceLocation(BtcfInfo.MOD_ID, "event");
    public static final ResourceLocation ITEM_OBTAINED_ID = new ResourceLocation(BtcfInfo.MOD_ID, "item_obtained");

    public static final EventTrigger EVENT = new EventTrigger();
    public static final ItemObtainedTrigger ITEM_OBTAINED = new ItemObtainedTrigger();

    private static boolean registered;

    private BtcfTriggers() {}

    /** Call once from FMLCommonSetupEvent (inside enqueueWork). Safe to call twice. */
    public static synchronized void register() {
        if (registered) {
            return;
        }
        CriteriaTriggers.register(EVENT);
        CriteriaTriggers.register(ITEM_OBTAINED);
        registered = true;
    }

    private static boolean tierReached(ItemSpec item, ItemStack stack) {
        return item.minTier() == null
                || io.github.neworangecatfish.btcf.item.ToolKinds.atLeast(stack, new ResourceLocation(item.minTier()));
    }

    static List<ResourceLocation> readRequires(JsonObject json) {
        List<ResourceLocation> out = new ArrayList<>();
        if (json.has("requires")) {
            json.getAsJsonArray("requires").forEach(e -> out.add(new ResourceLocation(e.getAsString())));
        }
        return out;
    }

    static void writeRequires(JsonObject json, List<ResourceLocation> requires) {
        if (!requires.isEmpty()) {
            JsonArray a = new JsonArray();
            requires.forEach(r -> a.add(r.toString()));
            json.add("requires", a);
        }
    }

    static boolean prerequisitesDone(ServerPlayer player, List<ResourceLocation> requires) {
        for (ResourceLocation id : requires) {
            Advancement adv = player.server.getAdvancements().getAdvancement(id);
            if (adv == null || !player.getAdvancements().getOrStartProgress(adv).isDone()) {
                return false;
            }
        }
        return true;
    }

    static String itemId(ItemStack stack) {
        return stack.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static boolean stackMatches(ItemSpec spec, ItemStack stack) {
        return spec.matches(itemId(stack), tag -> stack.is(TagKey.create(Registries.ITEM, new ResourceLocation(tag))));
    }

    // ---- btcf:event -------------------------------------------------------------------------------------------

    public static final class EventTrigger extends SimpleCriterionTrigger<EventTrigger.Instance> {
        @Override
        public ResourceLocation getId() {
            return EVENT_ID;
        }

        @Override
        protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext ctx) {
            if (!json.has("event")) {
                throw new com.google.gson.JsonParseException("btcf:event needs an 'event'");
            }
            return new Instance(player, json.get("event").getAsString(),
                    FactMatcher.fromJson(json.has("facts") ? json.getAsJsonObject("facts") : null),
                    ItemSpec.fromJson(json.has("item") ? json.getAsJsonObject("item") : null), readRequires(json));
        }

        public void trigger(ServerPlayer player, String event, Map<String, String> facts, ItemStack stack) {
            trigger(player, inst -> inst.matches(player, event, facts, stack));
        }

        public static final class Instance extends AbstractCriterionTriggerInstance {
            private final String event;
            private final FactMatcher facts;
            private final ItemSpec item;
            private final List<ResourceLocation> requires;

            public Instance(ContextAwarePredicate player, String event, FactMatcher facts, ItemSpec item,
                            List<ResourceLocation> requires) {
                super(EVENT_ID, player);
                this.event = event;
                this.facts = facts;
                this.item = item;
                this.requires = requires;
            }

            boolean matches(ServerPlayer player, String firedEvent, Map<String, String> firedFacts, ItemStack stack) {
                return event.equals(firedEvent) && facts.matches(firedFacts) && stackMatches(item, stack)
                        && prerequisitesDone(player, requires);
            }

            @Override
            public JsonObject serializeToJson(SerializationContext ctx) {
                JsonObject json = super.serializeToJson(ctx);
                json.addProperty("event", event);
                if (facts.size() > 0) json.add("facts", facts.toJson());
                if (!item.isAny()) json.add("item", item.toJson());
                writeRequires(json, requires);
                return json;
            }
        }
    }

    // ---- btcf:item_obtained -----------------------------------------------------------------------------------

    public static final class ItemObtainedTrigger extends SimpleCriterionTrigger<ItemObtainedTrigger.Instance> {
        @Override
        public ResourceLocation getId() {
            return ITEM_OBTAINED_ID;
        }

        @Override
        protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext ctx) {
            return new Instance(player, ItemSpec.fromJson(json), readRequires(json));
        }

        public void trigger(ServerPlayer player, ItemStack stack) {
            // The inventory scan fires this for every stack every second, and a player has a hundred or more open
            // criteria. The id string and the tag answers do not depend on the criterion, so work them out once.
            String id = itemId(stack);
            Map<String, Boolean> tags = new HashMap<>(4);
            trigger(player, inst -> inst.matches(player, stack, id, tags));
        }

        public static final class Instance extends AbstractCriterionTriggerInstance {
            private final ItemSpec item;
            private final List<ResourceLocation> requires;

            public Instance(ContextAwarePredicate player, ItemSpec item, List<ResourceLocation> requires) {
                super(ITEM_OBTAINED_ID, player);
                this.item = item;
                this.requires = requires;
            }

            boolean matches(ServerPlayer player, ItemStack stack) {
                return !stack.isEmpty() && stackMatches(item, stack) && tierReached(item, stack) && prerequisitesDone(player, requires);
            }

            boolean matches(ServerPlayer player, ItemStack stack, String id, Map<String, Boolean> tagAnswers) {
                return !stack.isEmpty()
                        && item.matches(id, tag -> tagAnswers.computeIfAbsent(tag, t -> stack.is(TagKey.create(Registries.ITEM, new ResourceLocation(t)))))
                        && tierReached(item, stack)
                        && prerequisitesDone(player, requires);
            }

            @Override
            public JsonObject serializeToJson(SerializationContext ctx) {
                JsonObject json = super.serializeToJson(ctx);
                item.toJson().entrySet().forEach(e -> json.add(e.getKey(), e.getValue()));
                writeRequires(json, requires);
                return json;
            }
        }
    }
}
