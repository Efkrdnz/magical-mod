package com.efkrdnz.magical.magic.skill.fusion;

import com.efkrdnz.magical.entity.apex.CelestialMeridianEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexAim;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.Meridian;
import com.efkrdnz.magical.magic.cast.CastContext;
import com.efkrdnz.magical.magic.cast.CastResult;
import com.efkrdnz.magical.magic.cast.SkillCastHandler;
import com.efkrdnz.magical.magic.cast.TuningView;
import com.efkrdnz.magical.magic.skill.SkillModule;
import com.efkrdnz.magical.magic.visual.CircleAnchor;
import com.efkrdnz.magical.magic.visual.CircleScript;
import com.efkrdnz.magical.magic.visual.ColorRole;
import com.efkrdnz.magical.magic.visual.CoreKind;
import com.efkrdnz.magical.magic.visual.EmblemId;
import com.efkrdnz.magical.magic.visual.FxKinds;
import com.efkrdnz.magical.magic.visual.GlyphKind;
import com.efkrdnz.magical.magic.visual.SchoolMaterial;
import com.efkrdnz.magical.magic.visual.Silhouette;
import com.efkrdnz.magical.magic.visual.SpinSignature;
import com.efkrdnz.magical.magic.visual.VisualProfile;
import com.efkrdnz.magical.magic.visual.name.SkillNameStyle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * MAGIC ORIGINATOR (crucible + leviathan_coil) - Tier 5, shown as Celestial Meridian (the id stays
 * {@code equinox}, so saves and the fusion recipe keep it). A sphere a hundred blocks round a centre
 * anywhere in the air, cut by a turning great circle into a Day that burns and a Night that freezes;
 * a sneaking cast is the Solstice, whose circle never turns. The whole cast is
 * {@link CelestialMeridianEntity}; this module is its aim, its refusal and its look.
 */
public final class EquinoxSkill implements SkillModule {

    @Override
    public MagicSkillDefinition definition() {
        return MagicContent.EQUINOX;
    }

    /**
     * The centre: twelve over the block under the crosshair within 96, or 64 along the look when the
     * crosshair is on nothing. Never refused for distance, and it works in the air, flying or falling.
     */
    public static Vec3 centreFor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(Meridian.AIM_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.BLOCK) {
            return hit.getLocation().add(0.0D, Meridian.HIT_LIFT, 0.0D);
        }
        return eye.add(look.scale(Meridian.AIR_DISTANCE));
    }

    /** The angle the circle starts at: its Day faces the way the caster looks. */
    public static double theta0For(ServerPlayer player) {
        return ApexAim.facing(player);
    }

    /** Raises the cast for a caster; null when the Apex refuses it. */
    public static CelestialMeridianEntity cast(ServerPlayer player, MagicSkillResolvedStats stats, boolean solstice) {
        CelestialMeridianEntity meridian = CelestialMeridianEntity.create(player, stats, centreFor(player), solstice, theta0For(player), 0);
        if (meridian == null) {
            return null;
        }
        player.serverLevel().addFreshEntity(meridian);
        return meridian;
    }

    @Override
    public SkillCastHandler handler() {
        return new SkillCastHandler() {
            @Override
            public TuningView tuning() {
                // a catastrophe tunes its force, its tempo, its reach and its price; duration would
                // only lengthen the server's bill, so it is not offered
                return new TuningView(true, true, true, false, true, "screen.magical.tuning.day_burn",
                        "screen.magical.tuning.turn", "screen.magical.tuning.meridian_radius", null, "screen.magical.tuning.mana_mercy");
            }

            @Override
            public CastResult cast(CastContext ctx) {
                ServerPlayer player = ctx.player();
                if (player == null) {
                    return CastResult.FAILED;
                }
                CelestialMeridianEntity meridian = EquinoxSkill.cast(player, ctx.stats(), ctx.sneak());
                if (meridian == null) {
                    return CastResult.FAILED;
                }
                Vec3 at = player.position();
                ctx.level().playSound(null, at.x, at.y, at.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 2.0F, 0.5F);
                ctx.level().playSound(null, at.x, at.y, at.z, SoundEvents.POWDER_SNOW_PLACE, SoundSource.PLAYERS, 2.0F, 0.5F);
                return CastResult.SUCCESS;
            }

            @Override
            public boolean refuses(ServerPlayer player, boolean sneak) {
                return !ApexService.admit(player, definition());
            }

            @Override
            public double aimRange() {
                return Meridian.AIM_RANGE;
            }

            @Override
            public double aimTolerance() {
                return 0.0D;
            }

            /** The counter is offered by the sphere itself over the last ticks of the Dawn. */
            @Override
            public int counterWindowTicks() {
                return 0;
            }
        };
    }

    @Override
    public VisualProfile.Builder profile() {
        return VisualProfile.builder(definition())
                .material(SchoolMaterial.FIRE)
                .circle(CircleScript.of(SchoolMaterial.FIRE).emblem(EmblemId.EQUINOX).frame(14)
                        .band(GlyphKind.SOLID_RING, 1, ColorRole.INK).band(GlyphKind.TICK_BAND, 40, ColorRole.DIM)
                        .band(GlyphKind.WAVE_BAND, 8, ColorRole.HOT)
                        .core(CoreKind.EMBER_PIT).spin(SpinSignature.SLOW))
                .anchor(CircleAnchor.NONE)
                .silhouette(Silhouette.custom("apex_none", 1.0F))
                .impact(FxKinds.Mark.FROST_BLOOM, FxKinds.Smoke.ASH_FLAKE, FxKinds.Overlay.FROST_EDGES)
                .nameStyle(SkillNameStyle.pulse(0xFFB347, 0x9ED8FF, 80).bold());
    }
}
