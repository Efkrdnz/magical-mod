package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicSkillDefinition;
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
import com.efkrdnz.magical.magic.visual.VisualProfile;

/**
 * The look of a kinesis skill, which is almost nothing: no circle hung in the world, no first-person
 * preset, no painted body. A mind moving a thing is shown on the thing - vanilla motes, dust and the
 * block itself - by {@code KinesisService}, never by the spell grammar.
 *
 * <p>The circle is still declared because the builder and the HUD card want one, and it is never
 * drawn ({@link CircleAnchor#NONE}). Modes are sub-skills, which {@code VisualProfiles.validate}
 * skips, so they may share it; a skill with a row of its own may not, and only the Tier 5 rung has
 * an explicit profile at all (a Tier 5 name must declare its style).</p>
 */
public final class KinesisProfiles {
    private KinesisProfiles() {}

    /** A mode: every one shares this, and none of it is drawn. */
    public static VisualProfile.Builder mode(MagicSkillDefinition definition) {
        return VisualProfile.builder(definition)
                .material(SchoolMaterial.KINESIS)
                .circle(CircleScript.of(SchoolMaterial.KINESIS).emblem(EmblemId.HAND).frame(15)
                        .band(GlyphKind.DASHED_RING, 24, ColorRole.DIM)
                        .core(CoreKind.RIPPLE, ColorRole.HOT).spin(SpinSignature.SLOW))
                .anchor(CircleAnchor.NONE)
                .silhouette(Silhouette.custom("apex_none", 1.0F).forModes())
                .release(ReleaseMode.FUNNEL, ProfileCues.FirstPersonPreset.NONE)
                .firstPerson(ProfileCues.FirstPersonSpec.NONE)
                .impact(FxKinds.Mark.RAY_BURST, FxKinds.Smoke.SPARK_STREAK, FxKinds.Overlay.FLASH)
                .budget(1)
                .bounds(2.0F, 2.0F, 2.0F);
    }
}
