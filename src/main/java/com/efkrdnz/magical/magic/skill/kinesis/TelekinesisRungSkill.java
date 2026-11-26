package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.cast.CastContext;
import com.efkrdnz.magical.magic.cast.CastResult;
import com.efkrdnz.magical.magic.cast.MobCastProfile;
import com.efkrdnz.magical.magic.cast.SkillCastHandler;
import com.efkrdnz.magical.magic.cast.SkillCastRegistry;
import com.efkrdnz.magical.magic.visual.CircleAnchor;
import com.efkrdnz.magical.magic.visual.CircleScript;
import com.efkrdnz.magical.magic.visual.ColorRole;
import com.efkrdnz.magical.magic.visual.CoreKind;
import com.efkrdnz.magical.magic.visual.EmblemId;
import com.efkrdnz.magical.magic.visual.FxKinds;
import com.efkrdnz.magical.magic.visual.GlyphKind;
import com.efkrdnz.magical.magic.visual.ProfileCues;
import com.efkrdnz.magical.magic.visual.ReleaseMode;
import com.efkrdnz.magical.magic.visual.SchoolMaterial;
import com.efkrdnz.magical.magic.visual.Silhouette;
import com.efkrdnz.magical.magic.visual.SpinSignature;
import com.efkrdnz.magical.magic.visual.VisualProfiles;
import com.efkrdnz.magical.magic.visual.name.SkillNameStyle;

/**
 * The five rungs of "Telekinesis": the press that opens a {@link KinesisHand}, which lasts as long as
 * the key is held.
 *
 * <p>Only the Tier 5 rung declares a profile, because a Tier 5 name must say how it is lettered and
 * that is carried on the profile. The four below run on the default, which is a soft note in
 * validation rather than a collision: an explicit profile with a row of its own needs an emblem no
 * other skill wears, and the atlas has one left. That one, {@link EmblemId#GEAR}, is spent here.</p>
 */
public final class TelekinesisRungSkill {
    private TelekinesisRungSkill() {}

    public static void register() {
        for (MagicSkillDefinition rung : MagicContent.telekinesisRungs()) {
            SkillCastRegistry.register(rung, handler());
        }
        VisualProfiles.register(MagicContent.TELEKINESIS_5, apexProfile());
    }

    private static SkillCastHandler handler() {
        return new SkillCastHandler() {
            @Override
            public CastResult cast(CastContext ctx) {
                if (ctx.player() != null) {
                    KinesisHand.begin(ctx.player(), ctx.state(), ctx.definition(), ctx.stats(), ctx.sneak());
                }
                return CastResult.HANDLED;
            }

            @Override
            public boolean selfManaged() {
                return true;
            }

            @Override
            public boolean holdable() {
                return true;
            }

            @Override
            public MobCastProfile mob() {
                return MobCastProfile.NONE;
            }
        };
    }

    private static com.efkrdnz.magical.magic.visual.VisualProfile.Builder apexProfile() {
        return com.efkrdnz.magical.magic.visual.VisualProfile.builder(MagicContent.TELEKINESIS_5)
                .material(SchoolMaterial.KINESIS)
                .circle(CircleScript.of(SchoolMaterial.KINESIS).emblem(EmblemId.GEAR).frame(15)
                        .band(GlyphKind.DASHED_RING, 30, ColorRole.DIM)
                        .band(GlyphKind.RUNE_BAND, 10, ColorRole.BRIGHT)
                        .core(CoreKind.RIPPLE, ColorRole.HOT).spin(SpinSignature.SLOW))
                .anchor(CircleAnchor.NONE)
                .silhouette(Silhouette.custom("apex_none", 1.0F))
                .release(ReleaseMode.FUNNEL, ProfileCues.FirstPersonPreset.NONE)
                .firstPerson(ProfileCues.FirstPersonSpec.NONE)
                .impact(FxKinds.Mark.RAY_BURST, FxKinds.Smoke.SPARK_STREAK, FxKinds.Overlay.SHOCK_RING)
                .nameStyle(SkillNameStyle.gradient(0xF2EDFF, 0xC9BEF5).bold());
    }
}
