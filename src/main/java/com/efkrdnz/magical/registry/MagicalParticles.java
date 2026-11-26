package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.particle.ForgeMatterOptions;
import com.efkrdnz.magical.particle.DraconicRingOptions;
import com.efkrdnz.magical.particle.SigilParticleOptions;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's own particles: four textured sprites tinted by the colour they are spawned in, and the
 * sigil, which carries a symbol and two colours of its own.
 *
 * <p>They exist for the half of a spell that is matter rather than light. The FX library draws
 * light - additive quads that glow and clip toward white - and was being asked to draw the debris
 * too: a glass splinter, an ember, a rune lifting off a circle, a puff of coloured smoke. A
 * textured particle on vanilla's own sheet is lit by the world, occludes and fades by alpha, which
 * is what matter does. Vanilla's own particles cover the elements that have them (flame, splash,
 * snowflake, smoke); these cover what it has no sprite for in a colour it does not come in.
 */
public final class MagicalParticles {
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, MagicalMod.MODID);

    /** A small rune glyph that lifts and fades, full bright: the arcane schools' matter. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<TintedParticleOptions>> RUNE = tinted("rune");

    /** A tumbling fragment that falls and settles, lit by the world: ice, glass, crystal, bone. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<TintedParticleOptions>> SHARD = tinted("shard");

    /** A four-pointed twinkle, full bright, drifting: sparks of light where vanilla has none in the colour. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<TintedParticleOptions>> MOTE = tinted("mote");

    /** A soft puff of coloured smoke that rises, spreads and thins: mist, miasma, a void's breath. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<TintedParticleOptions>> WISP = tinted("wisp");

    /** A music note - a quarter, an eighth, a beamed pair, a sixteenth, a half or a sharp - that bobs up and fades, full bright: the Authority of Sound. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<TintedParticleOptions>> NOTE = tinted("note");

    /** A small white feather that sinks and rocks, full bright: Final Judgement's heat rising off the bore and settling. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<TintedParticleOptions>> FEATHER = tinted("feather");

    /** A jagged slit of torn space that opens and seals where it hangs, full bright: Space Walker's fold. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<TintedParticleOptions>> FOLD_TEAR = tinted("fold_tear");

    /**
     * A symbol from the sigil library in a two-tone ink, full bright: one of 43 drawings, a core
     * colour for its strokes and a glow colour for the halo round them. Spawned through
     * {@code magic/visual/sigil/Sigils} rather than by hand.
     */
    public static final DeferredHolder<ParticleType<?>, ParticleType<SigilParticleOptions>> SIGIL =
            PARTICLES.register("sigil", () -> new ParticleType<SigilParticleOptions>(false) {
                private final MapCodec<SigilParticleOptions> codec = SigilParticleOptions.codec(this);
                private final StreamCodec<RegistryFriendlyByteBuf, SigilParticleOptions> streamCodec =
                        SigilParticleOptions.streamCodec(this);

                @Override
                public MapCodec<SigilParticleOptions> codec() {
                    return codec;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, SigilParticleOptions> streamCodec() {
                    return streamCodec;
                }
            });

    /**
     * What a forged blade throws: sparks, coals, flakes, drops, grit and the rest, each moving and
     * cooling its own way. One type and one sprite list for all of them, because the kind is part of
     * the options; see {@code forge/visual/MatterKind}.
     */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ForgeMatterOptions>> FORGE_MATTER =
            PARTICLES.register("forge_matter", () -> new ParticleType<ForgeMatterOptions>(false) {
                private final MapCodec<ForgeMatterOptions> codec = ForgeMatterOptions.codec(this);
                private final StreamCodec<RegistryFriendlyByteBuf, ForgeMatterOptions> streamCodec =
                        ForgeMatterOptions.streamCodec(this);

                @Override
                public MapCodec<ForgeMatterOptions> codec() {
                    return codec;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, ForgeMatterOptions> streamCodec() {
                    return streamCodec;
                }
            });

    /**
     * A spell's name in Draconic, as a ring that hangs where an inscribed caster fires and turns a sixth of
     * the way round. Drawn as lines of its own, not a sprite.
     */
    public static final DeferredHolder<ParticleType<?>, ParticleType<DraconicRingOptions>> DRACONIC_RING =
            PARTICLES.register("draconic_ring", () -> new ParticleType<DraconicRingOptions>(false) {
                private final MapCodec<DraconicRingOptions> codec = DraconicRingOptions.codec(this);
                private final StreamCodec<RegistryFriendlyByteBuf, DraconicRingOptions> streamCodec =
                        DraconicRingOptions.streamCodec(this);

                @Override
                public MapCodec<DraconicRingOptions> codec() {
                    return codec;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, DraconicRingOptions> streamCodec() {
                    return streamCodec;
                }
            });

    private MagicalParticles() {
    }

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }

    /** A splinter of broken air. */
    public static TintedParticleOptions glass() {
        return new TintedParticleOptions(SHARD.get(), 0xA6E8FF, 0.9F);
    }

    private static DeferredHolder<ParticleType<?>, ParticleType<TintedParticleOptions>> tinted(String name) {
        return PARTICLES.register(name, () -> new ParticleType<TintedParticleOptions>(false) {
            private final MapCodec<TintedParticleOptions> codec = TintedParticleOptions.codec(this);
            private final StreamCodec<RegistryFriendlyByteBuf, TintedParticleOptions> streamCodec =
                    TintedParticleOptions.streamCodec(this);

            @Override
            public MapCodec<TintedParticleOptions> codec() {
                return codec;
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, TintedParticleOptions> streamCodec() {
                return streamCodec;
            }
        });
    }
}
