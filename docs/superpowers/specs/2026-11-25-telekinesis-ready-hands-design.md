# Telekinesis: the ready hands

2026-11-25. Status: Phases A (the hands, the sharing, the Stance wheel, Guard) and B (Brawl) are built; C and D are not.
Built differently from what follows: the Stance wheel is opened by the Hold wheel's own button (middle mouse)
while the empty hands are up, not by holding longer, so sneak and hold is still Repulse, Stillness and
Ascension; a caught projectile is
held for the hand's two seconds and thrown back with an empty main hand, else let fall. Brawl: every combo
works mirrored (right, left, right is an uppercut too); "both" is the second button before the first blow has
landed; a plunge needs 1.5 blocks of fall and rides down on open palms; Brawl is the stance until Guard is
learned. Replaces phase 4 (the empty-hand wheel) of
`2026-11-25-telekinesis-hold-wheel-design.md`. Every idea here is the user's own or ours; the Blade &
Sorcery mod that prompted Reach was not looked at.

## The shape

Telekinesis has two sides. With something in the hand, the Hold wheel decides what the mouse buttons do.
With nothing in it, two ghost hands stand ready beside the wielder and a **Stance** decides what they do.
No new skill, no new key, no loadout slot.

- **Sneak and tap** the Telekinesis key: call or dismiss the hands.
- **Sneak and hold** it (over 6 ticks): the Stance wheel, drawn and picked like the Hold wheel; letting go
  takes the stance and calls the hands if they were away.
- An ordinary press grabs, as now, whether the hands are out or not.

## Two hands, shared (decided)

Guarding, swinging, gripping and grabbing all use the same two hands. Each has its own state:

| State | Means |
|---|---|
| READY | at its post |
| BUSY | grabbing, swinging, gripping or catching; not available, cannot be broken |
| RESTING | answered something small; back in a few seconds |
| BROKEN | shattered by strong magic; reforms when its clock ends |

- **A grab** takes the right hand, or the left if the right is not READY. From Tier 4 it takes both if both
  are READY, and works one-handed otherwise.
- **One hand not available:** grabs hold half the bodies. Clap, Knock, an Uproot past 27 blocks and all of Sky
  are refused, for free, with a message.
- **Neither available:** no grab until one is back. Levitate, Disarm and Bulwark are untouched.
- A RESTING hand still grabs; only BROKEN and BUSY hands cannot. So a caught arrow never costs a grab.
- Many bodies held by one hand are shown as echoes of that hand, as they are now.
- Clocks run on game time, are kept by player id, and survive dismissing the hands, a relog and a change of
  dimension. Death clears them. The chosen stance is saved; the hands are not out at login.

## Stances

| Stance | From | Left | Right |
|---|---|---|---|
| **Brawl** | Tier 1 | left hand strikes | right hand strikes |
| **Reach** | Tier 2 | left hand grips | right hand grips |
| **Guard** | Tier 3 | automatic | automatic |
| **Sky** | Tier 3 | Stillness (Tier 4) | Repulse (Tier 3); both held for a second, Ascension (Tier 5) |

**The mouse** belongs to the hands only in Brawl, Reach and Sky, and only while the **main hand is empty**.
With a pickaxe, sword or block in it the mouse does what it always did. Guard needs no mouse.

### Guard

The threat's power is `CounterableSkillThreat.counterPower()` (or the attributed skill's tier for a hit with
no body), against the wielder's rung, both as code tiers.

| Incoming | Answer | Hand |
|---|---|---|
| A vanilla projectile | one hand catches it; the next press of that side throws it back | RESTING 2 s |
| Power below the rung | one hand flicks it aside | RESTING 4 s |
| Power equal to the rung | one hand blocks | BROKEN 20 s |
| Power one above the rung | both hands block | both BROKEN 40 s |
| Anything higher | gets through | - |

- **The apex answers only to the apex:** power 3 and above needs rung 3 (Tier 4) or more, whatever the table says.
- **Forbidden layers** use `MagicCounterService.forbiddenReach(rung)` (package-private today, to be made
  public); within reach it takes both hands and breaks both. An Authority is never answered.
- **A catastrophe** is never cancelled. Guard acquits the wielder once per cast through `Acquittal`, which also
  spares whoever stands within three blocks of them, as a counter does.
- **No body to catch** (beam, burst, zone): the hit itself is taken at the damage event, where Bulwark's
  `absorbBlow` already sits. One hit is one answer; a zone that keeps hitting keeps costing hands.
- **It never takes a prompt away:** if a counter prompt is open for that threat, Guard waits until it has
  expired unanswered.
- Each answer is billed in mana, 4 x (power + 1), both-handed doubled; no mana, no answer.
- Mundane melee, falls, fire and starvation are not Guard's. Ordinary allies' magic is left alone.
- **Deflect** (Tier 3 extra) is folded in: Guard replaces it, its tuning is refunded, and Hundred Hands
  teaches Guard instead.

### Reach

- A press sends that hand to the block aimed at, up to 12 / 18 / 24 / 32 blocks by rung from Tier 2. While the
  button is down the wielder is pulled on a spring and may swing; letting go keeps the speed.
- Both hands gripping balance between the two points; alternating them climbs.
- A body under two blocks comes to the wielder; a larger one brings the wielder to it. Spared bodies refuse.
- Movement is the wielder's own client (a server cannot move a player), as the sword Keel does it. The server
  owns the grip: range, line of sight, the block still there, mana each second, the fall not billed while
  gripping, the flight kick kept off.
- The tower, sealed dimensions and protected blocks: gripping changes nothing, so it is allowed wherever
  magic is.

### Brawl

Pure combo reader (`HandCombo`): the last presses inside 14 ticks, longest match first.

| Input | Strike |
|---|---|
| Left or right | a punch by that hand |
| Left, right, left | uppercut: lifts the target; a grab pressed while it is up always takes it |
| Right, right, left | sweep: an arc that knocks back |
| Both together | overhead slam, a shockwave on the ground |
| Both while falling | ground slam, harder by the fall (up to 12 blocks), and the fall is not billed |
| Sprint, then either | lunge, carrying the wielder 3 blocks |

Hits are ordinary damage, scaled by rung; never an instant kill. Hands swing on their own clocks (8 ticks a
punch, 24 a slam), and grow with the rung: a forearm at Tier 1, taller than a house at Tier 5. Slams break no
blocks.

## Standing ready

- Beside the shoulders, a little forward, palms in; the rotation lags on `FrameEase`, the place does not.
- No collision. Each frame a ray from the shoulder to the post pulls the hand in to what it hits, and a hand
  inside a block fades, so it is never stuck and never pokes through.
- First person: low at the two edges of the view, thinned by the existing near-lens fade.
- A broken hand shatters into lilac motes; its post shows nothing until it fades back in.
- Vanilla particles and the ghost hand model; no new shader. One pose per stance.

## Parts

- Pure, unit tested: `HandPair` (two states and their clocks, who answers, what a grab may take), `GuardRule`
  (the table above), `HandCombo`, `ReadyPose` (posts and the pull-in), `HandStance` (what a rung has).
- Server: `ReadyHands` (per wielder; ticks, stance, sync), `GuardService`, `ReachService`, `BrawlService`.
  `KinesisHand` asks `HandPair` before it grabs and before a two-handed power.
- Client: `ReadyHandsRenderer`, `ReachClient`, the Stance wheel on the Hold wheel's layout, two small hand
  pips on the hint line (ready, resting, broken with seconds).
- Saved: the stance, on `PlayerMagicState`. Network version goes up once.
- Prices, clocks and tuning sit on hidden sub-skills, as every gesture's do.

| Phase | What | Why there |
|---|---|---|
| A | Ready hands, `HandPair` shared with the grab, Stance wheel, Guard | everything stands on the two hands |
| B | Brawl | uses the same swing and hit code as Ram |
| C | Reach | client movement, the riskiest part |
| D | Sky | moves Repulse, Stillness and Ascension off the scroll |

Until D the present empty-hand gestures stay where they are: sneak, hold, and the hands are Sky.

Each phase ends with unit tests, game tests and captures. Numbers are first guesses.
