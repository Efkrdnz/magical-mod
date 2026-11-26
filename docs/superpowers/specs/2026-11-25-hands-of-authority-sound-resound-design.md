# Resound: the hands of Sound

2026-11-25. Third of `2026-11-25-hands-of-authority-roadmap.md`, where the ideas were approved; the numbers and the
rules below are first guesses. Built in the copy at `magical-soul`, on the branch `sound`.

## Who has it

A wielder of `telekinesis_5` who holds the Authority of Sound. `RESOUND` joins the Stance wheel and the Hold wheel.
Losing the rung or the Authority ends everything below. The hands in Resound are of bell metal, ringed on the palm,
and every sound they make leaves them trembling. The mouse is theirs only with the player's own hands empty.

| Where | Input | Does |
|---|---|---|
| Resound stance | tap left or right | Snap: that hand snaps its fingers and the air bursts where you look |
| Resound stance | keep it down | Perform: that hand plays your Riff, three times as loud; both hands, a chord |
| Resound stance | both, tapped | Clap: a wall of force |
| Resound stance | both, held | Feedback, let go of as a Thunderclap |
| Resound stance | scroll, a button down or sneaking | Cup: from a wide roar to a needle |
| Resound Hold | left / right | Fork / Shatter |

## Snap (`resound_snap`)

- Lands 2 ticks after the press, at what is looked at within 48. A **burst** is a shell that runs out from there (0.9
  blocks a tick to 3.5) and hits each body once as it passes, if the body can be seen from the middle of it.
- **Barrage**: a snap by the other hand within 10 ticks of the last is a step higher, and 8% stronger a step; the eighth
  is the accent, two and a half times as strong and wider, and the count starts over.
- **Crossing**: two bursts by different hands that meet make a ring where they cut each other, which runs out through
  both. What stands on it takes three times the stronger of the two, once a pair.
- **Parry**: a snap that lands while a spell or a shot is about to arrive (8 ticks or less) stops it: `GuardRule` says
  what can be stopped, but the hand does not break (a Brace tires both hands for 100 ticks). A shot goes back where it
  came from. A spell's sound goes home as a burst on whoever cast it.

## Perform (`resound_perform`)

After 10 ticks the hand that is still down plays the written Riff, a note every `Riff.STEP_TICKS`, at three times its
damage (Damage tunes it) and one and a half times its mana. Each family has its own gesture and its own sound:

| Family | Gesture | Does |
|---|---|---|
| keys | Snap | a burst where you look |
| drums | Slap | a short wall of force |
| low | Knock | a slow note through walls |
| bells | Flick | a needle that armour does not stop |
| strings | Pluck | a note that chases |

With both down the right hand plays a fifth above the left, on the same beat, so their bursts cross where they meet.
Space's vacuum silences all of it (`SpellNatures.SOUND`).

## Clap and Feedback (`resound_clap`, `resound_feedback`)

The second button within 3 ticks of the first: the first, if it has not sounded, is given back and the hands draw apart (6 ticks). Let go
of by then they clap: a front 16 long, the damage of Clap. Still held, the sound goes back and forth between the palms,
louder and faster: 12 mana a second, full at 100 ticks. Letting go at any time claps with what there is:

- `charge` 0 to 1: the front is 16 to 100 blocks long, 5 to 26 wide at its end, 16 to 70 damage, 3 to 5 blocks a tick.
- Over a quarter it draws itself up for 8 ticks first and can be countered (`CounterableSkillThreat`). Over a third it
  takes leaves, plants, snow and glass with it; over two thirds it digs a furrow down its middle (`ApexTerrain`, 2600).
- At 140 ticks it breaks: both hands are broken for 800 ticks, and the burst is round the wielder, who is hurt (never
  killed) and thrown with everything else. Out of mana it is let go of as it is.

## Cup

Five, kept until changed: Roar, Shout, Voice, Call, Needle. It scales every sound of the stance: how wide (1.9 to 0.3),
how far (0.6 to 1.8) and how hard (0.7 to 1.7).

## The Resound Hold

- **Fork** (`resound_fork`): the thing is stood on one palm and flicked. It rings, and the ring goes out at 2 blocks a
  tick: every enemy of the same kind within 24 rings too, is hurt, and shakes (Slowness, 2 s). Ground rings by its ore
  if it has one, else by what most of it is: up to 64 blocks of that within 12 of where it came from shatter, and drop
  what a pick would have got where the terrain is LASTING.
- **Shatter** (`resound_shatter`, held): the hands hum at what they hold and scroll changes the note, 0 to 24. Every
  kind has one note of its own (`Resonance`, always the same); off it the two beat against each other, slower the
  nearer. Held on it for a second it shatters: every held body of that kind is killed (`InstantKill`, under its
  switches; else 40), and held ground bursts, with up to 600 blocks of its kind within 8 of what is looked at.

## Looks

One program, `rendertype_resound`, over a copy of the finished frame: the air is bent where a sound is in it, and the
sound itself shows as the figures sand makes on a ringing plate, finer the higher the note. Shells, fronts (bent discs
with a cone of vapour and the ground's dust), the ball between the palms, needles, and the ring of a crossing. Sounds
`resound_*` from `scripts/synth-kinesis.py`; the snaps of a barrage climb a scale.

## As built

Everything above, with these differences and choices:

- Each hand snaps 0.9 of a block to its own side of what is looked at (less where a wall is in the way), so that a left
  and a right snap always cross in it. A ring through two bursts in the very same place would never form.
- A ring is worth three of the stronger burst, not four: it comes of every pair of snaps.
- A parried swing was left out: only what flies can be stopped.
- The clap is called Concussion in the codex: the Crush Hold already has a Clap.
- A shell that its viewer is inside of is drawn fainter, and nothing a Thunderclap drags is thrown within 6 blocks of
  the lens.
- The faint copies of a hand that rings are drawn after the hands themselves (`GhostHandRenderer.Frame.later`), or
  they hide what is behind them.
