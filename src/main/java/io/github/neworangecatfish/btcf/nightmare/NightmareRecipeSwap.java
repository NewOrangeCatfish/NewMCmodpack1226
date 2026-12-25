package io.github.neworangecatfish.btcf.nightmare;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.NightmareRecipeRules;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Makes Nightmare recipes exist only while Nightmare Mode is on (rule in {@link NightmareRecipeRules}).
 *
 * <p>Why a swap: data recipes load before the world's server config, so a load-time condition cannot see
 * {@code nightmare.enabled}. So the server's {@link RecipeManager} loads every recipe, {@code RecipeManagerNightmareMixin} hands
 * the full list to {@link #loaded}, and the manager is cut down to the recipes that fit the mode. The same happens again when the
 * server starts (config known now), when the config file changes, and after every {@code /reload}. Players who are already online get
 * a new recipes packet. Players who join later get the manager's current recipes from vanilla, so a dedicated server, a joined
 * client and JEI (which reads the client manager) all see the same set. A client's own config is never read.</p>
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareRecipeSwap {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile RecipeManager managed;
    private static volatile List<Recipe<?>> full = List.of();
    private static volatile Boolean applied;

    private NightmareRecipeSwap() {}

    /** Called by the mixin at the end of {@code RecipeManager.apply}: every recipe the datapacks define is in the manager now. */
    public static void loaded(RecipeManager manager) {
        managed = manager;
        full = List.copyOf(new ArrayList<>(manager.getRecipes()));
        applied = null;
        cut(manager, NightmareState.enabled());
    }

    /** Every recipe the last data load produced, before the mode cut (tests keep it to restore after a fake reload). */
    public static List<Recipe<?>> fullRecipes() {
        return full;
    }

    /** Tests: make {@code manager} and {@code all} the loaded state again (after a test fed a different manager through {@code apply}). */
    public static void adopt(RecipeManager manager, List<Recipe<?>> all) {
        managed = manager;
        full = List.copyOf(all);
        applied = null;
    }

    /** Number of recipes the last data load produced (tests check that the mixin fired). */
    public static int loadedCount() {
        return full.size();
    }

    /** The recipes that exist while Nightmare is {@code nightmare}, taken from the full list. */
    public static List<Recipe<?>> visibleRecipes(boolean nightmare) {
        List<Recipe<?>> out = new ArrayList<>();
        for (Recipe<?> r : full) {
            if (NightmareRecipeRules.visible(r.getId().getNamespace(), r.getId().getPath(), nightmare)) {
                out.add(r);
            }
        }
        return out;
    }

    private static void cut(RecipeManager manager, boolean nightmare) {
        Boolean was = applied;
        if (was != null && was == nightmare) {
            return;
        }
        manager.replaceRecipes(visibleRecipes(nightmare));
        applied = nightmare;
        LOGGER.info("Recipes for Nightmare Mode {}: {} of {} loaded recipes", nightmare ? "on" : "off", manager.getRecipes().size(), full.size());
    }

    /**
     * Makes the server's recipes match {@code NightmareState.enabled()} and, if they changed, sends the new set to every player.
     * @return true if the recipe set changed
     */
    public static boolean sync(MinecraftServer server) {
        RecipeManager manager = server.getRecipeManager();
        if (manager != managed) {
            // Someone swapped the manager without a data load (tests do); take what it holds as the full list.
            managed = manager;
            full = List.copyOf(new ArrayList<>(manager.getRecipes()));
            applied = null;
        }
        boolean on = NightmareState.enabled();
        Boolean was = applied;
        cut(manager, on);
        boolean changed = was == null || was != on;
        if (changed) {
            send(server);
        }
        return changed;
    }

    private static void send(MinecraftServer server) {
        var players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            return;
        }
        ClientboundUpdateRecipesPacket packet = new ClientboundUpdateRecipesPacket(new ArrayList<>(server.getRecipeManager().getRecipes()));
        for (ServerPlayer p : players) {
            p.connection.send(packet);
            p.getRecipeBook().sendInitialRecipeBook(p);
        }
    }

    @SubscribeEvent
    public static void onStarting(ServerStartingEvent e) {
        sync(e.getServer());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        managed = null;
        full = List.of();
        applied = null;
    }

    /** The server config file changed (nightmare.enabled edited while the world runs). */
    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ConfigWatch {
        @SubscribeEvent
        public static void onReload(ModConfigEvent.Reloading e) {
            if (e.getConfig().getType() != ModConfig.Type.SERVER) {
                return;
            }
            var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                server.execute(() -> sync(server));
            }
        }
    }
}
