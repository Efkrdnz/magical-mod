# Inscription designs: a folder, export and import, and a catalogue of examples

Date: 2026-11-26. Approved by the user in conversation ("Files, folder and items"; "write the spec and build it").
Builds on `2026-11-25-inscription-table-design.md` (all four phases built). The system is **Arcane Engineering by
Gorilla of Destiny** (`@gorillaofdestiny_dnd`), credited as everywhere else; every design here is ours.

## 1. What it is

- Designs live as files. Each is the table's share text (`DesignText`) with two optional fields, `about` and
  `tags`, in `<game folder>/inscriptions/`. They survive restarts and can be passed around as files.
- The table's Presets list becomes **Designs**, with three pages: what fits the item on the table, the shipped
  examples, and the player's own folder. It can save the current design to the folder and open the folder.
- About fifty **examples** ship as data, armour included. Each says in one line what it does and carries tags.
  A **Start here** group of small designs teaches one idea each; with the table's Reading pane and Try It, they
  are the tutorial.
- Examples reach players three ways: the Designs list, `/magical inscription example <name>` (operators), and
  a creative tab of items with the examples already cut into them.

Not here: interactive step-by-step lessons; sharing files through the server; designs that span several items.

## 2. The file

```json
{
  "magical_inscription": 1,
  "name": "Night Lamp",
  "about": "A light over your head from dusk to dawn",
  "tags": ["helmet", "utility"],
  "check": "run:20 cast:0 close:night run:60 cast>=1",
  "plate": "helm", "rows": [...], "parts": [...]
}
```

- `about`: one line, at most 96 characters, cleaned to one line. `tags`: at most 8, each at most 24 characters,
  lower case letters, digits and `-`.
- `check` is only read by the tests (section 7). The reader ignores it, as it ignores anything it does not know.
- Pure core `inscription/core/DesignFile`: `read(text)` gives an `Entry(key, drawing, about, tags)` and how much
  was dropped, or a `DesignText.Problem`; `write(entry)` is the share text with `about` and `tags` added.
  `fileName(name)` makes a safe file name: lower case, `a-z 0-9 _ -` only, at most 48 characters, `design` when
  nothing is left.

## 3. The folder

- `<game folder>/inscriptions/`, made when first needed. Only `*.json` directly inside it is read; no subfolders,
  no links followed out of it. A file over 64 KB is skipped. At most 256 files are listed, by name.
- Read again each time the Designs list opens, so a file dropped in while the game runs appears.
- A file that cannot be read is listed as one muted line with its file name and why (`paste.*` problem words).
- Saving uses the design's name for the file. If that file exists, the entry asks again ("Overwrite X? Click
  again") and only a second click within a few seconds replaces it. Writes go to a temporary file first and are
  moved into place, so a crash never leaves half a design.
- `inscription/files/DesignFolder` (plain `java.nio`, no Minecraft) does the listing, reading and saving, so a unit
  test can drive it in a temporary folder.

## 4. The table

- The foot's Presets button reads **Designs** and opens a list with three pages:
  - **Fits** this item: examples and own designs whose plate is the plate on the table.
  - **Examples**: every shipped example, grouped by plate, Start here first.
  - **Mine**: the folder. Its first two rows are actions: *Save this design to the folder* and *Open the folder*.
- A design row is its name and plate, then its `about` in a muted line. Clicking lays it on the table as Paste
  does: onto this plate when it is one, otherwise onto a practice plate.
- Opening the folder uses the platform's file browser (`Util.getPlatform().openPath`).

## 5. Straight from an item, and commands

- Export works on whatever is on the table, so a sword's design is saved by putting the sword on the table and
  saving.
- Client commands, which work on any server:
  - `/inscription export [name]` saves the design cut into the item in the main hand.
  - `/inscription import <file>` (suggesting the folder's files) lays the design out on the table the next time
    one is opened. It is never cut for free: engraving takes verses, costs when they are on, and fits the material
    as always.
- `/magical inscription example <name>` (permission 2) cuts that example into the held item when its plate fits,
  or gives the example's default item with it cut in. Such an inscription is not paid for and takes no verses,
  like the existing `preset` command.

## 6. The catalogue

- Shipped as data: `data/magical/inscription_designs/<key>.json`. A reload listener reads them on the server
  (`InscriptionExamples`); data packs can add or replace them. Every player gets the list on joining and after
  `/reload` (`InscriptionExamplesPayload`, at most 512 designs of at most `DesignText.MAX_CHARS` each).
- Each has a **default item** by plate, used by the command and the creative tab: blade a netherite sword, head a
  netherite axe, shaft a trident, boss a shield, helm/chest/legs/boots netherite armour, and the three blanks.
  Every example must fit its default item's material, which a game test checks.
- About fifty, roughly:
  - **Start here** (8): first circuit, a contact, lit words, a slot, a delay, holding on, overflow, a gate.
  - **Logic** (4): AND, OR, NOT, a clock.
  - **Swords, axes, tridents and bows** (10): attack designs on swing, strike, struck and held buttons.
  - **Shields** (4): answers to being struck.
  - **Armour** (16, four a slot): helmet (night light, warning flare, a gaze that marks, a crown of frost), chest
    (last-second heal, frost shell when hit, storm skin, a second wind), legs (dash, slow trail, uplift when
    sneaking in the air, ember wake), boots (soft landing, frost walk, double jump, a mine on landing).
  - **Shells, slabs and charms** (8): grenades, mines, turrets, a teleport.
  - The eleven existing presets.
- The creative tab **Inscription Examples** shows every example cut into its default item; the item's tooltip
  already shows the design's name.

## 7. Tests

- `DesignFileTest`: about and tags round-trip, are cleaned and capped; file names are safe.
- `DesignFolderTest` (temporary folder): saves, lists, refuses to overwrite without asking, skips big files,
  non-json files and subfolders, reports a broken file.
- `ExampleCatalogueTest` reads every file under `data/magical/inscription_designs/`: it loads with nothing dropped,
  has an `about` and at least one tag, every verse exists and is paid for by its caster's level, Review has nothing
  to refuse on its default material, and its `check` passes in the real engine (`run:N`, `close:T`, `open:T`,
  `tap:T`, `cast:N`, `cast>=N`).
- Game tests: the example command cuts every example into its default item, and the creative tab's items are
  inscribed.

## 8. As built

- Built as above. The shaft's default item is the **netherite staff**, not a trident: a trident is a plain item (one
  caster of I, three slots), which Seeking Staff and Kept Glint do not fit. The shield stays plain, so the four shield
  examples carry one caster of I each.
- 50 examples plus the eleven presets (61 files), written by `scripts/inscription-examples.py`, which also writes
  `docs/inscription-examples.md`, a table of every example, its item, what sets it off and what it does.
- The check language gained `new:N` and `new>=N`, counted since the last count.
- An example's about is plain text, not a lang key, since a data pack's examples have no lang of ours.
