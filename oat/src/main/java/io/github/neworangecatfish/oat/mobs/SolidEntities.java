package io.github.neworangecatfish.oat.mobs;

import java.util.concurrent.atomic.AtomicBoolean;

import io.github.neworangecatfish.oat.mixin.mobs.collide.PersistentEntitySectionManagerAccessor;
import io.github.neworangecatfish.oat.mixin.mobs.collide.ServerLevelEntitiesAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.PartEntity;

/**
 * Which entities can stand in a moving mob's way. Vanilla asks every entity near every moving mob, every tick, although in
 * the base game only boats and shulkers ever say yes. Each entity section counts the entities of a class that could; where
 * there are none, the question is not asked. Only used with the mobs.collide mixins.
 */
public final class SolidEntities {
    /** True when the class has its own answer to "can others bump into you", instead of Entity's "no". */
    private static final ClassValue<Boolean> SOLID = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return overrides(type, new String[] {"canBeCollidedWith", "m_5829_"});
        }
    };
    /** True when the class chooses itself what it collides with, as boats and minecarts do. */
    private static final ClassValue<Boolean> CHOOSY = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return overrides(type, new String[] {"canCollideWith", "m_7337_"}, Entity.class);
        }
    };

    private SolidEntities() {}

    /** Both the name in a development run and the name in the built game. A class that cannot be read counts as solid. */
    private static boolean overrides(Class<?> type, String[] names, Class<?>... parameters) {
        try {
            for (Class<?> c = type; c != null && c != Entity.class; c = c.getSuperclass()) {
                for (String name : names) {
                    try {
                        c.getDeclaredMethod(name, parameters);
                        return true;
                    } catch (NoSuchMethodException ignored) {
                        // not here, look further up
                    }
                }
            }
            return false;
        } catch (LinkageError | SecurityException e) {
            return true;
        }
    }

    public static boolean isSolid(Entity entity) {
        return SOLID.get(entity.getClass());
    }

    /** Whether vanilla's search for bumpable entities around this box can find anything. */
    public static boolean mayCollide(ServerLevel level, Entity mover, AABB box) {
        if (mover == null || CHOOSY.get(mover.getClass())) {
            return true;
        }
        // Forge adds the parts of multi-part entities outside the sections.
        for (PartEntity<?> part : level.getPartEntities()) {
            if (isSolid(part)) {
                return true;
            }
        }
        @SuppressWarnings("unchecked")
        EntitySectionStorage<Entity> sections = ((PersistentEntitySectionManagerAccessor<Entity>) ((ServerLevelEntitiesAccessor) level)
                .oat$entityManager()).oat$sectionStorage();
        AtomicBoolean found = new AtomicBoolean();
        sections.forEachAccessibleNonEmptySection(box.inflate(1.0E-7D), section -> {
            if (((SolidCount) section).oat$solid() > 0) {
                found.set(true);
                return AbortableIterationConsumer.Continuation.ABORT;
            }
            return AbortableIterationConsumer.Continuation.CONTINUE;
        });
        return found.get();
    }
}
