package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.magic.visual.name.SkillNames;
import net.minecraft.resources.ResourceLocation;

/**
 * One skill's registry entry.
 *
 * <p>{@code tier} is where the skill sits - the codex row, the label, every pool and every rule
 * that asks how high a skill is. {@code grade} is how big it looks: the cast circle, the windup,
 * the shake and every other escalation in {@code TierProfile} is indexed by it. The two are the
 * same number unless a skill was registered through {@code MagicContent.registerGraded}, which is
 * how the tier shift moved the roster down a row without shrinking a single circle.
 */
public record MagicSkillDefinition(
        ResourceLocation id,
        MagicSchool school,
        MagicSkillType type,
        int tier,
        int grade,
        int requiredLevel,
        float baseDamage,
        float baseSpeed,
        float baseSize,
        int baseManaCost,
        int baseCooldownTicks,
        int baseDurationTicks,
        float baseKnockback,
        int barrierRestore,
        int color,
        MagicAttribute attribute) {

    public MagicSkillDefinition(
            ResourceLocation id,
            MagicSchool school,
            MagicSkillType type,
            int tier,
            int requiredLevel,
            float baseDamage,
            float baseSpeed,
            float baseSize,
            int baseManaCost,
            int baseCooldownTicks,
            int baseDurationTicks,
            float baseKnockback,
            int barrierRestore,
            int color,
            MagicAttribute attribute) {
        this(id, school, type, tier, tier, requiredLevel, baseDamage, baseSpeed, baseSize, baseManaCost, baseCooldownTicks, baseDurationTicks, baseKnockback, barrierRestore, color, attribute);
    }

    public MagicSkillDefinition(
            ResourceLocation id,
            MagicSchool school,
            MagicSkillType type,
            int tier,
            int requiredLevel,
            float baseDamage,
            float baseSpeed,
            float baseSize,
            int baseManaCost,
            int baseCooldownTicks,
            int baseDurationTicks,
            float baseKnockback,
            int barrierRestore,
            int color) {
        this(id, school, type, tier, tier, requiredLevel, baseDamage, baseSpeed, baseSize, baseManaCost, baseCooldownTicks, baseDurationTicks, baseKnockback, barrierRestore, color, MagicAttribute.fromSchool(school));
    }

    public MagicSkillDefinition {
        if (attribute == null) {
            attribute = MagicAttribute.fromSchool(school);
        }
    }

    public String nameKey() {
        return "skill.magical." + id.getPath();
    }

    public String descriptionKey() {
        return nameKey() + ".desc";
    }

    /**
     * The most a skill's mana cost or cooldown can be talked down, whatever is spent or dumped.
     *
     * <p>Both multipliers are sums of signed terms, so without a floor they go negative long before
     * a stat reaches its limit and the cost collapses onto its absolute minimum. Crucible at -11
     * damage and -11 size resolved to 4 mana on an eight-tick cooldown, down from 96 and twenty
     * seconds - which made weakening a skill a way to buy a cheap one rather than a real cost.
     *
     * <p>Neither factor of the mana scale is allowed to go negative first, because two negatives
     * multiply back into a positive: dumped stats plus maxed efficiency used to come out dearer than
     * dumped stats alone, so buying efficiency raised the bill. Clamped at zero they stay ordered,
     * and the floor then applies to the product - not to each factor, or the two would compound into
     * a discount far past three quarters.
     */
    private static final float SCALE_FLOOR = 0.25F;

    /**
     * The cost floor of a lettered (Tier 5) skill: efficiency still pays, but a catastrophe never fits
     * inside the default pool - 220, 240 and 260 fall at most to 132, 144 and 156.
     */
    public static final float APEX_COST_FLOOR = 0.6F;

    /** What each damage point above zero multiplies the points before it by. */
    public static final float DAMAGE_COMPOUND = 1.30F;

    /** What each damage point below zero takes off, flat. */
    public static final float DAMAGE_PER_WEAKENED_POINT = 0.22F;

    /**
     * The factor damage points put on a skill's damage.
     *
     * <p>Above zero the points compound: a flat +22% a point made a whole budget of eleven worth
     * 3.42x, so a tier-two spell topped out near thirty a hit beside a weapon swinging for 250, and
     * specialising in damage was never the strongest thing a point could buy. At 1.30 a point the
     * eleventh is worth over four times the first and the whole budget is 17.9x. Below zero it stays
     * the flat 22% it always was - weakening a skill should not get steeper for it.
     */
    public static float damageScale(int points) {
        if (points <= 0) {
            return 1.0F + points * DAMAGE_PER_WEAKENED_POINT;
        }
        return (float) Math.pow(DAMAGE_COMPOUND, points);
    }

    public MagicSkillResolvedStats resolve(MagicSkillTuning tuning) {
        float damageScale = damageScale(tuning.damage());
        float speedScale = 1.0F + tuning.speed() * 0.17F;
        float sizeScale = 1.0F + tuning.size() * 0.18F;
        float durationScale = 1.0F + tuning.duration() * 0.18F;
        float efficiencyScale = Math.max(0.0F, 1.0F - tuning.efficiency() * 0.12F);

        float damage = Math.max(0.5F, baseDamage * damageScale);
        float speed = Math.max(0.15F, baseSpeed * speedScale);
        float size = Math.max(0.35F, baseSize * sizeScale);
        float manaScale = Math.max(0.0F, 1.0F + tuning.damage() * 0.14F + tuning.speed() * 0.11F + tuning.size() * 0.12F + tuning.duration() * 0.1F) * efficiencyScale;
        float cooldownScale = 1.0F + tuning.damage() * 0.12F + tuning.size() * 0.1F + tuning.duration() * 0.08F - tuning.speed() * 0.06F;
        float costScale = Math.max(tier >= SkillNames.LETTERED_TIER ? APEX_COST_FLOOR : SCALE_FLOOR, manaScale);
        // A base of zero stays zero. Blood and Dark register at zero because their handlers bill
        // them in their own currency, and the floor of four was charging them mana on top.
        int manaCost = baseManaCost <= 0 ? 0 : Math.max(4, Math.round(baseManaCost * costScale));
        int cooldown = Math.max(8, Math.round(baseCooldownTicks * Math.max(SCALE_FLOOR, cooldownScale)));
        int duration = Math.max(6, Math.round(baseDurationTicks * durationScale));
        int barrier = Math.max(0, Math.round(barrierRestore * (1.0F + tuning.efficiency() * 0.18F + tuning.size() * 0.1F)));
        float knockback = Math.max(0.0F, baseKnockback * (1.0F + tuning.damage() * 0.14F + tuning.size() * 0.1F));
        return new MagicSkillResolvedStats(this, tuning, damage, speed, size, manaCost, cooldown, duration, knockback, barrier, costScale);
    }
}
