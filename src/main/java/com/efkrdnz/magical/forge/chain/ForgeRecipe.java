package com.efkrdnz.magical.forge.chain;

import java.util.List;
import java.util.Optional;

/**
 * A validated rune chain, ready to be applied to a weapon.
 *
 * @param element           the blade's own element: a core path, fused or not
 * @param grade             grade sigil
 * @param temper            optional temper glyph id
 * @param forms             form glyph ids in draw order
 * @param modifiers         distinct modifier glyph ids in draw order
 * @param program           forms, modifiers, operators and each form's own element, in the order they
 *                          were drawn
 * @param meanGlyphQuality  mean 0..100 quality of every glyph in the chain
 */
public record ForgeRecipe(
        String element,
        ForgeGrade grade,
        Optional<String> temper,
        List<String> forms,
        List<String> modifiers,
        List<String> program,
        int meanGlyphQuality) {

    public ForgeRecipe {
        forms = List.copyOf(forms);
        modifiers = List.copyOf(modifiers);
        program = List.copyOf(program);
    }

    /**
     * The chain as the weapon will fire it.
     *
     * <p>{@link #forms} and {@link #modifiers} remain the flat view the tooltip, the cost totals and
     * the kept-rune strip read; this is the ordered one.
     */
    public ForgeProgram compiled() {
        return ForgeChainCompiler.compile(program);
    }

    /** Every element the chain burns with: the blade's, then each form's own, in draw order. */
    public List<String> elements() {
        List<String> out = new java.util.ArrayList<>();
        out.add(element);
        out.addAll(formElements());
        return List.copyOf(out);
    }

    /** The element each of {@link #forms} burns with, in the same order. */
    public List<String> elementsByForm() {
        return compiled().formElements(element);
    }

    /** The elements of forms that burn with their own, in draw order. */
    public List<String> formElements() {
        return program.stream().filter(ForgeChainCompiler::isElement).toList();
    }
}
