package io.github.neworangecatfish.btcf.endgame;

import io.github.neworangecatfish.btcf.endgame.beacon.BeaconEvents;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.beacon.BtcfBeaconBlock;
import io.github.neworangecatfish.btcf.endgame.beacon.BtcfBeaconBlockEntity;
import io.github.neworangecatfish.btcf.endgame.enchant.ArcaneScrollItem;
import io.github.neworangecatfish.btcf.endgame.enchant.InfernalEnchanterBlock;
import io.github.neworangecatfish.btcf.endgame.enchant.InfernalEnchanterMenu;
import io.github.neworangecatfish.btcf.endgame.soul.SoulUrnItem;
import io.github.neworangecatfish.btcf.endgame.soul.UrnEntity;
import io.github.neworangecatfish.btcf.endgame.vessel.ArcaneVesselBlock;
import io.github.neworangecatfish.btcf.endgame.vessel.ArcaneVesselBlockEntity;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registry of the End Game package: the BTW beacon, the three beacon potions, the infernal enchanter menu, the Vessel of the
 * Dragon block entity and the thrown urn. Blocks and items that the blocks thread already registers from the spec
 * (infernal_enchanter, dragon_vessel, soul_urn, arcane_scroll) get their behaviour here through the override hooks.
 */
public final class EndgameRegistry {
    private EndgameRegistry() {}

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, BtcfInfo.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BtcfInfo.MOD_ID);

    public static final RegistryObject<Block> BEACON = BLOCKS.register("beacon", () -> new BtcfBeaconBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).strength(3.0F).sound(SoundType.GLASS).lightLevel(s -> 15).noOcclusion()));
    public static final RegistryObject<Item> BEACON_ITEM = ITEMS.register("beacon", () -> new BlockItem(BEACON.get(), new Item.Properties()));

    /** The blight (BTW aestheticEarth subtypes 0 to 5) as one block with a stage property. No item: it only comes from spawn anchors. */
    public static final RegistryObject<Block> BLIGHT = BLOCKS.register("blight", () -> new io.github.neworangecatfish.btcf.endgame.blight.BlightBlock(
            io.github.neworangecatfish.btcf.endgame.blight.BlightBlock.defaultProperties()));

    /** BTW skull type 5. Bound to the wither build in {@link io.github.neworangecatfish.btcf.endgame.soul.SoulStructures}. */
    public static final RegistryObject<Block> INFUSED_SKULL = BLOCKS.register("infused_skull", () -> new InfusedSkullBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.0F).sound(SoundType.BONE_BLOCK).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final RegistryObject<Block> INFUSED_WALL_SKULL = BLOCKS.register("infused_wall_skull", () -> new InfusedWallSkullBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(1.0F).sound(SoundType.BONE_BLOCK).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)
                    .dropsLike(INFUSED_SKULL.get())));
    public static final RegistryObject<Item> INFUSED_SKULL_ITEM = ITEMS.register("infused_skull", () -> new net.minecraft.world.item.StandingAndWallBlockItem(
            INFUSED_SKULL.get(), INFUSED_WALL_SKULL.get(), new Item.Properties(), net.minecraft.core.Direction.DOWN) {
        @Override
        public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
            return true;
        }
    });

    public static final RegistryObject<MobEffect> FORTUNE = EFFECTS.register("fortune", () -> new BeaconPotionEffect(14270531));
    public static final RegistryObject<MobEffect> LOOTING = EFFECTS.register("looting", () -> new BeaconPotionEffect(9643043));
    public static final RegistryObject<MobEffect> TRUE_SIGHT = EFFECTS.register("true_sight", () -> new BeaconPotionEffect(14270531));

    public static final RegistryObject<BlockEntityType<BtcfBeaconBlockEntity>> BEACON_BE = BLOCK_ENTITIES.register("beacon",
            () -> BlockEntityType.Builder.of(BtcfBeaconBlockEntity::new, BEACON.get()).build(null));
    public static final RegistryObject<BlockEntityType<ArcaneVesselBlockEntity>> VESSEL_BE = BLOCK_ENTITIES.register("dragon_vessel",
            () -> BlockEntityType.Builder.of(ArcaneVesselBlockEntity::new, BtcfBlocks.get("dragon_vessel")).build(null));
    public static final RegistryObject<BlockEntityType<io.github.neworangecatfish.btcf.endgame.enchant.InfernalEnchanterBlockEntity>> ENCHANTER_BE =
            BLOCK_ENTITIES.register("infernal_enchanter", () -> BlockEntityType.Builder.of(
                    io.github.neworangecatfish.btcf.endgame.enchant.InfernalEnchanterBlockEntity::new, BtcfBlocks.get("infernal_enchanter")).build(null));

    public static final RegistryObject<MenuType<InfernalEnchanterMenu>> INFERNAL_MENU = MENUS.register("infernal_enchanter",
            () -> IForgeMenuType.create((id, inv, buf) -> new InfernalEnchanterMenu(id, inv)));

    public static final RegistryObject<EntityType<UrnEntity>> URN = ENTITIES.register("soul_urn",
            () -> EntityType.Builder.<UrnEntity>of(UrnEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10)
                    .build(BtcfInfo.MOD_ID + ":soul_urn"));

    public static final RegistryObject<EntityType<io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity>> DYNAMITE = ENTITIES.register("dynamite",
            () -> EntityType.Builder.<io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity>of(
                    io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.4F).fireImmune().clientTrackingRange(4).updateInterval(10).build(BtcfInfo.MOD_ID + ":dynamite"));

    public static Item dynamite() {
        return BtcfItems.get("dynamite");
    }

    public static Item arcaneScroll() {
        return BtcfItems.get("arcane_scroll");
    }

    public static Item soulUrn() {
        return BtcfItems.get("soul_urn");
    }

    public static Block infernalEnchanterBlock() {
        return BtcfBlocks.get("infernal_enchanter");
    }

    public static void register(IEventBus bus) {
        BtcfBlocks.overrideFactory("infernal_enchanter", InfernalEnchanterBlock::new);
        BtcfBlocks.overrideFactory("dragon_vessel", ArcaneVesselBlock::new);
        BtcfBlocks.overrideFactory("falling_netherrack", p -> new net.minecraft.world.level.block.FallingBlock(p) {
            @Override
            protected void falling(net.minecraft.world.entity.item.FallingBlockEntity entity) {
                // BTW NetherrackBlockFalling.onStartFalling, effect 2228: a ghast moans as it lets go
                io.github.neworangecatfish.btcf.fx.BtcfFx.play(entity.level(), io.github.neworangecatfish.btcf.fx.BtcfFx.GHAST_MOAN, entity.blockPosition(), 0);
            }
        });
        BtcfItems.overrideFactory("soul_urn", SoulUrnItem::new);
        BtcfItems.overrideFactory("arcane_scroll", ArcaneScrollItem::new);
        BtcfItems.overrideFactory("dynamite", io.github.neworangecatfish.btcf.endgame.explosive.DynamiteItem::new);
        // BTW SoulFluxItem: glows like an enchanted item.
        BtcfItems.overrideFactory("soul_flux", p -> new Item(p) {
            @Override
            public boolean isFoil(net.minecraft.world.item.ItemStack stack) {
                return true;
            }
        });
        BLOCKS.register(bus);
        ITEMS.register(bus);
        EFFECTS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(EndgameRegistry::creativeTabs);
        bus.addListener(EndgameRegistry::commonSetup);
    }

    private static void commonSetup(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) {
        e.enqueueWork(io.github.neworangecatfish.btcf.endgame.net.EndgameNetwork::register);
        // Dying with a working respawn beacon turns mystery meat into rotten flesh (BTW; hook from the food/death work).
        io.github.neworangecatfish.btcf.death.PlayerDeathDrops.boundBeacon = BeaconEvents::hasWorkingBeacon;
        e.enqueueWork(() -> net.minecraft.world.level.block.DispenserBlock.registerBehavior(dynamite(),
                new net.minecraft.core.dispenser.DefaultDispenseItemBehavior() {
                    @Override
                    protected net.minecraft.world.item.ItemStack execute(net.minecraft.core.BlockSource src, net.minecraft.world.item.ItemStack stack) {
                        // BTW DynamiteDispenserBehavior: an unlit stick leaves the muzzle at speed 1.1, random factor 6 (sideways it rises 0.1).
                        var level = src.getLevel();
                        var dir = src.getBlockState().getValue(net.minecraft.world.level.block.DispenserBlock.FACING);
                        var d = new io.github.neworangecatfish.btcf.endgame.explosive.DynamiteEntity(level,
                                src.x() + dir.getStepX() * 0.6, src.y() + dir.getStepY() * 0.6, src.z() + dir.getStepZ() * 0.6);
                        double dy = dir.getAxis().isHorizontal() ? 0.1 : dir.getStepY();
                        d.shootFromHeading(new net.minecraft.world.phys.Vec3(dir.getStepX(), dy, dir.getStepZ()), 1.1F, 6.0F, level.getRandom());
                        level.addFreshEntity(d);
                        stack.shrink(1);
                        return stack;
                    }
                }));
        e.enqueueWork(() -> net.minecraft.world.level.block.DispenserBlock.registerBehavior(soulUrn(),
                new net.minecraft.core.dispenser.AbstractProjectileDispenseBehavior() {
                    @Override
                    protected net.minecraft.world.entity.projectile.Projectile getProjectile(net.minecraft.world.level.Level level,
                            net.minecraft.core.Position pos, net.minecraft.world.item.ItemStack stack) {
                        UrnEntity u = new UrnEntity(level, pos.x(), pos.y(), pos.z());
                        u.setItem(stack);
                        return u;
                    }
                }));
    }

    /** Beacon in the mechanical tab is not needed; scrolls for every enchantment go into the materials tab. */
    private static void creativeTabs(BuildCreativeModeTabContentsEvent e) {
        ResourceKey<CreativeModeTab> materials = ResourceKey.create(Registries.CREATIVE_MODE_TAB, new ResourceLocation(BtcfInfo.MOD_ID, "materials"));
        if (e.getTabKey().equals(materials)) {
            for (Enchantment en : ForgeRegistries.ENCHANTMENTS) e.accept(ArcaneScrollItem.of(arcaneScroll(), en));
            e.accept(BEACON_ITEM.get());
            e.accept(INFUSED_SKULL_ITEM.get());
        }
    }
}
