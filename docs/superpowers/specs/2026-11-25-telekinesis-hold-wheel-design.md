# Telekinesis: the Hold wheel

2026-11-25. Phase 1 (Cast, Wring, Crush, Drain, Ram) is built and tested; phases 2 and 3 are not. Phase 4 was
replaced by `2026-11-25-telekinesis-ready-hands-design.md`. Adds to `2026-11-24-telekinesis-hand-design.md`.

## The idea

The hand stays as it is: one key takes hold, aim carries, swing and let go throws. What is new is **what
the two mouse buttons do while it holds something**. That is the Hold, and the wheel picks it.

**A Hold is a pair.** Left click is what it does *to* each thing held. Right click is what it does
*between* them, or *with* them. Crush is already one: Clench on the left, Clap on the right.

## Controls

| While holding | Does |
|---|---|
| Hold middle mouse (rebindable, `hold_wheel`) | Opens the wheel; scroll turns it, release picks |
| 1-9, 0 | Jumps to a Hold without opening the wheel |
| Left / right click | The chosen Hold's two powers; some are pressed, some are held down |
| Scroll (wheel shut) | Nearer / farther, as now |
| Swing and let go | Throws, as now, whatever the Hold |

Scroll rather than pointing, because the held thing follows the aim: a wheel you point at would either
freeze the camera or fling what you hold. The last Hold is remembered and saved. A power that cannot act
on what is in the hand is dimmed on the wheel, and pressing it costs nothing.

## The ten Holds

| Tier | Hold | Left click | Right click |
|---|---|---|---|
| 1 | **Cast** | *Launch*: fired straight along the gaze at full speed, no swing needed | *Whirl* (held): swung round you like a flail, faster each turn, striking all it passes; let go to loose it |
| 1 | **Wring** | *Shake out*: it drops what it carries (picked-up items, its held item, a hen's egg, a sheep's wool); from Tier 3 its good effects pass to you | *Pour* (Tier 3): your fire, poison, wither and other harm go into it |
| 2 | **Crush** | *Clench* (built) | *Clap* (Tier 3, built) |
| 2 | **Drain** | *Drink life* (held): its health flows into you; past full it fills your barrier at half | *Drink mana* (held): its mana flows into you |
| 3 | **Ram** | *Knock*: two of what you hold are slammed together and **kept**, again and again; the heavier hurts the lighter more | *Batter*: everything held is driven into what you aim at and pulled back |
| 3 | **Wield** | *Turn on*: it uses its own weapon where you aim - a skeleton shoots, a blaze burns, a creeper's fuse is lit, a cart or TNT is primed | *Shield* (held): it hangs between you and what is coming, and takes it |
| 4 | **Bind** | *Stake*: left pinned where it is, in the air or on a wall, 10 s; your hand is free again | *Tether*: two are tied 15 s; they cannot part past 6 blocks and half of every blow reaches the other |
| 4 | **Orbit** | *Set turning*: what is held joins a ring round you and stays up with the key let go | *Volley*: the ring fires one at a time at the crosshair |
| 4 | **Shape** | *Set down*: the ground in the hand becomes a wall, bridge, dome or spear where you aim, with an outline first | *Next shape* |
| 5 | **World Hand** | *Hammer*: a hand the size of a hill brings what is held down out of the sky; crater of radius 20 | *Rend*: two of them take the ground and tear it, a fissure 60 long and 6 wide that closes on what falls in |

Counts by rung: 2, 4, 6, 9, 10. Tier 5 stays one enormous thing, as the line demands.

## Empty hands (sneak and hold), their own short wheel

Replaced by `2026-11-25-telekinesis-ready-hands-design.md` (stances, two shared hands).

| Tier | Hold | Left click | Right click |
|---|---|---|---|
| 1 | **Feel** | *Sense*: every body in reach shows through walls for 5 s (`REVEALED`) | *Nudge*: presses a button, lever, door or plate at range |
| 2 | **Reach** | *Grapple*: pulls you to the block you aim at | *Anchor*: holds you to a wall or ceiling while the key is down |
| 3 | **Still** | *Stillness* (Tier 4, built) | *Repulse* (built) |
| 5 | **Sky** | *Ascension*, then Clench drops it | Clap drives it together |

Sky replaces the three-notch scroll, which the wheel now owns.

## Rules that keep it fair

- **Drink life**: 2 a second x rung force, healed at half. Undead and constructs have no life to give;
  training dummies and figments give nothing. It deals ordinary damage and may kill; it is not an instant kill.
- **Drink mana**: players and spell-casting opponents (Ascendants included) lose real mana, 5 a second. A
  mob with no pool has a shadow one of half its max health, emptied **once**, refilled after 60 s, so a
  chicken farm is not a battery. Always worth more than the hand's upkeep on a full target, less on an
  empty one.
- **Shake out** works once per body until it carries something new. From a player it takes nothing
  (that is Disarm) and only staggers.
- **Wring's effects** move, never copy: what you take, it loses.
- **Knock and Batter** use `HandMath.impact`, so size and rung decide; they never kill outright.
- **Hammer and Rend** kill through `InstantKill` (same two switches: the level check, off; players, off),
  are apex-tier, offer the counter, and edit blocks only through `ApexTerrain` in the caster's terrain mode.
- A player slips any hold after 5 s as now. Stake and Tether last 3 s on a player and cannot be renewed
  on them for 10 s.
- Stake and Orbit free the hand, so they count against the rung's body limit together with it.
- The Unwaking, the tower guard, allies, conjured blocks: refused as now.
- Holding now names the thing and shows its health on the hint line, at no cost.

## What it looks like

Vanilla particles and the ghost hands, no new shader. Each Hold has its own hand pose, so a watcher can
tell which is coming: Cast a flat push, Wring twisted, Crush a fist, Drain fingertips with a stream of
motes flowing to the caster (red for life, blue for mana), Ram two fists, Wield a pointing finger, Bind a
pinch, Orbit an open palm, Shape cupped, World Hand the hill-sized pair Ascension already uses.

## Build

- Every power is a hidden sub-skill with its own price, clock and tuning, as Clench and Clap are.
- `KinesisHand` is 600 lines, so the powers move out: a `HoldPower` interface (press, tick, release, and
  what it accepts) in `magic/skill/kinesis/hold/`, one file each; the hand keeps carrying, throwing, upkeep.
- `HoldWheel` (pure: which Holds a rung has, in what order) with a test; the choice saved on
  `PlayerMagicState`; gesture payload gains press/release and a selection (network 18); client
  `KinesisHoldWheel` with a pure layout and test; middle-click support in the capture harness.
- The codex's list of Telekinesis commands has to be grouped by Hold.

| Phase | Holds | Why first |
|---|---|---|
| 1 | Wheel, Cast, Wring, Crush moved in, Drain, Ram | The wheel itself and the powers asked for by name |
| 2 | Wield, Bind, Orbit | Things that act on their own once let go |
| 3 | Shape, World Hand | Block work and the Tier 5 scale |
| 4 | Feel, Reach, the empty-hand wheel | Utility |

Each phase ends with unit tests, game tests and captures.

## Left out, on purpose

Swap places (Transposition), polymorph, mind control of a body's legs and a pulling singularity (Event
Horizon): another skill owns each already.
