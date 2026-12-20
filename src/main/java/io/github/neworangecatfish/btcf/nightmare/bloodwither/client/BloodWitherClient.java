package io.github.neworangecatfish.btcf.nightmare.bloodwither.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.bloodwither.BloodWitherMobs;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.entity.WitherBossRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Renderers of the Bloodwither, the Wither Minion and the Falling Chicken (textures from Nightmare Mode 1.1.6 by elmi2305, MIT). */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BloodWitherClient {
    private BloodWitherClient() {}

    private static final ResourceLocation WITHER = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/blood_wither/blood_wither.png");
    private static final ResourceLocation MINION = new ResourceLocation(BtcfInfo.MOD_ID, "textures/entity/wither_minion/wither_minion.png");

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(BloodWitherMobs.BLOOD_WITHER.get(), ctx -> new WitherBossRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(WitherBoss wither) {
                return WITHER;
            }
        });
        e.registerEntityRenderer(BloodWitherMobs.WITHER_MINION.get(), ctx -> new IronGolemRenderer(ctx) {
            @Override
            public ResourceLocation getTextureLocation(IronGolem golem) {
                return MINION;
            }
        });
        e.registerEntityRenderer(BloodWitherMobs.FALLING_CHICKEN.get(), ChickenRenderer::new);
    }
}
