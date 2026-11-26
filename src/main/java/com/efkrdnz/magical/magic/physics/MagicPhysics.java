package com.efkrdnz.magical.magic.physics;

import static com.efkrdnz.magical.magic.physics.SpellNature.*;

import com.efkrdnz.magical.magic.SpaceRuleOperation;
import com.efkrdnz.magical.magic.SpaceTargetGroup;
import java.util.Collection;

/**
 * What the twelve Space laws do to magic. Pure: a law is an operation, a spell is a mask of
 * {@link SpellNature}s, and the answer is a {@link Verdict} - how much of its damage still lands,
 * whether it goes out altogether, and whether its own clock is held, slowed or hurried.
 *
 * <p>Each law scales each nature it touches ({@link #factor}); a nature's share is the product over
 * every law in force, and the spell's damage is the mean over its natures, so fire in a vacuum
 * (combustion snuffed, heat carried by nothing) is nothing, while a scalding geyser (liquid and heat)
 * keeps a quarter. A spell goes out ({@link Verdict#fizzle}) when nothing of it is left and at least
 * one of its natures was snuffed rather than merely stopped: a frozen spell is held, not put out.
 * MYTHIC answers to no law.
 */
public final class MagicPhysics {
    /** A law that does not weaken this nature but ends it. */
    public static final double SNUFF = -1.0D;

    private static final int MOVES = mask(KINETIC, FALLING, WIND);

    private MagicPhysics() {}

    /** How one law scales one nature: 1 untouched, 0 stopped, {@link #SNUFF} put out. */
    public static double factor(SpaceRuleOperation law, SpellNature nature) {
        if (nature == MYTHIC) {
            return 1.0D;
        }
        return switch (law) {
            case VACUUM -> switch (nature) {
                case COMBUSTION, WIND, SOUND -> SNUFF;
                case HEAT, COLD -> 0.0D;
                case LIQUID -> 0.5D;
                default -> 1.0D;
            };
            case THIN_AIR -> switch (nature) {
                case COMBUSTION, HEAT, WIND, SOUND, COLD -> 0.5D;
                default -> 1.0D;
            };
            case DENSE_AIR -> switch (nature) {
                case COMBUSTION, HEAT, WIND, SOUND -> 1.25D;
                case KINETIC, FALLING -> 0.8D;
                case RADIANT -> 0.85D;
                default -> 1.0D;
            };
            case DRAG_LOCK -> switch (nature) {
                case WIND -> SNUFF;
                case KINETIC, FALLING -> 0.5D;
                default -> 1.0D;
            };
            case CRUSH_PRESSURE -> switch (nature) {
                case COMBUSTION -> 1.5D;
                case HEAT, LIQUID -> 1.25D;
                case WIND -> 0.5D;
                default -> 1.0D;
            };
            case EXPAND_PRESSURE -> switch (nature) {
                case WIND -> 1.25D;
                case COMBUSTION, SOUND -> 0.75D;
                default -> 1.0D;
            };
            case IMPLODE_PRESSURE -> switch (nature) {
                case COMBUSTION, WIND -> SNUFF;
                case SOUND -> 0.5D;
                default -> 1.0D;
            };
            case BURST_PRESSURE -> switch (nature) {
                case WIND -> 1.5D;
                case COMBUSTION -> 1.25D;
                default -> 1.0D;
            };
            case LIGHTEN_MASS -> nature == KINETIC || nature == FALLING ? 0.6D : 1.0D;
            case WEIGH_DOWN -> nature == KINETIC ? 1.4D : nature == FALLING ? 1.5D : 1.0D;
            case ANCHOR_MASS -> nature == KINETIC || nature == FALLING ? 0.5D : 1.0D;
            case REMOVE_GRAVITY -> nature == FALLING ? 0.0D : 1.0D;
            case DECREASE_GRAVITY -> nature == FALLING ? 0.5D : 1.0D;
            case INCREASE_GRAVITY -> nature == FALLING ? 1.5D : nature == KINETIC ? 1.1D : 1.0D;
            case REVERSE_GRAVITY -> nature == FALLING ? SNUFF : 1.0D;
            case STOP -> switch (nature) {
                case KINETIC, FALLING -> 0.0D;
                case WIND -> SNUFF;
                case LIQUID -> 0.5D;
                default -> 1.0D;
            };
            case ACCELERATE -> nature == KINETIC || nature == FALLING ? 1.25D : 1.0D;
            case DECELERATE -> nature == KINETIC || nature == FALLING ? 0.75D : 1.0D;
            case REMOVE_ACCELERATION -> nature == FALLING ? 0.5D : 1.0D;
            case REVERSE_ACCELERATION -> nature == KINETIC || nature == FALLING ? 0.5D : 1.0D;
            case STASIS_TIME -> 0.0D;
            case ORBIT -> nature == KINETIC ? 0.75D : 1.0D;
            case STABILIZE_ENTROPY -> switch (nature) {
                case COMBUSTION -> SNUFF;
                case HEAT, COLD -> 0.0D;
                case PLASMA -> 0.5D;
                default -> 1.0D;
            };
            case DESTABILIZE_ENTROPY -> switch (nature) {
                case COMBUSTION, PLASMA, HEAT -> 1.25D;
                default -> 1.0D;
            };
            case CHAOTIC_MOTION -> nature == KINETIC ? 0.75D : 1.0D;
            case SLIPPERY -> nature == GROUNDED ? 0.6D : 1.0D;
            case STICKY -> nature == GROUNDED ? 0.3D : 1.0D;
            case DISABLE_COLLISION -> switch (nature) {
                case KINETIC, FALLING, LIQUID -> 0.0D;
                default -> 1.0D;
            };
            case INTENSIFY_COLLISION -> switch (nature) {
                case KINETIC -> 1.5D;
                case LIQUID, FALLING -> 1.25D;
                default -> 1.0D;
            };
            case SELECTIVE_COLLISION -> nature == KINETIC || nature == FALLING ? 0.0D : 1.0D;
            case RICOCHET_COLLISION -> nature == KINETIC ? 0.5D : 1.0D;
            default -> 1.0D;
        };
    }

    /**
     * The verdict of every law in force on one spell. {@code laws} are only the ones that reach it -
     * the caller has already asked {@link #touchesSpell} or {@link #touchesHit} of each.
     */
    public static Verdict judge(int natures, Collection<SpaceRuleOperation> laws) {
        if (laws.isEmpty() || MYTHIC.in(natures) || natures == 0) {
            return Verdict.UNTOUCHED;
        }
        double sum = 0.0D;
        int count = 0;
        boolean snuffed = false;
        for (SpellNature nature : SpellNature.values()) {
            if (!nature.in(natures)) {
                continue;
            }
            double share = 1.0D;
            for (SpaceRuleOperation law : laws) {
                double f = factor(law, nature);
                if (f == SNUFF) {
                    snuffed = true;
                    share = 0.0D;
                    break;
                }
                share *= f;
            }
            sum += share;
            count++;
        }
        double damage = sum / count;
        boolean frozen = laws.contains(SpaceRuleOperation.STASIS_TIME);
        boolean moves = (natures & MOVES) != 0;
        return new Verdict(damage, snuffed && damage <= 0.0D, frozen,
                !frozen && laws.contains(SpaceRuleOperation.SLOW_TIME),
                !frozen && moves && (laws.contains(SpaceRuleOperation.STOP) || laws.contains(SpaceRuleOperation.ANCHOR_MASS)),
                laws.contains(SpaceRuleOperation.HASTEN_TIME) || laws.contains(SpaceRuleOperation.DESTABILIZE_ENTROPY));
    }

    /**
     * Whether a law reaches a spell body in flight. A spell is a projectile, so Projectiles and
     * Everything reach every spell; Everything-except-user reaches every spell but the domain owner's
     * own; Living and Players are aimed at bodies and leave spells alone.
     */
    public static boolean touchesSpell(SpaceTargetGroup group, boolean castByDomainOwner) {
        return switch (group) {
            case EVERYTHING, PROJECTILES -> true;
            case EVERYTHING_EXCEPT_USER -> !castByDomainOwner;
            case LIVING_ENTITIES, PLAYERS -> false;
        };
    }

    /**
     * Whether a law reaches a spell landing on a body: either the spell is one it reaches, or the body
     * is - a law on Living bodies insulates every living body inside it, the owner's included.
     */
    public static boolean touchesHit(SpaceTargetGroup group, boolean castByDomainOwner, boolean targetIsPlayer) {
        return switch (group) {
            case EVERYTHING, PROJECTILES, LIVING_ENTITIES -> true;
            case EVERYTHING_EXCEPT_USER -> !castByDomainOwner;
            case PLAYERS -> targetIsPlayer;
        };
    }

    /** Whether a law reaches a body for something that is no spell at all, like a body on fire. */
    public static boolean touchesBody(SpaceTargetGroup group, boolean bodyIsDomainOwner, boolean living, boolean player) {
        return switch (group) {
            case EVERYTHING -> true;
            case EVERYTHING_EXCEPT_USER -> !bodyIsDomainOwner;
            case LIVING_ENTITIES -> living;
            case PLAYERS -> player;
            case PROJECTILES -> false;
        };
    }

    /** Whether a law, wherever it reaches, puts out ordinary fire. */
    public static boolean smothers(SpaceRuleOperation law) {
        return factor(law, COMBUSTION) == SNUFF;
    }

    /**
     * @param damage the share of the spell's damage that still lands, 0..
     * @param fizzle the spell goes out: nothing of it is left and a law snuffed it
     * @param frozen its clock stops (Stasis)
     * @param slowed its clock runs every other tick (Slow Time)
     * @param held it moves and something stopped it: held in place, and out if held too long
     * @param hurried it runs out of life faster (Hasten Time, Destabilize Entropy)
     */
    public record Verdict(double damage, boolean fizzle, boolean frozen, boolean slowed, boolean held, boolean hurried) {
        public static final Verdict UNTOUCHED = new Verdict(1.0D, false, false, false, false, false);

        public boolean untouched() {
            return equals(UNTOUCHED);
        }
    }
}
