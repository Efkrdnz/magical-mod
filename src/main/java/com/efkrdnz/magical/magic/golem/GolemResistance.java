package com.efkrdnz.magical.magic.golem;

import com.efkrdnz.magical.magic.MagicAttribute;
import javax.annotation.Nullable;

/**
 * How much of a hit a golem takes, by the hit's attribute. Pure, and nothing in it is a second
 * hand-tuned table: it is the mod's own counter wheel ({@link MagicAttribute#counters}) read from the
 * golem's side.
 *
 * <p>Four rules, the first that applies wins:
 * <ol>
 *   <li>a hit with no attribute (a blade, an arrow, a fall) is the stone's: {@link GolemNature#physical};
 *   <li>a hit in an attribute that counters the golem's is its weakness: {@link #WEAK};
 *   <li>a hit in its own attribute is what it is made of: {@link #OWN};
 *   <li>a hit in an attribute the golem's counters is turned aside: {@link #RESISTED}.
 * </ol>
 * Weakness is asked before its own and before resistance because the wheel has mutual pairs - Fire
 * and Water each counter the other - and a Fire golem should still fear water.
 */
public final class GolemResistance {
    public static final float WEAK = 1.6F;
    public static final float OWN = 0.5F;
    public static final float RESISTED = 0.6F;

    private GolemResistance() {}

    public static float factor(MagicAttribute golem, @Nullable MagicAttribute incoming) {
        if (incoming == null) {
            return GolemNature.of(golem).physical();
        }
        if (incoming != golem && incoming.counters(golem)) {
            return WEAK;
        }
        if (incoming == golem) {
            return OWN;
        }
        return golem.counters(incoming) ? RESISTED : 1.0F;
    }
}
