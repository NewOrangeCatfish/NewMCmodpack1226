package io.github.neworangecatfish.btcf.endgame.client;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import io.github.neworangecatfish.btcf.endgame.SightEvents;
import io.github.neworangecatfish.btcf.endgame.SoulforgedArmor;
import io.github.neworangecatfish.btcf.endgame.logic.SightRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

/**
 * True sight and ender spectacles on the client: a screen blur while the spectacles are worn, particles where monsters
 * can spawn within 10 blocks, and (true sight only) particles in the spawn chunks of the overworld. Needs a playtest.
 */
public final class SightClient {
    private SightClient() {}

    private static final ResourceLocation BLUR = new ResourceLocation(BtcfInfo.MOD_ID, "textures/gui/overlay/spectacles_blur.png");
    private static final DustParticleOptions SPAWN_DUST = new DustParticleOptions(new Vector3f(0.9F, 0.15F, 0.15F), 0.8F);
    private static final DustParticleOptions INNER_DUST = new DustParticleOptions(new Vector3f(0.2F, 0.8F, 0.3F), 0.8F);
    private static final DustParticleOptions OUTER_DUST = new DustParticleOptions(new Vector3f(0.2F, 0.4F, 0.9F), 0.8F);
    private static final DustParticleOptions POINT_DUST = new DustParticleOptions(new Vector3f(1.0F, 0.9F, 0.2F), 1.2F);

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent e) {
            e.registerAbove(VanillaGuiOverlay.VIGNETTE.id(), "spectacles_blur", (gui, g, partial, w, h) -> {
                LocalPlayer p = Minecraft.getInstance().player;
                if (p == null || !SoulforgedArmor.wearingEnderSpectacles(p)) return;
                RenderSystem.disableDepthTest();
                RenderSystem.enableBlend();
                g.blit(BLUR, 0, 0, 0, 0.0F, 0.0F, w, h, w, h);
                RenderSystem.disableBlend();
                RenderSystem.enableDepthTest();
            });
        }
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.isPaused() || mc.level == null || mc.player == null) return;
            if (!SightEvents.seesSpawns(mc.player)) return;
            spawnParticles(mc.level, mc.player);
            if (mc.player.hasEffect(EndgameRegistry.TRUE_SIGHT.get()) && mc.level.dimension() == Level.OVERWORLD) spawnChunkParticles(mc.level, mc.player);
        }
    }

    /** About 250 random cells of the 21 x 21 x 21 block around the player per tick; each spawnable one may show a particle. */
    static void spawnParticles(ClientLevel level, LocalPlayer p) {
        RandomSource r = level.random;
        BlockPos c = p.blockPosition();
        int n = SightRules.SCAN_RADIUS;
        for (int i = 0; i < 250; i++) {
            BlockPos pos = c.offset(r.nextInt(2 * n + 1) - n, r.nextInt(2 * n + 1) - n, r.nextInt(2 * n + 1) - n);
            if (!spawnable(level, pos) || r.nextInt(4) != 0) continue;
            level.addParticle(SPAWN_DUST, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble() * 0.25, pos.getZ() + r.nextDouble(), 0, 0, 0);
        }
    }

    static boolean spawnable(ClientLevel level, BlockPos pos) {
        BlockState at = level.getBlockState(pos);
        BlockPos below = pos.below();
        boolean free = at.getCollisionShape(level, pos).isEmpty() && at.getFluidState().isEmpty() && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
        boolean floor = level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
        return SightRules.canMobsSpawnHere(free, floor, level.getBrightness(LightLayer.BLOCK, pos), level.getBrightness(LightLayer.SKY, pos));
    }

    static void spawnChunkParticles(ClientLevel level, LocalPlayer p) {
        BlockPos spawn = level.getSharedSpawnPos();
        RandomSource r = level.random;
        for (int i = 0; i < 200; i++) {
            double x = p.getX() - 10 + r.nextDouble() * 20;
            double y = p.getY() - 10 + r.nextDouble() * 20;
            double z = p.getZ() - 10 + r.nextDouble() * 20;
            if (y < level.getMinBuildHeight() || y > level.getMaxBuildHeight()) continue;
            var zone = SightRules.spawnZone((int) Math.floor(x), (int) Math.floor(z), spawn.getX(), spawn.getZ(), true);
            switch (zone) {
                case SPAWN_POINT -> level.addParticle(POINT_DUST, x, y, z, 0, 0, 0);
                case INNER -> level.addParticle(INNER_DUST, x, y, z, 0, 0, 0);
                case OUTER -> level.addParticle(OUTER_DUST, x, y, z, 0, 0, 0);
                default -> { }
            }
        }
    }
}
