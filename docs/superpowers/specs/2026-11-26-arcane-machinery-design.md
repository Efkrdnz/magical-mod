# Arcane Machinery: machines that run inscription circuits

Date: 2026-11-26. Status: built in the same session. Builds on the Inscription Table
(`2026-11-25-inscription-table-design.md`); the inscription system is **Arcane Engineering by Gorilla of
Destiny** (`@gorillaofdestiny_dnd`), used with permission and credited everywhere. Nothing of the book
is copied: every block, rule and design here is ours.

## What it is

A turret is a circuit with a head. Today a circuit lives on something a player carries, or on a slab
that waits for a foot or a hand. Machines give a circuit a body that **senses on its own** (a target in
sight, a redstone signal, a network with mana in it), **acts on its own** (turns and shoots, or puts out
a redstone signal), and **is fed on its own**: its slots fill from a mana network instead of from its
owner's pool.

So there are two halves:

1. **Power**: blocks that make, store and carry mana, which a machine draws on to fill the slots of the
   core inside it.
2. **Machines**: blocks that hold an engraved **Machine Core** and run it, with contacts of their own.

## The Machine Core

`magical:machine_core`, a blank like the shell, the slab and the charm: engraved at the table, then put
into a machine. Its plate is `PlateKind.CORE`, 13x13 with its corners cut (an octagon, `cornerDistance
>= 3`). It is `Carry.MACHINE`, so it runs in nothing a player holds. Its material row is `MaterialRow.CORE`:
level 4, 8 slots, 3 casters, as much as a diamond item but not a netherite one.

A core runs as a slab runs: only while whoever put it into the machine is in the same level and allowed
to use magic, never on the tower, and at most `MachineBlockEntity.MOST` (32) of one owner's machines in a
level at once. It casts verses only (`PlateKind.loose()` is true for CORE): a skill caster fizzles, as it
does on a slab.

### Its contacts

Three new triggers, appended to `Trigger` so every saved design keeps its meaning:

| Trigger | Works on | Closed while |
|---|---|---|
| `POWERED` | machine, slab | the block has a redstone signal |
| `SIGHTED` | machine | a turret has a target locked (a relay: an enemy within 16 in sight of its face) |
| `FED` | machine | the network it is on holds at least one slot of mana for its cheapest battery |

The contacts that already work everywhere work on a machine too: `BUTTON` (a use with an empty hand
holds it 20 ticks), `SWITCH`, `BURNING`, `WET`, `NIGHT`, `ENEMY`. A machine's **switch is thrown by a
redstone pulse**: each rising edge of its signal flips it. So `POWERED` is a level and `SWITCH` is a
toggle, which is what a T flip-flop is.

## Power

All four power blocks are **mana nodes** (`ManaNode`): a block entity that is part of a network. A
network is every node reachable from one through **Mana Conduits** and through nodes that touch,
face to face, found by a bounded breadth-first walk (`ManaGrid`, pure, at most 256 blocks).

| Block | What it does |
|---|---|
| **Mana Conduit** | Carries mana. Connects to conduits and nodes on all six faces (blockstate booleans, multipart model). Holds nothing. Its glowing core is an animated texture, not a shader. |
| **Mana Cell** | Holds 4000 mana. The only node that stores. A use with an empty hand reads it out; sneaking, it pours 50 of your own mana into it. Broken, it keeps its mana in the item (`magical:stored_mana`). A comparator reads its fill. |
| **Mana Kiln** | Burns fuel into mana: holds a stack of one fuel, burns one item at a time and releases it at 2 mana a tick into the cells. Waits when the cells are full. A use with fuel loads it, an empty-handed sneak takes it back; hoppers fill it from any side. Lit blockstate while burning. Fuels (`ManaFuel`): redstone 15, glowstone dust 25, quartz 30, lapis 40, prismarine crystals 50, amethyst shard 60, diamond 400, echo shard 600, nether star 4000. |
| **Ley Font** | Draws a trickle from the ground: 1 mana every 10 ticks, three times that at night under open sky, and nothing at all if another font stands within 4 blocks (one well, one font). |

Mana moves at the **consumer's** pace: a generator pushes into the network's cells (nearest first), a
machine pulls from them. Neither keeps a list: each asks the grid when it needs it and keeps the answer
`ManaNetwork.CACHE_TICKS` (40) ticks, or until a block next to it changes.

### Fed slots

Each step (2 ticks) a machine pours at most `MachineBlockEntity.POUR_A_STEP` (20) mana from the network
into the first battery of its core with room. So a slot I (24) fills in about a quarter of a second and
a slot V (260) in about 1.3 s, which is the turret's rate of fire when it is the slots that limit it.
Nothing else spends a cell.

## Machines

Both machines are one block entity, `MachineBlockEntity`, with a `MachineKind`. Their interaction is
the same:

- **Use with an engraved Machine Core**: puts it in (the one already there comes back to you).
- **Use with an empty hand**: the button, if the core has one; otherwise a reading of the machine
  (its core, its network's mana, its target).
- **Sneak-use with an empty hand**: takes the core out.
- **Broken**: drops itself and its core.

Anyone may take a core out or swap one in, which makes them its owner: breaking the block already gives
the core to whoever breaks it, so a lock on the hand would protect nothing.

### The Arcane Turret

A pedestal with a head that turns. Its pedestal carries the core's plate, drawn on its front as the slab
draws one, alight where the circuit is.

- **Sight** (in `MachineBlockEntity`): every 4 ticks it looks for the nearest hostile of its owner's (`SkillTargets`)
  within `RANGE` 24, in sight of its pivot (the ray starts where it leaves the turret's own block, or the turret would see only itself). It keeps the target it has while that one is still in range
  and in sight. While it has one, `SIGHTED` is closed.
- **Aim** (`TurretAim`, pure): the head turns toward the target at 12 degrees a tick in yaw and pitch,
  pitch held between 75 degrees up and 60 down. With no target it settles back to the way it was placed facing.
- **Fire**: a caster aimed `LOOK` or `NEAREST` throws at the target from the muzzle. **A turret holds its
  fire while it is turning**: until the head is within 8 degrees of its target, every caster is mute, so
  no slot is spent on a shot that would miss. `SELF` and `UP` work as anywhere.

### The Arcane Relay

A redstone gate whose logic is the circuit. It faces a way (placed facing away from the player, like a
comparator). It reads redstone from its back and sides as `POWERED`, flips `SWITCH` on each rising edge,
and **puts out a signal of 15 from its front while any End of its circuit is lit**. Its top shows the
plate. With a contact into an End it is a repeater; with a closed-when-open contact a NOT gate; a
capacitor makes it a delay, an inductor a pulse stretcher, two contacts in series an AND.

## Looks

One new shader, `rendertype_mana_flow` (additive, depth-tested, no depth write, `POSITION_TEX_COLOR`,
through `DeferredWorldShaders.buffer` for Iris), with three kinds of quad told apart by where u starts:

- **column** (u 0..1): the cell's mana, a column inside the glass that rises as it fills, with a
  swirling current and a bright meniscus at the level;
- **orb** (u 2..3): the turret's muzzle, a sphere shaded in the shader that grows with the slots ready
  and flares when it fires;
- **thread** (u 4..5): a faint dashed line from the muzzle to a locked target, running toward it.

Everything else is block models and generated textures (`scripts/arcane-machinery-art.py`): the conduit's
animated core, the cell's frame, the kiln front lit and unlit, the font's top, the turret's pedestal and
head (the head is a render-only block, `arcane_turret_head`, drawn turned by `MachineRenderer`), the relay's
top lit and unlit, the core item. The font throws `END_ROD` motes while it draws, the kiln
`SOUL_FIRE_FLAME`, `SMOKE` and `ENCHANT`.

## Recipes

Shaped, from what an inscriber already has: conduit (6 from iron ingots, amethyst shards, redstone),
cell (glass, gold ingots, amethyst block), kiln (blast furnace, lapis, amethyst shards), font (calcite,
amethyst cluster and shards, lapis block), core (etching dust, gold ingots, caster stone), turret (iron
block and ingots, dispenser, amethyst shard), relay (comparator, quartz, etching dust, smooth stone).

## Code

- `machine/core/` (pure, no Minecraft): `ManaGrid` (with its `GridWorld` interface), `ManaStore`,
  `ManaFuel`, `LeyFont`, `TurretAim`, `RelaySignal`.
- `machine/`: `ManaLink`, `ManaNode`, `ManaNetwork` (the level side of the grid), `ManaCellBlock(Entity)`,
  `ManaCellItem`, `ManaKilnBlock(Entity)`, `LeyFontBlock(Entity)`, `ManaConduitBlock`, `MachineEvents`
  (the kiln's item handler).
- `inscription/` (beside the slab, for the runtime's package-private parts): `MachineBlock`,
  `MachineBlockEntity`, `MachineKind`, `MachineCoreItem`, `MachineSite` (a `Site` for a machine);
  `/magical-debug inscription machine <pos>` puts the held core into a machine, for captures.
- `client/machine/`: `ManaFlowDraw`, `ManaCellRenderer`; `client/inscription/MachineRenderer` (turret
  head, orb, thread, and the plate on either machine).
- Registered in `MagicalBlocks`, `MagicalItems`, `MagicalBlockEntities`; creative tab `verses` beside the
  other blanks.

## Tests

- Unit: `ManaGridTest`, `ManaStoreTest`, `ManaFuelTest`, `LeyFontTest`, `TurretAimTest`,
  `RelaySignalTest`, `MachineCoreTest` (the plate, the triggers on MACHINE, the material row),
  `ArcaneMachineryAssetsTest` (every block has its blockstate, model, item model, loot table and name).
- Examples: eight shipped designs on the core (Sentry, Volley, Night Watch, Thrifty Volley, Repeater,
  Inverter, Pulse Stretcher, Watcher);
  `ExampleCatalogueTest` holds each to its check.
- Game tests (`MachineGameTests`, batches `machine_*`): a kiln burns lapis into a cell through a conduit;
  a turret shoots a husk it sees; a Volley with empty slots waits until a cell joins it, then fires on
  the cell's mana; a relay lights a lamp at its front while powered at its back and not otherwise; a
  relay whose owner leaves goes dark.
