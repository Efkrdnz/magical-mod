package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.particle.TintedParticleOptions;
import com.efkrdnz.magical.registry.MagicalParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Space Walker's fold, drawn in particles: space pinches shut where the walker stood, a seam of
 * motes runs along the line it was folded across, and it tears open again where they come out.
 * Plain sprites and vanilla particles only; the portal keeps its own renderer.
 */
public final class SpaceWalkerFx {
    private static final int COLOR = 0x88DFFF;
    private static final int DEEP = 0x3F7FD9;
    private static final double SEAM_STEP = 0.6D;
    private static final int SEAM_MAX = 110;
    private static final int RING_SHARDS = 22;

    private SpaceWalkerFx() {}

    /** Space folds shut on where the body was: shards drawn inward, a reversed portal draft, a tear. */
    public static void departure(ServerLevel level, Vec3 feet) {
        Vec3 chest = feet.add(0.0D, 1.0D, 0.0D);
        TintedParticleOptions shard = new TintedParticleOptions(MagicalParticles.SHARD.get(), COLOR, 1.1F);
        for (int i = 0; i < RING_SHARDS; i++) {
            double angle = Mth.TWO_PI * i / RING_SHARDS;
            double height = (i % 3) * 0.55D - 0.4D;
            Vec3 from = chest.add(Math.cos(angle) * 1.4D, height, Math.sin(angle) * 1.4D);
            Vec3 pull = chest.subtract(from).scale(0.16D);
            // a count of zero makes the spread the velocity: each shard is thrown at the middle
            send(level, shard, from.x, from.y, from.z, 0, pull.x, pull.y, pull.z, 1.0D);
        }
        send(level, ParticleTypes.REVERSE_PORTAL, chest.x, chest.y, chest.z, 36, 0.3D, 0.8D, 0.3D, 0.05D);
        tear(level, chest);
        level.playSound(null, feet.x, feet.y, feet.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.6F);
        level.playSound(null, feet.x, feet.y, feet.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 0.7F);
    }

    /** The seam: motes along the folded line, jittered so it reads as a crease and not a laser. */
    public static void seam(ServerLevel level, Vec3 fromFeet, Vec3 toFeet) {
        Vec3 from = fromFeet.add(0.0D, 1.0D, 0.0D);
        Vec3 to = toFeet.add(0.0D, 1.0D, 0.0D);
        double length = from.distanceTo(to);
        int points = Math.min(SEAM_MAX, Math.max(2, (int) (length / SEAM_STEP)));
        TintedParticleOptions mote = new TintedParticleOptions(MagicalParticles.MOTE.get(), COLOR, 0.9F);
        TintedParticleOptions deep = new TintedParticleOptions(MagicalParticles.MOTE.get(), DEEP, 0.7F);
        for (int i = 0; i <= points; i++) {
            double t = i / (double) points;
            Vec3 at = from.lerp(to, t);
            // a slight bow across the middle, as if the line had been pinched and let go
            double bow = Math.sin(t * Math.PI) * 0.35D;
            send(level, i % 3 == 0 ? deep : mote, at.x, at.y + bow, at.z, 1, 0.06D, 0.06D, 0.06D, 0.0D);
        }
    }

    /** Space tears open where they come out: a tear, shards thrown wide, glints, and a ring or a foothold. */
    public static void arrival(ServerLevel level, Vec3 feet, boolean midAir) {
        Vec3 chest = feet.add(0.0D, 1.0D, 0.0D);
        tear(level, chest);
        TintedParticleOptions shard = new TintedParticleOptions(MagicalParticles.SHARD.get(), COLOR, 1.2F);
        for (int i = 0; i < RING_SHARDS; i++) {
            double angle = Mth.TWO_PI * i / RING_SHARDS + 0.13D;
            double lift = 0.08D + (i % 4) * 0.04D;
            send(level, shard, chest.x, chest.y, chest.z, 0, Math.cos(angle) * 0.32D, lift, Math.sin(angle) * 0.32D, 1.0D);
        }
        send(level, ParticleTypes.END_ROD, chest.x, chest.y, chest.z, 10, 0.35D, 0.6D, 0.35D, 0.04D);
        TintedParticleOptions mote = new TintedParticleOptions(MagicalParticles.MOTE.get(), COLOR, 1.0F);
        if (midAir) {
            // a foothold: a small disc of motes under the feet, nothing to stand on but something to see
            for (int i = 0; i < 14; i++) {
                double angle = Mth.TWO_PI * i / 14.0D;
                double r = 0.35D + (i % 2) * 0.3D;
                send(level, mote, feet.x + Math.cos(angle) * r, feet.y - 0.05D, feet.z + Math.sin(angle) * r, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        } else {
            // a ring that runs out along the ground
            for (int i = 0; i < 28; i++) {
                double angle = Mth.TWO_PI * i / 28.0D;
                send(level, mote, feet.x + Math.cos(angle) * 0.6D, feet.y + 0.08D, feet.z + Math.sin(angle) * 0.6D,
                        0, Math.cos(angle) * 0.18D, 0.0D, Math.sin(angle) * 0.18D, 1.0D);
            }
        }
        level.playSound(null, feet.x, feet.y, feet.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 1.35F);
        level.playSound(null, feet.x, feet.y, feet.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.65F, 1.85F);
    }

    /** A portal opening: the same pinch as a departure, without the walker going anywhere. */
    public static void portalOpened(ServerLevel level, Vec3 at) {
        tear(level, at);
        send(level, new TintedParticleOptions(MagicalParticles.SHARD.get(), COLOR, 1.0F), at.x, at.y, at.z, 14, 0.6D, 0.8D, 0.6D, 0.05D);
    }

    /**
     * Sent past the limiter: the arrival lands in the same tick as the teleport, while the walker's
     * client still culls by the camera it had before (32 blocks), and a departure 64 blocks back is
     * past the server's own 32-block send range.
     */
    private static <T extends net.minecraft.core.particles.ParticleOptions> void send(ServerLevel level, T options,
            double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        level.sendParticles(options, true, false, x, y, z, count, dx, dy, dz, speed);
    }

    private static void tear(ServerLevel level, Vec3 at) {
        send(level, new TintedParticleOptions(MagicalParticles.FOLD_TEAR.get(), COLOR, TintedParticleOptions.MAX_SCALE), at.x, at.y, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        send(level, new TintedParticleOptions(MagicalParticles.FOLD_TEAR.get(), DEEP, 5.0F), at.x, at.y + 0.1D, at.z, 2, 0.15D, 0.25D, 0.15D, 0.0D);
    }
}
