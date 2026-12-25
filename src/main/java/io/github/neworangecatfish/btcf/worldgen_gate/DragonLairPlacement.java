package io.github.neworangecatfish.btcf.worldgen_gate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

/**
 * Structure placement {@code btcf:dragon_defeated_spread}: the vanilla random spread, but a structure chunk only exists once
 * the Ender Dragon has been killed ({@link DragonGate}). The tech tree data pack overrides the Ice and Fire
 * {@code dragon_cave} and {@code dragon_roost} structure sets with it, so no dragon lair generates before the End is won.
 * Chunks that already generated stay as they are. The JSON fields are the same as {@code minecraft:random_spread}.
 */
public final class DragonLairPlacement extends RandomSpreadStructurePlacement {
    public static final Codec<DragonLairPlacement> CODEC = RecordCodecBuilder.create(i -> i.group(
            Vec3i.offsetCodec(16).optionalFieldOf("locate_offset", Vec3i.ZERO).forGetter(p -> p.locateOffset()),
            StructurePlacement.FrequencyReductionMethod.CODEC.optionalFieldOf("frequency_reduction_method", StructurePlacement.FrequencyReductionMethod.DEFAULT).forGetter(p -> p.frequencyReductionMethod()),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("frequency", 1.0F).forGetter(p -> p.frequency()),
            Codec.INT.fieldOf("salt").forGetter(p -> p.salt()),
            StructurePlacement.ExclusionZone.CODEC.optionalFieldOf("exclusion_zone").forGetter(p -> p.exclusionZone()),
            Codec.intRange(0, 4096).fieldOf("spacing").forGetter(p -> p.spacing()),
            Codec.intRange(0, 4096).fieldOf("separation").forGetter(p -> p.separation()),
            RandomSpreadType.CODEC.optionalFieldOf("spread_type", RandomSpreadType.LINEAR).forGetter(p -> p.spreadType())
    ).apply(i, DragonLairPlacement::new));

    public DragonLairPlacement(Vec3i locateOffset, StructurePlacement.FrequencyReductionMethod method, float frequency, int salt,
                               Optional<StructurePlacement.ExclusionZone> exclusionZone, int spacing, int separation, RandomSpreadType type) {
        super(locateOffset, method, frequency, salt, exclusionZone, spacing, separation, type);
    }

    @Override
    public boolean isStructureChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        return DragonGate.defeated() && super.isStructureChunk(state, chunkX, chunkZ);
    }

    @Override
    public StructurePlacementType<?> type() {
        return Registration.TYPE.get();
    }
}
