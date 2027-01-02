package io.github.neworangecatfish.btcf.ladder;

import io.github.neworangecatfish.btcf.BtcfInfo;
import java.nio.file.Path;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.resource.PathPackResources;

/**
 * The pickaxe ladder's ores and metals (data and art: {@code tools/gen_ladder.py}). The blocks and items are always
 * registered, so a world never loses them. Everything that changes play is in the {@code btcf_ladder} data pack, which
 * is added only with Tinkers' Construct.
 */
public final class Ladder {
    public static final String PACK_FOLDER = "btcf_ladder";

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);

    static {
        ore("tin_ore", Blocks.IRON_ORE);
        ore("deepslate_tin_ore", Blocks.DEEPSLATE_IRON_ORE);
        ore("deep_iron_ore", Blocks.DEEPSLATE_IRON_ORE);
        ore("manganese_ore", Blocks.DEEPSLATE_IRON_ORE);
        ore("mithril_ore", Blocks.DEEPSLATE_IRON_ORE);
        ore("ardite_ore", Blocks.NETHER_GOLD_ORE);
        ore("adamantium_ore", Blocks.NETHER_GOLD_ORE);
        for (String metal : new String[] {"tin", "deep_iron", "manganese", "mithril", "ardite", "adamantium"}) {
            metal("raw_" + metal);
        }
        for (String metal : new String[] {"tin", "bronze", "deep_iron", "manganese", "mithril", "ardite", "adamantium"}) {
            metal(metal + "_ingot");
        }
    }

    private Ladder() {}

    private static void ore(String name, Block like) {
        var block = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.copy(like)));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static void metal(String name) {
        ITEMS.register(name, () -> new Item(new Item.Properties()));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(Ladder::addPack);
    }

    private static void addPack(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA || !LadderRules.active()) return;
        Path root = ModList.get().getModFileById(BtcfInfo.MOD_ID).getFile().findResource(PACK_FOLDER);
        Pack pack = Pack.readMetaAndCreate("builtin/" + PACK_FOLDER, Component.literal("Better Than Catfish pickaxe ladder"), true,
                id -> new PathPackResources(id, true, root), PackType.SERVER_DATA, Pack.Position.TOP, PackSource.BUILT_IN);
        if (pack != null) event.addRepositorySource(consumer -> consumer.accept(pack));
    }
}
