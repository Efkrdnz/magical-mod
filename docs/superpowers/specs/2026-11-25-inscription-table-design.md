# The Inscription Table

Date: 2026-11-25. Approved in outline by the user; this is the detailed spec.

System: **Arcane Engineering by Gorilla of Destiny** (`@gorillaofdestiny_dnd`), used with their permission
on the condition that they are credited. What the four videos teach is in
`docs/inscription/arcane-engineering-notes.md`; a first picture is `docs/inscription/first-look.png`.

## 1. What it is

You cut a circuit into an item. Spell charge really runs through it, and it casts. It is not a recipe and not a
language: the item does what the lines do, including things nobody planned.

Goals

- The whole sheet: conduits, ends, capacitors, batteries, resistors, inductors, cantrip sources and exhausts,
  preferred junctions, links, casters, gap casters, level indicators, lettering, and gates built out of them.
- The same engine in the table's test run, in a sword, in a thrown shell and in a placed slab.
- The blacksmith's door opens it, so it is testable with no block. No forge code is removed.

Not in this spec: class bonuses for Engraver and the rest of the Blacksmith tree; circuits that join several
blocks; engraving on mobs; held skills (a key held down) inside a caster.

## 2. Credit and what may be copied

- The line **"Arcane Engineering by Gorilla of Destiny"** is on the table's screen at all times, in the tooltip of
  an inscribed item under Shift, in `neoforge.mods.toml` (`credits=`), in `README.md` and in `docs/inscription/`.
  A test (`InscriptionCreditTest`) fails if the lang line, the toml credit or the README line is gone.
- Used: the symbols, the rules and the Dwarf-ish letters, as shown in the videos. Nothing of the book's text, its
  characters, its named devices or its pictures. Our presets are our own devices with our own names.
- Draconic: the *structure* (a ring cut into even segments, a double line at the start) is theirs; the 26 symbols are
  ours, since theirs are not finished. If they publish theirs, ours are one table to replace.

## 3. Words used here

- **Plate**: the grid on an item. **Cell**: one square. **Mark**: what is cut in a cell.
- **Net**: every conduit, letter and link that touches, one piece of metal as far as charge is concerned.
- **Cantrip**: level 0 charge, a steady current. **Slot**: one charge of level I to V, a single packet.
- **Step**: 2 ticks. The engine runs ten steps a second.
- **Holder**: whoever holds or wears the item. **Engraver**: whoever cut it.

## 4. Levels and slots

| Level | Numeral | Skill it can cast | Pour price, and the mana of verses one slot pays for |
|---|---|---|---|
| 0 | none | none | 8, never poured: it comes out of the air |
| 1 | I | Tier 1 | 24 |
| 2 | II | Tier 2 | 50 |
| 3 | III | Tier 3 | 90 |
| 4 | IV | Tier 4 | 160 |
| 5 | V | Tier 5 | 260 |

`SlotLevels` holds the table. Tier is the shown tier (code tier + 1).

What an item can carry is its material, read by the forge's own `ForgeMaterials.detect` for weapons and tools, so the two systems never
disagree, and by its repair item for armour and shields:

| Material | Highest slot | Slots in all | Casters |
|---|---|---|---|
| Wood, leather, unknown | I | 3 | 1 |
| Stone | I | 4 | 1 |
| Iron, chain | II | 6 | 2 |
| Gold | III | 6 | 3 |
| Diamond | IV | 8 | 3 |
| Netherite, catalogue weapons | V | 10 | 4 |

The three blanks have their own row: shell III / 3 / 2, slab IV / 6 / 3, charm III / 6 / 2.

**Pouring.** Slots are filled with mana at the table (a click on the slot) or in the hand (sneak and hold the
Inscription key): 2 mana a tick into the first slot that is not full, through `MagicSinService.spendManaForSkill`, with a pour
sound and a fill that can be seen. A slot half filled is kept. Slots never fill by themselves.

## 5. Marks

Every mark fits one cell, except a battery (its length is its slots, 2 to 6 cells). A mark has a **facing** (which
way charge goes through it), and most have a **value**.

| Mark | Ports | Value | What it does |
|---|---|---|---|
| Conduit | up to 4 | none | Joins to each neighbour that has a port facing it. Drawing a line sets this; nothing else to choose |
| Letter | left, right | A-Z, 0-9, `-` | A conduit that looks like a letter. Letters side by side share a bar |
| Link | one | a pair number 1-9 | The same net as the other end of its pair. How lines cross |
| End | one | none | Every End on an item is joined inside it: a circuit is closed when it comes to one. Their nets stay apart, or everything closed would be one line |
| Capacitor | in, out | level 0-V | Holds one slot. Level 0: section 6.4 |
| Battery | in, out | level I-V, length 2-6 | Capacitors of one level and one facing, side by side. Not a mark of its own: dragging a capacitor lays one |
| Resistor | in, out | R 1-9 | A delay of R half seconds |
| Inductor | in, out | N 1-3, L = N squared | Holds on: section 6.4 for cantrips, 7.4 for spells |
| Source | out | none | Level 0 charge without end |
| Exhaust | in | none | Lets level 0 charge out. Anything higher bursts |
| Junction | in, preferred, other | which side is preferred | The preferred way first; the other only when it is full |
| Gap | in, out, control | which side the control is on | Carries charge over while the control has a cantrip |
| Caster | in, out | level 0-V and what it casts | Casts |
| Contact | in, out | a trigger, and normally open or closed | The moving part: section 8 |

Lettering and conduits are the same metal, so a word in the middle of a line carries the line and lights when the
line is live. That is how an item says SAFE and then THROW.

Caps: 64 parts that are not conduit, 64 nets, 160 cells cut. A design past a cap cannot be engraved, and says which.

## 6. How charge runs

The core is pure (`com.efkrdnz.magical.inscription.core`, nothing of Minecraft in it). `Circuit.compile(design)` finds the
nets and parts once; `Engine.step(circuit, state, inputs)` returns a new `CircuitState` and the events of that step.
The same design, state and inputs always give the same answer: there is no random number in it.

### 6.1 Two kinds of charge

- **A cantrip is a current.** A net is live or it is not. Sources make it, parts pass it on.
- **A slot is a packet.** It leaves its battery once, takes a way, and arrives.

### 6.2 Cantrips

A step works out every part's output from the nets of the step before, all at once. So a loop is never a paradox: a
NOT fed by itself is a clock. Parts read their *in* port and drive their *out* port, and never the reverse. Two outputs
on one net are an OR. A net joined to two inputs feeds both, and a line that must not be fed backwards needs a gap
whose control is always on, which is the buffer of the notes.

**Drains.** A net drains when something on it takes charge away: an exhaust; a caster of level 0 that is ready; a
level 0 capacitor with room; or a closed contact, resistor, inductor, open gap or junction whose own output drains. A
loop with no end does not drain.

**Junction.** Its preferred way is live whenever its in is. Its other way is live only when the preferred way has been
live and not draining for 2 steps (ten cantrips, five a step: it has filled). The moment the preferred way drains
again, the other way goes dead.

**Gap.** Out is live when in is live and the control net is live.

### 6.3 Gates

No gate is a mark. These four are presets of marks, and tests hold their truth tables:

- AND: B through a gap, A on its control.
- OR: two lines meet.
- NOT: source, junction; preferred way through a gap controlled by A into an exhaust; other way out.
- XOR: A's junction prefers a gap controlled by B into an exhaust, B's the same with A, the other ways meet. B's line
  crosses A's by a link.

### 6.4 Parts with a memory

- **Resistor**, cantrip: out is live once in has been live for 5R steps without a break. Off at once.
- **Inductor**, cantrip: out is live while in is, and for 5L steps after.
- **Capacitor, level 0**: fills while in is live (10 steps). Full, it passes. When in goes dead it stays live until it
  has emptied (10 steps). It drains only while it has room.

### 6.5 Slots

A slot moves only when there is somewhere for it to go. Each step, for every battery and capacitor of level I or more
with a full slot, in reading order (rows, then columns), the engine looks for a **way**:

1. Its in must be joined to an End. Otherwise nothing leaves.
2. From its out, over nets and closed contacts, open gaps, resistors and inductors, to a caster that is ready, or an
   exhaust. At a junction the preferred way is tried first, the other only if the preferred way has none. Through a
   caster that is resting there is no way.
3. The nearest caster in cells is taken; ties go to reading order. A caster with a slot already on its way is not ready.
4. The caster's out must be joined to an End, or the circuit is not closed and nothing leaves.

Then the slot leaves and is **committed**. It travels 4 cells a step, and waits 5R steps in each resistor. Opening a
contact behind it does not call it back. So a delay on the cantrip side can be stopped, and a delay on the slot side
cannot: the two fuses of a grenade, both worth having.

A way to an exhaust is taken only when there is no way to a caster.

A battery rests 5 steps between slots, one longer than a momentary contact stays closed, so one swing is one slot. A
slot goes through nothing but what step 2 names: not through a level 0 capacitor, and not into a control. A cantrip
does not go through a battery, a capacitor of level I or more, or a caster, and a caster of level I or more does not
feel one.

### 6.6 What goes wrong

| What | Happens |
|---|---|
| A slot lower than the caster's level arrives | It fizzles: a puff, the slot is gone |
| A slot higher than the caster's level arrives | **Burst** of the slot's level |
| A slot of level I or more arrives at an exhaust | **Burst** of the slot's level |
| A source on a net with nothing that drains | Nothing. Pooled charge is how a control waits |

**Burst(level)**: `3 + 4 x level` magic damage within `1.5 + 0.5 x level` blocks, the holder too; no block is broken;
every slot in the item is emptied; the cell where it happened is **scorched**. A scorched cell does not conduct, shows
black, and is mended at the table for free. Nobody is ever killed by their own item's burst: the holder keeps one
health.

## 7. Casters

A caster has a level, a spell, a **from** and an **at**.

### 7.1 Verse caster (anything, anywhere)

It holds a line of 1 to 6 verses the engraver has a copy of. Cutting it *uses* those copies, as a staff socket does
(`Library`, `StaffSockets` are the pattern). Scraped off, at the table or a grindstone, they come back as `magical:verse` items to
whoever did it. The line is read by the
existing `Reciter` with the level's mana as its purse (the price column of section 4), a fresh session each time, the
whole line as its breath, and the bodies are spawned by `VerseBodySpawner.spawn` from the caster's place along its aim. The owner of the bodies is the holder,
or the engraver for an item nobody holds.

- A line whose verses cost more than the purse of its level is refused at the table.
- Level 0 pays for 8 mana of verses, and only verses with unlimited uses.
- Rests for the plan's own cooldown, and never under 10 ticks.
- All level 0 casters of one holder, whatever items they are on, share one clock of 5 ticks. Level 0 is endless, so it
  must not stack.

### 7.2 Skill caster (held or worn)

It holds one skill the **engraver** owns, at the engraving. Only a skill that is:

- of a positive tier, not a sub-skill, not an Authority's, not command-only;
- one whose handler is neither `selfManaged`, `holdGated` nor `holdable`;
- of exactly the caster's level.

It is cast by a new `InscriptionCast`, not by `castResolved`: it asks the same refusals (`TowerGuard.allowsMagic`, seals,
`SpaceMagic.refusesCast`, `handler.refuses`), resolves the skill's stats with the holder's own tuning if they own it and
none if not, aims, and calls `handler.cast`. No mana, because the slot was the price; no unlock, because the item knows
it. It gives no class XP, no sin gauge and no Causality invocation. A cast that FAILS gives the slot back.

**One clock.** The holder's clock for that skill (the same one their own key uses) is asked and set. Five swords with one
skill fire it no faster than one.

In a thrown shell or a slab a skill caster fizzles, and the table says so while it is being cut.

### 7.3 From and at

| From | Where |
|---|---|
| Plate | In front of the item: the hand, the chest, the shell, the slab |
| Eyes | The holder's eyes |
| Feet | The holder's feet |

| At | Aimed |
|---|---|
| Look | Where the holder looks |
| Struck | At what the item last struck (20 ticks), else Look |
| Striker | At what last struck the holder (40 ticks), else Look |
| Self | Straight down at the holder, so a static stands where they are |
| Nearest | The nearest hostile in sight within 16, else no cast |
| Up | Straight up |
| Travel | The way a shell is flying, or Up when it lies still. Holder: Look |

Targets go through `SkillTargets`, so allies and figments are spared as everywhere.

### 7.4 Concentration

An inductor on the way a slot took holds the spell: durations are multiplied by `1 + L / 4` (N 1, 2, 3: 1.25, 2,
3.25). A skill's resolved duration, or the life of every verse body that stands. Two inductors on one way: the larger
counts.

### 7.5 A caster passes a pulse on

When it casts, its out net is live for 5 steps, so a second circuit can wait for the first to have fired.

## 8. Contacts: the moving parts

A contact is normally open (closed while its trigger is true) or normally closed (the reverse); R at the table flips it.
**Momentary** ones hold 4 steps.

| Contact | True | Where it exists |
|---|---|---|
| Button | While the key is held; on a shell, while it is gripped; on a slab, 20 ticks after an empty-handed use | any |
| Switch | Toggled by a tap (a slab: by a sneaking use); kept in the item | any |
| Pin | Until pulled by a sneaking tap; put back at the table | held, worn, shell, charm |
| Swing | momentary, on each attack press | hand |
| Strike | momentary, when it hurts something | hand |
| Struck | momentary, when the holder is hurt | hand, worn, charm |
| Held | While in a hand or worn | hand, worn |
| Sneak | While sneaking | hand, worn, charm |
| Airborne | While off the ground | hand, worn, charm |
| Falling | While more than 3 blocks have been fallen | worn, charm |
| Low | Below 30% health | hand, worn, charm |
| Burning | While on fire, or a fire within 3 blocks of a slab | any |
| Wet | In water or rain | any |
| Night | 13000 to 23000 in a world with a day | any |
| Enemy | A hostile within 8 in sight | any |
| Thrown | momentary, as it leaves the hand | shell |
| Landed | While it lies still | shell |
| Stepped | While a body stands on it | slab |

**The Inscription key** (`MagicalKeyMappings.WORK_INSCRIPTION`) works what is inscribed, so a bow
still draws and a shield still blocks: hold for Buttons, tap for Switches, sneak-tap for Pins, sneak-hold to pour. It
goes to the main hand's item if that has such a part, else the off hand, else the charms, else armour from the head
down. A tap is under 6 ticks.

Swing is sent by the client (`InscriptionActPayload`), once a press and at most once in 4 ticks, the way the forge's
press is. Strike and Struck are read server side off `LivingDamageEvent.Post`.

The key's default is **N** (free in the mod and in vanilla).

## 9. Plates

| Plate | Items | Grid | Runs while |
|---|---|---|---|
| Blade | swords, every long catalogue weapon | 26 x 5 | in a hand |
| Head | axes, maces, picks, shovels, hoes | 15 x 9 | in a hand |
| Shaft | bows, crossbows, tridents, staffs | 24 x 5 | in a hand |
| Boss | shields | 13 x 13, the corners cut off into a ring | in a hand |
| Helm, Boots | | 13 x 7 | worn |
| Chest | | 17 x 11 | worn |
| Legs | | 11 x 13 | worn |
| Shell | Inscribed Shell | 11 x 9 | held (so its pin works), and thrown |
| Slab | Inscribed Slab | 15 x 15 | placed |
| Charm | Inscribed Charm | 9 x 9 | anywhere in the hotbar or a hand |

`PlateKind.of(stack)` decides by tag and archetype. One item at a time: a stack must be split first. A forged weapon can be inscribed too and keeps its forging
(section 13). The inscription survives an anvil, a smithing table and Mending. A grindstone takes it off
(`GrindstoneEvent`).

**The three blanks** (phase 3):

- **Shell**: hold use to grip it, let go to throw it (`ThrownShellEntity`, a thrown item that bounces twice and lies
  still; its owner picks it up again by walking over it). **Gripping is its Button**, so a grenade is made the way the
  videos make one: pull the pin with the key, keep the grip, and the fuse starts as it leaves the hand. Pulled without
  a grip the fuse runs at once, and taking hold of it stops it, because that delay is on the cantrip side. Thrown with
  its pin in it does nothing. Its circuit runs the whole time, in the hand, in the air and on the ground, with one state. It is
  gone when a caster in it fires with no slot left, and otherwise it can be picked up and filled again. It lasts 1200
  ticks on the ground, and is an item again after that.
- **Slab**: a thin placed block with a block entity (`InscribedSlabBlock`, waterloggable, on any face), casting as its placer. It
  runs only while its placer is online and its chunk ticks. Breaking it drops it as it was. `TowerGuard` refuses it
  on the tower like any block.
- **Charm**: no use of its own but the key.

## 10. Running it

`InscriptionService` (server) keeps one `InscriptionRuntime` for each running item, keyed by holder and place
(a hand, an armour slot, a hotbar slot, an entity, a block), and by the inscription's id. Every 2 ticks: read inputs
for its contacts, `Engine.step`, act on the events. Moving an item to another place starts its current fresh and keeps its slots,
switches and pins. A runtime ends when its item leaves, at logout, death and a change of dimension.

Limits: 8 running items a player, 24 slabs and shells a level for each owner, 4 casts a player a step. A circuit in
which no net and no contact changed is not stepped (`CircuitState` says when it is still), so a worn suit at rest costs
its inputs and nothing else. A test holds one step of a full plate (64 parts, 64 nets) under 0.1 ms.

**Data.** Two components:

- `magical:inscription` (`Inscription`): id, plate, marks, the casters' spells, name, engraver. Changes only at the table.
- `magical:inscription_charge` (`InscriptionCharge`): mana in each slot, switches, pins, scorched cells. Changes in use.

Both are persistent and network-synchronised, and every codec repairs rather than trusts: an unknown mark is dropped, a value is
clamped, a design past its caps loads as nothing at all, with a log line.

A changed component would make the hand bob as if the item had been swapped. A client mixin on
`ClientHooks.shouldCauseReequipAnimation` answers false when both stacks are the same item with the same inscription id.

## 11. The light

Blue, from the first (`0x60AAFF`), and a dye used on the item at the table changes it: it is the holder's magic.

**What clients are told.** The server sends `InscriptionLivePayload` (holder or entity or block, place, live nets as a long, then events:
a slot left *here* by *this* way, a caster fired, a burst) to everyone tracking, only on a change. The circuit is compiled on the client
from the component, so nets have the same numbers on both sides. A slot's bright bead is moved by the client along
its way at the engine's speed.

**On the item.** `InscriptionLayer` adds one layer to an item's render state (a client mixin at the tail of
`ItemModelResolver.updateForTopItem`, `newLayer().setupSpecialModel`, under the first layer's own transforms): dark grooves in
`RenderType.entityCutoutNoCull`, live ones full bright in `RenderType.eyes`. So it is there in the hand, the inventory,
an item frame, on the ground and on a body. `PlatePlacement` (pure) lays the grid along the long axis of the sprite's opaque
pixels and drops what falls off them. Blanks and shields have written placements. An item with a 3D model gets a written placement
for Duskfall, and none otherwise: it shows its light as motes and in its tooltip.

**On armour.** A layer after the armour layer draws the plate on the chest, helm, legs and boots (phase 3).

**In the world.** A source pulls pale motes in from 2 blocks round it, taking their colour from the block they come
from; an exhaust throws a burst of many colours; a caster throws the spell's Draconic ring (phase 4) and the spell's own
release; a pour runs beads into the slot. All of it is generated particles and the existing `SIGIL` and `MOTE`; **no
new shader**.

**On the HUD.** While something inscribed is in hand, one readout token: a stamp, then its slots (`II 2/3`), then the live
word if a word is live. It goes through `HudState.readoutCells` with its own stamp, and `HudSnapshotBudgetTest` grows by that one.

**Sounds** (`scripts/synth-inscription.py`): cutting, scraping, a slot leaving, a word catching, pouring, a gap closing, a burst,
a fizzle, engraved.

## 12. The screen

`client/screen/inscription/InscriptionTableScreen`, a plain `Screen` (no container), `HudQuiet` and `HudDebug.Captured`.
Every rectangle is in the pure `InscriptionTableLayout`, tested from 320 x 240 to 960 x 540 at every plate: nothing
overlaps, all of it on the screen, every hit test answers to its own rectangle.

Frameless over a scrim, as the mod's other workshops are; the one solid thing is the item's plate, drawn as a slab of
its material in the item's own outline.

| Part | Where | What |
|---|---|---|
| Items | top row | Every item you carry that takes an inscription, as icons. Click one: it is on the table. Hotbar first |
| Palette | left | The hand and the 13 marks with their keys. Two columns of icons without words when the screen is narrow |
| Plate | middle | The grid. Zoom with Ctrl and wheel, drag with middle |
| Try it | over the plate | A button for each contact the design uses, play, pause, step, and speed 0.25 / 0.5 / 1 |
| Selected | right | The mark in hand: its value, a caster's spell, from, at. Becomes a tab beside Reading when narrow |
| Reading | under the plate | What it does, in sentences; then what is wrong, each naming a cell that flashes when hovered |
| Item | right, below | Its name, its light, and how much of what it can carry is used. From phase 2 its slots, where a click pours |
| Foot | bottom | Name, light colour, Undo, Redo, Presets, Copy, Paste, Scrape all, Engrave |
| Credit | bottom right | Arcane Engineering by Gorilla of Destiny |

**Cutting.** Left lays the mark in hand, right scrapes. A drag with the conduit lays a line and joins as it goes; a drag with a battery sets its
length. Wheel turns the value, R the facing, F flips a control, a junction's preferred side or a contact's sense. 1-9, 0, -, = and the two
brackets pick marks. Typing with the letter mark in hand writes to the right. Ctrl+Z and Ctrl+Y over the last 64
edits. Shift-drag selects; selected marks move by dragging, copy with Ctrl+C and paste under the pointer.

**By hand** (phase 4). With the pen on, you draw the symbol on the cell and it is read with the forge's own `GlyphRecognizer`
over a new set of templates (`MarkGlyphs`). What it read shows under the pen before it is laid. Neither way is stronger;
it is there because engraving should feel like engraving.

**Try it.** Runs the real `Engine` on a copy with full slots. Nets light, beads run, words catch, a caster flashes and
names its spell. Nothing is cast. Pressed contacts are held with a click and momentary ones tapped. Step mode moves one
step and writes what changed.

**Reading.** `Reading` (pure) turns a circuit into sentences by tracing back from each caster: what closes it, what delays it, what
holds it, what it casts and where. It is right or it is silent: a circuit it cannot put in words (a clock, a memory)
says "Runs on its own" and leaves it to the test run. **Review** (pure) lists, in order: no way to a caster;
not closed to an End; a slot too high (burst); a slot too low (fizzle); a slot that can reach an exhaust (burst); a control with no cantrip; a
contact this plate cannot have; a skill caster in a shell or slab; a gap fed backwards; a net that goes nowhere; a lone link. All of those are
warnings, and you may engrave anyway: being wrong on purpose is how traps are made. Three things are refused: a cap of
section 5 passed; more slots, casters or level than the material carries; and a spell the engraver does not own.

**Engraving.** A cut takes time: 4 ticks a mark, capped at 80 ticks, while the pointer's chisel runs along the lines throwing sparks and the
grooves go dark behind it; Escape stops it and nothing is kept. Then `EngravePayload` (inventory slot, item id, design)
goes to `InscriptionService.engrave`, which checks everything again: the stack is that item, the plate and material
allow it, the engraver owns every skill and has every verse, the caps. Cutting over an old inscription gives back the
old verses and the mana in its slots as slots, where the new design still has them.

**Cost.** Free in phases 1 to 3, so it can be tested. Phase 4 adds crystals for slots, caster stones and etching dust with recipes,
behind `inscriptionCosts`, which starts off.

## 13. Taking the blacksmith's place

One common config, `inscriptionReplacesForge`, **true** for now. While it is true:

- `BlacksmithForgeService.open` opens the Inscription Table instead. Both buttons (codex Classes tab, class tree) and
  `OpenForgePayload` come through it, so nothing else moves. The buttons read "Inscription Table".
- A weapon with an inscription does not play its forged form: `ForgeComboInput` and `ForgeComboService.onStrike` stand down for it.
- Everything else about forged weapons stays: their damage, the Swordhand, the rack, Ascendants, passives.

With it false the Runeforge is back as it was, and inscribed items keep running.

`/magical inscription open` opens it for anyone. The **Inscription Table block** comes in phase 4 and opens the same screen for anyone who stands at it;
on the day it is the only way in, the config is set false and no code changes.

## 14. Writing it as text

`DesignText` (pure), the way `ScoreText` does it: JSON with `magical_inscription: 1`, `name`, `plate`, `rows` (one
character a cell) and `parts` (cell, value, facing, spell). Copy and Paste use the clipboard. What a plate has no room for and
what nobody can read is dropped and counted. A pasted caster keeps its spell, and the table refuses to cut one the
engraver does not have, so a design can be shown to somebody before they own all of it.

## 15. Presets

Six of ours, each written in the share format and held by a test to do what its name says in the engine:

| Name | Plate | What it does |
|---|---|---|
| Spark Edge | Blade | Source, swing, level 0 caster: needles off a swing |
| Banked Edge | Blade | Battery II, switch, inductor, caster between two lit words |
| Last Door | Chest | Low, source, gap over one capacitor II: balm on yourself, once |
| Ring of Answer | Boss | Struck, gap over a battery I: a bolt at the striker |
| Slow Fruit | Shell | Pin and button, NOR, resistor, gap over a capacitor III, resistor, caster; SAFE and THROW |
| Metronome | Slab | A NOT fed by itself through a resistor: a ring of rime on a beat, while a body stands on it |

## 16. Scripts (phase 4 but for Dwarf-ish)

**Dwarf-ish** (phase 1): each letter is lines between a left and a right bar, at the top (T), middle (M) or bottom (B)
of each. Read off the card; a test holds all 26 different, and each is checked against the card by eye when it is
drawn. A T-B means from the left top to the right bottom.

| | | | | | |
|---|---|---|---|---|---|
| A `M-M B-B` | B `T-B T-M` | C `B-T B-M` | D `T-T B-M` | E `T-T M-M` | F `T-T M-T B-T` |
| G `T-B B-T B-B` | H `T-M M-M B-B` | I `M-M` | J two close `M-M` | K `M-T M-B` | L `T-T T-B` |
| M `T-B B-T T-T B-B` | N `T-B M-T` | O `T-T T-B B-B` | P `M-M M-T` | Q `T-B B-T M-B` | R `T-M M-M M-B` |
| S `T-M M-B` | T `T-T` | U `B-B` | V `T-M M-T` | W `M-M B-B` and one between | X `T-B B-T` |
| Y `T-M B-T` | Z `T-T B-T B-B` | | | | |

Digits and the dash are ours, in the same manner.

**Elv-ish**: strokes up, flat or down from a centre line. Decoration: a second, non-conducting row of lettering along an
edge, drawn off the card.

**Draconic**: the name of a spell as a ring in the air when a caster fires: one segment a letter, a double line at the
start, each symbol in a circle that fits its segment. 26 symbols of ours, each made of arcs and one line, held distinct
by a test. It lives 14 ticks and turns a sixth of the way round.

## 17. Other systems

- **Space laws**: bodies are verses and skills, so `SpaceMagic` already judges them. Nothing new.
- **The tower**: nothing runs on it (`TowerGuard.allowsMagic`), and shells are in `AuraDispel`'s path as any body of the mod.
- **Dream, pocket**: runs; a slab cannot be placed where a block cannot.
- **Counters**: a skill cast by a circuit is a threat like any other, with its tier.
- **Gluttony, Envy**: a circuit's cast is not a cast a player made: Envy learns nothing from it.
- **Death**: items drop with their charge. Runtimes end.
- **Automation**: a slab reads no redstone and gives none.

## 18. Network

Version 30 (29 now; whichever is next when it is built). To server: `EngravePayload`, `InscriptionActPayload` (key down, up, sneak, swing), `PourPayload` (table). To client: `InscriptionLivePayload`, `OpenInscriptionTablePayload`, `EngraveResultPayload`.
A design on the wire is capped at 160 cells, 64 parts and 6 verses a caster before it is read. `InscriptionActPayload` is rate
limited to 1 in 2 ticks a player.

## 19. Files

```
inscription/core/      Design Edit Mark MarkKind Facing PlateKind PlateShape Circuit Net Part Engine CircuitState
                       StepInputs StepEvent Way SlotLevels MaterialRow Review Reading DesignText Presets Dwarfish
inscription/           Inscription InscriptionCharge CasterSpell InscriptionService InscriptionRuntime InscriptionCast
                       InscriptionInputs InscriptionEvents InscriptionBurst InscriptionCommands Draconic
inscription/block, entity/inscription   slab, shell
client/inscription/    ClientInscriptions InscriptionInput InscriptionLayer PlatePlacement InscriptionBeads
client/screen/inscription/   InscriptionTableScreen InscriptionTableLayout InscriptionArt PaletteStrip PlateView
scripts/               inscription-art.py  synth-inscription.py
```

No file over 800 lines; the core none over 400.

## 20. Commands

`/magical inscription open | show | fill | preset <name> | clear | stats`, and `/magical-debug inscription act <contact>` for captures. `preset` inscribes what is in
the hand and fills it; `show` reads it back as sentences.

## 21. Tests

Pure: `EngineTest` (every mark on exact steps), `GateTest` (truth tables, level kept through AND), `ClockTest` (the
period of a NOT fed by itself), `RouteTest` (nearest caster, junction order, closure, commitment), `BurstTest`,
`DesignTest` (caps, edits, undo), `ReviewTest`, `ReadingTest`, `DesignTextTest` (round trip, forged text), `PresetsTest`,
`InscriptionTableLayoutTest`, `PlatePlacementTest`, `DwarfishTest`, `SlotLevelsTest`, `InscriptionCreditTest`,
`EngineBudgetTest`.

Game tests, one batch each (`inscription_*`): a swing fires a needle; a level II slot fires a Tier 2 skill, takes no
mana and sets the holder's clock; a skill the holder does not own still fires; a burst empties the item, leaves one
health and breaks no block; a slab fires when stepped on and not when its placer is away; a thrown shell keeps its
delay across the throw; scraping gives verses back; engraving refuses a skill not owned and a verse not free; the forge
opens the table while the config is on and the forge when it is off; an inscribed weapon plays no forged form; nothing
runs on the tower.

## 22. Phases

Each ends with its tests green, a review by an agent that did not write it, and captures looked at.

1. **The circuit and the table.** Core, Dwarf-ish, text, presets, the screen with Try it, Reading and Review; the switch
   in front of the forge. You can design and test anything; engraving writes the component; items do not run yet.
2. **Weapons that run.** Runtime, the contacts a hand can work, verse casters, pouring, the key, bursts, the light on the
   item, the HUD token, sounds.
3. **Everything else that carries a plate.** Skill casters and concentration, armour, shields, the shell, slab and charm.
4. **The craft.** Drawing by hand, Draconic and Elv-ish, crystals and recipes, the Inscription Table block.

### Phase 1 as it was built (2026-11-25)

- Saved as share text in the component, so it can be read with `/data get`; a compact `DrawingCodec` on the wire.
- A draft can be drawn on a practice plate of any kind, with no item; nothing can be cut into one. Drawings are kept while
  the player is on the server.
- `drains` is worked out once a step as a fixed point over nets, and a way for a slot is searched nearest first. Both were
  exponential or order-dependent as first written. A clock made of a NOT and a resistor R beats once in 5R + 4 steps.
- The `inscription_charge` component, pouring, the key, scorched cells and the grindstone are phase 2: nothing runs yet.
- `InscriptionTableScreen` became ten files; `PlateStroke`, `TableRun`, `Chisel` and the layout are pure and tested.
- Dwarf-ish was drawn next to the card. B and C are the two letters the card is too cramped to be sure of.

### Phase 2 as it was built (2026-11-26)

Pictures: `docs/inscription/table-phase2.png`.

- A slot is spent when it arrives at its caster, not when it leaves its capacitor. A weapon put away in between keeps it.
- One switch state and one pin state an item, not one a contact.
- A skill caster is mute until phase 3, and so is a NEAREST caster with no enemy in sight: no slot leaves for it. Everything
  that rests in a capacitor for such a caster simply waits.
- Pouring at the table is a row of the Selected pane rather than a button of its own.
- The light is drawn on `beaconBeam` and not on `RenderType.eyes`: it has to write depth, or the grooves drawn after it
  come out on top.
- Flat pictures only. Duskfall, the shield and a held trident wear no light until phase 3, although a shield held in a hand
  already runs.
- A grindstone scrapes one inscribed item and leaves its enchantments to the next grind. Two items with anything inscribed
  among them is refused.
- No cap of 4 casts a step: a slot that arrives has been paid for, so it is always cast. An item has at most 4 casters and
  only two are held, and cantrips share a clock. Phase 3, which adds worn items, has to hold it at departure.
- Two more presets, because none of the first six had a head or a shaft: Feller's Echo and Seeking Staff.
- A burst hides its cloud from the one who holds the item, whose whole view it was.

### Phase 3 as it was built (2026-11-26)

Pictures: `docs/inscription/table-phase3.png`.

- What runs is a `Working` at a `Site`: `HeldSite` (a hand, an armour slot, a hotbar slot) or `LooseSite` (a shell, a slab).
  Everything that asked about a holder asks the site.
- A loose thing runs only while its owner is online, alive, in the same level and may do magic, and while the thing itself
  is off the tower. A shell is a plain entity and not a projectile, so no law and no Guard takes it for a spell; the verses
  it casts are judged as any are.
- A shell is spent when a caster of level I or more fires and no slot is left in it, in the hand too. One of cantrips only
  is never spent. Its fuse goes on across the throw; picked up again it is an item and its current begins afresh.
- A skill handler takes its aim off whoever casts, so the holder is turned to the aim on the server for as long as the
  handler runs and turned back. A skill has no From: it is always the holder's. The table does not offer one.
- A skill that is refused or FAILS gives its slot back and its caster rests 30 ticks. In a shell or a slab it fizzles and
  the slot is lost, as the table warns while it is being cut.
- Concentration is a multiplier stamped on the bodies of a plan (`ShotState.held`, at most 8) or on a skill's duration.
- The 24 shells and the 24 slabs are counted apart, and slabs only where they are loaded. A slab needs nothing to hold it
  up, is drawn with its top to the north on a floor, and always drops what it is.
- A charm runs anywhere in the hotbar or in the off hand. The HUD token is still for what is in a hand.
- The light: written placements for the shield, the trident's pole and Duskfall (`WrittenPlate`), one layer on every
  humanoid renderer for what is worn (`WornPlates`), a block entity renderer for the slab, and the picture of the item for
  the blanks.
- Three more presets: Cold Step (boots), Stepping Stone (a charm) and Kept Glint (a skill in a shaft).

### Phase 4 as it was built (2026-11-26)

Pictures: `docs/inscription/table-phase4.png`.

- The block opens the table for whoever stands within 8 blocks of it; the server keeps where it was opened and refuses an
  engraving or a pour once they walk away, change dimension or the block is gone. The door and the command still open
  it anywhere.
- Costs are a bill from the design alone (`Cost`): dust per six cells changed, a stone per caster, a crystal per charged
  capacitor. An engraving remembers whether it was paid for; only a paid one gives its stones and crystals back, dust
  never comes back, and creative never pays. Off by default.
- The shell and the slab stack to one, so their recipes make one each.
- The pen reads after the pen has been up 16 ticks, from templates built off every mark's own palette icon, so a new mark
  needs no new drawing. A shape that stands for several marks (a source turned is an exhaust) offers them in turn on the
  wheel. Straight strokes that read poorly are conduit and are laid as a drag lays it.
- Elv-ish is the edge line: one line of up to 32 letters on the top or bottom edge, in empty cells only, written into the
  share text, carried on the wire and inlaid in gilt on the item. It conducts nothing.
- Draconic is the ring a cast leaves: the spell's last name, up to 12 letters, 0.38 blocks across for a cantrip and
  0.5 to 0.82 for slots I to V, 0.6 ahead of where it leaves.
- Not captured: the pen mid-stroke, because a capture can click but not drag. `PlatePenTest` holds it.

## 23. Decisions taken that could be changed

- Free engraving by default; `inscriptionCosts` turns the bill on.
- Slots are poured by hand and never refill alone, so a slot is always mana somebody spent.
- Level 0 is endless, weak and slow: an 8-mana cast in 10 ticks a caster, and one in 5 ticks a holder.
- Apex skills are allowed where their handler allows it, in a netherite or catalogue weapon, at 260 mana a slot, under
  the same clock and the same `ApexService.admit` as their own key.
- Anyone can use what somebody else engraved. Trading items is the point of being an engraver.
