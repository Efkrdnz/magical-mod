package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.forge.ForgeIds;
import com.efkrdnz.magical.forge.ForgedWeapon;
import com.efkrdnz.magical.forge.ForgedWeapons;
import com.efkrdnz.magical.forge.chain.ForgeChainCompiler;
import com.efkrdnz.magical.forge.chain.ForgeProgram;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.CircuitState;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Flourish;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Run;
import com.efkrdnz.magical.inscription.core.RuneIndex;
import com.efkrdnz.magical.inscription.core.RuneLayout;
import com.efkrdnz.magical.inscription.core.RuneProgram;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Where the Runeforge and the Inscription Table meet. The forge lays a weapon's runes on its plate already
 * wired as drawn; the table rewires them; a swing reads them off the plate as the circuit stands.
 *
 * <p>The {@link ForgedWeapon} on the stack is kept to what the plate holds: the table rewrites it whenever
 * runes are cut, so the tooltip, the costs and the next table opening all agree with the plate.
 */
public final class ForgeRunes {
    private ForgeRunes() {
    }

    /**
     * What a forged weapon fires on this press: the weapon as its plate makes it now, its program, and the
     * event runes each press of it strikes when it lands, burns down or ends (by the press's place).
     */
    public record Firing(ForgedWeapon weapon, ForgeProgram program, UUID plate,
                         Map<Integer, List<RuneProgram.Output>> outputs) {
        public Firing(ForgedWeapon weapon, ForgeProgram program) {
            this(weapon, program, null, Map.of());
        }

        /** The event runes the press at {@code step} strikes. */
        public List<RuneProgram.Output> outputs(int step) {
            return outputs.getOrDefault(step, List.of());
        }
    }

    /** Whether this design carries forge runes. */
    public static boolean carries(Design design) {
        return design != null && !design.cellsOf(MarkKind.RUNE).isEmpty();
    }

    /** Whether the plate of this stack carries forge runes. */
    public static boolean carries(ItemStack stack) {
        Inscription inscription = Inscription.of(stack);
        return inscription != null && carries(inscription.design());
    }

    /**
     * Whether the forge may work this weapon: blank, or forged with a plate that holds its runes and the
     * plain metal between them and nothing else. What the table cut round the runes comes off first.
     */
    public static boolean blankForTheForge(ItemStack stack) {
        if (!stack.has(com.efkrdnz.magical.registry.MagicalDataComponents.INSCRIPTION.get())) {
            return true;
        }
        Inscription inscription = Inscription.of(stack);
        if (inscription == null) {
            return false; // unreadable: only a scrape or the grindstone takes it off
        }
        Design design = inscription.design();
        for (int cell = 0; cell < design.plate().cells(); cell++) {
            Mark mark = design.at(cell);
            if (mark != null && !mark.is(MarkKind.RUNE) && !mark.is(MarkKind.CONDUIT) && !mark.is(MarkKind.END)) {
                return false;
            }
        }
        return design.isEmpty() || carries(design);
    }

    // ---------------------------------------------------------------- the forge

    /** Lays the weapon's runes on its plate, replacing whatever plate it had. Nothing when it has no plate. */
    public static void inscribe(ServerPlayer smith, ItemStack stack, ForgedWeapon weapon) {
        Design laid = laid(stack, weapon);
        if (laid == null) {
            stack.remove(com.efkrdnz.magical.registry.MagicalDataComponents.INSCRIPTION.get());
            return;
        }
        ChargeCodec.set(stack, com.efkrdnz.magical.inscription.core.Charge.EMPTY);
        // Paid: the forge took its price for these runes, and the table charges nothing for a plate as laid.
        stack.set(com.efkrdnz.magical.registry.MagicalDataComponents.INSCRIPTION.get(),
                new Inscription(UUID.randomUUID(), smith.getGameProfile().getName(),
                        new Drawing(laid, "", Drawing.LIGHT, Flourish.NONE), true));
    }

    /** The weapon's runes laid fresh on its plate, or null when it has no plate or no room. */
    public static Design laid(ItemStack stack, ForgedWeapon weapon) {
        PlateKind plate = Plates.of(stack);
        if (plate == null) {
            return null;
        }
        return RuneLayout.lay(plate, weapon.grade().serializedName(), Optional.of(weapon.element().getPath()),
                weapon.temper().map(ResourceLocation::getPath), paths(weapon.program().isEmpty()
                        ? legacyProgram(weapon) : weapon.program()));
    }

    /**
     * The design the table begins with for this stack: what is cut into it, and for a forged weapon whose
     * plate has no runes yet (forged before runes were laid), its runes laid in over whatever is there.
     */
    public static Design forTable(ItemStack stack) {
        Inscription inscription = Inscription.of(stack);
        Design cut = inscription == null ? null : inscription.design();
        Optional<ForgedWeapon> forged = ForgedWeapons.getOrMigrate(stack);
        if (forged.isEmpty() || carries(cut)) {
            return cut;
        }
        Design laid = laid(stack, forged.get());
        if (laid == null) {
            return cut;
        }
        if (cut == null || cut.isEmpty()) {
            return laid;
        }
        Mark[] marks = new Mark[cut.plate().cells()];
        for (int cell = 0; cell < marks.length; cell++) {
            marks[cell] = laid.at(cell) != null ? laid.at(cell) : cut.at(cell);
        }
        return Design.of(cut.plate(), marks);
    }

    // ---------------------------------------------------------------- sharing

    /** The quality an example's weapon is forged at: it was never drawn, so it is middling. */
    public static final int EXAMPLE_QUALITY = 60;

    /**
     * A design laid on this stack, its runes matched to the runes the weapon carries ({@link RuneFit}). A
     * weapon that was never forged takes no runes; a forged one never gains a rune and never loses one.
     */
    public static com.efkrdnz.magical.inscription.core.RuneFit fitTo(ItemStack stack, Design incoming) {
        Optional<ForgedWeapon> forged = ForgedWeapons.get(stack);
        if (forged.isEmpty() && !carries(incoming)) {
            return com.efkrdnz.magical.inscription.core.RuneFit.none(incoming);
        }
        return com.efkrdnz.magical.inscription.core.RuneFit.of(incoming,
                forged.map(ForgeRunes::forged).orElse(Map.of()), forTable(stack));
    }

    /**
     * The weapon a design's runes make, as the forge would have made it: its hilt's grade, the blade's element
     * and the first temper, and every form, modifier, operator and form's own element on the plate. Empty when the plate has no hilt, no
     * element or no form, which is no forged weapon.
     */
    public static Optional<ForgedWeapon> forgedFrom(Design design) {
        String grade = null;
        String element = null;
        for (int cell : design.cellsOf(MarkKind.RUNE)) {
            String id = RuneIndex.id(design.at(cell).value());
            RuneIndex.Kind kind = RuneIndex.kind(id);
            grade = grade == null && kind == RuneIndex.Kind.GRADE ? id : grade;
            element = element == null && kind == RuneIndex.Kind.ELEMENT ? id : element;
        }
        Optional<com.efkrdnz.magical.forge.chain.ForgeGrade> resolved = com.efkrdnz.magical.forge.chain.ForgeGrade.byName(grade);
        if (resolved.isEmpty() || element == null) {
            return Optional.empty();
        }
        ForgedWeapon base = new ForgedWeapon(ForgeIds.id(element), resolved.get(), Optional.empty(), List.of(), List.of(),
                List.of(), EXAMPLE_QUALITY, 0L);
        ForgedWeapon made = rewritten(base, design);
        return made.forms().isEmpty() ? Optional.empty() : Optional.of(made);
    }

    // ---------------------------------------------------------------- the table

    /** How many of each rune the weapon carries, by id. */
    public static Map<String, Integer> forged(ForgedWeapon weapon) {
        Map<String, Integer> counts = new HashMap<>();
        counts.merge(weapon.grade().serializedName(), 1, Integer::sum);
        counts.merge(weapon.element().getPath(), 1, Integer::sum);
        weapon.temper().ifPresent(temper -> counts.merge(temper.getPath(), 1, Integer::sum));
        for (String id : paths(weapon.program().isEmpty() ? legacyProgram(weapon) : weapon.program())) {
            counts.merge(id, 1, Integer::sum);
        }
        return counts;
    }

    /**
     * The weapon rewritten to what this plate holds: its element is the blade's as the line reads it with every
     * contact shut (else the first on the plate), its temper the first on the plate, and its program every form,
     * modifier, operator and form's own element on it, in the order that line reads them and then, for what it
     * does not reach, the order they are cut in.
     */
    public static ForgedWeapon rewritten(ForgedWeapon weapon, Design design) {
        Circuit circuit = Circuit.compile(design);
        RuneProgram.Reading reading = RuneProgram.read(circuit, CircuitState.fresh(circuit), ~0);
        List<String> program = new ArrayList<>(reading.program());
        Map<String, Integer> left = new HashMap<>();
        String element = reading.element().orElse(null);
        String temper = null;
        for (int cell : design.cellsOf(MarkKind.RUNE)) {
            String id = RuneIndex.id(design.at(cell).value());
            RuneIndex.Kind kind = RuneIndex.kind(id);
            if (kind == RuneIndex.Kind.TEMPER && temper == null) {
                temper = id;
            } else if (kind == RuneIndex.Kind.ELEMENT || kind == RuneIndex.Kind.FORM || kind == RuneIndex.Kind.MODIFIER
                    || kind == RuneIndex.Kind.OPERATOR) {
                element = element == null && kind == RuneIndex.Kind.ELEMENT ? id : element;
                left.merge(id, 1, Integer::sum);
            }
        }
        if (element != null) {
            left.merge(element, -1, Integer::sum); // the blade's own, which is not in the run
        }
        program.addAll(reading.unbound());
        for (String id : program) {
            left.merge(id, -1, Integer::sum);
        }
        for (int cell : design.cellsOf(MarkKind.RUNE)) {
            String id = RuneIndex.id(design.at(cell).value());
            if (left.getOrDefault(id, 0) > 0) {
                program.add(id);
                left.merge(id, -1, Integer::sum);
            }
        }
        return withRunes(weapon, element == null ? weapon.element().getPath() : element, Optional.ofNullable(temper), program);
    }

    // ---------------------------------------------------------------- a swing

    /**
     * What this forged weapon fires on a press now. A plate without runes fires the weapon as it was forged;
     * a plate with them fires what its line lets through, and nothing (a plain swing) when no element or no
     * form is reached.
     */
    public static Optional<Firing> firing(ServerPlayer player, ItemStack stack, ForgedWeapon weapon) {
        Inscription inscription = Inscription.of(stack);
        if (inscription == null || !carries(inscription.design())) {
            return Optional.of(new Firing(weapon, weapon.compiled()));
        }
        Circuit circuit = ChargeCodec.circuit(stack);
        Run run = running(player, stack, circuit);
        int closed = InscriptionInputs.read(player, run, ChargeCodec.of(stack), false, 0);
        RuneProgram.Reading reading = RuneProgram.read(circuit, run.state(), closed);
        if (reading.element().isEmpty() || !reading.hasForm()) {
            return Optional.empty();
        }
        ForgedWeapon now = withRunes(weapon, reading.element().get(), reading.temper(), reading.program());
        int[] presses = RuneProgram.topLevelSteps(reading.program());
        Map<Integer, List<RuneProgram.Output>> outputs = new HashMap<>();
        for (RuneProgram.Output output : reading.outputs()) {
            int press = output.step() < presses.length ? presses[output.step()] : -1;
            if (press >= 0) {
                outputs.computeIfAbsent(press, key -> new ArrayList<>()).add(output);
            }
        }
        return Optional.of(new Firing(now, ForgeChainCompiler.compile(reading.program()), inscription.id(), outputs));
    }

    /**
     * An event rune's strike came due: the rune passes charge for a moment, on the plate in the main hand,
     * if that is still the plate the strike came from.
     */
    public static void pulse(ServerPlayer player, UUID plate, int part) {
        if (plate == null) {
            return;
        }
        InscriptionHolder holder = InscriptionRuntimes.begin(player);
        Working working = holder == null ? null : holder.running.get(Place.MAIN);
        if (working != null && plate.equals(working.id)) {
            working.run.kick(part);
        }
    }

    /** The run of the plate in the main hand, as the holder's runtime has it, or a fresh one. */
    private static Run running(ServerPlayer player, ItemStack stack, Circuit circuit) {
        InscriptionHolder holder = InscriptionRuntimes.of(player);
        Working working = holder == null ? null : holder.running.get(Place.MAIN);
        if (working != null && working.still(stack) && working.run.circuit() == circuit) {
            return working.run;
        }
        return new Run(circuit);
    }

    private static ForgedWeapon withRunes(ForgedWeapon weapon, String element, Optional<String> temper, List<String> program) {
        List<ResourceLocation> forms = new ArrayList<>();
        LinkedHashSet<ResourceLocation> modifiers = new LinkedHashSet<>();
        for (String id : program) {
            RuneIndex.Kind kind = RuneIndex.kind(id);
            if (kind == RuneIndex.Kind.FORM) {
                forms.add(ForgeIds.id(id));
            } else if (kind == RuneIndex.Kind.MODIFIER) {
                modifiers.add(ForgeIds.id(id));
            }
        }
        return new ForgedWeapon(ForgeIds.id(element), weapon.grade(), temper.map(ForgeIds::id), forms,
                List.copyOf(modifiers), program.stream().map(ForgeIds::id).toList(), weapon.quality(),
                weapon.forgedAtGameTime());
    }

    /** A weapon forged before programs: its forms, each carrying every modifier, as a draw order. */
    private static List<ResourceLocation> legacyProgram(ForgedWeapon weapon) {
        List<ResourceLocation> program = new ArrayList<>();
        for (ResourceLocation form : weapon.forms()) {
            program.addAll(weapon.modifiers());
            program.add(form);
        }
        return program;
    }

    private static List<String> paths(List<ResourceLocation> ids) {
        List<String> out = new ArrayList<>(ids.size());
        for (ResourceLocation id : ids) {
            out.add(id.getPath());
        }
        return out;
    }
}
