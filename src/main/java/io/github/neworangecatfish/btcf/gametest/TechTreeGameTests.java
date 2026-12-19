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
                try (Reader r = Files.newBufferedReader(p)) {
                    cond = JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("conditions").get(0).getAsJsonObject();
                }
                ResourceLocation id = new ResourceLocation(ns, rest.substring(rest.indexOf('/') + 1));
                boolean present = recipe
                        ? server.getRecipeManager().byKey(id).isPresent()
                        : server.getAdvancements().getAdvancement(id) != null;
                boolean expected = cond.get("type").getAsString().equals("forge:mod_loaded")
                        && ModList.get().isLoaded(cond.get("modid").getAsString());
                if (present != expected) {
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
}
