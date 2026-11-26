package com.efkrdnz.magical.client.physics;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.physics.SpaceMagic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * A vacuum is silent. A sound heard from inside emptied air, or made inside air emptied for everyone
 * but its writer and heard from outside, plays at a whisper; thin air halves it
 * ({@link SpaceMagic#carried}). The volume is applied by wrapping the instance, because the event
 * fires before the sound is resolved and an instance's volume cannot be read until it is.
 */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class SpaceSoundClient {
    private SpaceSoundClient() {}

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        Minecraft minecraft = Minecraft.getInstance();
        if (sound == null || minecraft.player == null || sound.isRelative() || sound instanceof TickableSoundInstance
                || sound.getAttenuation() == SoundInstance.Attenuation.NONE
                || sound.getSource() == SoundSource.MASTER || sound.getSource() == SoundSource.MUSIC) {
            return;
        }
        float volume = SpaceMagic.carried(minecraft.player, new Vec3(sound.getX(), sound.getY(), sound.getZ()));
        if (volume < 1.0F) {
            event.setSound(new Muffled(sound, volume));
        }
    }

    /** One sound, quieter. Everything but the volume is the original's. */
    private record Muffled(SoundInstance inner, float scale) implements SoundInstance {
        @Override public ResourceLocation getLocation() { return inner.getLocation(); }
        @Override public WeighedSoundEvents resolve(SoundManager manager) { return inner.resolve(manager); }
        @Override public Sound getSound() { return inner.getSound(); }
        @Override public SoundSource getSource() { return inner.getSource(); }
        @Override public boolean isLooping() { return inner.isLooping(); }
        @Override public boolean isRelative() { return inner.isRelative(); }
        @Override public int getDelay() { return inner.getDelay(); }
        @Override public float getVolume() { return inner.getVolume() * scale; }
        @Override public float getPitch() { return inner.getPitch(); }
        @Override public double getX() { return inner.getX(); }
        @Override public double getY() { return inner.getY(); }
        @Override public double getZ() { return inner.getZ(); }
        @Override public Attenuation getAttenuation() { return inner.getAttenuation(); }
        @Override public boolean canStartSilent() { return inner.canStartSilent(); }
        @Override public boolean canPlaySound() { return inner.canPlaySound(); }
    }
}
