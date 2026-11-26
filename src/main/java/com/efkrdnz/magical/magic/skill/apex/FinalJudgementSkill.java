package com.efkrdnz.magical.magic.skill.apex;

import com.efkrdnz.magical.entity.apex.FinalJudgementEntity;
import com.efkrdnz.magical.entity.mind.FigmentEntity;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.FinalJudgement;
import com.efkrdnz.magical.magic.service.Bodies;
import com.efkrdnz.magical.network.MagicalNetwork;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Gabriel's last command, Final Judgement: where it falls and the call that raises it. The rules of
 * the cast are {@link FinalJudgementEntity}'s; the numbers are {@link FinalJudgement}'s.
 *
 * <p>Reached only through {@code MagicCastingService.castSovereignAegisMode}, which asks
 * {@link #anchorFor} and {@code ApexService.admit} before it bills, so a refusal costs nothing.
 */
public final class FinalJudgementSkill {
    /** How far either side of the aim a body may stand and still be the lock. */
    private static final double LOCK_TOLERANCE = 1.1D;

    private FinalJudgementSkill() {}

    /** Where the verdict falls: a body it hunts, or a fixed point on the ground. */
    public record Anchor(Vec3 position, LivingEntity lock) {}

    /**
     * The anchor under the crosshair, within 64: a living body is a lock unless the caster sneaks, a
     * block is fixed ground. Null - and the caster told why - for open sky or a point nearer than 12.
     */
    public static Anchor anchorFor(ServerPlayer player, boolean sneak) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().normalize().scale(FinalJudgement.RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double reach = block.getType() == HitResult.Type.MISS ? FinalJudgement.RANGE * FinalJudgement.RANGE : eye.distanceToSqr(block.getLocation());
        LivingEntity lock = sneak ? null : bodyOnAim(level, player, eye, end, reach);
        Anchor anchor;
        if (lock != null) {
            anchor = new Anchor(lock.position(), lock);
        } else if (block.getType() == HitResult.Type.BLOCK) {
            Vec3 hit = block.getLocation();
            anchor = new Anchor(new Vec3(hit.x, block.getBlockPos().getY() + 1.0D, hit.z), null);
        } else {
            player.displayClientMessage(Component.translatable("message.magical.final_judgement.no_anchor"), true);
            return null;
        }
        return anchor;
    }

    private static LivingEntity bodyOnAim(ServerLevel level, ServerPlayer player, Vec3 eye, Vec3 end, double reach) {
        LivingEntity closest = null;
        double best = reach;
        for (Entity entity : Bodies.around(level, player, new AABB(eye, end).inflate(2.0D),
                candidate -> candidate instanceof LivingEntity living && living.isAlive() && candidate != player && !FigmentEntity.isFigment(candidate))) {
            Optional<Vec3> hit = entity.getBoundingBox().inflate(LOCK_TOLERANCE).clip(eye, end);
            if (hit.isPresent() && eye.distanceToSqr(hit.get()) < best) {
                best = eye.distanceToSqr(hit.get());
                closest = (LivingEntity) entity;
            }
        }
        return closest;
    }

    /** Raises the column. False only when {@code ApexService} refuses it at the last moment. */
    public static boolean cast(ServerPlayer player, MagicSkillResolvedStats stats, Anchor anchor) {
        FinalJudgementEntity judgement = FinalJudgementEntity.create(player, stats, anchor.position(), anchor.lock());
        if (judgement == null) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        level.addFreshEntity(judgement);
        level.playSound(null, player.blockPosition(), SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.PLAYERS, 3.0F, 0.6F);
        MagicalNetwork.playFirstPersonImpact(player, 0xFFE08A, 18, 0.22F, 4, 0.18F, 0, 1.5F);
        return true;
    }
}
