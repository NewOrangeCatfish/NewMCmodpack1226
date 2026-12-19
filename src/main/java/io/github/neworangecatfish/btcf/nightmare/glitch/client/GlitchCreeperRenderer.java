package io.github.neworangecatfish.btcf.nightmare.glitch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.glitch.GlitchMobs;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Renders the Glitch Creeper: NM skin (MIT) with the squash, flicker, spin and mirror jumps of the original. Needs a playtest. */
public class GlitchCreeperRenderer extends CreeperRenderer {
    private static final ResourceLocation TEXTURE = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/glitch_creeper/glitch_creeper.png");

    public GlitchCreeperRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(Creeper creeper) {
        return TEXTURE;
    }

    @Override
    protected void scale(Creeper creeper, PoseStack pose, float partial) {
        super.scale(creeper, pose, partial);
        long time = creeper.level().getGameTime() + creeper.getId() * 31L;
        pose.scale((float) (1.0 + Math.sin(time * 0.13) * 0.05), (float) (1.0 + Math.cos(time * 0.11) * 0.05), (float) (1.0 + Math.sin(time * 0.19) * 0.05));
        if ((time / 3) % 7 == 0) {
            pose.mulPose(Axis.YP.rotationDegrees((time * 37) % 360));
        }
        if ((time / 5) % 13 == 0) {
            pose.mulPose(Axis.XP.rotationDegrees((time * 61) % 360));
        }
        if ((time / 7) % 11 == 0) {
            pose.mulPose(Axis.ZP.rotationDegrees((time * 89) % 360));
        }
        if ((time / 2) % 13 == 0) {
            pose.translate(Math.sin(time * 1.7) * 0.3, Math.cos(time * 2.1) * 0.3, Math.sin(time * 1.3) * 0.3);
        }
        if ((time / 11) % 31 == 0) {
            pose.scale(((time / 11) & 1) == 0 ? -1.0F : 1.0F, 1.0F, 1.0F);
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(GlitchMobs.GLITCH_CREEPER.get(), GlitchCreeperRenderer::new);
        }
    }
}
