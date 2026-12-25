package io.github.neworangecatfish.btcf.underworld.client;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.underworld.UnderworldBlocks;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The rift is drawn with its particles only, so it needs no model. */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class UnderworldClient {
    private UnderworldClient() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(UnderworldBlocks.RIFT.get(), NoopRenderer::new);
    }

    /** Vanilla's grey oak leaves and lilac, tinted: the source's leaf colours, and dark or pale for its two shrubs. */
    private static final int GOLD = 0xffe600;
    private static final int SHADOW = 0x1b181f;
    private static final int VOID = 0x3a3d42;
    private static final int LUCID = 0xffd6ee;

    /** The source's sky: the overworld's, with the clouds at height 133. */
    @SubscribeEvent
    public static void sky(RegisterDimensionSpecialEffectsEvent e) {
        e.register(new ResourceLocation(BtcfInfo.MOD_ID, "underworld"),
                new DimensionSpecialEffects(133.0F, true, DimensionSpecialEffects.SkyType.NORMAL, false, false) {
                    @Override
                    public Vec3 getBrightnessDependentFogColor(Vec3 colour, float brightness) {
                        return colour.multiply(brightness * 0.94F + 0.06F, brightness * 0.94F + 0.06F, brightness * 0.91F + 0.09F);
                    }

                    @Override
                    public boolean isFoggyAt(int x, int z) {
                        return false;
                    }
                });
    }

    /** Blood wood leaves are vanilla's grey oak leaves, so they need their red. */
    private static final int BLOOD = 0xa01818;

    @SubscribeEvent
    public static void blockColours(RegisterColorHandlersEvent.Block e) {
        e.register((state, level, pos, index) -> BLOOD, BtcfBlocks.get("blood_wood_leaves"));
        e.register((state, level, pos, index) -> GOLD, UnderworldBlocks.GOLD_LEAVES.get());
        e.register((state, level, pos, index) -> SHADOW, UnderworldBlocks.SHADOW_LEAVES.get());
        e.register((state, level, pos, index) -> VOID, UnderworldBlocks.VOID_SHRUB.get());
        e.register((state, level, pos, index) -> LUCID, UnderworldBlocks.LUCID_BLOOM.get());
    }

    @SubscribeEvent
    public static void itemColours(RegisterColorHandlersEvent.Item e) {
        e.register((stack, index) -> BLOOD, BtcfBlocks.get("blood_wood_leaves"));
        e.register((stack, index) -> GOLD, UnderworldBlocks.GOLD_LEAVES.get());
        e.register((stack, index) -> SHADOW, UnderworldBlocks.SHADOW_LEAVES.get());
        e.register((stack, index) -> VOID, UnderworldBlocks.VOID_SHRUB.get());
        e.register((stack, index) -> LUCID, UnderworldBlocks.LUCID_BLOOM.get());
    }
}
