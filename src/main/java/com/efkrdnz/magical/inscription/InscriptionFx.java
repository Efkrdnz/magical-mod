package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Draconic;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.particle.DraconicRingOptions;
import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import com.efkrdnz.magical.registry.MagicalSounds;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** What an inscribed item does that anybody near can see and hear. Vanilla's matter and the mod's motes. */
final class InscriptionFx {
    private static final int AMBER = 0xFFB86C;

    private InscriptionFx() {
    }

    static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static void left(ServerLevel level, Vec3 at, int slot) {
        sound(level, at, MagicalSounds.INSCRIPTION_SLOT.get(), 0.5F, 1.25F - 0.1F * slot);
    }

    static void cast(ServerLevel level, Vec3 at, int slot, int light) {
        motes(level, at, light, 3 + 2 * slot, 0.05D + 0.02D * slot);
        sound(level, at, MagicalSounds.INSCRIPTION_CAST.get(), slot == 0 ? 0.25F : 0.6F, 1.3F - 0.1F * slot);
    }

    /**
     * The spell's name as a Draconic ring where it leaves, its face toward where it goes. A cantrip's is
     * small; a slot's grows with its level. Sent past the particle limiter, because a ring is a word.
     */
    static void ring(Site site, Spell spell, int slot, int light) {
        String word = spell == null || spell.isEmpty() ? "" : Draconic.wordOf(spell.ids().get(0));
        if (word.isEmpty()) {
            return;
        }
        Vec3 from = site.loose() ? site.at() : site.end();
        Vec3 way = site.look(from);
        Vec3 at = from.add(way.scale(0.6D));
        float radius = slot == 0 ? 0.38F : 0.42F + 0.08F * slot;
        DraconicRingOptions ring = new DraconicRingOptions(MagicalParticles.DRACONIC_RING.get(), word, light, radius,
                (float) way.x, (float) way.y, (float) way.z);
        for (ServerPlayer near : site.level().players()) {
            site.level().sendParticles(near, ring, true, false, at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    static void fizzle(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 4, 0.06D, 0.06D, 0.06D, 0.02D);
        sound(level, at, MagicalSounds.INSCRIPTION_FIZZLE.get(), 0.7F, 1.0F);
    }

    /** Cantrips leaving: sparks of every colour. */
    static void vent(ServerLevel level, Vec3 at) {
        RandomSource random = level.random;
        for (int i = 0; i < 6; i++) {
            spray(level, at, mote(Mth.hsvToRgb(random.nextFloat(), 0.55F, 1.0F), 0.8F), 0.12D);
        }
    }

    static void poured(ServerLevel level, Vec3 at, int light, boolean full) {
        if (full) {
            motes(level, at, light, 4, 0.04D);
        }
        sound(level, at, full ? MagicalSounds.INSCRIPTION_FULL.get() : MagicalSounds.INSCRIPTION_POUR.get(), full ? 0.6F : 0.35F,
                0.95F + 0.1F * level.random.nextFloat());
    }

    /** The cloud of it is everybody's but the holder's own: at arm's length it is all they would see. */
    static void burst(Site site, Vec3 at, int slot) {
        ServerLevel level = site.level();
        ServerPlayer holder = site.loose() ? null : site.owner();
        double reach = InscriptionBurst.reach(slot);
        int ring = 8 + 3 * slot;
        for (int i = 0; i < ring; i++) {
            float turn = Mth.TWO_PI * i / ring;
            double speed = 0.08D * reach;
            level.sendParticles(ParticleTypes.POOF, at.x, at.y - 0.9D, at.z, 0, Mth.cos(turn) * speed, 0.02D, Mth.sin(turn) * speed, 1.0D);
        }
        for (ServerPlayer near : level.players()) {
            if (near != holder) {
                level.sendParticles(near, ParticleTypes.EXPLOSION, false, false, at.x, at.y, at.z, 1 + slot / 2, 0.3D, 0.3D, 0.3D, 0.0D);
            }
        }
        motes(level, at, AMBER, 10 + 4 * slot, 0.18D);
        sound(level, at, MagicalSounds.INSCRIPTION_BURST.get(), 1.1F, 1.1F - 0.06F * slot);
    }

    /** Something that was used up: what it was made of, and the sound of it. */
    static void broken(ServerLevel level, Vec3 at, ItemStack stack) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)), at.x, at.y, at.z, 10, 0.1D, 0.1D, 0.1D, 0.08D);
        sound(level, at, SoundEvents.ITEM_BREAK, 0.7F, 1.2F);
    }

    static void motes(ServerLevel level, Vec3 at, int rgb, int count, double speed) {
        for (int i = 0; i < count; i++) {
            spray(level, at, mote(rgb, 0.8F), speed);
        }
    }

    private static ParticleOptions mote(int rgb, float scale) {
        return new TintedParticleOptions(MagicalParticles.MOTE.get(), rgb & 0xFFFFFF, scale);
    }

    private static void spray(ServerLevel level, Vec3 at, ParticleOptions what, double speed) {
        RandomSource random = level.random;
        level.sendParticles(what, at.x, at.y, at.z, 0, (random.nextDouble() - 0.5D) * 2.0D * speed, random.nextDouble() * speed,
                (random.nextDouble() - 0.5D) * 2.0D * speed, 1.0D);
    }
}
