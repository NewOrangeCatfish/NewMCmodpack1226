package io.github.neworangecatfish.btcf.endgame.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.neworangecatfish.btcf.endgame.beacon.BeaconKind;
import io.github.neworangecatfish.btcf.endgame.beacon.BtcfBeaconBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Draws the beam of a working BTW beacon with the vanilla beam renderer, tinted by the effect. */
public class BeaconBeamRenderer implements BlockEntityRenderer<BtcfBeaconBlockEntity> {
    public BeaconBeamRenderer(BlockEntityRendererProvider.Context ctx) {}

    private static float[] color(BeaconKind k) {
        return switch (k) {
            case HASTE -> new float[]{1.0F, 0.85F, 0.2F};
            case FORTUNE -> new float[]{0.4F, 1.0F, 1.0F};
            case LOOTING -> new float[]{0.2F, 1.0F, 0.4F};
            case TRUE_SIGHT -> new float[]{0.3F, 0.4F, 1.0F};
            case NIGHT_VISION -> new float[]{1.0F, 1.0F, 0.6F};
            case HELLFIRE -> new float[]{1.0F, 0.4F, 0.1F};
            case NAUSEA -> new float[]{0.6F, 0.4F, 0.2F};
            case ENDER_ANTENNA -> new float[]{0.6F, 0.2F, 0.9F};
            case SPAWN_ANCHOR -> new float[]{0.9F, 0.9F, 0.95F};
            case COMPANION -> new float[]{0.8F, 0.8F, 0.8F};
            case STRENGTH -> new float[]{0.8F, 0.1F, 0.1F};
            case SPEED -> new float[]{0.4F, 0.9F, 1.0F};
            case JUNGLE_REPEL -> new float[]{0.5F, 0.9F, 0.3F};
            default -> new float[]{1.0F, 1.0F, 1.0F};
        };
    }

    @Override
    public void render(BtcfBeaconBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!be.isActive() || be.getLevel() == null) return;
        BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partial, 1.0F, be.getLevel().getGameTime(), 0, 1024, color(be.getKind()), 0.2F, 0.25F);
    }

    @Override
    public boolean shouldRenderOffScreen(BtcfBeaconBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
