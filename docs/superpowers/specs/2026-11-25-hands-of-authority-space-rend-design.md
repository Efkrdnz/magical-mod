# Rend: the hands of Space

2026-11-25. Design approved by the user in chat. All three phases built. First of `2026-11-25-hands-of-authority-roadmap.md`.
Numbers are first guesses.

**Changed from the approved design while checking the code:**
- The storage is saved where death wipes it, so it moves to a place that survives death (section "Slit").
- The squeeze is **sneak** and scroll: plain scroll is the hotbar.
- Fold refuses players, so nobody can be dropped into lava 256 blocks away.
- Stow refuses borrowed ground and anything a catastrophe placed: both would copy blocks.

**As built, where it is not what is written below:**
- Shaders are used, at the request of the user: the crack, the opening and the shards are one program, `rendertype_rend`,
  over a copy of the finished frame. The section "Parts" no longer holds for the look; there is no `rend-art.py`.
- The dive, the pull and the clap are `RipPose` and `RipRenderer`, with arms that stretch behind the hands.
- In empty air a fist stops 5.5 blocks out, not at full reach, so the crack is where its wielder sees it.
- An opening is taller: a slit 0.6 x 2.2, a door 2 x 3.4, a gate 4 x 5.6 up to 12 x 10 (Size tuning: to 16 wide).
- A seam is remembered as a place, and its line of light stands there again whenever its chunk ticks.
- The client sends no `RendStatePayload`: the tear is an entity and says its own state. Wire version 24.
- Phase 3: both powers of the Hold open a mouth behind what is held and shove it in (`RendPush`); one press, 18 ticks.
  A stowed block is what silk touch would give, not its `asItem`. Stow waits up to 60 ticks for the chunks of the room. `RendSnapPayload` stops a client sliding what is moved. A player
  is stowed only where they could be harmed. An item another has thrown to somebody, or that may not be picked up, is
  refused. Wire version 25.
- The squeeze is drawn by the same program (mode 3): the wall of the domain as glass that gives under two palms.
- `TearSize` has no price; `TearService` bills what was reached, or the largest the mana and the place allow.

## Who has it

A wielder of `telekinesis_5` who holds the Authority of Space. `REND` then joins the Stance wheel and the Hold
wheel. Losing the rung or the Authority takes both away, closes every crack and tear, and keeps the tuning. The
storage's contents stay saved.

The hands in Rend are dark glass with stars in them and a pale cyan (`0x88DFFF`) edge, for every viewer.

Like every ready hand: the mouse is theirs only with the player's own hands empty, a hand at work is BUSY, a
BROKEN one refuses, and the tower's walls forbid all of it.

| Where | Input | Does |
|---|---|---|
| Rend stance | left or right | Crack: that hand punches |
| Rend stance | both, let go within 10 ticks | Clap shut, if aimed at a tear of yours; else nothing, free |
| Rend stance | both, held longer | Tear |
| Rend stance, in your own domain | sneak + scroll | Squeeze |
| Rend Hold | left / right | Stow / Fold |

"Both" is Brawl's rule: the second button before the first punch has landed (3 ticks). That punch does not land,
and its price is given back.

## Crack

- A punch is Brawl's PUNCH with Rend's own price and damage: it strikes what is in front as Brawl does, and where
  the fist stops (the body struck, else full reach) a **crack** is left, facing the wielder. Never inside a block.
- A punch whose fist stops within 2 blocks of one of your cracks strikes that crack instead of leaving one:
  stage 1, 2, then **shatter** on the third blow. With too little mana for the shatter the blow still lands and
  the crack stays as it was.
- At most 6 cracks, 20 s each; a seventh ends the oldest. A struck crack's clock starts again.
- **All your cracks are one place.** Striking one sends a fist out of every other within 64 blocks in the same
  dimension, at the nearest body within 4 blocks the wielder may hurt, else straight out of its face. Each deals
  60% of the punch. One punch wounds a body once, whatever number of fists reach it. A fist that came out of a
  crack never adds a stage to anything.
- **Projectiles:** one that crosses your crack comes out of your next crack (by age, round) in that dimension, its
  speed kept and turned from the one face to the other. Once per projectile; a spell controller or catastrophe is
  not one.
- **Shatter:** the crack is spent and a front runs out along the punch, 2 blocks a tick: 32 long, 12 in radius at
  the far end. Damage 30 (falling to 12 at the far end), a throw of up to 2.4 along it, each body once, and
  nothing behind a solid wall at least 2 thick. The ground in it is broken two deep, at most 1,500 blocks, through
  an `ApexTerrain` session in `ApexService.terrainModeFor(player)`, hardness up to 3, scars given back after 1,200
  ticks where the mode lends. The front is a `CounterableSkillThreat`.

## Tear

Both held. The hands stab in 3 blocks ahead of the eye (refused if that is inside a block) and the opening stands
upright across the wielder's facing. The wielder may walk and turn; the tear stays where it was made, and walking
more than 8 blocks off lets go. Letting go of either button opens what it has reached:

| Held, ticks | Opens | Size | Stays |
|---|---|---|---|
| 10 | Slit | 0.6 x 2 | until its screen is closed |
| 20 | Door | 2 x 3 | 55 s |
| 40 to 100 | Gate | 4 to 12 wide, as high as wide up to 8 | 70 s |

- The price is taken on letting go, for the size reached. Not enough mana: the largest it covers opens, else
  it closes, free.
- The hint line says the size, what it will be, and for a gate where it goes. Scroll chooses, only while tearing.
- One slit, one door, one pair of gates and one seam a wielder; a new one ends the old.
- None are saved: a restart, a logout or the wielder's death closes them. A change of dimension does not, nor does
  putting the hands away.
- A door or a gate is refused (free) where `SpaceWalkerSeals` seals, in a dream, in a pocket, on the overworld
  tower, and for the Unwaking's captives (`UnwakingCapabilities.refuseTravel`). A slit opens anywhere magic does.

### Slit: the storage

Opens `SpaceArsenalStorageMenu`, which exists and which nothing opens today. 54 slots of 999.

**Storage fix.** `SpaceArsenalStorage` writes to `getPersistentData()` outside the subtag a respawn keeps, so death
would erase it. It moves to its own `copyOnDeath` attachment, saved with the registry provider as the sword rack
is. An old save's `MagicalSpaceRift` is read into it once and removed. There is one live container a player, so
Stow writing while the screen is open cannot copy anything.

### Door: the Pocket Dimension

`SpacePocketService.cast` gives up its room, effect and exit-door building to a `prepare(player, returnTo)` that
both use; the skill itself is unchanged. The exit leads back to the door. Other players may walk in.

### Gate: the portal

- **Join** (first on the list): with no seam of yours anywhere, the opening closes to a **seam**, a line of light
  that keeps its place 10 minutes. With one, the two open on each other.
- **Waypoints:** Space Walker's, if it is owned, neither priced nor clocked by it. The far end opens there.
- Both ends are open both ways. The far chunk is held by a ticket (`REND_GATES`, dropped at load like
  `DREAM_SLEEPERS`) while the pair stands; a seam holds none.
- **What passes:** any player or other movable thing whose middle crosses the plane inside the opening, between
  one tick and the next; 10 ticks before it can cross again. Position across the opening, facing and speed are
  turned from the one face to the other; fall distance is zeroed. A passenger goes with its vehicle or not at all.
- **What does not:** bosses (`c:bosses`), what refuses control, a catastrophe, a domain, an anchor
  or set piece, anything another wielder's hand holds. What your own hand holds is let go of as it crosses, with
  its speed: that is the throw.
- A player with no room at the far end is not taken, and says so.
- **Look:** stars over the far biome's sky colour, sent once as it opens. No live view.

### Clap shut

Both tapped, aimed within 32 blocks at your own tear: the hands fly to it (10 ticks) and close it. A body whose box
meets the opening within 0.3 of its plane is cut: `InstantKill` under its two config switches, and whoever it
may not kill takes the skill's damage (24). Both ends of a gate close, and both cut. Cutting is not for allies or
the wielder. Closing without cutting costs nothing.

## The Rend Hold

- **Stow** (left). Items: into the storage, what does not fit stays in the hand. Ground: the blocks themselves
  (`asItem`, one each), only from a `LASTING` lift, and a cell `ApexMatter` holds gives nothing; fluids and
  blocks with no item are refused. A creature: into your pocket room, made persistent, at most 16 there. A
  player: into the room, where the exit leads back to where they were taken. Refused for bosses, what refuses
  control, allies who are players, and anyone in a sealed dimension.
  **Getting a creature out:** stand in the room, take it in the hand and throw it at the exit door; the door takes
  a creature your hand let go of within 3 s, and no other.
- **Fold** (right). What is held is where you aim, up to 256 blocks off in a loaded, ticking chunk
  (`KinesisService.within`) with room for it, and is let go of there with the hand's speed. Not players, and
  no boss or anything that refuses control. It does not cross dimensions.

## Squeeze

Sneak and scroll in Rend inside your own subspace: its radius goes down or up a block a notch, between 5 and the
radius it was raised with, 2 mana a notch. A domain that does not follow you stops a block outside where
you stand. Its laws pull and hurt harder by `raised / current`, at most double: one `density()` on
`SpaceSubspaceEntity`, read by both halves of `SpaceLawPass`, so the raised radius is synced. Laws that are only on
or off, and `MagicPhysics`, are unchanged.

## Prices

Hidden sub-skills at code tier 4, school KINESIS, MYTHIC in `SpellNatures` (a Space law does not answer to
another), each with its tuning. All are in `KINESIS_SKILLS` and `SUB_SKILLS`, so no roll, Envy or `unlockall` finds
them; `unlockRend`/`removeRend` run from `setAuthority`, `clearAuthority`, the rung unlock and the load.

| Skill | Mana | Clock (ticks) | Damage |
|---|---|---|---|
| `rend_crack` | 4, and 30 more on the blow that shatters | 8 a hand; a shatter 60 | 14; shatter 30 |
| `rend_tear` | slit 10, door 30, gate 60 | 20 / 180 / 300 | - |
| `rend_shut` | 20 if it cuts | 100 | 24 |
| `rend_stow` | 8 | 20 | - |
| `rend_fold` | 12 | 40 | - |

Code tier 4: it pierces ordinary wards and a Tier 5 counter answers the front. Size tuning moves the front and the
gate's greatest width; Speed the tear's ticks. A sub-skill needs no name style (`VisualProfiles.validate`).

## Parts

- Pure, unit tested, in `magic/kinesis/rend/`: `Cracks` (leave, strike, stage, the next one round), `TearSize`
  (ticks to kind, size, price), `GateMath` (crossing test, turning position and speed from one face to the other),
  `ShatterCone`. In `magic/kinesis/`: `HandAuthority` (path, look), the one frame the other five reuse.
- `HandStance` and `KinesisHold` take an optional `HandAuthority`; `known` and `pick` take the Authority held.
- Server, in `magic/skill/kinesis/rend/`: `RendService` (presses, both, hold), `CrackService`, `TearService`,
  `GateService`, `StowPower`, `FoldPower` (two `HoldPower`s), `SqueezeService`.
- Entities, `noSave`: `AirCrackEntity`, `AirShatterEntity`, `TearEntity` (slit, door, gate, seam).
- Client: `RendInput` (press, both, release, scroll while tearing, sneak-scroll), poses for stab, pull and clap in
  `StrikePose`, `AirCrackRenderer`, `TearRenderer`, the glass look in `GhostHandRenderer`, hint lines.
- Wire: releases and scroll reuse `KinesisGesture`; one `RendStatePayload` (tear's ticks, its choice); version 23.
- Art: `scripts/rend-art.py` draws crack stages, torn edges, the star field and two wheel icons. Vanilla render
  types and particles, no new shader. Sounds from `scripts/synth-kinesis.py`: crack, spread, shatter, tear, clap.
- Commands: `/magical-debug rend crack | shatter | tear slit|door|gate [waypoint] | shut | squeeze <radius> |
  clear`. The capture harness gains `press-left`, `press-right`, `lift-left`, `lift-right`, to hold both.

## Phases

| Phase | What |
|---|---|
| 1 | `HandAuthority`, the stance on the wheel, the glass hands, Cracks and the shatter |
| 2 | Storage fix, Tear: slit, door, gate, seam; Clap shut |
| 3 | The Rend Hold (Stow, Fold) and the squeeze |

Each ends with unit tests, game tests and captures, and the phase's lines in `CLAUDE.md`.

Game tests, at least: the stance comes and goes with the Authority and the rung; a third blow shatters and only
then; one punch through two cracks wounds a body once; an arrow changes crack once; the front's edits stay under
its cap and come back in BORROWED; a tear is billed for the size reached; a sealed dimension refuses free; a gate
turns a mob's speed and takes it once; a boss is not taken; a clap kills what is halfway and no ally; storage
survives death and an old save's items arrive once; Stow of borrowed ground gives nothing; a creature leaves the
room only when thrown; Fold refuses a player; a squeeze never drops its own wielder out of the domain.
