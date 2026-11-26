package com.efkrdnz.magical.magic.skill.kinesis;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Every power of the Hold wheel, by the hidden skill that prices it. */
final class HoldPowers {
    private static final Map<MagicSkillDefinition, Supplier<HoldPower>> POWERS = new LinkedHashMap<>();

    static {
        POWERS.put(MagicContent.TELEKINESIS_LAUNCH, CastPowers.Launch::new);
        POWERS.put(MagicContent.TELEKINESIS_WHIRL, CastPowers.Whirl::new);
        POWERS.put(MagicContent.TELEKINESIS_SHAKE, WringPowers.ShakeOut::new);
        POWERS.put(MagicContent.TELEKINESIS_POUR, WringPowers.Pour::new);
        POWERS.put(MagicContent.TELEKINESIS_CLENCH, CrushPowers.Clench::new);
        POWERS.put(MagicContent.TELEKINESIS_CLAP, CrushPowers.Clap::new);
        POWERS.put(MagicContent.TELEKINESIS_DRINK_LIFE, () -> new DrinkPower(true));
        POWERS.put(MagicContent.TELEKINESIS_DRINK_MANA, () -> new DrinkPower(false));
        POWERS.put(MagicContent.TELEKINESIS_KNOCK, RamPowers.Knock::new);
        POWERS.put(MagicContent.TELEKINESIS_BATTER, RamPowers.Batter::new);
        POWERS.put(MagicContent.REND_STOW, RendPowers.Stow::new);
        POWERS.put(MagicContent.REND_FOLD, RendPowers.Fold::new);
        POWERS.put(MagicContent.REAP_ANIMATE, ReapPowers.Animate::new);
        POWERS.put(MagicContent.REAP_EXCHANGE, ReapPowers.Exchange::new);
        POWERS.put(MagicContent.SWORDHAND_DRAW, SteelPowers.Draw::new);
        POWERS.put(MagicContent.SWORDHAND_PINCUSHION, SteelPowers.Pincushion::new);
        POWERS.put(MagicContent.RESOUND_FORK, ResoundPowers.Fork::new);
        POWERS.put(MagicContent.RESOUND_SHATTER, ResoundPowers.Shatter::new);
        POWERS.put(MagicContent.PUPPET_HANG, PuppetPowers.Hang::new);
        POWERS.put(MagicContent.PUPPET_KNOT, PuppetPowers.Knot::new);
    }

    private HoldPowers() {}

    static List<MagicSkillDefinition> skills() {
        return List.copyOf(POWERS.keySet());
    }

    /** A fresh one, or null for a skill that is not a power of a Hold. */
    static HoldPower make(MagicSkillDefinition skill) {
        Supplier<HoldPower> maker = POWERS.get(skill);
        return maker == null ? null : maker.get();
    }
}
