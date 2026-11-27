# Chaos and Brawl: Mayhem

2026-11-27. Telekinesis + the Authority of Chaos. It replaces the Chaos row of the Hands of Authority roadmap
(Butterfly, Pandemonium, Coin toss, Mash, Shuffle): the user did not want a new hand category for Chaos, but a
Chaos meter on Brawl, and holding both buttons to turn Brawl's melee into brutal, instant finishers.

## What was decided

- **No stance.** `HandBond.CHAOS` (`authority_of_chaos`, at the last rung like every Authority bond) brings one
  hidden sub-skill, `brawl_mayhem`, and no `HandStance`. It is Brawl that changes.
- **The Chaos meter** (`magic/kinesis/chaos/ChaosMeter`, pure, immutable). 0 to 100. A Brawl blow that lands adds
  `7 x power` a body hit, at most 24 a blow; a kill by the hands adds 10. After 80 quiet ticks it ebbs half a point a
  tick. About fifteen punches fill it. Nothing of it is saved: a logout loses it, a death clears it.
- **Mayhem.** With the meter full and the hands out in Brawl, both buttons held down together - pressed within 6
  ticks of each other, held 12 - is Mayhem (`MayhemService`). It costs the skill's mana (30) and the meter burns
  down over the skill's duration (240 ticks, ~12 s); a kill in it puts 5 back. Both held again ends it, and so does
  an empty meter, leaving Brawl, the hands going away, losing the bond, a death or another world. What is left of
  the meter when it is ended early is kept, but it has to be full again to go back in, and there is the skill's
  cooldown (200 ticks) after.
- **Pressing both is still a slam.** The second press begins Brawl's slam as before; the hold is what is read.
- **In Mayhem every blow that meets what it may kill, kills it** - outright, through barrier, armour and wards -
  where "may kill" is what may die in a finisher at all (no boss, dragon, dummy, Ascendant or Unwaking) and what
  `InstantKill` allows (its two switches: the level check, and players). Anything else is only struck. A player
  is never forced past a totem.
- **The blows come quicker**: every Brawl clock is 0.7 of itself in Mayhem (divided by the skill's tuned speed).
- **The blow is the finisher.** It is done where the body stood, turned as it stood (`Grip.standsThere`), to the
  hand that struck: nothing is carried to the wielder's side. The death is put off only until the blow lands
  (4 to 7 ticks), and the hands are free 3 ticks after, so the next blow is never kept waiting. Mayhem is never
  hurried: another press is the next blow.

## The blows

| Brawl blow | Grip | Finisher | What it is |
|---|---|---|---|
| Punch | FIST | **Knockoff** | the fist held an inch from the face, trembling, and then not: the head goes clean off, away from the wielder, spinning; the body staggers back and drops |
| Punch | FIST | **Bore** | something broad (a golem, a warden, a ravager): a fist through the chest at a punch's speed (`Pierced`), and what was in the way out of the back |
| Punch | FIST | **Blowout** | something not broad: a punch too big for it, a round bite out of the top of it. The bite has the whole of the head on it and leaves a quarter of the trunk under it, so the legs stand and the hands hang on below it a moment before it drops. Of something long it goes through the middle of the back |
| Sweep | CHOP | **Chop** | the edge of the open hand from high on its own side, down through the neck and on: the head goes the way the hand went. Something with no neck gets the bite |
| Lunge | SPEAR | **Spear** | four fingers together, thumb up, driven in at the front and out of the back, the body carried up on them for nine ticks, leaning over them, and thrown off forward; the plug they drove out goes out of the back |
| Uppercut | CLAP | **Clap** | two open palms flung wide on either side of what the uppercut threw, brought together, and nothing between them after. With the other hand not free it is a punch |
| Slam | CRUSH | **Crush** or **Clap** | two fists side by side high over it and down on it: it is pressed into the ground and lies there flat; or the palms |
| Plunge | FLAT | Flatten | as ever, but it kills what it lands on |

Which of those a body gets is the client's, by its shape (`Finisher.suits`), as for every finisher. A Knockoff and a
Bore share the chances for a broad body (the Bore favoured), a Knockoff and a Blowout for one that is not.

## Shapes

- `Mayhem` (pure, `magic/kinesis/finish/`) is the choreography of all but the Bore: the pieces (head; the bite, a
  sphere `bite(Anatomy)` fitted so every corner of the head is on it and its foot a quarter up the trunk, grown 3%;
  the plug of four fingers), when each is let go and with what, the hands (`Fingers.KNIFE`, `Fingers.SPEAR`, fists,
  open palms) and what the body does (a lean, a stagger, carried, squeezed across, pressed flat).
- A Blowout's mesh is cut fine everywhere, head and arms too, so the bite has a round edge; its floor is closed
  with what was inside and the spine stands out of it (`FinishCores.crater`).
- `End.CRATER` is new.

## The meter on screen

A column three pixels wide beside the left hand's pip, filling from the bottom: dim red as it gathers, bright when
full, flickering in Mayhem (`HandPips`, `ClientChaos`, `ChaosMeterPayload` to the wielder alone). Embers rise off both
hands while Mayhem lasts.

## Debug

`/magical-debug mayhem stance | chaos <0-100> | rage | show | press <left|right|left_up|right_up>`;
`/magical-debug finisher chop|knockoff|bore|blowout|spear|clap|crush` stages one on the nearest body.

## Tests

`ChaosMeterTest`, `MayhemTest`, `TierShiftTest` (brawl_mayhem, code tier 4), `KinesisMayhemGameTests`
(`kinesis_mayhem_1..3`).
