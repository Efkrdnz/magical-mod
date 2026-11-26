package com.efkrdnz.magical.magic.skill.kinesis.sound;

import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.sound.SoundNoteEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.kinesis.ReadyPose;
import com.efkrdnz.magical.magic.kinesis.sound.Cup;
import com.efkrdnz.magical.magic.service.SkillTargets;
import com.efkrdnz.magical.magic.sound.Riff;
import com.efkrdnz.magical.magic.sound.RiffNote;
import com.efkrdnz.magical.magic.sound.RiffService;
import com.efkrdnz.magical.network.ResoundShowPayload;
import com.efkrdnz.magical.network.ResoundShowPayload.Kind;
import com.efkrdnz.magical.registry.MagicalSounds;
import com.efkrdnz.magical.tower.site.TowerGuard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** One note of a Riff as a ghost hand plays it: every family by a gesture of its own. */
final class Performance {
    /** How much louder than the Riff itself. */
    static final float LOUDER = 3.0F;
    static final float PRICE = 1.5F;
    /** A fifth: what the right hand plays above the left. */
    static final int FIFTH = 7;
    private static final float CROSSING = 2.0F;
    private static final double APART = 1.4D;
    private static final double SLAP_RANGE = 1.6D;
    private static final double SLAP_THROW = 0.5D;
    private static final double NAIL = 0.55D;

    private Performance() {}

    /** A fifth up, or an octave under that where there is no room. */
    static int above(int pitch) {
        return pitch + FIFTH < Riff.PITCHES ? pitch + FIFTH : pitch + FIFTH - 12;
    }

    static RiffNote note(RiffNote note, float damage, Cup cup) {
        return note.louder(LOUDER * damage * cup.share(), (float) cup.spread(), (float) cup.range());
    }

    static void heard(ServerPlayer player, RiffNote note) {
        player.serverLevel().playSound(null, player.getX(), player.getEyeY(), player.getZ(), MagicalSounds.note(note.instrument()).get(),
                SoundSource.PLAYERS, 2.2F, Riff.pitchRate(note.pitch()));
    }

    /** What leaves the hand; {@code chord} with the other one playing too. */
    static void leaves(ServerPlayer player, int hand, RiffNote note, Cup cup, boolean chord) {
        switch (note.family()) {
            case KEYS -> burst(player, hand, note, cup, chord);
            case DRUMS -> slap(player, note);
            case BELLS -> flick(player, hand, note);
            default -> SoundNoteEntity.shoot(player, note, MagicContent.RESOUND_PERFORM.id(), hand == HandPair.RIGHT ? 0.5D : -0.5D);
        }
    }

    private static void burst(ServerPlayer player, int hand, RiffNote note, Cup cup, boolean chord) {
        Vec3 at = ResoundService.aim(player, ResoundService.REACH * cup.range());
        if (chord) {
            at = ResoundService.beside(player, at, hand == HandPair.RIGHT ? APART : -APART);
        }
        double high = note.pitch() / (double) (Riff.PITCHES - 1);
        BurstService.loose(player, new BurstService.Sound(hand, at, (3.6D - 1.4D * high) * cup.spread(), note.damage(), 0.0D, CROSSING, note.pitch(),
                note.family().rgb(), MagicContent.RESOUND_PERFORM));
    }

    private static void slap(ServerPlayer player, RiffNote note) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double range = note.range() * SLAP_RANGE;
        double angle = Math.min(1.2D, Math.toRadians(12.0D + 22.0D * note.radius()));
        for (LivingEntity body : KinesisService.enemies(player, new AABB(eye, eye.add(look.scale(range))).inflate(range * Math.sin(angle) + 1.0D), found -> {
            Vec3 to = found.getBoundingBox().getCenter().subtract(eye);
            return to.length() <= range + 0.5D && (to.lengthSqr() < 1.0D || to.normalize().dot(look) >= Math.cos(angle));
        })) {
            if (!BurstService.heard(level, eye, body)) {
                continue;
            }
            body.invulnerableTime = 0;
            SkillTargets.hurt(level, player, body, note.damage(), MagicContent.RESOUND_PERFORM, false);
            ResoundService.learn(player);
            if (body.isAlive() && !UnwakingCapabilities.controlled(body)) {
                KinesisService.impel(body, look.scale(SLAP_THROW + 0.4D * note.knockback()).add(0.0D, 0.2D, 0.0D));
            }
        }
        BurstService.show(level, new ResoundShowPayload(Kind.FRONT, player.getId(), 0, eye.add(look.scale(1.2D)), look, (float) range,
                (float) (Math.tan(angle) * range), 1.6F, note.pitch(), note.family().rgb()));
    }

    private static void flick(ServerPlayer player, int hand, RiffNote note) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        HitResult wall = KinesisService.blockRay(player, note.range());
        Vec3 end = TowerGuard.clip(level, eye, wall.getType() == HitResult.Type.MISS ? eye.add(look.scale(note.range())) : wall.getLocation());
        double wide = NAIL + 0.5D * note.radius();
        for (LivingEntity body : KinesisService.enemies(player, new AABB(eye, end).inflate(wide + 0.5D),
                found -> found.getBoundingBox().inflate(wide).clip(eye, end).isPresent())) {
            RiffService.strike(level, player, body, note, look, MagicContent.RESOUND_PERFORM.id());
        }
        Vec3 from = eye.add(look.scale(1.1D)).add(ReadyPose.right(player.getYRot()).scale(hand == HandPair.RIGHT ? 0.5D : -0.5D)).subtract(0.0D, 0.15D, 0.0D);
        BurstService.show(level, new ResoundShowPayload(Kind.RAY, player.getId(), 0, from, end.subtract(from), (float) end.distanceTo(from), (float) wide, 0.0F,
                note.pitch(), note.family().rgb()));
    }
}
