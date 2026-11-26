package com.efkrdnz.magical.tower.floor.firmament;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/** One biome per {@link Zone}, chosen from the pure terrain, so the sky and fog follow the tear. */
public final class FirmamentBiomeSource extends BiomeSource {
    public static final MapCodec<FirmamentBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Biome.CODEC.fieldOf("plateau").forGetter(source -> source.biomes.get(Zone.PLATEAU)),
            Biome.CODEC.fieldOf("fractures").forGetter(source -> source.biomes.get(Zone.FRACTURES)),
            Biome.CODEC.fieldOf("drift").forGetter(source -> source.biomes.get(Zone.DRIFT)),
            Biome.CODEC.fieldOf("shardfield").forGetter(source -> source.biomes.get(Zone.SHARDFIELD)),
            Biome.CODEC.fieldOf("rift").forGetter(source -> source.biomes.get(Zone.RIFT)),
            Biome.CODEC.fieldOf("abyss").forGetter(source -> source.biomes.get(Zone.ABYSS))
    ).apply(instance, FirmamentBiomeSource::new));

    private final Map<Zone, Holder<Biome>> biomes = new EnumMap<>(Zone.class);

    public FirmamentBiomeSource(Holder<Biome> plateau, Holder<Biome> fractures, Holder<Biome> drift,
            Holder<Biome> shardfield, Holder<Biome> rift, Holder<Biome> abyss) {
        biomes.put(Zone.PLATEAU, plateau);
        biomes.put(Zone.FRACTURES, fractures);
        biomes.put(Zone.DRIFT, drift);
        biomes.put(Zone.SHARDFIELD, shardfield);
        biomes.put(Zone.RIFT, rift);
        biomes.put(Zone.ABYSS, abyss);
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomes.values().stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return biomes.get(FirmamentTerrain.WORLD.zone(QuartPos.toBlock(x), QuartPos.toBlock(y), QuartPos.toBlock(z)));
    }
}
