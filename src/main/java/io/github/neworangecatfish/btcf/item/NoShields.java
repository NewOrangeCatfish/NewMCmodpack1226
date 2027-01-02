package io.github.neworangecatfish.btcf.item;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.neworangecatfish.btcf.BtcfInfo;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The pack has no shields (owner, 2027-01-02): BTW has none and swords block instead. The recipes are switched off by data
 * (data/minecraft and data/tconstruct); here no loot table of any mod may hand one out, and the creative tabs and recipe
 * viewers do not list them. Shields that already exist, or are given by command, still work.
 */
public final class NoShields {
    private NoShields() {}

    private static final TagKey<Item> FORGE_SHIELDS = ItemTags.create(new ResourceLocation("forge", "tools/shields"));
    /** Tinkers counts its Battlesign as a shield. Listed by id as well, because tags may not be bound yet when a tab is built. */
    private static final Set<ResourceLocation> IDS = Set.of(new ResourceLocation("minecraft", "shield"),
            new ResourceLocation("tconstruct", "travelers_shield"), new ResourceLocation("tconstruct", "plate_shield"),
            new ResourceLocation("tconstruct", "battlesign"));
    /** Only good for making a shield. */
    private static final ResourceLocation SHIELD_CORE = new ResourceLocation("tconstruct", "shield_core");

    public static boolean isShield(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.getItem() instanceof ShieldItem || IDS.contains(ForgeRegistries.ITEMS.getKey(stack.getItem())) || stack.is(FORGE_SHIELDS);
    }

    public static boolean hiddenFromTabs(ItemStack stack) {
        return isShield(stack) || SHIELD_CORE.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    /** Takes every shield out of any loot table's result: chests, bartering, drops and fishing alike. */
    public static final class Modifier extends LootModifier {
        public static final Supplier<Codec<Modifier>> CODEC = Suppliers.memoize(() ->
                RecordCodecBuilder.create(i -> codecStart(i).apply(i, Modifier::new)));

        public Modifier(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
            loot.removeIf(NoShields::isShield);
            return loot;
        }

        @Override
        public Codec<? extends IGlobalLootModifier> codec() {
            return CODEC.get();
        }
    }

    public static void register(IEventBus bus) {
        DeferredRegister<Codec<? extends IGlobalLootModifier>> modifiers =
                DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, BtcfInfo.MOD_ID);
        modifiers.register("no_shields", Modifier.CODEC);
        modifiers.register(bus);
        bus.addListener(EventPriority.LOWEST, false, BuildCreativeModeTabContentsEvent.class, NoShields::hideFromTabs);
    }

    private static void hideFromTabs(BuildCreativeModeTabContentsEvent event) {
        var it = event.getEntries().iterator();
        while (it.hasNext()) {
            if (hiddenFromTabs(it.next().getKey())) it.remove();
        }
    }
}
