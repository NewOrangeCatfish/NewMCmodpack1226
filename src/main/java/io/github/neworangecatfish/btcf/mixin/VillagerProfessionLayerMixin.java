package io.github.neworangecatfish.btcf.mixin;

import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A zombie villager keeps its BTW profession, for which there is no clothing texture (it would draw as magenta squares): draw
 * the matching vanilla profession's clothes, as the living BTW villager's renderer does.
 */
@Mixin(VillagerProfessionLayer.class)
public abstract class VillagerProfessionLayerMixin {
    @ModifyVariable(method = "getResourceLocation", at = @At("HEAD"), argsOnly = true)
    private ResourceLocation btcf$vanillaClothes(ResourceLocation profession) {
        if (!profession.getNamespace().equals("btcf")) return profession;
        String vanilla = switch (profession.getPath()) {
            case "farmer" -> "farmer";
            case "librarian" -> "librarian";
            case "priest" -> "cleric";
            case "butcher" -> "butcher";
            case "blacksmith" -> "armorer";
            case "merchant" -> "cartographer";
            default -> null;
        };
        return vanilla == null ? profession : new ResourceLocation("minecraft", vanilla);
    }
}
