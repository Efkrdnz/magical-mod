package com.efkrdnz.magical.particle;

import com.efkrdnz.magical.inscription.core.Draconic;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;

/**
 * A spell's name as a Draconic ring in the air, after Arcane Engineering by Gorilla of Destiny: the word,
 * the colour it is written in, its radius in blocks and the way its face looks. By hand it is
 * {@code /particle magical:draconic_ring{word:"needle",colour:6335231,radius:0.4,dx:0,dy:0,dz:1}}.
 */
public record DraconicRingOptions(ParticleType<DraconicRingOptions> type, String word, int colour, float radius, float dx, float dy, float dz)
        implements ParticleOptions {
    public static final float MOST_RADIUS = 2.0F;

    public DraconicRingOptions {
        word = Draconic.word(word);
        colour &= 0xFFFFFF;
        radius = Mth.clamp(Float.isFinite(radius) ? radius : 0.4F, 0.05F, MOST_RADIUS);
        float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (!(length > 1.0E-4F) || !Float.isFinite(length)) {
            dx = 0.0F;
            dy = 0.0F;
            dz = 1.0F;
        } else {
            dx /= length;
            dy /= length;
            dz /= length;
        }
    }

    @Override
    public ParticleType<DraconicRingOptions> getType() {
        return type;
    }

    public static MapCodec<DraconicRingOptions> codec(ParticleType<DraconicRingOptions> type) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                        Codec.STRING.fieldOf("word").forGetter(DraconicRingOptions::word),
                        ExtraCodecs.RGB_COLOR_CODEC.optionalFieldOf("colour", 0x60AAFF).forGetter(DraconicRingOptions::colour),
                        Codec.FLOAT.optionalFieldOf("radius", 0.4F).forGetter(DraconicRingOptions::radius),
                        Codec.FLOAT.optionalFieldOf("dx", 0.0F).forGetter(DraconicRingOptions::dx),
                        Codec.FLOAT.optionalFieldOf("dy", 0.0F).forGetter(DraconicRingOptions::dy),
                        Codec.FLOAT.optionalFieldOf("dz", 1.0F).forGetter(DraconicRingOptions::dz))
                .apply(instance, (word, colour, radius, dx, dy, dz) -> new DraconicRingOptions(type, word, colour, radius, dx, dy, dz)));
    }

    public static StreamCodec<RegistryFriendlyByteBuf, DraconicRingOptions> streamCodec(ParticleType<DraconicRingOptions> type) {
        return StreamCodec.composite(
                ByteBufCodecs.stringUtf8(Draconic.MAX_LETTERS), DraconicRingOptions::word,
                ByteBufCodecs.INT, DraconicRingOptions::colour,
                ByteBufCodecs.FLOAT, DraconicRingOptions::radius,
                ByteBufCodecs.FLOAT, DraconicRingOptions::dx,
                ByteBufCodecs.FLOAT, DraconicRingOptions::dy,
                ByteBufCodecs.FLOAT, DraconicRingOptions::dz,
                (word, colour, radius, dx, dy, dz) -> new DraconicRingOptions(type, word, colour, radius, dx, dy, dz));
    }
}
