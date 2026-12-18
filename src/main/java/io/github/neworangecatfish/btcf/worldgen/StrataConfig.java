package io.github.neworangecatfish.btcf.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Config of {@link StrataFeature}. {@code topY} is the highest y of the layer (inclusive) when the column roll is 0;
 * {@code topRandom} columns roll 0 to topRandom-1 extra blocks (BTW CE: "24 + rand(2)").
 */
public record StrataConfig(BlockState state, HolderSet<Block> replaceable, int topY, int topRandom)
        implements FeatureConfiguration {
    public static final Codec<StrataConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("state").forGetter(StrataConfig::state),
            RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("replaceable").forGetter(StrataConfig::replaceable),
            Codec.intRange(-2048, 2048).fieldOf("top_y").forGetter(StrataConfig::topY),
            Codec.intRange(1, 16).optionalFieldOf("top_random", 1).forGetter(StrataConfig::topRandom)
    ).apply(i, StrataConfig::new));
}
