package io.github.neworangecatfish.btcf.dragonblade;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

/**
 * The three blade elements. Which mobs a blade counters is data: the entity type tag {@code btcf:weak_to_<element>}
 * (rime: the fire dragon; ember: the ice and lightning dragons; spark: the Ender Dragon).
 */
public enum BladeElement {
    SPARK("spark"), EMBER("ember"), RIME("rime");

    public final String id;
    public final TagKey<EntityType<?>> weak;

    BladeElement(String id) {
        this.id = id;
        this.weak = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(BtcfInfo.MOD_ID, "weak_to_" + id));
    }

    public ParticleOptions particle() {
        return switch (this) {
            case SPARK -> ParticleTypes.ELECTRIC_SPARK;
            case EMBER -> ParticleTypes.FLAME;
            case RIME -> ParticleTypes.SNOWFLAKE;
        };
    }
}
