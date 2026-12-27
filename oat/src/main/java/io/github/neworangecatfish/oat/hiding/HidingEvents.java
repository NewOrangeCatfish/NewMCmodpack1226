package io.github.neworangecatfish.oat.hiding;

import com.mojang.brigadier.Command;
import io.github.neworangecatfish.oat.hiding.check.HidingCheck;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Ties {@link Hiding} to the game. */
@Mod.EventBusSubscriber(modid = "oat", value = Dist.CLIENT)
public final class HidingEvents {
    private HidingEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onStage(RenderLevelStageEvent event) {
        // Mobs, items and block entities are drawn between these two points of a picture.
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            Hiding.beginWorld(event.getCamera().getPosition());
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            Hiding.endWorld();
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            Hiding.tick();
        }
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        column(event);
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        column(event);
    }

    private static void column(ChunkEvent event) {
        if (event.getLevel().isClientSide()) {
            ChunkPos pos = event.getChunk().getPos();
            Hiding.columnChanged(event.getLevel(), pos.x, pos.z);
        }
    }

    /** {@code /oathiding}: how much is being skipped right now. */
    @SubscribeEvent
    public static void onCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("oathiding").executes(context -> {
            int[] n = Hiding.counts();
            Minecraft.getInstance().player.displayClientMessage(Component.literal("OAT: not drawn right now, because they are"
                    + " behind walls: " + n[0] + " of " + n[1] + " mobs and items, " + n[2] + " of " + n[3]
                    + " chests and machines."), false);
            return Command.SINGLE_SUCCESS;
        }));
    }

    @Mod.EventBusSubscriber(modid = "oat", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class HidingModels {
        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            HidingCheck.register();
        }

        @SubscribeEvent
        public static void onModels(ModelEvent.BakingCompleted event) {
            Minecraft.getInstance().execute(Hiding::forgetModels);
        }
    }
}
