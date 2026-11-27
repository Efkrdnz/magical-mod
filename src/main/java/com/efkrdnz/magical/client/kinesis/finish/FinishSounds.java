package com.efkrdnz.magical.client.kinesis.finish;

import com.efkrdnz.magical.magic.kinesis.finish.Finisher;
import com.efkrdnz.magical.registry.MagicalSounds;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** What a finisher sounds like: the same for everyone who sees it, on the beat of what they see. */
final class FinishSounds {
    private FinishSounds() {}

    private static void play(ClientLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch, false);
    }

    /** Hands closing. */
    static void grab(ClientLevel level, Vec3 at, double size) {
        play(level, at, MagicalSounds.KINESIS_GRAB.get(), 0.7F, pitch(size));
    }

    /** A body giving a little: {@code work} of the way there. */
    static void strain(ClientLevel level, Vec3 at, Finisher finisher, double work, double size) {
        boolean isSudden = finisher == Finisher.FLICK || finisher == Finisher.TOSS || finisher == Finisher.POP || finisher == Finisher.SNAP
                || finisher == Finisher.CLICK || finisher == Finisher.WHIRL || finisher == Finisher.CLUB || finisher == Finisher.PIERCE
                || finisher == Finisher.KNOCK || finisher.isSteel() || finisher.isMayhem();
        if (!isSudden) {
            play(level, at, MagicalSounds.KINESIS_CRUNCH.get(), 0.35F + 0.35F * (float) work, pitch(size) * (0.85F + 0.35F * (float) work));
        }
    }

    static void climax(ClientLevel level, Vec3 at, Finisher finisher, Matter matter, double size) {
        float pitch = pitch(size);
        switch (finisher) {
            case RIP, DRAW, PULL, WRING, SPLIT -> play(level, at, matter.isWet() ? MagicalSounds.KINESIS_RIP.get() : MagicalSounds.KINESIS_SNAP.get(), 1.0F, pitch);
            case FLICK, TOSS -> {
                play(level, at, MagicalSounds.KINESIS_FLICK.get(), 1.0F, pitch);
                if (finisher == Finisher.FLICK) {
                    play(level, at, MagicalSounds.KINESIS_SNAP.get(), 0.7F, pitch * 1.15F);
                }
            }
            case SNAP -> play(level, at, MagicalSounds.KINESIS_SNAP.get(), 1.0F, pitch * 1.1F);
            case SQUEEZE, PINCH, FLATTEN, POP, MASH -> burst(level, at, matter);
            case CLASH, KNOCK, STACK -> {
                blow(level, at, size, 1.0F);
                burst(level, at, matter);
            }
            case PIERCE -> {
                blow(level, at, size, 1.0F);
                play(level, at, MagicalSounds.KINESIS_CRUNCH.get(), 1.0F, pitch * 0.9F);
                burst(level, at, matter);
            }
            // The one that is in pieces now has been for a while.
            case SHEATHE, SEVER, DICE -> play(level, at, matter.isWet() ? MagicalSounds.KINESIS_RIP.get() : MagicalSounds.KINESIS_SNAP.get(), 0.6F, pitch * 0.85F);
            case QUARTER, HEDGEHOG -> {
                play(level, at, MagicalSounds.SWORDHAND_UNISON.get(), 1.0F, pitch);
                burst(level, at, matter);
            }
            // Each piece makes its own.
            case REND, WHIRL, CLUB -> { }
            case UNSTRUNG -> play(level, at, MagicalSounds.PUPPET_SNAP.get(), 1.0F, pitch * 0.8F);
            case CLICK -> play(level, at, matter.isWet() ? MagicalSounds.KINESIS_RIP.get() : MagicalSounds.KINESIS_SNAP.get(), 0.9F, pitch * 1.1F);
            // Mayhem: the blow is heard, and what it does is heard over it.
            case CHOP, KNOCKOFF -> {
                blow(level, at, size, 0.9F);
                play(level, at, matter.isWet() ? MagicalSounds.KINESIS_RIP.get() : MagicalSounds.KINESIS_SNAP.get(), 1.0F, pitch * 1.05F);
            }
            case BORE, SPEAR -> {
                blow(level, at, size, 1.0F);
                play(level, at, MagicalSounds.KINESIS_CRUNCH.get(), 1.0F, pitch * (finisher == Finisher.SPEAR ? 1.15F : 0.9F));
                burst(level, at, matter);
            }
            case BLOWOUT, CLAP, CRUSH -> {
                blow(level, at, size, 1.2F);
                burst(level, at, matter);
                if (finisher != Finisher.CLAP) {
                    play(level, at, MagicalSounds.KINESIS_CRUNCH.get(), 1.0F, pitch * 0.75F);
                }
            }
        }
    }

    /** Something heavy struck with something as heavy. */
    static void blow(ClientLevel level, Vec3 at, double size, float volume) {
        play(level, at, MagicalSounds.KINESIS_IMPACT.get(), volume, pitch(size) * (0.8F + level.random.nextFloat() * 0.15F));
    }

    /** An edge going through, or a point going in. */
    static void cut(ClientLevel level, Vec3 at, double size, boolean isPoint) {
        play(level, at, isPoint ? MagicalSounds.SWORDHAND_LIGHT.get() : MagicalSounds.SWORDHAND_PART.get(), isPoint ? 0.6F : 1.0F,
                pitch(size) * ((isPoint ? 1.1F : 0.95F) + level.random.nextFloat() * 0.2F));
        if (isPoint) {
            play(level, at, MagicalSounds.KINESIS_CRUNCH.get(), 0.5F, pitch(size) * (1.1F + level.random.nextFloat() * 0.2F));
        }
    }

    /** And on its way there. */
    static void slide(ClientLevel level, Vec3 at) {
        play(level, at, MagicalSounds.SWORDHAND_SHEATHE.get(), 0.9F, 1.0F);
    }

    /** A sword, home. */
    static void home(ClientLevel level, Vec3 at) {
        play(level, at, MagicalSounds.SWORDHAND_HOME.get(), 1.0F, 1.0F);
    }

    /** A piece coming off. */
    static void pop(ClientLevel level, Vec3 at, Matter matter, double size) {
        SoundEvent sound = matter.isWet() ? MagicalSounds.KINESIS_RIP.get() : MagicalSounds.KINESIS_SNAP.get();
        play(level, at, sound, 0.75F, pitch(size) * (1.1F + level.random.nextFloat() * 0.25F));
    }

    /** Fingers, snapped. */
    static void click(ClientLevel level, Vec3 at) {
        play(level, at, MagicalSounds.KINESIS_CLICK.get(), 1.0F, 1.0F);
    }

    static void burst(ClientLevel level, Vec3 at, Matter matter) {
        play(level, at, matter.isWet() ? MagicalSounds.KINESIS_SQUISH.get() : MagicalSounds.KINESIS_SNAP.get(), 1.0F, 0.9F + level.random.nextFloat() * 0.2F);
        if (!matter.isWet() && matter.crumbs() != null) {
            play(level, at, matter.crumbs().getSoundType().getBreakSound(), 1.0F, 0.8F);
        }
    }

    static SoundEvent landing(Matter matter) {
        return matter.isWet() || matter.crumbs() == null ? SoundEvents.SLIME_BLOCK_FALL : matter.crumbs().getSoundType().getFallSound();
    }

    /** Big things are lower. */
    private static float pitch(double size) {
        return (float) Math.max(0.6D, Math.min(1.5D, 1.35D - 0.2D * size));
    }
}
