package com.efkrdnz.magical.forge;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.efkrdnz.magical.forge.chain.ForgeRecipe;
import com.efkrdnz.magical.forge.chain.ForgeRules;

/**
 * What a chain of runes costs: mana added to the grade share, and the stability that shifts the
 * final quality.
 *
 * <p>One place on purpose. The client predicts these numbers to draw the preview and the server
 * recomputes them as the authority, and if the two ever disagreed the player would be told one
 * price and charged another.
 *
 * @param mana      percentage points added to the grade mana share
 * @param stability points added to the mean glyph quality; negative for most runes
 */
public record ForgeRuneCosts(int mana, int stability) {

    /** Mana percentage points a form's own element core adds, on top of the blade's free one. */
    public static final int FORM_CORE_MANA = 4;

    /** Stability a form's own element core spends: a second fire in the blade is a strain. */
    public static final int FORM_CORE_STABILITY = -5;

    /**
     * Totals a recipe, or empty when it names a rune this build does not know.
     *
     * <p>Repeated runes cost full mana per copy but only half stability per repeat - see
     * {@link ForgeRules#stackedStability}. Mana is the price of the stack; stability is the risk,
     * and charging it in full would make a stack impossible rather than expensive.
     */
    public static Optional<ForgeRuneCosts> of(ForgeRecipe recipe) {
        int cores = recipe.formElements().size();
        return of(recipe.modifiers(), recipe.temper())
                .map(costs -> new ForgeRuneCosts(costs.mana() + FORM_CORE_MANA * cores,
                        costs.stability() + FORM_CORE_STABILITY * cores));
    }

    public static Optional<ForgeRuneCosts> of(List<String> modifierRun, Optional<String> temperId) {
        Map<String, Integer> copies = new LinkedHashMap<>();
        for (String id : modifierRun) {
            copies.merge(id, 1, Integer::sum);
        }
        int mana = 0;
        int stability = 0;
        for (Map.Entry<String, Integer> entry : copies.entrySet()) {
            Optional<ModifierDefinition> definition = ForgeModifiers.get(ForgeIds.id(entry.getKey()));
            if (definition.isEmpty()) {
                return Optional.empty();
            }
            int count = entry.getValue();
            mana += definition.get().manaDelta() * count;
            stability += ForgeRules.stackedStability(definition.get().stabilityDelta(), count);
        }
        if (temperId.isPresent()) {
            Optional<TemperDefinition> temper = ForgeTempers.get(ForgeIds.id(temperId.get()));
            if (temper.isEmpty()) {
                return Optional.empty();
            }
            stability += temper.get().stabilityDelta();
        }
        return Optional.of(new ForgeRuneCosts(mana, stability));
    }
}
