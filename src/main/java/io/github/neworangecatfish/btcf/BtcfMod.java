package io.github.neworangecatfish.btcf;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.difficulty.DifficultyRecipeConditions;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.automation.AutomationRegistry;
import io.github.neworangecatfish.btcf.storage.StorageRegistry;
import io.github.neworangecatfish.btcf.net.BtcfNetwork;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.power.PowerRegistry;
import io.github.neworangecatfish.btcf.registry.BtcfRegistries;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/** Mod entry point. Registries: {@code registry.BtcfRegistries}, {@code power.PowerRegistry}, {@code heat.HeatRegistry}, {@code mob.BtcfMobs}, {@code villager.BtcfVillagers}. */
@Mod(BtcfInfo.MOD_ID)
public class BtcfMod {
    private static final Logger LOGGER = LogUtils.getLogger();

    public BtcfMod() {
        BtcfConfig.register(ModLoadingContext.get());
        BtcfNetwork.register();
        DifficultyRecipeConditions.registerAll();
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        AutomationRegistry.register(bus); // loom, screw pump: override hooks and block entity types
        io.github.neworangecatfish.btcf.gui.GuiRegistry.register(bus); // hamper, anvil crafting and rename menus
        io.github.neworangecatfish.btcf.placed.PlacedRegistry.register(bus); // vases, placed tools, arrow dispensers, crafted sounds
        StorageRegistry.register(bus); // hamper, baskets, bark boxes: override hooks and block entity types
        io.github.neworangecatfish.btcf.farm.FarmSetup.init(); // crops, farmland, seeds (override hooks, before the registry event)
        io.github.neworangecatfish.btcf.fluid.BtcfFluids.register(bus); // milk puddle block and chocolate bucket hooks
        for (String rail : new String[] {"wooden_detector_rail", "steel_detector_rail"}) {
            io.github.neworangecatfish.btcf.registry.BtcfBlocks.overrideFactory(rail, io.github.neworangecatfish.btcf.rail.DetectorRails::create);
        }
        io.github.neworangecatfish.btcf.registry.BtcfBlocks.overrideFactory("cement", io.github.neworangecatfish.btcf.cement.CementBlock::new);
        io.github.neworangecatfish.btcf.registry.BtcfItems.overrideFactory("cement_bucket", io.github.neworangecatfish.btcf.cement.CementBucketItem::new);
        for (var c : io.github.neworangecatfish.btcf.bucket.PlacedBucketBlock.Content.values()) {
            String name = switch (c) {
                case EMPTY -> "placed_bucket";
                case WATER -> "placed_water_bucket";
                case MILK -> "placed_milk_bucket";
                case CEMENT -> "placed_cement_bucket";
                case CHOCOLATE -> "placed_milk_chocolate_bucket";
            };
            io.github.neworangecatfish.btcf.registry.BtcfBlocks.overrideFactory(name, p -> new io.github.neworangecatfish.btcf.bucket.PlacedBucketBlock(p, c));
        }
        io.github.neworangecatfish.btcf.item.ItemSetup.init(); // progressive crafting items (override hooks)
        io.github.neworangecatfish.btcf.locator.LocatorItems.init(); // emerald, diamond and soul sand piles
        io.github.neworangecatfish.btcf.item.PrimitiveItems.init(); // clubs, fire starters (item override hooks)
        io.github.neworangecatfish.btcf.extras.ExtrasItems.init(); // stump remover, mould, tuning fork, candle
        io.github.neworangecatfish.btcf.groth.GrothSetup.init(); // nether groth and its spores
        io.github.neworangecatfish.btcf.flora.FloraSetup.init(); // saplings, flaming ladder
        io.github.neworangecatfish.btcf.log.LogChewing.register();
        io.github.neworangecatfish.btcf.log.LogRegistry.register(bus); // stump logs // chewed logs, log spikes, work stump
        io.github.neworangecatfish.btcf.brick.BrickRegistry.register(bus); // sun-baked bricks (placed crude and fired brick blocks)
        io.github.neworangecatfish.btcf.bedroll.BedrollRegistry.register(bus); // bedroll block and item
        io.github.neworangecatfish.btcf.canvas.CanvasRegistry.register(bus); // canvas pictures and entity
        io.github.neworangecatfish.btcf.orechunk.OreChunkRegistry.register(bus); // placeable iron and gold ore chunks
        io.github.neworangecatfish.btcf.placedtool.PlacedToolRegistry.register(bus); // placed tool block, block entity, tool_placed event
        io.github.neworangecatfish.btcf.item.ToolRegistry.register(); // steel tools, bows, special arrows, shears
        io.github.neworangecatfish.btcf.cluster.ClusterRegistry.register(); // placed stone pieces
        io.github.neworangecatfish.btcf.pottery.PotteryRegistry.register(); // wet pottery blocks and wet brick items
        EndgameRegistry.register(bus); // before BtcfRegistries: installs the block and item override hooks
        BtcfRegistries.register(bus); // BTW blocks and items from the spec (registry package)
        PowerRegistry.register(bus);
        HeatRegistry.register(bus);
        BtcfMobs.register(bus);
        io.github.neworangecatfish.btcf.mite.MiteMobs.register(bus); // mobs after MITE (kept out of the shared mob registry)
        io.github.neworangecatfish.btcf.nightmare.glitch.GlitchMobs.register(bus); // Glitch Creeper (safe: no kick)
        io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs.register(bus); // Bloodwither boss, Wither Minion, Falling Chicken, Blood Bones
        io.github.neworangecatfish.btcf.nightmare.NightmareItems.register(bus); // Nightmare Mode material items
        io.github.neworangecatfish.btcf.nightmare.NightmareBlocks.register(bus); // Nightmare Mode road, asphalt, blood and refined diamond blocks
        io.github.neworangecatfish.btcf.underworld.UnderworldFeatures.register(bus); // the Underworld: trees
        io.github.neworangecatfish.btcf.underworld.UnderworldBlocks.register(bus); // the Underworld: ground, Portal Core, rift
        io.github.neworangecatfish.btcf.underworld.mob.UnderworldMobs.register(bus); // the Underworld: creatures
        io.github.neworangecatfish.btcf.fx.BtcfParticles.register(bus);
        BtcfVillagers.register(bus);
        MachineRegistry.register(bus);
        io.github.neworangecatfish.btcf.techtree.TechTreeItems.register(bus);
        io.github.neworangecatfish.btcf.lamp.GloomLampRegistry.register(bus); // Gloom Lamp: powered light, gloom and spawn ward (recipe needs Mekanism)
        io.github.neworangecatfish.btcf.dragonblade.DragonBladeRegistry.register(bus); // element dragon bone blades and Storm Capacitor
        io.github.neworangecatfish.btcf.guide.GuideItems.register(bus); // starter guide book, guide slot, network
        io.github.neworangecatfish.btcf.item.NoShields.register(bus); // no shields: swords block instead
        io.github.neworangecatfish.btcf.ladder.Ladder.register(bus); // pickaxe ladder: ores, metals, and its data pack with Tinkers
        io.github.neworangecatfish.btcf.tinkers.TinkersCompat.register(bus); // shovel head, shovel, casts (only when Tinkers' Construct is loaded)
        bus.addListener(io.github.neworangecatfish.btcf.techtree.TechTreePack::addPack); // modpack tech tree data pack (needs Create, Tinkers, Mekanism or Ice and Fire to do anything)
        if (io.github.neworangecatfish.btcf.create.CreateCompat.loaded()) {
            io.github.neworangecatfish.btcf.create.kinetic.CreateBootstrap.register(bus); // Create powered hopper, turntable, pulley; hand cranks; kinetic dynamo
        }
        LOGGER.info("{} loaded", BtcfInfo.MOD_ID);
    }
}
