package com.efkrdnz.magical.magic.skill.apex;

import com.efkrdnz.magical.entity.apex.LastHourEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexAim;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.LastHour;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * The Last Hour (Arcane, Tier 5): a clock face a hundred blocks wide, and the hand is moving. Not a
 * fusion - handed out only by {@code /magical unlock} and {@code unlockall}. The whole cast is
 * {@link LastHourEntity}; this module is its aim, its refusal and its look. XII faces the way the
 * caster looks.
 */
public final class LastHourSkill implements SkillModule {

    @Override
    public MagicSkillDefinition definition() {
        return MagicContent.LAST_HOUR;
    }

    /** Lays the dial on the aimed ground; null when the aim or the Apex refuses it. */
    public static LastHourEntity cast(ServerPlayer player, MagicSkillResolvedStats stats) {
        Vec3 centre = ApexAim.groundPoint(player, LastHour.RANGE);
        if (centre == null) {
            return null;
        }
        LastHourEntity hour = LastHourEntity.create(player, stats, centre, ApexAim.facing(player), 0);
        if (hour == null) {
            return null;
        }
        player.serverLevel().addFreshEntity(hour);
        return hour;
    }

    @Override
    public SkillCastHandler handler() {
        return new SkillCastHandler() {
            @Override
            public TuningView tuning() {
                return new TuningView(true, true, true, false, true, "screen.magical.tuning.stroke",
                        "screen.magical.tuning.clockwork", "screen.magical.tuning.dial_radius", null, "screen.magical.tuning.mana_mercy");
            }

            @Override
            public CastResult cast(CastContext ctx) {
                ServerPlayer player = ctx.player();
                if (player == null || LastHourSkill.cast(player, ctx.stats()) == null) {
                    return CastResult.FAILED;
                }
                Vec3 at = player.position();
                ctx.level().playSound(null, at.x, at.y, at.z, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2.0F, 0.6F);
                return CastResult.SUCCESS;
            }

            @Override
            public boolean refuses(ServerPlayer player, boolean sneak) {
                return !ApexService.admit(player, definition())
                        || ApexAim.groundPoint(player, LastHour.RANGE) == null;
            }

            @Override
            public double aimRange() {
                return LastHour.RANGE;
            }

            @Override
            public double aimTolerance() {
                return 0.0D;
            }

            /** The counter is offered by the dial itself over the last ticks of the winding. */
            @Override
            public int counterWindowTicks() {
                return 0;
            }
        };
    }

    @Override
    public VisualProfile.Builder profile() {
        return VisualProfile.builder(definition())
                .material(SchoolMaterial.ARCANE)
                .palette(3)
                .circle(CircleScript.of(SchoolMaterial.ARCANE).emblem(EmblemId.LAST_HOUR).frame(15)
                        .band(GlyphKind.SOLID_RING, 1, ColorRole.INK).band(GlyphKind.TICK_BAND, 60, ColorRole.DIM)
                        .band(GlyphKind.RUNE_BAND, 12, ColorRole.HOT)
                        .core(CoreKind.CROSS).spin(SpinSignature.SWEEP))
                .anchor(CircleAnchor.NONE)
                .silhouette(Silhouette.custom("apex_none", 1.0F))
                .impact(FxKinds.Mark.CLOCK_SPOKES, FxKinds.Smoke.RUNE_MOTE, FxKinds.Overlay.HEARTBEAT)
                .nameStyle(SkillNameStyle.sweep(0xDDB84A, 0xFFF1C2, 60, 2.0F).bold());
    }
}
