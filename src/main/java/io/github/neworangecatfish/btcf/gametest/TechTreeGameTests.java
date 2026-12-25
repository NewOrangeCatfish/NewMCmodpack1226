package io.github.neworangecatfish.btcf.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.techtree.TechTreePack;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The modpack tech tree data pack: it is selected, it sits above every mod's own data, and each recipe and
 * advancement in it is loaded exactly when its mod is installed (none of the four mods is on the test classpath,
 * so here that means: nothing from it is loaded and nothing broke).
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class TechTreeGameTests {

    @GameTest(template = "empty")
    public static void techTreePackIsSelectedOnTop(GameTestHelper helper) {
        PackRepository repo = helper.getLevel().getServer().getPackRepository();
        List<String> sel = new ArrayList<>(repo.getSelectedIds());
        int mine = sel.indexOf(TechTreePack.PACK_ID);
        if (mine < 0) {
            helper.fail("tech tree pack not selected: " + sel);
            return;
        }
        for (int i = 0; i < sel.size(); i++) {
            String id = sel.get(i);
            if ((id.equals("vanilla") || id.startsWith("mod:") || id.equals("mod_data")) && i > mine) {
                helper.fail("pack " + id + " is above the tech tree pack: " + sel);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void packLoadsExactlyWhenItsModIsInstalled(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Path root = ModList.get().getModFileById(BtcfInfo.MOD_ID).getFile().findResource(TechTreePack.FOLDER).resolve("data");
        int recipes = 0;
        int advancements = 0;
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path p : (Iterable<Path>) walk.filter(f -> f.toString().endsWith(".json"))::iterator) {
                String rel = root.relativize(p).toString().replace('\\', '/');
                String ns = rel.substring(0, rel.indexOf('/'));
                String rest = rel.substring(ns.length() + 1, rel.length() - 5);
                boolean recipe = rest.startsWith("recipes/");
                boolean adv = rest.startsWith("advancements/");
                if (!recipe && !adv) {
                    continue;
                }
                JsonObject cond;
                boolean moreConditions;
                try (Reader r = Files.newBufferedReader(p)) {
                    var conditions = JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("conditions");
                    cond = conditions.get(0).getAsJsonObject();
                    moreConditions = conditions.size() > 1;
                }
                ResourceLocation id = new ResourceLocation(ns, rest.substring(rest.indexOf('/') + 1));
                boolean present = recipe
                        ? server.getRecipeManager().byKey(id).isPresent()
                        : server.getAdvancements().getAdvancement(id) != null;
                boolean expected = cond.get("type").getAsString().equals("forge:mod_loaded")
                        && ModList.get().isLoaded(cond.get("modid").getAsString());
                if (present != expected && !(expected && moreConditions)) {
                    helper.fail((recipe ? "recipe " : "advancement ") + id + " present=" + present + " expected=" + expected);
                    return;
                }
                if (recipe) recipes++; else advancements++;
            }
        } catch (IOException e) {
            helper.fail("cannot read pack: " + e);
            return;
        }
        if (recipes < 20 || advancements < 60) {
            helper.fail("too few files checked: recipes " + recipes + ", advancements " + advancements);
            return;
        }
        helper.succeed();
    }

    /**
     * Without Create (the only case a headless test can run, no mod jar loads in the dev runtime): the Create side is
     * invisible. The hand cranks and dynamo are not registered, the hopper, turntable and pulley are the plain BTW classes
     * with the plain BTW block entities, the Create pack is not selected, and the BTW saw and hand crank recipes and the saw
     * advancement are untouched.
     */
    @GameTest(template = "empty")
    public static void createSideIsInvisibleWithoutCreate(GameTestHelper helper) {
        if (io.github.neworangecatfish.btcf.create.CreateCompat.loaded()) {
            helper.succeed(); // the other side is covered by RealModsGameTests
            return;
        }
        for (String name : List.of("stone_hand_crank", "andesite_hand_crank", "kinetic_dynamo")) {
            if (net.minecraftforge.registries.ForgeRegistries.BLOCKS.containsKey(new ResourceLocation(BtcfInfo.MOD_ID, name))) {
                helper.fail(name + " is registered without Create");
                return;
            }
        }
        if (io.github.neworangecatfish.btcf.machine.MachineRegistry.TURNTABLE.get().getClass() != io.github.neworangecatfish.btcf.machine.block.TurntableBlock.class
                || io.github.neworangecatfish.btcf.machine.MachineRegistry.HOPPER.get().getClass() != io.github.neworangecatfish.btcf.machine.block.MechanicalHopperBlock.class
                || io.github.neworangecatfish.btcf.power.PowerRegistry.PULLEY.get().getClass() != io.github.neworangecatfish.btcf.power.PulleyBlock.class) {
            helper.fail("a machine block is not the plain BTW class");
            return;
        }
        var pos = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        var turntable = io.github.neworangecatfish.btcf.machine.MachineRegistry.TURNTABLE_BE.get()
                .create(pos, io.github.neworangecatfish.btcf.machine.MachineRegistry.TURNTABLE.get().defaultBlockState());
        var hopper = io.github.neworangecatfish.btcf.machine.MachineRegistry.HOPPER_BE.get()
                .create(pos, io.github.neworangecatfish.btcf.machine.MachineRegistry.HOPPER.get().defaultBlockState());
        var pulley = io.github.neworangecatfish.btcf.power.PowerRegistry.PULLEY_ENTITY_TYPE.get()
                .create(pos, io.github.neworangecatfish.btcf.power.PowerRegistry.PULLEY.get().defaultBlockState());
        if (!(turntable instanceof io.github.neworangecatfish.btcf.machine.entity.TurntableBlockEntity)
                || !(hopper instanceof io.github.neworangecatfish.btcf.machine.entity.MechanicalHopperBlockEntity)
                || !(pulley instanceof io.github.neworangecatfish.btcf.power.PulleyBlockEntity)) {
            helper.fail("a machine block entity is not the plain BTW class: " + turntable + " " + hopper + " " + pulley);
            return;
        }
        if (helper.getLevel().getServer().getPackRepository().getSelectedIds().contains(TechTreePack.CREATE_PACK_ID)) {
            helper.fail("the Create pack is selected without Create");
            return;
        }
        var recipes = helper.getLevel().getServer().getRecipeManager();
        for (String id : List.of("crafting/shaped/0140_hand_crank", "crafting/shaped/0173_saw")) {
            if (recipes.byKey(new ResourceLocation(BtcfInfo.MOD_ID, id)).isEmpty()) {
                helper.fail("BTW recipe " + id + " is missing without Create");
                return;
            }
        }
        var sawAdvancement = helper.getLevel().getServer().getAdvancements().getAdvancement(new ResourceLocation(BtcfInfo.MOD_ID, "iron_age/craft_saw"));
        if (sawAdvancement == null || !sawAdvancement.getCriteria().containsKey("unlock")) {
            helper.fail("saw advancement missing");
            return;
        }
        if (!sawAdvancement.getDisplay().getIcon().is(io.github.neworangecatfish.btcf.machine.MachineRegistry.SAW.get().asItem())) {
            helper.fail("the saw advancement icon changed without Create");
            return;
        }
        helper.succeed();
    }
}
