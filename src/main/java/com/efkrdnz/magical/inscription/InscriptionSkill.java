package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.boss.unwaking.UnwakingCapabilities;
import com.efkrdnz.magical.entity.SovereignAegisEntity;
import com.efkrdnz.magical.inscription.InscriptionCast.Cast;
import com.efkrdnz.magical.inscription.core.Reading;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.MagicSkillTuning;
import com.efkrdnz.magical.magic.MagicSkillType;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.cast.AimResolver;
import com.efkrdnz.magical.magic.cast.CastContext;
import com.efkrdnz.magical.magic.cast.CastResult;
import com.efkrdnz.magical.magic.cast.SkillCastHandler;
import com.efkrdnz.magical.magic.cast.SkillCastRegistry;
import com.efkrdnz.magical.magic.physics.SpaceMagic;
import com.efkrdnz.magical.magic.skill.sword.OneBladeSkill;
import com.efkrdnz.magical.magic.status.MagicStatusService;
import com.efkrdnz.magical.magic.visual.SpellFx;
import com.efkrdnz.magical.magic.visual.VisualProfiles;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A skill cast by what somebody holds. No mana, because the slot was the price, and no unlock, because
 * the item knows it; but every other refusal a press would meet, and the one clock a press would set.
 * It is nobody's cast: it feeds no sin, earns nothing and is no cause.
 */
final class InscriptionSkill {
    private static final Set<String> MOVES = Set.of("iron_charge", "transposition");
    private static final Set<String> CONTROLS = Set.of("arcane_exile", "arcane_snap", "puppet_sigil", "polymorph");
    /** How long a caster whose skill came to nothing waits before it tries again. */
    private static final int REFUSED_REST = 30;
    private static final int LONGEST_EMPTY_CLOCK = 40;
    private static final int MAX_DROP = 8;

    private InscriptionSkill() {
    }

    private static MagicSkillDefinition skill(Spell spell) {
        ResourceLocation id = spell.isEmpty() ? null : ResourceLocation.tryParse(spell.ids().get(0));
        MagicSkillDefinition skill = id == null ? null : MagicContent.get(id);
        return skill != null && EngraverBook.castable(skill) ? skill : null;
    }

    /** Whether it would be refused out of hand, with nothing said: the slot stays where it is. */
    static boolean mute(ServerPlayer holder, Spell spell) {
        MagicSkillDefinition skill = skill(spell);
        return skill == null || holder.getData(MagicalAttachments.MAGIC_STATE).isSkillOnCooldown(skill.id())
                || SovereignAegisEntity.isSealed(holder) || OneBladeSkill.carrying(holder)
                || MagicStatusService.castBlocker(holder) != null
                || isOffensive(skill) && SovereignAegisEntity.isInsideOffenseBlockingSanctuary(holder);
    }

    private static boolean isOffensive(MagicSkillDefinition skill) {
        return skill.type() != MagicSkillType.BARRIER && skill.baseDamage() > 0.0F;
    }

    static Cast fire(ServerPlayer holder, Spell spell, Vec3 aim, int turns) {
        MagicSkillDefinition skill = skill(spell);
        if (skill == null || mute(holder, spell)) {
            return new Cast(false, InscriptionCast.LEAST_REST);
        }
        float yaw = holder.getYRot();
        float pitch = holder.getXRot();
        float head = holder.getYHeadRot();
        // A handler takes its aim off whoever casts, so for as long as it takes they look where the item is aimed.
        face(holder, (float) (Mth.atan2(-aim.x, aim.z) * Mth.RAD_TO_DEG), (float) (-Math.asin(Mth.clamp(aim.y, -1.0D, 1.0D)) * Mth.RAD_TO_DEG));
        try {
            return aimed(holder, skill, aim, turns);
        } finally {
            face(holder, yaw, pitch);
            holder.setYHeadRot(head);
        }
    }

    private static void face(ServerPlayer holder, float yaw, float pitch) {
        holder.setYRot(yaw);
        holder.setXRot(pitch);
        holder.setYHeadRot(yaw);
    }

    private static Cast aimed(ServerPlayer holder, MagicSkillDefinition skill, Vec3 aim, int turns) {
        PlayerMagicState state = holder.getData(MagicalAttachments.MAGIC_STATE);
        SkillCastHandler handler = SkillCastRegistry.get(skill.id());
        AimResolver.Result target = AimResolver.resolve(holder.serverLevel(), holder, aim, handler.aimRange(), handler.aimTolerance(),
                handler.aimDropsToGround(), MAX_DROP, null);
        String path = skill.id().getPath();
        if (MOVES.contains(path) && UnwakingCapabilities.refuseMovement(holder)
                || CONTROLS.contains(path) && UnwakingCapabilities.refuseControl(holder, target.living())
                || SpaceMagic.refusesCast(holder, state, skill) || handler.refuses(holder, false)) {
            return new Cast(false, REFUSED_REST);
        }
        MagicSkillTuning tuning = state.hasUnlocked(skill.id()) ? state.tuningFor(skill.id()) : MagicSkillTuning.DEFAULT;
        MagicSkillResolvedStats stats = held(skill.resolve(tuning), turns);
        long seed = holder.serverLevel().getGameTime() * 31L + holder.getId();
        SpellFx.windup(holder, skill, target.point(), aim, false);
        CastResult result = cast(handler, CastContext.forPlayer(holder, state, skill, stats, false, -1, VisualProfiles.of(skill), target, seed));
        if (result == CastResult.FAILED) {
            return new Cast(false, REFUSED_REST);
        }
        if (result != CastResult.HANDLED) {
            SpellFx.release(holder, skill, aim);
            boolean empty = result == CastResult.CONSUMED_NO_COOLDOWN;
            state.setSkillCooldown(skill.id(), empty ? Math.min(LONGEST_EMPTY_CLOCK, stats.cooldownTicks()) : stats.cooldownTicks());
        }
        state.sync(holder);
        return new Cast(true, InscriptionCast.LEAST_REST);
    }

    private static CastResult cast(SkillCastHandler handler, CastContext context) {
        try {
            return handler.cast(context);
        } catch (RuntimeException exception) {
            MagicalMod.LOGGER.error("Cast handler for {} threw in a caster", context.definition().id(), exception);
            return CastResult.FAILED;
        }
    }

    /** Its duration as an inductor of this many turns leaves it. */
    static MagicSkillResolvedStats held(MagicSkillResolvedStats stats, int turns) {
        return turns <= 0 ? stats : new MagicSkillResolvedStats(stats.definition(), stats.tuning(), stats.damage(), stats.speed(), stats.size(),
                stats.manaCost(), stats.cooldownTicks(), Math.round(stats.durationTicks() * Reading.holds(turns)), stats.knockback(),
                stats.barrierRestore(), stats.costScale());
    }
}
