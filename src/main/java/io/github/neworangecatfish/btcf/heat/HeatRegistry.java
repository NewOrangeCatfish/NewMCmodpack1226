package io.github.neworangecatfish.btcf.heat;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.heat.block.BellowsBlock;
import io.github.neworangecatfish.btcf.heat.block.CampfireBlock;
import io.github.neworangecatfish.btcf.heat.block.CauldronBlock;
import io.github.neworangecatfish.btcf.heat.block.CrucibleBlock;
import io.github.neworangecatfish.btcf.heat.block.HibachiBlock;
import io.github.neworangecatfish.btcf.heat.block.KilnBlock;
import io.github.neworangecatfish.btcf.heat.block.OvenBlock;
import io.github.neworangecatfish.btcf.heat.block.SoulforgeBlock;
import io.github.neworangecatfish.btcf.heat.block.StokedFireBlock;
import io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.CauldronBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.CrucibleBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity;
import io.github.neworangecatfish.btcf.heat.menu.OvenMenu;
import io.github.neworangecatfish.btcf.heat.menu.SoulforgeMenu;
import io.github.neworangecatfish.btcf.heat.menu.VesselMenu;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registry of the heat and cooking machines. Registry names are the snake case of the BTW names. If the block
 * registration thread registers any of these ids as well, one side must drop its copy (a duplicate id crashes the
 * game at load): hibachi, bellows, stoked_fire, loose_brick, kiln, cauldron, crucible, campfire, oven, loose_oven, soulforge.
 */
public final class HeatRegistry {
    private HeatRegistry() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, BtcfInfo.MOD_ID);

    public static final RegistryObject<Block> HIBACHI = block("hibachi", () -> new HibachiBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.5F, 17.5F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops().lightLevel(s -> s.getValue(HibachiBlock.LIT) ? 3 : 0)));
    public static final RegistryObject<Block> BELLOWS = block("bellows", () -> new BellowsBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion()
                    .pushReaction(PushReaction.NORMAL)));
    public static final RegistryObject<Block> STOKED_FIRE = BLOCKS.register("stoked_fire", () -> new StokedFireBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).replaceable().noCollission().instabreak()
                    .lightLevel(s -> 15).sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> LOOSE_BRICK = block("loose_brick", () -> new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 3.33F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()));
    /** Four Tinkers grout pressed together, so one load of the brick oven makes a block of seared bricks. */
    public static final RegistryObject<Block> GROUT_BLOCK = block("grout_block", () -> new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.6F).sound(SoundType.GRAVEL)));
    public static final RegistryObject<Block> KILN = BLOCKS.register("kiln", () -> new KilnBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 10.0F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CAULDRON = block("cauldron", () -> new CauldronBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 10.0F).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> CRUCIBLE = block("crucible", () -> new CrucibleBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.6F, 3.0F).sound(SoundType.STONE).noOcclusion()));
    public static final RegistryObject<Block> CAMPFIRE = block("campfire", () -> new CampfireBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL).strength(0.1F).sound(SoundType.WOOD).noOcclusion()
                    .lightLevel(s -> new int[]{0, 7, 12, 15}[s.getValue(CampfireBlock.LEVEL)])));
    public static final RegistryObject<Block> OVEN = block("oven", () -> new OvenBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 3.33F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> LOOSE_OVEN = block("loose_oven", () -> new OvenBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 3.33F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops(), false));
    public static final RegistryObject<Block> SOULFORGE = block("soulforge", () -> new SoulforgeBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.ANVIL)
                    .requiresCorrectToolForDrops().noOcclusion()));

    public static final RegistryObject<BlockEntityType<CauldronBlockEntity>> CAULDRON_BE = BLOCK_ENTITIES.register("cauldron",
            () -> BlockEntityType.Builder.of(CauldronBlockEntity::new, CAULDRON.get()).build(null));
    public static final RegistryObject<BlockEntityType<CrucibleBlockEntity>> CRUCIBLE_BE = BLOCK_ENTITIES.register("crucible",
            () -> BlockEntityType.Builder.of(CrucibleBlockEntity::new, CRUCIBLE.get()).build(null));
    public static final RegistryObject<BlockEntityType<CampfireBlockEntity>> CAMPFIRE_BE = BLOCK_ENTITIES.register("campfire",
            () -> BlockEntityType.Builder.of(CampfireBlockEntity::new, CAMPFIRE.get()).build(null));
    public static final RegistryObject<BlockEntityType<OvenBlockEntity>> OVEN_BE = BLOCK_ENTITIES.register("oven",
            () -> BlockEntityType.Builder.of(OvenBlockEntity::new, OVEN.get(), LOOSE_OVEN.get()).build(null));

    public static final RegistryObject<BlockEntityType<io.github.neworangecatfish.btcf.heat.entity.SoulforgeBlockEntity>> SOULFORGE_BE = BLOCK_ENTITIES.register("soulforge",
            () -> BlockEntityType.Builder.of(io.github.neworangecatfish.btcf.heat.entity.SoulforgeBlockEntity::new, SOULFORGE.get()).build(null));

    public static final RegistryObject<MenuType<VesselMenu>> VESSEL_MENU = MENUS.register("vessel",
            () -> IForgeMenuType.create((id, inv, buf) -> {
                buf.readBlockPos();
                return new VesselMenu(id, inv, buf.readBoolean());
            }));
    public static final RegistryObject<MenuType<OvenMenu>> OVEN_MENU = MENUS.register("oven",
            () -> IForgeMenuType.create((id, inv, buf) -> new OvenMenu(id, inv)));
    public static final RegistryObject<MenuType<SoulforgeMenu>> SOULFORGE_MENU = MENUS.register("soulforge",
            () -> new MenuType<>(SoulforgeMenu::new, FeatureFlags.VANILLA_SET));

    private static RegistryObject<Block> block(String name, Supplier<Block> sup) {
        RegistryObject<Block> b = BLOCKS.register(name, sup);
        ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    public static void register(IEventBus bus) {
        // KILN gets a block item too, so it can be placed by hand; STOKED_FIRE has none.
        ITEMS.register("kiln", () -> new BlockItem(KILN.get(), new Item.Properties()));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
    }
}
