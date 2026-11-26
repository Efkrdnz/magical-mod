package com.efkrdnz.magical.magic.cast;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import com.efkrdnz.magical.magic.skill.primordial.PrimordialSkill;

public final class MagicCastContentPrimordial {
    private MagicCastContentPrimordial() {}
    public static void register() {
        var skills = MagicContent.primordialSkills();
        for (int i = 0; i < skills.size(); i++) new PrimordialSkill(skills.get(i), PrimordialRules.Kind.values()[i]).register();
    }
}
