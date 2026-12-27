package io.github.neworangecatfish.oat.world;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * Agony Mode, a difficulty choice: the smaller spawn circle keeps the whole mob limit, so it is far more crowded than the
 * game without OAT. It is the game rule {@code oatAgonyMode}, per world and off by default: {@code /gamerule oatAgonyMode
 * true}, or "Game Rules" when making a world. Without OAT the rule does not exist and nothing else depends on it.
 */
public final class AgonyMode {
    public static final String NAME = "oatAgonyMode";
    private static GameRules.Key<GameRules.BooleanValue> rule;

    private AgonyMode() {}

    public static GameRules.Key<GameRules.BooleanValue> rule() {
        return rule;
    }

    /** Takes over the world's rule, so that a change applies from the next tick. */
    public static void read(MinecraftServer server) {
        SpawnRange.agony = server.getGameRules().getBoolean(rule);
    }

    @Mod.EventBusSubscriber(modid = "oat", bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Register {
        private Register() {}

        @SubscribeEvent
        public static void onCommonSetup(FMLCommonSetupEvent event) {
            event.enqueueWork(() -> {
                rule = GameRules.register(NAME, GameRules.Category.SPAWNING, GameRules.BooleanValue.create(false));
            });
        }
    }

    @Mod.EventBusSubscriber(modid = "oat")
    public static final class Follow {
        private Follow() {}

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.START) {
                read(event.getServer());
            }
        }
    }
}
