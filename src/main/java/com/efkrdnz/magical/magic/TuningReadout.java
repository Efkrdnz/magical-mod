package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.magic.apex.ApexScale;
import com.efkrdnz.magical.magic.apex.Cyclone;
import com.efkrdnz.magical.magic.apex.EventHorizon;
import com.efkrdnz.magical.magic.apex.FinalJudgement;
import com.efkrdnz.magical.magic.apex.LastHour;
import com.efkrdnz.magical.magic.apex.Meridian;
import com.efkrdnz.magical.magic.apex.TenThousandYears;
import com.efkrdnz.magical.magic.primordial.PrimordialRules;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;

/**
 * What one tuning row is worth right now: the number the stat actually reaches, beside the points
 * spent on it. A generic skill reads its resolved stats; the three catastrophes read the functions
 * their entities call, so the codex cannot promise a radius the cast does not have.
 */
public final class TuningReadout {
    private TuningReadout() {}

    public static String value(MagicSkillDefinition skill, MagicSkillTuning tuning, MagicTuningStat stat) {
        return value(skill, tuning, stat, SkillPerks.NONE);
    }

    public static String value(MagicSkillDefinition skill, MagicSkillTuning tuning, MagicTuningStat stat, ResourceLocation perkId) {
        MagicSkillResolvedStats stats = skill.resolve(tuning);
        if (skill.school() == MagicSchool.PRIMORDIAL) {
            PrimordialRules.Kind kind = PrimordialRules.Kind.valueOf(skill.id().getPath().toUpperCase(Locale.ROOT));
            String perk = SkillPerks.variant(perkId);
            return switch (stat) {
                case DAMAGE -> kind == PrimordialRules.Kind.DOOM
                        ? Math.round(PrimordialRules.doomSlice(tuning.damage()) * 100) + "% HP"
                        : String.format(Locale.ROOT, "%.1f", stats.damage());
                case SPEED -> seconds(PrimordialRules.duration(kind, perk, tuning.duration(), tuning.speed()));
                case DURATION -> seconds(PrimordialRules.duration(kind, perk, tuning.duration(), tuning.speed()));
                case SIZE -> blocks(PrimordialRules.radius(kind, perk, tuning.size()));
                case EFFICIENCY -> Math.round(PrimordialRules.manaCost(100, tuning.efficiency())) + "% mana";
            };
        }
        double factor = ApexScale.sizeFactor(stats.size(), skill.baseSize());
        double tempo = ApexScale.tempo(tuning.speed());
        if (MagicContent.GABRIEL_JUDGEMENT.id().equals(skill.id())) {
            return switch (stat) {
                case DAMAGE -> whole(FinalJudgement.impact(stats.damage()));
                case SPEED -> seconds(FinalJudgement.verdictTicks(tempo));
                case SIZE -> blocks(FinalJudgement.radius(factor));
                default -> mana(stats.manaCost());
            };
        }
        if (MagicContent.EVENT_HORIZON.id().equals(skill.id())) {
            return switch (stat) {
                case DAMAGE -> whole(stats.damage() * EventHorizon.IMPLOSION_SHARE);
                case SPEED -> String.format(Locale.ROOT, "%.3f/t", EventHorizon.pull(tempo));
                case SIZE -> blocks(EventHorizon.radius(factor));
                default -> mana(stats.manaCost());
            };
        }
        if (MagicContent.CYCLONE.id().equals(skill.id())) {
            double zone = Cyclone.zoneScale(ApexScale.sizeFactor(stats.damage(), skill.baseDamage()));
            return switch (stat) {
                case DAMAGE -> blocks(Cyclone.SHEAR_R * zone) + String.format(Locale.ROOT, " x%.2f", stats.damage() / skill.baseDamage());
                case SPEED -> seconds(Cyclone.chargeTicks(tuning.speed()));
                default -> mana(stats.manaCost());
            };
        }
        if (MagicContent.EQUINOX.id().equals(skill.id())) {
            return switch (stat) {
                case DAMAGE -> String.format(Locale.ROOT, "%.1f", Meridian.dayBurn(stats.damage(), 0));
                case SPEED -> seconds(Meridian.turnTicks(tempo));
                case SIZE -> blocks(Meridian.radius(factor));
                default -> mana(stats.manaCost());
            };
        }
        if (MagicContent.TEN_THOUSAND_YEARS.id().equals(skill.id())) {
            double radius = ApexScale.radius(TenThousandYears.RADIUS_BASE, factor);
            return switch (stat) {
                case DAMAGE -> whole(TenThousandYears.waveHit(stats.damage(), 0.0D));
                case SPEED -> String.format(Locale.ROOT, "%.1f m/s", TenThousandYears.times(tempo, radius).speed() * 20.0D);
                case SIZE -> blocks(radius);
                default -> mana(stats.manaCost());
            };
        }
        if (MagicContent.LAST_HOUR.id().equals(skill.id())) {
            return switch (stat) {
                case DAMAGE -> whole(LastHour.stroke(stats.damage()));
                case SPEED -> seconds(LastHour.times(tempo).turnTicks()[0]);
                case SIZE -> blocks(ApexScale.radius(LastHour.RADIUS_BASE, factor));
                default -> mana(stats.manaCost());
            };
        }
        return switch (stat) {
            case DAMAGE -> String.format(Locale.ROOT, "%.1f", stats.damage());
            case SPEED -> String.format(Locale.ROOT, "%.2f", stats.speed());
            case SIZE -> String.format(Locale.ROOT, "%.2f", stats.size());
            case DURATION -> seconds(stats.durationTicks());
            case EFFICIENCY -> mana(stats.manaCost());
        };
    }

    private static String whole(double value) {
        return Long.toString(Math.round(value));
    }

    private static String blocks(double radius) {
        return Math.round(radius) + " m";
    }

    private static String seconds(double ticks) {
        return String.format(Locale.ROOT, "%.1f s", ticks / 20.0D);
    }

    private static String mana(int cost) {
        return cost + " mana";
    }
}
