# Swordhand thrust finishers: Impale and Skewer

Date: 2026-11-26. Part of the Swordhand (Telekinesis + Sword Summoner) pair; see
`2026-11-25-hands-swordhand-design.md` for the stance, the swings and the existing finishers (SHEATHE, QUARTER,
HEDGEHOG).

## What the user asked for

> when you thrust kill someone make a finisher where they get stuck on the sword impaled, you twist the sword and they
> explode to pieces; also works against multiple opponents too where they become şiş kebap

Decided with the user:

- A thrust kill **sometimes** impales, at random, alongside Sheathe. It does not replace it.
- Several bodies on one skewer **all burst at once** at the twist, not one after another.

## Behaviour

**Which kills.** Only a Swordhand kill by a straight swing, `Cut.isStraight()`: a LUNGE (sprinting, any edged weapon)
or a pole's THRUST. Slashes, sweeps, rising cuts, chops, flurries, the Host, the Long Cut and thrown poles are
untouched.

**Which finisher.** Those killed by one thrust are one finisher, as now (`FinishService`, up to `MOST` 8 bodies;
a thrust already hits everything along its line, so a row of enemies is caught together).

- One body: IMPALE with two chances, SHEATHE with one.
- Two to eight bodies: SKEWER with two chances, SHEATHE with one.
- `Finisher.pick` normally refuses the `last` finisher when there is another. On a thrust that would make the two
  simply take turns, so the rule is skipped when the grip is POINT and the pick stays random.
- `/magical-debug finisher impale|skewer` asks for one by name, as every other finisher can be asked for.

**The show** (`Grip.POINT`, total 44 ticks, climax 32 - the length of a Quarter):

| Ticks | What happens |
|---|---|
| 0-8 | **Slide.** Each body slides up the blade toward the hilt. On a skewer the free telekinetic hand pushes the rest along so they pack shoulder to shoulder, the nearest at the hilt. With no free hand they slide by themselves. |
| 8-22 | **Hang.** The sword is lifted about 20 degrees; the bodies hang on it limp, legs swinging (`LimbSwing`, the hung pose). |
| 22-32 | **Twist.** The sword turns half a turn about its own length, eased. Every body turns with it and swells to 1.15x. |
| 32 | **Burst.** Every body bursts at the same tick (`End.BURST`). Pieces fly out from the blade's axis, with a spin along the twist's direction, plus a little forward. |
| 32-44 | **Flick.** The blade is flicked clean (the Sheathe flick) and comes back to rest. |

A body is turned so the blade enters its chest and leaves its back. A lining of `Matter.section()` is drawn at the
entry and exit (the `FinishCores.tunnel` lining PIERCE uses), so the blade reads as through the body and not beside it.

**What stays the same.**
- Players and anything a slam kills still die at once; only the show plays (`FinisherPayload.dead`).
- Bosses, the dragon, the Unwaking, `MagicOpponentEntity` and the training dummy still die as ever.
- With client `finisherGore` off, the burst is dust.
- `telekinesisFinishers` off still turns every finisher off.

## Design

### Telling a thrust apart

The point gets its own way of dying, as the wire, the web and the strings have:

- `FinishService.Way.POINT` (appended). `SwordCuts.wound` passes it instead of `EDGE` when `swing.cut().isStraight()`.
- `Grip.POINT(32, 44)` (appended; grips go by ordinal). `isSteel()` is true. `isShown()` is false, because a hand is
  on it.
- `FinishService.take`: POINT keeps the striking hand on the sword. It takes the other hand as well if it is free,
  to push the bodies along. `SwordhandService.finishes` is told of both, as for EDGE.
- `FinishService.show`: a POINT body stands on the blade (below), not `there`.

### Where a body sits: `Skewer` (pure, new)

Package `magic/kinesis/steel/` (beside `BladePose`), no Minecraft in it beyond `Vec3`. Asked by `FinishPlace` on the
server, every tick, and by `FinishShow` on the client, so both agree on where a body is.

- `Skewer.depths(double[] widths, double blade)` gives each body's depth along the blade from the hilt. Bodies are
  ordered nearest first. Each is placed at the running sum of half-widths plus a `GAP` of 0.05. The first starts
  at `HILT` 0.35 from the hand.
  - If the stack is longer than the blade, every gap and width share is scaled down to fit. Bodies may overlap; none
    is dropped.
- `Skewer.slide(double depth, double struckAt, double t)`: during the slide, from where the body was struck to its
  depth.
- `Skewer.lift(t)` gives the sword's lift angle, and `Skewer.twist(t)` its roll about its length (0 to pi, eased
  over 22-32).
- `Skewer.swell(t)` gives the bodies' scale at the twist.

The blade's length is the one `SwordWeapons.blade(arm, rung, size)` already gives the swing. It is sent with the
finisher as `FinisherPayload` already sends what a steel finisher needs. If a field is added there, the network
version goes to **40**.

### Holding them there

- `FinishPlace.Spot.onBlade(depth)` (new kind) places a body on the wielder's look line at that depth from the
  striking hand's place (`BladePose`). It follows the wielder as `beside` does.
- The server teleports the held body there each tick, as it does for every spot. The client's `FinishFollow` draws
  it there.

### Finishers

- `Finisher.IMPALE(Grip.POINT, End.BURST)` and `Finisher.SKEWER(Grip.POINT, End.BURST)`, appended (the debug seed
  is the ordinal).
  - `isSteel()` is true for both.
  - `suitsSteel`: IMPALE when the count is 1, SKEWER when it is 2 or more. SHEATHE now suits POINT as well as EDGE and
    EDGES. QUARTER stays EDGES only.
  - `chances`: IMPALE and SKEWER have a new `POINTED` = 2 (not `FAVOURED`, which is 3), so a thrust ends on the
    point two times in three.
- `FinishShow` / `FinishScene`: the slide, hang, twist and burst above. The burst reuses the existing BURST debris,
  given the radial-plus-spin push (`FinishScene` already sets a thrown direction per piece).
- `FinishHands`: none (the hands are the sword's, drawn by `SwordhandRenderer`). The pushing hand is a short
  `SteelHands` pose that follows the last body's back during the slide.
- `SwordhandRenderer` draws the sword's lift and roll from `Skewer` while the finisher runs. `Cut.FINISH` already
  holds the hand.
- `CorpseMesh` / `Staging`: a POINT body is staged standing, turned to face the wielder, as a steel finisher is.

### Sound

- The existing thrust sound at the blow. `KINESIS_RIP` (wet) or `KINESIS_SNAP` at the slide, as SHEATHE picks.
- One new sound, `swordhand_twist`: a wet creak, synthesized in `scripts/synth-kinesis.py`, played at the twist.
- The existing burst sound at the climax.

## Tests

- **`SkewerTest`** (unit):
  - Depths are ordered and do not overlap when they fit.
  - A stack longer than the blade is squeezed to the blade and keeps its order.
  - The first body sits at `HILT`.
  - `twist` is 0 before 22, pi from 32, and never goes back.
  - `slide` ends at the depth.
- **`FinisherTest`**:
  - IMPALE suits only POINT with one body. SKEWER suits only POINT with 2 or more.
  - SHEATHE suits POINT. Neither new finisher suits EDGE, EDGES or HOST.
  - Over every seed of a cycle, a thrust's pick is the new one two times in three and SHEATHE the third.
- **`SwordhandFinishGameTests`** (new batches `kinesis_swordhand_finish_*`):
  - A lunge into two NoAI husks of 1 health standing in a row finishes both in one finisher whose grip is POINT.
  - A slash into a husk of 1 health is never POINT.
- `SwordhandAssetsTest` gains the new sound.

## Capture

The Swordhand stage with two husks in a row:
`290:summon husk 0.5 -60 4.0 {NoAI:1b,Health:1f};291:summon husk 0.5 -60 5.2 {NoAI:1b,Health:1f}`. Then
`200:magical-debug finisher skewer` and a sprinting lunge pressed with `magical-debug swordhand press`. Shots run from
the blow to +44 (the slide, the hang, the twist, the burst).

## Left out, on purpose

- No burst one after another down the skewer: the user chose all at once.
- The Host does not skewer; Hedgehog stays its finisher.
- Thrown poles (`HurledWeaponEntity`) do not skewer: what they kill falls where it is.

## As built (2026-11-26)

This replaces the line, hilt and hand parts of the design above where the two differ.

- `FinishService.Way.POINT` and `Grip.POINT(32, 44)` (appended; `Grip.isSteel()` stays false for it, because a POINT
  body is held before the wielder, not where it was struck). `SwordCuts.wound` reports POINT for
  `Cut.isStraight()`. Only the striking hand takes part: the free hand does not push the row along, so the bodies
  are brought onto the blade by the same six-tick carry every held finisher has (`FinishScene` `come`).
  `FinishService.grip(player)` says which grip a wielder's finisher has.
- `Skewer` (pure, `magic/kinesis/finish/`): `depths` (nearest first, packed from `HILT` 1.2 blocks past the grip and
  squeezed to fit the blade - a body at the guard filled the whole first-person view), `lift`, `twist`, `swell`,
  `sway`, and per body `at`/`bend`/`through`/`blade`.
- **The row crosses the view.** Points on one line from the eyes are one point on the screen, so a row along the
  look hid every body behind the first. `Skewer.spot(along, side)` starts the blade at the striking hand
  (`GRIP_ASIDE` 0.4 to its side, `GRIP_AHEAD` 1.1 ahead) and runs it `ACROSS` 60 degrees in toward the other side,
  so the row lies across the view and each body is seen beside the last. The server stands each body at
  `spot(depth, side)`; each client asks the same function for the blade (`FinishScene.stand`, through
  `FinishFollow.at`), so the sword and the bodies agree with no blade data on the wire. `Skewer.facing` turns
  each body to face the grip (`Staging.standing`), or the row showed its flanks to the blade.
- The blade is stretched to reach past the farthest body (`ClientFinishers.skewered`: the farthest one's
  projection onto the blade plus `REACH_PAST` 0.55), growing over the first six ticks and back from tick 35.
- `Finisher.IMPALE` / `SKEWER` (appended), `POINTED` = 2 chances against Sheathe's 1, and the never-the-last rule is
  skipped for POINT. A body bends rigidly (sway, swell, the lift, and `FOLLOWS` 0.55 of the twist), so `CorpseMesh`
  cuts it no finer. The twist rolls the bodies away from the eyes (`Skewer.turned` = `-side * twist`), never into
  the camera. At the climax every body shatters out from the blade's axis and round with the turn
  (`Debris.shatter` with an axis and a spin).
- The striking hand holds the sword where the show has it (`EdgePose.point`, drawn by `SwordhandRenderer` from
  `ClientFinishers.skewered`), blending in from the thrust over six ticks and home from tick 35.
- Sound: `swordhand_twist` (a wet creak, `scripts/synth-kinesis.py`) at the twist, a rip or snap as they come onto
  the blade, a crunch and a burst at the climax. Network version 40.
- Tests: `SkewerTest` (among them that the row crosses the view and is never in line with the eye),
  `FinisherTest.aThrustImpalesOneAndSkewersARowAndSometimesSheathes`, `SwordhandFinishGameTests` batches
  `kinesis_swordhand_fp` (a sprinting lunge through two husks in a row puts both on the point, nearest first, and
  both die at the turn) and `kinesis_swordhand_fq` (a slash is never the point).
- Debug: `/magical-debug finisher impale|skewer`.
