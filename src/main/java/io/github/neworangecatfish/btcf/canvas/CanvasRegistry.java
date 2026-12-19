package io.github.neworangecatfish.btcf.canvas;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The canvas: BTW's CanvasEntity is a painting with its own ten pictures. Here it is a vanilla painting entity subclass
 * ({@link CanvasEntity}, type {@code btcf:canvas}) with its own painting variants (not in the vanilla placeable tag, so a
 * painting item never shows them) and the item {@code btcf:canvas} ({@link CanvasItem}). Pictures and sizes are BTW's CanvasArt
 * table; the textures are cut from BTW CE by tools/gen_canvas_assets.py.
 */
public final class CanvasRegistry {
    private CanvasRegistry() {}

    /** name, width px, height px (BTW CanvasArt). */
    private static final Object[][] ART = {
            {"icarus", 64, 64}, {"dagon", 64, 64}, {"pentacle", 64, 64}, {"dragon", 64, 64}, {"tree_of_life", 64, 96},
            {"magician", 48, 96}, {"hanged_man", 48, 96}, {"death", 48, 96}, {"fool", 48, 96}, {"isle_of_dead", 96, 48}};

    public static final DeferredRegister<PaintingVariant> VARIANTS = DeferredRegister.create(ForgeRegistries.PAINTING_VARIANTS, BtcfInfo.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BtcfInfo.MOD_ID);
    public static final List<RegistryObject<PaintingVariant>> PICTURES = new ArrayList<>();

    public static final RegistryObject<EntityType<CanvasEntity>> CANVAS = ENTITIES.register("canvas",
            () -> EntityType.Builder.<CanvasEntity>of(CanvasEntity::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .clientTrackingRange(10).updateInterval(Integer.MAX_VALUE).build("canvas"));

    static {
        for (Object[] a : ART) {
            int w = (Integer) a[1];
            int h = (Integer) a[2];
            PICTURES.add(VARIANTS.register((String) a[0], () -> new PaintingVariant(w, h)));
        }
    }

    public static void register(IEventBus bus) {
        BtcfItems.overrideFactory("canvas", CanvasItem::new);
        VARIANTS.register(bus);
        ENTITIES.register(bus);
    }
}
