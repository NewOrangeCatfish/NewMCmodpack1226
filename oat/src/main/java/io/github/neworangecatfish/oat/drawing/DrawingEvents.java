package io.github.neworangecatfish.oat.drawing;

import io.github.neworangecatfish.oat.base.OatSwitches;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL32C;

/** The frame limit (no Minecraft code needs patching for it) and one line of numbers on the F3 screen. */
@Mod.EventBusSubscriber(modid = "oat", value = Dist.CLIENT)
public final class DrawingEvents {
    private static final FrameQueue<Long> FRAMES = new FrameQueue<>(new FrameQueue.Marks<>() {
        @Override
        public Long place() {
            return GL32C.glFenceSync(GL32C.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        }

        @Override
        public void await(Long mark) {
            // one second at most: a driver that never answers must not freeze the game
            GL32C.glClientWaitSync(mark, GL32C.GL_SYNC_FLUSH_COMMANDS_BIT, 1_000_000_000L);
        }

        @Override
        public void delete(Long mark) {
            GL32C.glDeleteSync(mark);
        }
    });

    private DrawingEvents() {}

    @SubscribeEvent
    public static void onFrame(TickEvent.RenderTickEvent event) {
        int limit = OatSwitches.on("drawing.frames") ? DrawingConfig.framesAhead() : 0;
        if (event.phase == TickEvent.Phase.START) {
            FRAMES.frameStart(limit);
        } else {
            FRAMES.frameEnd(limit);
        }
    }

    @SubscribeEvent
    public static void onDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        // Forge asks for these lines in every picture, also with F3 closed: without this they sit on the screen all the time.
        if (!Minecraft.getInstance().options.renderDebug) {
            return;
        }
        if (OatSwitches.on("drawing.textures")) {
            event.getRight().add("OAT textures: " + TextureAnimations.lastMoving() + " moving, " + TextureAnimations.lastStill() + " resting");
        }
        if (OatSwitches.on("drawing.rebuild")) {
            event.getRight().add("OAT rebuilds: " + ChunkRebuilds.postponed() + " postponed, " + ChunkRebuilds.waitingUploads() + " uploads waiting");
        }
    }
}
