package io.github.neworangecatfish.btcf.mixin;

import io.github.neworangecatfish.btcf.worldgen.VillagePlacement;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.LegacySinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The same for the legacy elements most village houses use (see {@link SinglePoolElementAbandonmentMixin}). */
@Mixin(LegacySinglePoolElement.class)
public abstract class LegacyPoolElementAbandonmentMixin {
    @Inject(method = "getSettings", at = @At("RETURN"))
    private void btcf$abandon(Rotation rotation, BoundingBox box, boolean keepJigsaws,
            CallbackInfoReturnable<StructurePlaceSettings> cir) {
        String template = ((SinglePoolElementTemplateAccess) this).btcf$template().left().map(Object::toString).orElse("");
        VillagePlacement.addProcessor(cir.getReturnValue(), template);
    }
}
