package io.github.neworangecatfish.oat.mixin.mobs.collide;

import java.util.List;

import io.github.neworangecatfish.oat.mobs.SolidEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** See {@link SolidEntities}. {@code require = 0}: if another mod got here first, its way stays. */
@Mixin(Entity.class)
public abstract class EntityCollideMixin {
    @Redirect(method = "collide", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<VoxelShape> oat$entityCollisions(Level level, Entity mover, AABB box) {
        if (level instanceof ServerLevel server && !SolidEntities.mayCollide(server, mover, box)) {
            return List.of();
        }
        return level.getEntityCollisions(mover, box);
    }
}
