package com.efkrdnz.magical.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.efkrdnz.magical.magic.cast.MagicCastContent;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The three catastrophes tune exactly force, tempo, reach and price - never duration, which only lengthens the server's bill. */
class MagicSkillTuningViewTest {
    private static final List<MagicTuningStat> FOUR = List.of(MagicTuningStat.DAMAGE, MagicTuningStat.SPEED,
            MagicTuningStat.SIZE, MagicTuningStat.EFFICIENCY);

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        MagicCastContent.init();
    }

    @Test
    void eachCatastropheTunesExactlyFourStats() {
        for (MagicSkillDefinition skill : List.of(MagicContent.GABRIEL_JUDGEMENT, MagicContent.EVENT_HORIZON, MagicContent.EQUINOX,
                MagicContent.TEN_THOUSAND_YEARS, MagicContent.LAST_HOUR)) {
            assertEquals(FOUR, MagicSkillTuningView.statsFor(skill), skill.id().toString());
        }
    }

    @Test
    void eachCatastropheNamesItsStatsInItsOwnWords() {
        for (MagicSkillDefinition skill : List.of(MagicContent.GABRIEL_JUDGEMENT, MagicContent.EVENT_HORIZON, MagicContent.EQUINOX,
                MagicContent.TEN_THOUSAND_YEARS, MagicContent.LAST_HOUR)) {
            for (MagicTuningStat stat : FOUR) {
                assertNotEquals(stat.translationKey(), MagicSkillTuningView.labelKey(skill, stat), skill.id() + " " + stat);
            }
        }
    }
}
