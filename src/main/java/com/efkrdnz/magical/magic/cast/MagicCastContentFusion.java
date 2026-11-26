package com.efkrdnz.magical.magic.cast;

import com.efkrdnz.magical.magic.skill.fusion.BlackOrrerySkill;
import com.efkrdnz.magical.magic.skill.fusion.CinderChariotSkill;
import com.efkrdnz.magical.magic.skill.fusion.DawnwellSkill;
import com.efkrdnz.magical.magic.skill.fusion.EquinoxSkill;
import com.efkrdnz.magical.magic.skill.fusion.EventHorizonSkill;
import com.efkrdnz.magical.magic.skill.fusion.FallenSunSkill;
import com.efkrdnz.magical.magic.skill.fusion.ScaldingGeyserSkill;
import com.efkrdnz.magical.magic.skill.fusion.TectonicVerdictSkill;
import com.efkrdnz.magical.magic.skill.fusion.TotalEclipseSkill;

/** The fusion outputs: 4 Spell Creator hybrids, 3 Magic Originator ultimates and the Tier 5 catastrophes. */
public final class MagicCastContentFusion {
    private MagicCastContentFusion() {}

    public static void register() {
        new ScaldingGeyserSkill().register();
        new DawnwellSkill().register();
        new BlackOrrerySkill().register();
        new CinderChariotSkill().register();
        new FallenSunSkill().register();
        new TotalEclipseSkill().register();
        new TectonicVerdictSkill().register();
        new EventHorizonSkill().register();
        new EquinoxSkill().register();
    }
}
