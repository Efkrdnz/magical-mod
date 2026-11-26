package com.efkrdnz.magical.magic.cast;

import com.efkrdnz.magical.magic.skill.kinesis.TelekinesisExtras;
import com.efkrdnz.magical.magic.skill.kinesis.TelekinesisModes;
import com.efkrdnz.magical.magic.skill.kinesis.TelekinesisRungSkill;

/**
 * KINESIS, the Esper line's school. Telekinesis is its one built path: five rungs that are
 * the hand, the gestures it makes, and the "Telekinesis: X" extras. A further path registers its
 * own three here.
 */
public final class MagicCastContentKinesis {

    private MagicCastContentKinesis() {}

    public static void register() {
        TelekinesisRungSkill.register();
        TelekinesisModes.register();
        TelekinesisExtras.register();
        com.efkrdnz.magical.magic.skill.kinesis.TelekinesisApex.register();
        com.efkrdnz.magical.magic.skill.kinesis.rend.CrackService.register();
        com.efkrdnz.magical.magic.skill.kinesis.soul.ReapService.register();
        com.efkrdnz.magical.magic.skill.kinesis.sound.ResoundService.register();
        com.efkrdnz.magical.magic.skill.kinesis.steel.SwordhandService.register();
        com.efkrdnz.magical.magic.skill.kinesis.puppet.StringService.register();
    }
}
