package io.github.neworangecatfish.btcf.lamp;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** No hostile mob spawns on its own inside the ward of a lit Gloom Lamp, Blood Moon included. */
public final class GloomLampEvents {
    @SubscribeEvent
    public void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        if (blocked(event.getEntity(), event.getSpawnType()) && GloomLampWards.covers(event.getLevel().getLevel(), event.getX(), event.getY(), event.getZ())) {
            event.setResult(Event.Result.DENY);
        }
    }

    /** Natural, chunk generation, patrol and reinforcement spawns are warded; spawners, eggs and commands are not. */
    static boolean blocked(Mob mob, MobSpawnType type) {
        boolean hostile = mob instanceof Enemy || mob.getType().getCategory() == MobCategory.MONSTER;
        return hostile && (type == null || type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION
                || type == MobSpawnType.PATROL || type == MobSpawnType.REINFORCEMENT);
    }
}
