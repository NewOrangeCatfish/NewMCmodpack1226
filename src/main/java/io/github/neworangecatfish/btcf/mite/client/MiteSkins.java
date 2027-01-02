package io.github.neworangecatfish.btcf.mite.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.mite.MiteRecolor;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The looks of the mobs after MITE, made when first drawn from the textures in the player's own resource packs and made again
 * after a resource reload. Nothing of Mojang's is stored in the mod.
 */
public final class MiteSkins {
    private MiteSkins() {}

    private static final Logger LOG = LoggerFactory.getLogger(BtcfInfo.MOD_ID);
    private static final Map<String, ResourceLocation> MADE = new HashMap<>();

    private static ResourceLocation vanilla(String path) {
        return new ResourceLocation("minecraft", "textures/" + path + ".png");
    }

    private static NativeImage read(ResourceLocation at) throws IOException {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(at)) {
            return NativeImage.read(in);
        }
    }

    /** NativeImage keeps red and blue the other way round; the swap is its own inverse. */
    private static int swap(int colour) {
        return colour & 0xFF00FF00 | (colour & 0xFF) << 16 | colour >> 16 & 0xFF;
    }

    private static ResourceLocation register(String key, NativeImage image) {
        ResourceLocation at = new ResourceLocation(BtcfInfo.MOD_ID, "dynamic/mite/" + key);
        Minecraft.getInstance().getTextureManager().register(at, new DynamicTexture(image));
        return at;
    }

    private static ResourceLocation cached(String key, ResourceLocation fallback, Supplier<ResourceLocation> maker) {
        ResourceLocation done = MADE.get(key);
        if (done == null) {
            try {
                done = maker.get();
            } catch (RuntimeException e) {
                LOG.warn("could not make the skin {}", key, e);
                done = fallback;
            }
            MADE.put(key, done);
        }
        return done;
    }

    /** {@code source} (a vanilla texture path) repainted; {@code alpha} -1 keeps the source's own opacity. */
    public static ResourceLocation tinted(String key, String source, int mid, int high, int alpha) {
        ResourceLocation from = vanilla(source);
        return cached(key, from, () -> {
            try (NativeImage image = read(from)) {
                NativeImage out = new NativeImage(image.getWidth(), image.getHeight(), true);
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        out.setPixelRGBA(x, y, swap(MiteRecolor.ramp(swap(image.getPixelRGBA(x, y)), mid, high, alpha)));
                    }
                }
                return register(key, out);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /**
     * A 64 by 64 body skin tiled from a block's texture. The hat's part of the sheet stays clear: a filled hat is a second
     * head around the first and hides the glowing eyes.
     */
    public static ResourceLocation tiled(String key, String block) {
        ResourceLocation from = vanilla("block/" + block);
        return cached(key, from, () -> {
            try (NativeImage image = read(from)) {
                int side = image.getWidth(); // an animated texture is a tall strip: only its first frame
                NativeImage out = new NativeImage(64, 64, true);
                for (int y = 0; y < 64; y++) {
                    for (int x = 0; x < 64; x++) {
                        boolean hat = x >= 32 && y < 16;
                        out.setPixelRGBA(x, y, hat ? 0 : image.getPixelRGBA(x * side / 16 % side, y * side / 16 % side));
                    }
                }
                return register(key, out);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** A see-through sheet with glowing pixels at {@code spots} (x, y pairs). */
    public static ResourceLocation eyes(String key, int width, int height, int argb, int... spots) {
        return cached(key, null, () -> {
            NativeImage out = new NativeImage(width, height, true);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    out.setPixelRGBA(x, y, 0);
                }
            }
            for (int i = 0; i + 1 < spots.length; i += 2) {
                out.setPixelRGBA(spots[i], spots[i + 1], swap(argb));
            }
            return register(key, out);
        });
    }

    private static void reload() {
        MADE.values().forEach(at -> {
            if (at != null && at.getNamespace().equals(BtcfInfo.MOD_ID)) {
                Minecraft.getInstance().getTextureManager().release(at);
            }
        });
        MADE.clear();
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Reload {
        @SubscribeEvent
        public static void listeners(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener((ResourceManagerReloadListener) manager -> reload());
        }
    }
}
