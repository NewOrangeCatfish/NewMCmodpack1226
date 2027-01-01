package io.github.neworangecatfish.btcf.laddertest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * TEST BRANCH ONLY (the pickaxe ladder is not approved): the seven extra mining levels, placeholder ores and ingots,
 * so the proposed 12 pickaxe ladder can be run in real Tinkers. Nothing here is meant to be merged into dev.
 */
public final class LadderTest {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);

    // Harvest level int: what btcf's older rules (and other mods that ignore tiers) see. The real gate is the sort order.
    public static final ForgeTier COPPER = tier(1, "needs_ladder_copper");
    public static final ForgeTier BRONZE = tier(1, "needs_ladder_bronze");
    public static final ForgeTier DEEP_IRON = tier(2, "needs_ladder_deep_iron");
    public static final ForgeTier COBALT = tier(3, "needs_ladder_cobalt");
    public static final ForgeTier MITHRIL = tier(3, "needs_ladder_mithril");
    public static final ForgeTier MANYULLYN = tier(3, "needs_ladder_manyullyn");
    public static final ForgeTier ADAMANTIUM = tier(4, "needs_ladder_adamantium");

    static {
        for (String ore : List.of("tin", "deep_iron", "manganese", "mithril", "ardite", "adamantium")) {
            RegistryObject<Block> block = BLOCKS.register("ladder_" + ore + "_ore",
                    () -> new Block(BlockBehaviour.Properties.copy(Blocks.IRON_ORE)));
            ITEMS.register("ladder_" + ore + "_ore", () -> new BlockItem(block.get(), new Item.Properties()));
        }
        for (String metal : List.of("tin", "bronze", "deep_iron", "manganese", "mithril", "adamantium")) {
            ITEMS.register("ladder_" + metal + "_ingot", () -> new Item(new Item.Properties()));
        }
    }

    private static ForgeTier tier(int level, String tag) {
        return new ForgeTier(level, 100, 2.0F, 0.0F, 0, TagKey.create(Registries.BLOCK, id(tag)), () -> Ingredient.EMPTY);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(BtcfInfo.MOD_ID, path);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    /** wood, gold, stone, copper, bronze, iron, deep iron, diamond (= steel), cobalt, mithril, manyullyn, netherite, adamantium. */
    public static void registerSorting() {
        add(COPPER, "ladder_copper", List.of(Tiers.STONE), List.of(Tiers.IRON));
        add(BRONZE, "ladder_bronze", List.of(COPPER), List.of(Tiers.IRON));
        add(DEEP_IRON, "ladder_deep_iron", List.of(Tiers.IRON), List.of(Tiers.DIAMOND));
        add(COBALT, "ladder_cobalt", List.of(Tiers.DIAMOND), List.of(Tiers.NETHERITE));
        add(MITHRIL, "ladder_mithril", List.of(COBALT), List.of(Tiers.NETHERITE));
        add(MANYULLYN, "ladder_manyullyn", List.of(MITHRIL), List.of(Tiers.NETHERITE));
        add(ADAMANTIUM, "ladder_adamantium", List.of(Tiers.NETHERITE), List.of());
    }

    private static void add(ForgeTier tier, String name, List<?> after, List<?> before) {
        if (!TierSortingRegistry.isTierSorted(tier)) {
            TierSortingRegistry.registerTier(tier, id(name), List.copyOf(after), List.copyOf(before));
        }
    }
}
