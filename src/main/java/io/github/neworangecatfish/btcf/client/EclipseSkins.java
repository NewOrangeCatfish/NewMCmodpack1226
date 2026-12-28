package io.github.neworangecatfish.btcf.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.EclipseRecolor;
import io.github.neworangecatfish.btcf.core.nightmare.EclipseRecolor.Look;
import io.github.neworangecatfish.btcf.nightmare.client.NightmareSky;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The skins mobs wear during a solar eclipse ({@link EclipseRecolor}). Each is made the first time it is drawn, from the picture in the
 * player's own resource packs, and made again after a resource reload.
 */
public final class EclipseSkins {
    private EclipseSkins() {}

    private static final Logger LOG = LoggerFactory.getLogger(BtcfInfo.MOD_ID);

    private record Skin(Look look, ResourceLocation source) {}

    private static final Map<ResourceLocation, Skin> SKINS = new HashMap<>();
    /** Skin and frame to the made texture, or to the original where it could not be made. */
    private static final Map<String, ResourceLocation> MADE = new HashMap<>();
    private static int made;

    static {
        vanilla(Look.ZOMBIE, "zombie/zombie");
        vanilla(Look.PIGLIN, "piglin/zombified_piglin");
        vanilla(Look.SKELETON, "skeleton/skeleton");
        vanilla(Look.SKELETON, "skeleton/wither_skeleton");
        vanilla(Look.CREEPER, "creeper/creeper");
        vanilla(Look.SPIDER_SKIN, "spider/spider");
        vanilla(Look.ENDERMAN, "enderman/enderman");
        vanilla(Look.ENDERMAN_EYES, "enderman/enderman_eyes");
        vanilla(Look.SQUID_SKIN, "squid/squid");
        vanilla(Look.COW, "cow/cow");
        vanilla(Look.PIG, "pig/pig");
        vanilla(Look.SHEEP_SKIN, "sheep/sheep");
        vanilla(Look.CHICKEN, "chicken");
        vanilla(Look.GHAST_SKIN, "ghast/ghast");
        vanilla(Look.GHAST_SKIN, "ghast/ghast_shooting");
        vanilla(Look.WITCH, "witch");
        vanilla(Look.BLAZE, "blaze");
        vanilla(Look.SLIME_SKIN, "slime/slime");
        // The source's horses, donkeys and mules are one animal, so all of them turn red.
        for (String coat : new String[] {"horse_white", "horse_creamy", "horse_chestnut", "horse_brown", "horse_black", "horse_gray",
                "horse_darkbrown", "horse_skeleton", "horse_zombie", "donkey", "mule"}) {
            vanilla(Look.HORSE, "horse/" + coat);
        }
        ours(Look.FIRE_CREEPER, "fire_creeper/fire_creeper", "creeper/creeper");
        ours(Look.SHADOW_ZOMBIE, "shadow_zombie/shadow_zombie", "zombie/zombie");
        ours(Look.FIRE_SKELETON, "skeleton_variant/fire", "skeleton/skeleton");
        ours(Look.ICE_SKELETON, "skeleton_variant/ice", "skeleton/skeleton");
        ours(Look.ENDER_SKELETON, "skeleton_variant/ender", "skeleton/skeleton");
    }

    private static ResourceLocation entity(String namespace, String name) {
        return new ResourceLocation(namespace, "textures/entity/" + name + ".png");
    }

    private static void vanilla(Look look, String name) {
        SKINS.put(entity("minecraft", name), new Skin(look, entity("minecraft", name)));
    }

    private static void ours(Look look, String name, String source) {
        SKINS.put(entity(BtcfInfo.MOD_ID, name), new Skin(look, entity("minecraft", source)));
    }

    /** True while {@code e} wears its eclipse look. */
    public static boolean on(Entity e) {
        return NightmareSky.mobsEclipsed(e.level());
    }

    /** The texture to draw {@code e} with: {@code original}, or its eclipse skin. */
    public static ResourceLocation swap(ResourceLocation original, Entity e) {
        if (original == null || !on(e)) {
            return original;
        }
        Skin skin = SKINS.get(original);
        if (skin == null) {
            return original;
        }
        int frame = skin.look() == Look.CHICKEN ? EclipseRecolor.chickenFrame(e.tickCount)
                : e instanceof Slime slime ? slime.getSize() % 8 : 0;
        String key = original + "#" + frame;
        ResourceLocation done = MADE.get(key);
        if (done == null) {
            done = make(skin, frame, original);
            MADE.put(key, done);
        }
        return done;
    }

    private static ResourceLocation make(Skin skin, int frame, ResourceLocation original) {
        try (NativeImage source = read(skin.source())) {
            int w = source.getWidth();
            int h = source.getHeight();
            int[] stamp = null;
            if (skin.look() == Look.PIG) {
                try (NativeImage creeper = read(entity("minecraft", "creeper/creeper"))) {
                    if (creeper.getWidth() == w && creeper.getHeight() == h) {
                        stamp = pixels(creeper);
                    }
                }
            }
            int[] out = EclipseRecolor.apply(skin.look(), pixels(source), w, h, stamp, frame);
            NativeImage image = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    image.setPixelRGBA(x, y, swapRedBlue(out[y * w + x]));
                }
            }
            ResourceLocation id = new ResourceLocation(BtcfInfo.MOD_ID, "eclipse/" + made++);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            return id;
        } catch (IOException | RuntimeException e) {
            LOG.warn("No eclipse skin made from {}", skin.source(), e);
            return original;
        }
    }

    private static NativeImage read(ResourceLocation id) throws IOException {
        try (InputStream in = Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).open()) {
            return NativeImage.read(in);
        }
    }

    private static int[] pixels(NativeImage image) {
        int w = image.getWidth();
        int[] out = new int[w * image.getHeight()];
        for (int i = 0; i < out.length; i++) {
            out[i] = swapRedBlue(image.getPixelRGBA(i % w, i / w));
        }
        return out;
    }

    /** The game's images are {@code 0xAABBGGRR}; this turns them into {@code 0xAARRGGBB} and back. */
    private static int swapRedBlue(int c) {
        return c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF;
    }

    private static void forget() {
        MADE.forEach((key, id) -> {
            if (id.getPath().startsWith("eclipse/")) {
                Minecraft.getInstance().getTextureManager().release(id);
            }
        });
        MADE.clear();
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class EclipseSkinsRegister {
        @SubscribeEvent
        public static void reload(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) manager -> forget());
        }
    }
}
