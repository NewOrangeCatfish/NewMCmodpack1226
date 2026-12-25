package io.github.neworangecatfish.btcf.mixin;

import com.mojang.datafixers.util.Either;
import io.github.neworangecatfish.btcf.worldgen.VillagePlacement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.LegacySinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Village pieces near the spawn lose their doors, glass and so on. The legacy elements have their own mixin. */
@Mixin(SinglePoolElement.class)
public abstract class SinglePoolElementAbandonmentMixin {
    @Shadow @Final protected Either<ResourceLocation, StructureTemplate> template;

    @Inject(method = "getSettings", at = @At("RETURN"))
    private void btcf$abandon(Rotation rotation, BoundingBox box, boolean keepJigsaws,
            CallbackInfoReturnable<StructurePlaceSettings> cir) {
        // A legacy element adds "skip air" after this; the air written for a removed block has to get through, so it waits.
        if (!((Object) this instanceof LegacySinglePoolElement)) {
            VillagePlacement.addProcessor(cir.getReturnValue(), template.left().map(Object::toString).orElse(""));
        }
    }
}
