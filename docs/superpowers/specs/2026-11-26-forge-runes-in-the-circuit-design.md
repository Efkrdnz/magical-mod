# Forge runes in the circuit

Date: 2026-11-26. Status: all three phases built (see "As built" at the end). Builds on the Runeforge (`forge/`, the drawn rune chain) and
the Inscription Table (`2026-11-25-inscription-table-design.md`). The inscription system is **Arcane
Engineering by Gorilla of Destiny** (`@gorillaofdestiny_dnd`), used with permission and credited
everywhere; nothing of the book is copied.

## What it is

Two stations, one weapon. **The forge decides what the weapon does; the table decides when.**

You draw runes at the Runeforge exactly as before and pay for them there. A successful forge then
**inscribes the weapon by itself**: every rune you drew is laid on the weapon's plate as a part, already
wired so the weapon fires exactly as drawn. At the Inscription Table you rewire those runes: cut a link,
put a condition in it, hang a rune off another form, or remove a rune. The table never adds a rune; only
the forge makes them.

So "Slash with Reach" becomes, on the plate, a Slash rune with a Reach rune linked to it. Put a SNEAK
contact in that link and Reach applies only while you sneak.

## The order of work

1. **A blank weapon goes to the forge.** Blank means it carries neither `ForgedWeapon` nor `Inscription`.
   The forge refuses anything else and says so (`message.magical.forge.must_be_blank`).
2. **The forge charges what it charges today**: rune costs (`ForgeRuneCosts`), mana (`ForgeRules.manaCost`),
   quality, the re-forge cooldown and class XP are unchanged. Wiring changes nothing about the price.
3. **On success the forge writes both components**: the `ForgedWeapon` as now, and an `Inscription` whose
   design is the default layout of the chain (below), engraved by the forger and marked paid.
4. **The table edits the wiring**: any mark the table already offers (contacts, gaps, junctions,
   resistors, casters, batteries) can be cut around the runes, and runes can be moved or removed.
5. **Starting over**: the grindstone strips both components and leaves a blank weapon, giving the verses
   back as it does today. The runes are lost; they were paid for at the forge.

`inscriptionReplacesForge` is retired: the blacksmith's forge button opens the Runeforge again, and the
table is reached by its own block (`magical:inscription_table`) or the class door. `quietsForge` goes: an
inscribed forged weapon fires its forms, through its circuit.

## Runes as parts

A new mark kind, **`RUNE`**, appended after `LETTER` (saves keep the name). Its value is an index into
**`RuneIndex`**, an append-only list of the forge's glyph ids (grades, elements, forms, tempers,
modifiers, operators: 47 today), so the rune is named by the plate itself and a removed rune cannot
shift any other's meaning. The share text writes it `r:slash`. A rune is one cell with a facing and an
in and out port, like a contact.

| Category | On the plate |
|---|---|
| **Grade** (crude … mythic) | **The hilt**: the source of the rune line. Exactly one, and it cannot be removed. |
| **Form** (slash, thrust, wave …) | Pass-through. Fed, it passes charge on and is a step the weapon can swing. |
| **Modifier** (reach, pierce, echo …) | Pass-through. Fed, it applies to its form. Copies stack up to `ForgeModifierKind.maxStacks`. |
| **Element**, **Temper** | Pass-through, applied like a modifier. |
| **Operator** (fork, trigger, fuse, wake) | Pass-through on the line between two forms, read as the forge reads it. |

As with every cantrip in Arcane Engineering, a line is live only when it runs on to an **End**; the
default layout closes every branch with one.

## The binding rule

One rule decides what belongs to what, and it reads the circuit's live state:

> **A rune is active while it is fed, and it belongs to the nearest form behind it on the live path.**

Following the charge out from the hilt:

- A modifier, temper or element after a form belongs to that form.
- An element or temper with no form behind it applies to every form after it (the weapon-wide element,
  as drawn).
- A form after a form is the next step of the combo.
- A form after a fork joins the press of the form before the fork.
- A form after a trigger, fuse or wake is the payload of the form before it, on impact, timer or expiry.
- A rune that is not fed does nothing. A fed rune with no form to belong to is flagged by the review
  (`rune.unbound`).

Because the rule reads the live state, everything the table already has becomes a condition with no new
machinery:

- A **contact** (SNEAK, AIRBORNE, LOW, HELD, NIGHT, ENEMY, BURNING, WET) gates a branch; its
  normally-closed flag inverts it.
- Contacts in **series** are AND, parallel branches through a **junction** are OR.
- A **gap** opens a branch from another cantrip net.
- **SWITCH** and **PIN**, worked with the N key, make a mode toggle.
- A **resistor** delays a branch.

## The default layout

The pure `RuneLayout.lay(plate, chain)` turns a drawn chain into a design:

- **The spine**: the hilt at the grip end, then the weapon-wide elements and tempers, then the forms in
  combo order, with operators in place between them, along the plate's middle row, ending in an End.
- **The stubs**: each form's modifiers on a short branch off a junction just after the form, up or down
  the plate, each stub closed by an End. A stub, not the spine, is what a condition goes into, so gating
  a modifier never cuts the forms after it.

Where the spine will not fit in a straight run (a shaft, a boss) it snakes. **The backbone test**: for
every legal chain on every weapon plate, the layout fits, and the program read off it with every
contact open equals `ForgeChainCompiler.compile(chain)`. A freshly forged weapon therefore fires exactly
as it did before this change.

### Examples

Drawn `mythic, fire, reach, reach, slash` (modifiers come before their form in the forge's draw order):

```
hilt ─ fire ─ slash ─┬─ end
                     ├─ reach ─ end
                     └─ reach ─ end
```

- **Reach only while sneaking**: put a SNEAK contact into one stub, `slash ┬ [sneak] ─ reach ─ end`.
- **One Reach always, the second while sneaking**: SNEAK on the second stub only.
- **Burn only at night**: move `fire` off the spine onto a stub behind a NIGHT contact. It now belongs
  to `slash` and is fed only at night.
- **A sneak thrust**: `slash ─ [sneak] ─ thrust` makes the thrust a second combo step that exists only
  while sneaking.
- **A mode switch**: a SWITCH contact between two forms, flipped with N.

## What a swing reads

At the press, `ForgeComboService` takes the inscription's last `CircuitState` and builds the program
from the plate with the pure `RuneProgram.of(circuit, state)`. That replaces
`ForgeChainCompiler.compile` for an inscribed weapon. `ForgeProgram.stepAt` already clamps, so a combo
whose length changed between presses (a gate opened) lands on a valid step. With no live form, the
press is a plain vanilla swing.

**Timing**: the state is the engine's last step, at most two ticks old. Conditions you hold (sneaking,
airborne, night, a switch) work cleanly. A momentary contact of the swing itself (SWING, STRIKE) cannot
gate the swing that closes it, only the next one, and the review says so (`rune.swing_gate`).

**Caps**: a program read off the plate obeys the forge's own caps (`ForgeGrade.formSlots`, modifier
slots, `maxStacks`). Anything over is inert and flagged, never stronger than the forge allowed.

## Removing and moving runes

- **Removing**: scraping a rune cell takes it off the design. It is gone for good when the weapon is
  engraved; until then the table's undo brings it back. On engrave the `ForgedWeapon`'s flat lists
  (`forms`, `modifiers`, `program`) are rewritten from the plate, so the tooltip and every reader agree
  with what is cut.
- **Refused**: removing the hilt (`rune.hilt`), the last form (`rune.last_form`) or the last element
  (`rune.last_element`), because a forged weapon needs all three.
- **No refunds**: a removed rune gives nothing back.
- **Moving**: a rune can be moved to another cell. Nothing can be duplicated: the review refuses more
  copies of a rune on the plate than the weapon was forged with (`rune.not_forged`).

## Weapons from before

- **Forged, never inscribed**: fires as it does now. The first time it goes on the table its runes are
  laid by `RuneLayout`, free, as a fresh forge would lay them.
- **Forged and inscribed under the old rule** (verses only, its forms silenced): its runes are laid into
  free cells if they fit. If not, the table asks for it to be scraped first.

## Data, network, text

- `MarkKind.RUNE` appended, its value capped by `RuneIndex`. `DesignText` and `DrawingCodec` learn the
  `r:<id>` token. The network version goes up one.
- No new payloads: the forge's existing result path writes both components, and the table's
  `EngravePayload` already carries the design.
- **Exporting and importing designs**: rune cells travel in the text. On a weapon, they are matched to
  the weapon's own runes by id in reading order. A design rune the weapon lacks is left out and listed
  (`rune.missing`); a weapon rune the design does not place is laid in free cells. Never invented, never
  lost.

## What changes in code

- `MagicalConfig`: retire `inscriptionReplacesForge`.
- `BlacksmithForgeService.open`: opens the Runeforge again, refuses a non-blank weapon, and on success
  writes the `Inscription` from `RuneLayout`.
- `ForgeComboService`, `client/ForgeComboInput`: drop `quietsForge`; an inscribed forged weapon fires
  `RuneProgram.of`.
- `inscription/core` (pure): `MarkKind.RUNE`, `RuneIndex`, `RuneLayout`, `RuneProgram`, the review
  phrases.
- `InscriptionService.cut`: rewrites the `ForgedWeapon` from the plate and refuses a rune the weapon
  does not have.
- `InscriptionEvents` grindstone: strips the `ForgedWeapon` as well.
- Table screen: draws rune cells with the forge's own glyph art, adds rune moving to the hand tool, and
  has the Reading pane name what is bound ("Slash: Reach ×2, one while sneaking").
- Lang lines for every new phrase (`InscriptionWordsTest`).

## Tests

- `RuneLayoutTest`: the backbone equivalence above, for every legal chain on every weapon plate.
- `RuneProgramTest`: the binding rule on exact values (stubs, series, parallel, inverted contacts, forks,
  payloads, caps).
- `ReviewTest` additions: every new phrase.
- Game tests: the forge auto-inscribes; the forge refuses an inscribed weapon; a SNEAK gate changes the
  strike; removing a rune rewrites the `ForgedWeapon`; the grindstone leaves a blank weapon.

## Phases

1. **Forge first, runes on the plate.** The blank rule, auto-inscription, `RUNE` parts, the binding rule
   for everything (forms, modifiers, elements, tempers, operators), moving and removing, old weapons,
   the grindstone.
2. **Runes into the rest of the circuit.** A trigger, fuse or wake whose far side is a caster rather than
   a form: Slash lands and a verse fires.
3. **Sharing.** Rune-aware export, import and examples.

## Decided

1. **The grindstone** strips the runes as well as the circuit: the weapon goes back blank.
2. **The last element** cannot be removed (`rune.last_element`).
3. **No Size rune**: the forge's Reach modifier is the one meant, and the examples use it.

## As built (phase 1)

What changed from the design above while it was built:

- **One line, no stubs.** The default layout is a single spine: hilt, element, temper, then each form
  followed by its own modifiers, operators in place, and an End. Gating a modifier with a contact cuts
  what comes after it on the line; to gate one alone, move it onto a branch (a tee of conduit off the form).
  The binding rule reads branches exactly as the design says.
- **Which form a modifier belongs to** follows the forge's own grouping (`RuneLayout.owners`): a modifier
  goes to the step it is held for, including a fork left open at the end of a chain, which the round-trip
  test caught.
- **A line needs no End to work.** Charge reaches a rune whether or not the line is closed; the End is laid
  so the plate reads as finished.
- **Re-forging.** The forge takes a blank weapon or a forged one whose plate holds only its runes and plain
  metal (conduit, Ends). The Divine grade must re-forge a forged weapon, so "must be blank" means "nothing
  the table added": circuitry cut round the runes comes off first, and the grindstone blanks it entirely.
- **Elements and tempers are weapon-wide.** Gating one turns it on or off for the whole weapon (no element
  reached means a plain swing). Per-form elements need the strike to carry an element per step, and wait.
  (Elements are per-form now: see "As built (per-form elements)".)
- **No new payloads.** The network version went to 40 for the new mark kind.

## As built (phase 2)

- **Event runes.** A trigger, fuse or wake with no form reachable after it is an event rune: it passes
  charge only for a moment (`Engine.PULSE_STEPS`), when the strike of the form behind it lands (trigger),
  8 ticks after it is thrown (fuse), or when it ends (wake). Between two forms the same rune is still the
  forge's operator. A slot may route through an event rune only while it is pulsing, so "on a hit, a slot
  of II leaves the battery for a caster" works as well as a cantrip caster firing.
- **Which strike.** Only a top-level press strikes its event runes; a form fired as another's payload does
  not (yet). A fork's lead strike strikes them, once.
- **The fuse** burns on the server (`RuneFuses`), since most strikes are gone before 8 ticks. Stacked fuses
  do not shorten it, unlike the forge's own payload fuse.
- **Looks** (asked for with this phase): forge runes are drawn as burning neon in a colour per kind that
  drifts and shimmers along the line, with an aura and circling motes, on the table and on the item.

## As built (phase 3)

- **Fitting** (`RuneFit`, pure): a design laid on a forged weapon keeps each of its runes while the weapon
  has one of that rune left, leaves the rest out, and lays the weapon's own unplaced runes aside unwired -
  in the cell its plate held them in if that is free, else in the plate's last free cells. Only a full plate
  loses one, and the table says so in red. An item that was never forged takes no runes.
- **One door**: every way a design reaches the table (paste, import, the Designs list, a preset) goes through
  `TableBench.receive`, which fits and reports. Designs with runes are offered under Fits this only to a
  forged weapon.
- **Examples**: five rune examples (`forge-runes` tag, their own group). Given as their own item, the weapon
  is forged from the plate; cut into a forged weapon, they are fitted to it.
- **A fix found on the way**: the review's liveness reading did not know runes, so a caster behind a rune
  line was said to get no charge. It does now.

## As built (per-form elements)

Phase 1 left elements weapon-wide; this lifts that.

- **At the Runeforge.** Cores drawn side by side fuse (Mythic and up), as before. The first core drawn is the
  blade's: every form burns with it unless it has its own. Every later core is a form's own, and it is read
  exactly as a modifier is: it goes to the next form drawn after it, or, drawn after the last form, to the
  first. So `high fire slash frost spin` is a fire slash and a frost spin. A forked press is one press and
  burns with one core; a second core landing on one press is refused (`ELEMENT_FORM_TAKEN`), because it
  would be paid for and never burn.
- **Slots and price.** A grade holds 1, 1, 2, 3, 4 or 5 cores from Crude to Divine (a fused pair spends two),
  and a form's own core costs 4 mana points and 5 stability. Every core, the forms' own included, must pass
  the fusion gate.
- **On the plate.** The binding rule now covers elements as it covers modifiers: an element after a form is
  that form's, an element with no form behind it is the blade's. The forge lays a form's core after its
  form, so gating that core (a contact before it) switches the form between its own core and the blade's,
  or, when the blade's own core is cut off the line too, makes the first form's own core the blade's.
- **The strike** burns with its press's own core; a payload with its own, else the blade's.
- **Old weapons** keep their one element: they have no form cores to read.

## As built (stacked fuses)

- Fuse runes joined end to end after a form, with only conduit between them, are one fuse stacked: each
  burns `RuneProgram.Event.fuseTicks(n)` after the strike is thrown, 8, 4, 2 or 1 ticks for one to four, as
  the forge's own stacked fuse does, and every fuse of the run strikes at the same moment so the charge
  passes the whole run together. Any other part between two fuses (a contact, a resistor, a trigger rune)
  keeps them two fuses of 8 ticks each.

