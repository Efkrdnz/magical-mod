package com.efkrdnz.magical.magic.skill.apex;

import com.efkrdnz.magical.entity.apex.TenThousandYearsEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillResolvedStats;
import com.efkrdnz.magical.magic.apex.ApexAim;
import com.efkrdnz.magical.magic.apex.ApexService;
import com.efkrdnz.magical.magic.apex.TenThousandYears;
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
 * Ten Thousand Years (Void, Tier 5): the land grows old in a minute. Not a fusion - handed out only by
 * {@code /magical unlock} and {@code unlockall}. The whole cast is {@link TenThousandYearsEntity};
 * this module is its aim, its refusal and its look.
 */
public final class TenThousandYearsSkill implements SkillModule {

    @Override
    public MagicSkillDefinition definition() {
        return MagicContent.TEN_THOUSAND_YEARS;
    }

    /** Lays the cast on the aimed ground; null when the aim or the Apex refuses it. */
    public static TenThousandYearsEntity cast(ServerPlayer player, MagicSkillResolvedStats stats) {
        Vec3 centre = ApexAim.groundPoint(player, TenThousandYears.RANGE);
        if (centre == null) {
            return null;
        }
        TenThousandYearsEntity ages = TenThousandYearsEntity.create(player, stats, centre, 0);
        if (ages == null) {
            return null;
        }
        player.serverLevel().addFreshEntity(ages);
        return ages;
    }

    @Override
    public SkillCastHandler handler() {
        return new SkillCastHandler() {
            @Override
            public TuningView tuning() {
                return new TuningView(true, true, true, false, true, "screen.magical.tuning.ages_toll",
                        "screen.magical.tuning.wave_speed", "screen.magical.tuning.ages_reach", null, "screen.magical.tuning.mana_mercy");
            }

            @Override
            public CastResult cast(CastContext ctx) {
                ServerPlayer player = ctx.player();
                if (player == null || TenThousandYearsSkill.cast(player, ctx.stats()) == null) {
                    return CastResult.FAILED;
                }
                Vec3 at = player.position();
                ctx.level().playSound(null, at.x, at.y, at.z, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 2.0F, 0.4F);
                return CastResult.SUCCESS;
            }

            @Override
            public boolean refuses(ServerPlayer player, boolean sneak) {
                return !ApexService.admit(player, definition())
                        || ApexAim.groundPoint(player, TenThousandYears.RANGE) == null;
            }

            @Override
            public double aimRange() {
                return TenThousandYears.RANGE;
            }

            @Override
            public double aimTolerance() {
                return 0.0D;
            }

            /** The counter is offered by the cast itself over the last ticks of the gathering. */
            @Override
            public int counterWindowTicks() {
                return 0;
            }
        };
    }

    @Override
    public VisualProfile.Builder profile() {
        return VisualProfile.builder(definition())
                .material(SchoolMaterial.VOID)
                .palette(1)
                .circle(CircleScript.of(SchoolMaterial.VOID).emblem(EmblemId.TEN_THOUSAND_YEARS).frame(15)
                        .band(GlyphKind.SOLID_RING, 1, ColorRole.INK).band(GlyphKind.DASHED_RING, 30, ColorRole.DIM)
                        .band(GlyphKind.WAVE_BAND, 4, ColorRole.HOT)
                        .core(CoreKind.RIPPLE).spin(SpinSignature.SLOW))
                .anchor(CircleAnchor.NONE)
                .silhouette(Silhouette.custom("apex_none", 1.0F))
                .impact(FxKinds.Mark.CRACK_WEB, FxKinds.Smoke.DUST, FxKinds.Overlay.EMBER_DRIFT)
                .nameStyle(SkillNameStyle.gradient(0xB7C9A6, 0xD8B994));
    }
}
