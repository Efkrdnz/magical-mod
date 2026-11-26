# Swordhand: Telekinesis and the Sword Summoner

2026-11-25. Phases 1 and 2 are built (sections "As built"); phases 3 and 4 wait for the user. The idea was approved by the user; the numbers and the rules below are first guesses. The first
pair that is not an Authority, so it also makes a general list of pairs out of the Authority-only rule.

## The idea

The swords of a Sword Summoner float. With Telekinesis **every sword has a hand on it**: the two ghost hands fight
with the real racked weapons, grown to their size, and the rest of the formation become swordsmen without bodies.

## Who has it

A wielder of any Telekinesis rung who owns the Sword Summoner line. It grows with both, and losing either takes away
what it brought. It sits beside an Authority's set: a wielder may have both, and the wheels list both.

| Telekinesis | Sword class | Brings | Skill |
|---|---|---|---|
| T1 | Summoner | the stance: swings, cutting shots out of the air | `swordhand_cut` |
| T2 | Rider | Blade catch; the Hold, with Draw | `swordhand_catch`, `swordhand_draw` |
| T3 | Saint | The Host; Pincushion | `swordhand_host`, `swordhand_pincushion` |
| T5 | Sword God | The Long Cut | `swordhand_long_cut` |

T4 brings nothing new: its numbers grow. The skills are hidden sub-skills of the Telekinesis tier on their row, with
their own price, clock and tuning. Pincushion is the right button of a Hold whose left button comes a row sooner; until
then it is dimmed, as Crush's Clap is.

| Where | Input | Does |
|---|---|---|
| Swordhand stance | left / right | that hand's sword swings |
| Swordhand stance | scroll, a button down or sneaking | that hand takes the next weapon (sneaking, both do) |
| Swordhand stance | both, tapped | The Host, and called off again |
| Swordhand stance | both, held | The Long Cut |
| Swordhand stance | nothing | Blade catch |
| Swordhand Hold | left / right | Draw / Pincushion |

The mouse is the hands' only with the player's own hands empty, as in Brawl. Choosing the stance calls the swords if
they are not out, at Call the Blade's price. With nothing in the rack the stance says so and its buttons are Brawl's.

## The swords in the hands

- **Lent swords.** A sword in a hand or in the Host is *lent*: it leaves the formation, so Loose, One Blade and Sword
  Heart do without it, but no return clock brings it home. `SwordService` keeps a lent mask beside the away mask. A
  change of sword stance, of rack, of level, a sheathe, a logout or leaving Swordhand gives every lent sword back. It
  never forgives an away one.
- A hand takes the lowest present sword at its first press and keeps it. `SwordStance`'s caps hold: in Guard there are
  six swords in all, the two in the hands among them. The Keel keeps the sword it rides; lent swords cannot be spent.
- With one sword the left hand has none and its button is a Brawl punch. A sword that is away cannot be taken.
- **Guests** are swords that are not in the rack: caught ones and drawn ones, at most four. They are never items and no
  menu, drop or command gives one out; they end with their clock, at a sheathe, a change of level and a logout. They
  stand in a fan behind the back, join the scroll and the Host, and count for nothing else.

## Swings (`swordhand_cut`)

- The blade is 4, 4.6, 5.3, 6.1 and 7 blocks long by rung, and the hand is sized to hold it.
- Damage goes through `SwordArms.strike`, so it is the weapon's own hit, enchantments and forged element. A plain swing
  is worth 1.0, 1.2, 1.6, 2.0 and 2.6 swords by rung. `invulnerableTime` is cleared, as a flown blade does.
- `HandCombo` reads the presses as in Brawl. Alternating three is a **rising cut** (lifts), one side twice then the
  other a **sweep** (all before you), sprinting a **lunge**. A swing holds its hand for 10 ticks, a finisher 14.
- **The kind of weapon decides the swing** (`WeaponClass`, then the item's class, so other mods' weapons work):

| Kind | Button |
|---|---|
| Sword, greatsword, scythe, anything else | a cut, 120 degrees wide; greatsword and scythe 160 and half as slow again |
| Axe | a chop: narrow, 1.5 times the hit, and a raised shield is down for 100 ticks |
| Mace | a slam where it lands: a shock of radius 3 to 5, harder by how far you have fallen, as Brawl's crash |
| Trident, spear | a thrust through everything, 1.4 times the reach; kept down 10 ticks and let go, thrown 40 blocks and back |
| Dagger, claws | two cuts for one press, 0.6 times the hit each |
| Bow, crossbow | kept down, the other hand draws it (20 ticks) and lets go an arrow as long as a pillar: 64 blocks, pierces three, 9 plus Power at a full draw; a crossbow draws in 30 and pierces all. A short press is a weak shot. It takes no ammunition |

- Kinds past swords need Weapon God, because the rack takes nothing else without it.
- **Cut out of the air:** a shot inside a swing is cut in two and its halves fall. A spell is too where `GuardRule`
  would have a hand answer it, and that hand rests 40 ticks (both 100 where Guard would brace). Never a catastrophe.
- Swings break no block.

## Blade catch (`swordhand_catch`)

In the stance, with neither hand in the middle of anything: a melee blow from in front (120 degrees) is stopped between
two palms. At `LivingIncomingDamageEvent`, `HIGH`: a direct hit by the living body that deals it, not magic.

- Both bodies stand still for 8 ticks while the palms close, then the attacker is thrown back 6 blocks.
- **An armed attacker loses its blade** for 400 ticks, 60 for a player, and it is a guest. Nothing is moved: the guest
  is a *copy of the stack for drawing and damage*, while the real weapon stays in its owner's hand, hidden on clients,
  with its attack taken off by a transient modifier (a player's weapon is put on item cooldown instead). So there is
  nothing to duplicate or lose when either dies, unloads or logs out. An unarmed one is only thrown.
- 12 mana, once in 60 ticks, 30 at T5. Refused: allies, the Unwaking, a `MagicOpponentEntity` whose power is above the
  rung, and blows that bypass invulnerability.

## The Host (`swordhand_host`)

Both buttons within 3 ticks, let go within 10. Wants two swords beyond the hands' own. 40 mana, 200 ticks, clock 300.

- Every other present sword, and every guest, gets a hand of its own the size of a man's, and they go to the living
  thing looked at within 32; with none, they stand round the wielder as a rank.
- Round a body they keep a ring just past its box, turning, stepping in and out, feinting. Every 8 ticks one of them
  in turn cuts for half a sword. When that body dies they go to the next one the wielder strikes, and until then back
  to the wielder.
- **Each swing the wielder makes, they all make**, 2 ticks later, from where they stand: 0.35 of a sword each, once in
  10 ticks, so ten of them are worth three and a half swings from all sides at once.
- Each one, once, meets a shot or a blow at the wielder from its side, and is spent: that sword is away on its clock.
- Tapping both again turns them on what is looked at now; with nothing looked at, calls them home.
- One entity, `SwordHostEntity`, unsaved, as the formation is one. Where each stands is pure (`HostPose`), off the body,
  the count, the index and the game time, asked by both sides.

## The Long Cut (`swordhand_long_cut`)

Both buttons, held past 10 ticks: every sword present, the Host's and the hands' too, runs together into one blade in
both hands, raised overhead, which grows while it is held. Any number of swords will do; the number sets its length.

- Full at 100 ticks, 14 mana a second, the wielder at a third of their pace. Out of mana, or at 160 ticks, it falls.
- `charge` 0 to 1: length from One Blade's own reach to 40 blocks plus 5 a sword, so 100 with twelve; width 2 to 6.
- Let go of, it comes down along the facing in 8 ticks. Over a quarter charged it hangs for 10 ticks first and may be
  countered: `LongCutEntity`, a `CounterableSkillThreat` of code tier 4, so it goes through a raised ward.
- A body in the plane it falls through takes `SwordMath.oneBladeBlast(swords)` times 0.5 to 1.5 by charge, through
  `SwordArms.strike` with every weapon in it, and is flung to its nearer side. Allies are spared.
- **The land is cut**: a trench along the line from 4 blocks out, 1 to 3 wide and 2 to 7 deep, shallower toward the
  point, as fast as the blade comes down. `ApexTerrain` in the wielder's terrain mode, cap 2600. It stops at the tower's
  aura (`TowerGuard.clip`), and a dream or a pocket refuses the whole thing for free.
- Afterwards every sword is away on its clock and both hands rest 200 ticks.

## The Hold

- **Draw** (`swordhand_draw`): one hand holds, the other goes in and pulls a sword **out of what is held**.
  - *A creature*: it takes 30% of its health (60 at most; ordinary damage, so it may kill) and is limp for 40 ticks. Its
    sword hits for 4 + 0.8 x the square root of its maximum health (a husk 7.6, an iron golem 12, a wither 18), lasts
    1200 ticks, and does what it was:

    | Of | The sword |
    |---|---|
    | fire (blaze, magma cube, anything immune to fire) | sets alight |
    | the undead | withers |
    | the End | its cut lands on what is looked at, out to 24 |
    | poison (spiders, bees, witches) | poisons |
    | cold (strays, snow golems, anything immune to freezing) | freezes |
    | creepers | every fourth cut bursts, harming no block |
    | golems and anything over 80 health | throws what it hits twice as far |
    | slimes | what it hits bounces |
    | the rest | nothing more |

    The first row that fits, from the top. Read by tag first, so other mods' creatures answer. Once a body every 1200
    ticks. A player loses 15% and gives one that lasts 200. Figments, training dummies, conjured things and the Unwaking
    have none.
  - *Ground*: at least 12 blocks of it become **a sword made of those blocks**, held by both hands: `BlockSword`, pure,
    as `GolemPlan` is - blade, guard, grip and pommel of the best size for that many, to 30 blocks long. Both hands are
    on it, so no Host and no other sword while it is out; it swings at half the pace for 3 x the cube root of its blocks,
    and breaks after ten blows or at being put away. `HandMass.giveUp` and the golem's rules: LASTING ground falls where
    it breaks, borrowed ground and `ApexMatter` fall nowhere.
- **Pincushion** (`swordhand_pincushion`): what is held is opened out at arm's length, every free sword turns to it from
  all sides, hangs for 10 ticks, and goes in. Each is worth 1.2 swords; the body cannot move for 60 ticks (20 for a
  player) and then they all come out at once for a quarter as much again. Ground bursts, into drops where LASTING. The
  swords are away on their clocks. 30 mana, clock 160. It is not an instant kill.

## Looks

- **The hands** are steel gauntlets (`Look.STEEL`, `hand_steel.png`): plates on the back, leather on the palm, a worn
  edge. The Host's are the same, smaller, and only wrist-long.
- **The weapons** are the racked items themselves: Duskfall its real model, another an extruded item model held at the
  grip (the formation's flat icon is not enough at seven blocks long). A drawn creature's sword is a blade wearing that
  creature's own skin, taken off its renderer as the finishers do (`CorpseRecorder`); ground's is its own blocks.
- **The cut** is one program, `rendertype_swordhand`, at `AFTER_LEVEL` over `RendScene.frame()`, so it works under a
  shader pack. A swing leaves a thin slit of bent air along its arc, lit along one lip and dark along the other, gone in
  6 ticks. The Long Cut **cuts the picture**: for 16 ticks everything on one side of its plane is drawn slid along it,
  and then the two halves of the view come together with a jolt. Steel and bent air and nothing that glows, as the
  school's own rule is (`SwordSteelOnlyTest`); impacts are `SwordImpacts`' vanilla particles.
- **Motion** (`BladePose`, pure, in the wielder's frame): drawing from over the shoulder, wind-up, cut with
  follow-through, the two sides mirrored, guards between swings that differ by kind of weapon, the palms' clap of a
  catch, the two-handed raise whose arms shake with the weight, the draw out of a body with the resistance of it.
- **Finishers**, only from a Swordhand blow: SHEATHE (one cut; the hand sheathes slowly, and only then does the body
  slide apart along it), QUARTER (two crossing cuts, four pieces), and HEDGEHOG (the Host goes in one by one, then out
  together), the last for one or several. They cut the recorded faces by a plane: `CorpseMesh` gains a clip with caps.
- **Sounds** from `scripts/synth-kinesis.py`: a draw, three weights of swing, a shot cut, a clap on steel, the Host's
  shuffle and its unison, the long blade's growing hum, its fall, the trench, the sheath's click.

## Pairs in general

`HandAuthority` becomes `HandBond`: SPACE, SOUL, SOUND (as they are: the last rung and that Authority) and STEEL (the
first table above). A bond says which of its skills a wielder has from their rung and the other half's own level.

- `KinesisService.bonds(state)` answers the set held; the nullable Authority in `HandStance` and `KinesisHold`
  (`isKnown`, `known`, `pick`, `step`) becomes that set, and a stance, a Hold and each Hold button name a bond and what
  they ask of it. Nothing of Rend, Reap or Resound changes for their wielders.
- `PlayerMagicState.syncHandSkills` also runs when a class is taken or lost. Sword rungs are read by
  `SwordService.rung(state)`, which both sides can ask.
- A player holds one Authority, so the wheels grow to five stances and seven Holds at most. `HoldWheelLayoutTest` is
  widened to what it does not cover of that.
- **Found, not told:** the first time both halves are held, one line in chat and a chime name the pair. In the codex the
  rung's list shows each pair not found as a blank row without a name. The pairs found are saved by name on
  `PlayerMagicState`, and they are all that is saved here.

## Build

| Phase | What |
|---|---|
| 1 | `HandBond`; lent swords; swings by kind of weapon, scroll, cut shots; the gauntlets, the slit, `BladePose` |
| 2 | Blade catch, guests, The Host |
| 3 | The Long Cut and the cut picture; Draw (creature and ground), Pincushion |
| 4 | The three finishers, the pair's chat line and codex rows |

- Server in `magic/skill/kinesis/steel/`; pure cores in `magic/kinesis/steel/` (`WeaponSwing`, `HostPose`, `BladePose`,
  `LongCut`, `BlockSword`, `DrawnSword`); client in `client/swordhand/`. The bond's skills join `KINESIS_SKILLS` and
  `SUB_SKILLS`; network version 28; `CodexButtonRangeTest` again.
- Debug: `/magical-debug swordhand stance | host | cut <charge> | draw | catch`.
- Tests: the pure cores; `HandBondTest` (every row of the first table, each half taken away again, both sets at once);
  game tests for lent swords coming home on every way out, a return clock not touching one, a catch leaving the real
  weapon where it was when either side dies, a guest never becoming an item, a swing landing exactly the weapon's hit
  times its rung, the trench inside its cap and given back when BORROWED, ground's sword not copying blocks. Then
  captures of each, a review by another reader, and the merge, as Resound was.

## As built: phase 1

- Standing in the stance, both hands take a sword at once (the right the lowest), not at their first press.
- `swordhand_cut` costs 4 mana (a resolve floors mana at 4); a Flurry is 14 ticks long, its hand back where it began.
- The grip is 1.1 + 0.35 blades from the eye when a swing lands, so at Tier 5 a blade reaches 10.5 blocks. Further out
  than first written: nearer, the pommel of a blade that long is the whole view.
- A press on a hand whose pole is out calls it back. A pole strikes on the way out and again on the way home.
- The slit is seen for 9 ticks, and is a ribbon turned to the eye along the path of the point, not only the sheet the
  blade swept: whoever swings sees that sheet edge-on. The two sides of the picture slide past each other along it. A
  thrust leaves a ring. No finisher of its own yet: a killing blow goes to no finisher.
- Weapons are lit as if half from above: a flat picture stood on its edge is turned from both of the world's lights.
- A cut meets a spell exactly as Guard would, so it may end a Thunderclap or an Air Shatter as Guard may.

## As built: phase 2

- **The Host meets blows and shots only while it stands round its wielder.** Sent at a body, it does not: attack or
  guard is the choice both buttons make. With nothing looked at it comes home, and told so again at home it goes away.
- Both buttons cancel the first swing that had begun, and it is not given back. Held past 10 ticks they send the Host
  too, until there is a Long Cut.
- A rank round its wielder lies flat at a third of the body's height with its edges along the ring, or from over it each
  sword was a line. Its slits are finer sampled than a hand's, for a short arc drawn in few pieces has corners.
- A catch takes a weapon only if it is not drawn (no bow, no crossbow) and its owner is not already without one. A catch
  cut short gives it back. A mob that takes up another thing has lost nothing. Only its attack is taken off: what
  enchantments add to a mob's blow stays.
- What an opponent must be above to be beyond a catch is its difficulty less one, with its cast boost, against the rung.
- Guests do not ask for Weapon God. When four are there and all are lent, a fifth is not one.
- Another weapon put in the socket of a sword that is in the Host ends the Host: it would swing what nobody has.
- A trident that meets a swing or the Host is struck down where it is, and its owner may fetch it.
- Debug: `/magical-debug swordhand stance | host | catch | press <gesture>`. Network version 29.

## As built: phase 3

- The blade hangs 10 ticks only over a quarter charged. Its grip is further from the eye than One Blade's and its guard
  small, or the two were the whole view. It is dull steel tinted along its length by the swords in it, and nothing glows.
- Both buttons let go within 10 ticks are the Host; the Long Cut begins after that. Stopped before it falls (a hand
  broken, a stance, a sheathe, a death, another level), it gives every sword back.
- The picture is drawn apart only for whoever stands near the plane. From beside it the plane is a sheet, so there it is
  the slit of a swing, as long as the blade.
- A drawn sword is a stack of its own (`DrawnSword`) with what it was out of as a component. Its edge is turned to the
  side, or it was a line from over the hand.
- Draw takes the creature's health as it comes free, at 15 ticks, and the sword is out even if that was the end of it.
- A ground sword is held as a Swordhand weapon of kind `GROUND`.
- Debug: `/magical-debug swordhand hold | ground <blocks>` too. Network version 31.

## As built: phase 4

- SHEATHE is for one armed hand with an edge, QUARTER for two, HEDGEHOG for the Host. A mace, a bow, a bare hand or a
  straight fist finishes as Brawl does. `/magical-debug finisher <name>` asks for one by name.
- A sheathed blade is cut off at the fist by clipping its quads, so there is no scabbard to draw. It stops a thumb short,
  clicks, and a ring bends the picture at the fist.
- Both hands cross their blades small (a fist at full size so close is a wall), then each draws back and comes down; each
  cut leaves the slit of a swing. Blood is kept thin, or the four pieces could not be seen.
- The Host's body stays where it was struck down instead of being brought before the wielder; the Host neither expires
  nor guards until it is over. A sword goes in 40% of its length: any deeper and only fists were seen.
- Nothing else of the wielder's strikes a body that is being finished: Rain's swords fell on it.
- The four pairs are told of in chat, once, with a chime, and the codex's blank rows are for the ones that were not.
- Network version 33.

## Left out, on purpose

- Parrying by a timed press: a swing that meets a shot already is one, and Resound's Snap owns the timing.
- Swords out of cracks in space: that is a Sword and Space pair, if it is wanted.
- The other pairs pitched with this one (Blood, Spell Creator, Sharpshooter, Divinesmith; Sword with Blood, Sound, Soul):
  in the roadmap, not yet approved.
