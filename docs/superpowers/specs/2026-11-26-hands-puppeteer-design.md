# Puppeteer: Telekinesis and the Authority of Mind

2026-11-26. The idea was approved by the user, who asked for it to be physical: no illusions and no mind games.
Nothing is built. The numbers and the rules below are first guesses. It replaces everything the roadmap had under Mind
(Shadow Play, the silences, Steal the thought, the Curtain).

## The idea

**Ten real strings, one to a finger.** They hook, pull, hold and cut. What is strung can be worked as a puppet, what
runs into a tight string is cut by it, and the ground itself can be strung up into a giant. Nothing here is imagined or
believed: every string is in the world, can be seen by everybody and can be cut by anybody.

## Who has it

A wielder of `telekinesis_5` who holds the Authority of Mind: `HandBond.MIND("authority_of_mind", ...)`, found, told of
and lost as the other Authority pairs are. It uses nothing of what that Authority does today.

| Where | Input | Does | Skill |
|---|---|---|---|
| Puppeteer stance | left / right, tapped | that hand's next finger throws a string | `puppet_string` |
| Puppeteer stance | left / right, held, a body strung | that hand works its puppet | `puppet_work` |
| Puppeteer stance | left / right, held, none strung | all five strings at once, in a fan | `puppet_string` |
| Puppeteer stance | scroll, a button down or sneaking | reel in / let out (sneaking: both hands) | - |
| Puppeteer stance | left / right, sneaking | that hand lets go of all of its strings | - |
| Puppeteer stance | both, tapped | Cat's Cradle | `puppet_cradle` |
| Puppeteer stance | both, held | The Great Puppet | `puppet_giant` |
| Puppeteer Hold | left / right | Hang / Knot | `puppet_hang`, `puppet_knot` |

As in Brawl the mouse is the hands' only with the player's own hands empty. Tapped is let go within 10 ticks, so a string
is thrown as the button comes up; both is within 3, as in Resound and Swordhand. While The Great Puppet stands, the
buttons are its own.

| Skill | Mana | Clock (ticks) |
|---|---|---|
| `puppet_string` | 2 a string | 4 |
| `puppet_work` | 6, then 4 a second | 20 |
| `puppet_cradle` | 35 | 120 |
| `puppet_giant` | 180, then 8 a second | 3600 |
| `puppet_hang` | 14 | 40 |
| `puppet_knot` | 10 | 20 |

## Strings

- **Thrown** 32 blocks along the aim, there in 4 ticks, cut short by `TowerGuard.clip`. The fingers go forefinger to
  thumb, and a sixth throw takes the oldest one back.
- **They hook** what they meet: a body, a block's face, or an item (which is simply brought to hand). A miss hangs in the
  air 10 ticks and comes back.
- A string is two ends and a length. An end is a finger, a point of a body (how high up it and which way round, in its
  own facing), or a face of a block. Its length is what it was as it hooked, at most 40; scroll changes it by 2 a notch.
- **Who comes to whom is by weight.** A string pulled short brings the lighter end: a body under 100 health comes to the
  wielder; a block, a boss or anything over 100 health takes **the wielder to it**. So a string into a ceiling is
  something to swing on, and one into a dragon is a ride.
- A hooked body may go where it likes inside its string's length, and is brought up short at the end of it. Each string
  in a body takes 10% of its pace, so ten of them hold it fast (a player never below a quarter of theirs).
- **They are cut.** A string breaks at 12 damage. A blow with an edge or with shears does half of that whatever its
  strength, and fire or an explosion at any point of it does all of it. A player cuts with a swing that passes within 0.4 of
  one in reach; a mob that is strung strikes its string once in 40 ticks. A spell that would be let through a Guard goes
  through a string.
- A string ends when either end dies, leaves the level or goes 48 away, and all of them with the stance, the rung, the
  Authority, the wielder's death and a logout. None is saved. A wielder has ten on the fingers and eight knots.

### A tight string is a wire

- Taut is at 97% of its length or more, with both ends held: between a finger and what it hooks, or between the two ends
  of a knot. The wielder makes one by pulling or stepping back.
- A body that crosses one, or is crossed by one, faster than 0.2 blocks a tick is cut: 6 + 30 x speed, at most 24, once
  in 10 ticks, the direction through it and the plane of the crossing kept. Never a body the string is in, nor an ally.
- **One killed by it falls apart along the line** (`Finisher.SEVER`): it dies at once and only the show is played, as it
  is for what a slam kills. `FinisherPayload.Body` grows the plane.
- A shot that meets a wire is cut in two. Plants and cobwebs on it break; nothing else of the land does.

## Puppets

Held on a body that is strung, the nearest to the aim if there are several, the hand goes up 5 above it and turns palm
down, and the strings run from its fingers to the body's limbs and head. It is lifted onto its toes and is a puppet until
the button is up.

- It goes where the wielder looks, at 1.6 of its own pace, over steps of a block and down any drop, on its strings.
- It turns on the enemy nearest the aim within 6 of it, or on whatever strikes it, with **what it has**: a blow of its
  own at 1.5 times, a shot for one that shoots (at the wielder's aim), and for a creeper nothing until it is jerked.
  Something with no attack of its own is swung bodily: 4 + 0.5 x the cube root of its health. All of it is billed as the
  wielder's, so the kills are theirs.
- **Jerk**, letting go while sneaking: every string goes tight at once. It is snatched 3 up and thrown down for 12, a
  creeper goes off where it stands, and what dies of it dies by **Unstrung**.
- Let go of otherwise it hangs 20 ticks and stands there, still strung.
- **Refused**: allies, bosses (`c:bosses`), the dragon, the Unwaking, a `MagicOpponentEntity`, a training dummy, what
  anybody made (`CasterOwned`), and anything over 200 health. All but the allies can be hooked; none can be worked.
- **A player** is a puppet for 40 ticks, and then not again for 200. Their own client moves them where the strings do
  (`client/puppet/`), because a server cannot move a player; they may still look, cast and cut.
- The mob is kept still by its AI being taken as Reap takes it (`SoulRules`' way, with a mark of its own so a load gives
  it back), and is moved by the hand. Two hands, two puppets.

## Cat's Cradle

Both hands come together, part, and a web of wire is between their fingers: six wide, five high, a finger's gap between
the lines. It is shoved 14 blocks along the aim in 10 ticks and snaps. Strings on the fingers are let go of first.

- A body in it takes 5 lines of 5 each, as one hit. One killed by it is **diced** (`Finisher.DICE`): two planes each way,
  nine pieces, all at once. At most three bodies are shown so; more than that are severed.
- A shot or a spell in it is cut as Swordhand's swing would (`GuardRule`; the hands rest 40, or 100 where Guard braces).
- Leaves, plants, cobweb, ice and glass in it come apart (hardness to 0.5), through `ApexTerrain`, at most 600. Anything
  harder stops the lines of the web that meet it, so a doorway dices what is in the doorway.

## The Great Puppet

Both buttons held past 10 ticks: every string goes into the ground in front and the ground comes up on them. It is the
showpiece, and code tier 4 (Tier 5).

- **Made** over 60 ticks from a disc of 12 round a point 14 ahead, as deep as it takes: up to 2800 blocks, a hollow
  figure to 30 tall (`GiantPlan`, pure; `GolemPlan`'s measuring with a thicker limb and an empty trunk). With under 120
  blocks it does not rise and bills nothing. `ApexTerrain` in the wielder's mode: LASTING leaves the hole, BORROWED lends
  it, COSMETIC copies and takes nothing.
- It hangs from **two hands in the sky**, each 14 blocks long, 10 above its head, on twelve strings: one to the head, one
  to the trunk, three to each arm and two to each leg.
- The gathering is the counter window (`CatastropheEntity`, offered once, and an answer **acquits** that defender). One
  in a dimension at a time by `ApexService.admit`. Let go of before it stands, the ground goes back down.
- 400 ticks. It faces as the wielder does and wades after them when they are over 24 away, 0.35 a tick, trampling.

| Input | It |
|---|---|
| left / right | brings that fist down at what is looked at, to 40 from its shoulder: 38 in the middle of a shock of 7, the ground dented (cap 220 a blow) |
| left / right, held, a body there | closes that fist on it and throws it where the wielder looks as the button comes up |
| both, tapped | stamps: 24 over a radius of 12, everything loose thrown 6 up |
| both, held 20 | falls on its face: 60 along 30 blocks ahead of it, and that is the end of it |

- **Its strings are cut** as any are, at 20 damage each, with a hit box to each (a multipart entity). All of a limb's
  gone and the limb hangs; eight gone, or the head's and the trunk's, and **it comes down on whatever is under it**, for 40.
- However it ends its blocks fall: LASTING as a heap of real ones through `ApexTerrain` and at most 200 falling blocks;
  borrowed ground and `ApexMatter` go back or fall nowhere. A dream and a pocket refuse it; it may not touch the tower's
  aura, and does not walk in.
- Its wielder stands where they like and may be struck: at their death it comes down.

## The Hold

- **Hang** (left): what is held is let go of on strings from over it.
  - The strings run to a ceiling within 24, or else to a hand that stays there in the air, 8 up.
  - *An enemy* hangs, turning slowly, for 200 ticks (a player 40): it may not walk, and it may still shoot and cast.
  - *Sneaking*, a body that may be a puppet is a **sentry**: for 600 ticks it is worked by nobody, fighting any enemy of
    the wielder within 10 of where it hangs. At most three, and never a player.
  - *Ground* is a **hung boulder**: for 600 ticks it waits, and its string goes as an enemy walks under it.
- **Knot** (right): a string is tied between what is held and what is looked at within 24, body or block, as long as the
  two are apart, and what was held is let go. 400 ticks, 60 for a player. Tied to a block is a leash; tied to a body, the
  two drag one another, and the string between them is a wire. Looked at nothing, and with two bodies held, they are tied
  to one another.
- **A boulder** (`BoulderEntity`) is held ground that has been let go of by these two and stays in one piece: it falls,
  rolls to rest, can be taken up again, and drags what is knotted to it. It crushes what it lands on by its size. At its
  end its blocks fall as a ground sword's do: `HandMass.giveUp` and its rules; borrowed ground and `ApexMatter` fall
  nowhere.

## Looks

- **The hands** (`Look.PUPPET`, `hand_puppet.png`): pale wood, jointed, with a brass thimble on every finger and the
  string coming out of it. `Fingers` has the last three fingers as one; it grows to all five, one by one, and the hands
  that use `others` keep their look.
- **A string** (`rendertype_strand`, drawn at `AFTER_LEVEL` so that a pack does not lose it): a ribbon turned to the eye,
  never under a pixel wide. Loose it sags (`StrandCurve`, pure), tight it is straight and lit along its length by a light
  that runs the way it was pulled. Plucked, hooked or cut, a wave runs along it and dies. A wire has a line of bent air
  each side of it, as a slit has.
- **Cut** ends spring back in a curl to the finger. A thrown one has a brass weight on its end.
- **Limbs bend.** The strings of a puppet are seen on its limbs and head, and the limbs go where they are pulled: the
  body is recorded as it is drawn, every frame (`CorpseRecorder`), and what is of a limb is turned about its joint
  (`Anatomy.Limb`) and hung. Which limb a string is in is the client's to say, by shape, because a server has no models;
  a body without limbs is pulled about whole. At most six are drawn so, the rest as they are.
- **Motion** (`PuppetPose`, pure, in the wielder's frame): the flick of one finger, the fan of five, reeling fist over
  fist, the palm-down working hand whose fingers walk as the puppet walks and curl for its blow, the jerk, the weaving and
  shoving of the Cradle, both hands plunged to the wrist for the Great Puppet and then raised, working it.
- **The Great Puppet** is drawn block by block from its plan, part by part, with `GiantPose` (pure, asked by both sides):
  it comes up crouching, shedding crumbs, and a step or a blow is felt (`ApexQuake`). Its sky hands are the wielder's own,
  a moment behind, with cloud round the wrists.
- **Cut bodies**: SEVER and DICE clip as Sheathe does (`Slice`, `CorpseSlicer`). **UNSTRUNG**: the body is drawn up by
  every limb at once, hangs a moment with its head down, and comes apart at each joint as the strings let go, one by one
  (`End.LIMBS`). New finishers are appended.
- **Sounds** (`scripts/synth-kinesis.py`): a flick, a hook, reeling, a string taking the strain, a wire's note, its cut,
  a snap, the jerk, the Cradle's weave and its dice, the ground torn up on strings, the giant's step.

## Rules it keeps

- Allies are spared by everything (`KinesisService.spared`), and never hooked.
- A wielder is moved by their own client: a string to a block is a length round its anchor, which that client keeps to
  (`keepAloft` on the server, and the fall it ends is forgiven as a Brawl plunge's is).
- Nothing is carried out of ticking chunks (`KinesisService.within`), and nothing is moved that Telekinesis may not.
- One body is worked by one wielder at a time; hooks of several are allowed.
- What is in a finisher is not hooked, worked, cut or hung (`FinishService.has`).

## Build

| Phase | What |
|---|---|
| 1 | The bond, the stance; strings (hook, reel, swing, cutting them), wires, SEVER; the hands, `rendertype_strand` |
| 2 | Puppets, limbs that bend, Jerk with UNSTRUNG; Hang and Knot with boulders |
| 3 | Cat's Cradle with DICE; The Great Puppet |

- Server in `magic/skill/kinesis/puppet/` (`StringService`, `WireCuts`, `PuppetService`, `CradleService`, `PuppetPowers`);
  pure cores in `magic/kinesis/puppet/` (`Strand`, `StrandCurve`, `Wire`, `PuppetPose`, `CradleWeb`, `GiantPlan`,
  `GiantPose`); entities in `entity/puppet/`; client in `client/puppet/`.
- A strand is no entity. `StrandsPayload` sends a wielder's whole set to whoever is near when it changes, and where each
  end is now both sides read off the body or block it is in. The Cradle, the boulder and the Great Puppet are entities,
  unsaved; a boulder of LASTING ground gives its blocks back where it is as the level is saved.
- Tests, pure: the sag and its length, who comes to whom, when a string is a wire, the crossing of a moving box and a
  segment, the plane it was crossed in, the web's lines, the giant's plan (whole, hollow, in one piece, its count) and
  that both sides' pose is one function. In game: a hook and a reel, a swing that ends no fall, a wire that cuts once and
  spares what it is in, a worked husk that strikes another and gets its mind back (also across a save), a player let go
  at 40 ticks, a knot that drags, a boulder whose blocks come back, a giant with its strings cut, and nothing left held
  after a death, a logout and a stop.
- Network version: one past whatever the main folder is at then.

## As built: phase 1 (2026-11-26)

- The bond, the stance, ten strings; tap, fan, let go, reel as above. One hidden sub-skill, `puppet_string`, carries a
  throw's mana and clock; a string costs nothing while it is in something.
- No player is moved by the server: a wielder swinging is moved by their own client (`PuppetSwing`), and a hooked
  player is tethered through `KinesisService.impel` as every other kinesis hold does.
- What cuts a string, the wire and SEVER as specced. A wire spares only the body that string is in, so a body reeled
  through the wielder's other strings is cut by them: that is kept as a combo.
- After review: a body taken into a finisher drops out of every string and no wire touches it; a client forgets a
  wielder's strings 10 ticks after it last saw them, and a cut end whose body is gone is not drawn.
- Network version 36. Phases 2 and 3 wait for the user.

## As built: phase 2 (2026-11-26)

- Three more hidden sub-skills, all T4: `puppet_work` (6 mana to take one up, two thirds of it again each second it is
  worked), `puppet_hang` and `puppet_knot` (the Hold's two buttons). Every number is in the pure `Puppetry`.
- **Puppets** (`PuppetWork`, `PuppetFight`): as specced, with one change found in testing. A puppet goes to the first
  body the wielder's look meets, not to the ground behind it; otherwise looking at an enemy sent the puppet straight
  past it. A puppet is never worked further than its strings reach. The hand over it turns palm down with the fingers
  working (`PuppetPose.worked`, acts WORK, TUG, SLACKEN, JERK); the body keeps the one string that went into it.
- **Limbs** are bent on every client from what the payload says is done to the body (`PuppetWorkPayload`, `TiesPayload`):
  a render-state modifier (`PuppetLimbs`) and a mixin after `setupAnim` (`LivingEntityRendererMixin`). The limbs are
  found by name (`PartNames.limbOf`, `ModelPartAccessor`), so another mod's mob bends too if its parts are named arms
  and legs. Worked, the arms go up and out on the strings, the head hangs and the knees lift in turn; hung, it kicks;
  jerked, it is flung (`LimbSwing`, pure).
- **Jerk**: 3 up over 5 ticks, down over the next 4, 12 damage, and the strings come out. A full-health husk lives
  through it, so it is a finisher for what is already hurt. **UNSTRUNG** (`Grip.STRUNG`, `End.LIMBS`): the body is
  lifted, turned head down, and its limbs pop off one after another before it goes.
- **Hang, sentries, boulders, knots** (`Ties`, `PuppetPowers`, `BoulderEntity`) as specced. A boulder keeps what it
  was made of in its save. At its end it lets fall only the blocks marked kept (LASTING ground), so borrowed ground
  and `ApexMatter` give nothing. Its crush is a falling-block hit, not billed to the wielder.
- Not built from the test list: a puppet across a save is given back its mind by `PuppetWork.joined`, but no game test
  saves and reloads; a player puppet is untested in game (a fake player gets no client).
- Network version 38.

## As built: phase 3 (2026-11-26)

- Two more hidden sub-skills, granted with the pair: `puppet_cradle` (T4: 35 mana, cooldown 120, damage 25) and
  `puppet_giant` (code tier 4: 180 mana, then 8 a second, cooldown 3600, damage 38, duration 400). Both buttons are
  read by `StringService`: tapped within 3 ticks is the Cradle, kept down together for 10 is the Giant.
- **Cat's Cradle** (`CradleWeb`, pure, which both sides ask; `CradleEntity`, never saved): as specced. The web is held
  0.9 ahead of the eyes and its middle 0.95 above them, so its lowest line runs just over the ground at the feet. Each
  line is 13 points and each point stops on its own where it meets something harder than glass, so a web thrown at a
  pillar wraps it and goes on round it; the stops are synced as one string so every client draws the same snag.
  Frail blocks it meets are cut out of its way through `ApexTerrain` (cap 600). What it kills, the first three, dies by
  **DICE** (`Finisher.DICE`, `Grip.WEB`, `End.SLICES`, `FinishService.Way.WEB`): `Sliced` cuts the body twice across and
  twice up and down at once, square to the way the web went, nine pieces shoved after it (`FinishScene.WEB_PUSH`);
  the rest die by SEVER along the one line that met them. The hands spread the web and shove it (`PuppetAct.CRADLE`).
- **The Great Puppet** (`GiantPlan` and `GiantPose`, pure; `GreatPuppetEntity`, a `CatastropheEntity`, never saved;
  `GreatPuppetService` the buttons while it stands): as specced. The figure is a hollow `GolemPlan` of the six parts,
  as tall as the ground taken allows (30 from 2800 blocks; under 120 nothing rises). The ground is taken through one
  `ApexTerrain` session in the wielder's terrain mode, top layer first; letting go of either button in the gather
  gives it back at once. It hangs on twelve strings from two sky hands 10 above its head (`PuppetHandsRenderer.giants`),
  turns to the wielder's facing 4 degrees a tick and wades after them past 24 blocks. Its blows are `GiantPose.Action`
  (SLAM, GRAB, THROW, STAMP, FALL), each with its own length and the tick it lands; a slam dents the ground (cap 220).
  Strings wear from shots and threats that cross them and from blasts. Every block is drawn as itself by
  `GreatPuppetRenderer`, flying up out of the disc in the gather. At its end, in LASTING, the kept blocks (never
  borrowed ground or `ApexMatter`) come down as a heap and at most 200 falling blocks; in BORROWED the ground comes back
  on the usual clock; in COSMETIC nothing was taken.
- A giant the wielder cannot pay for refuses before any ground is touched (`message.magical.apex.beyond_pool` when the
  price is over the whole pool, which it is for a default pool of 100).
- From review: a carve the world refuses (a claim, the token buckets) is not counted as taken, so it is never heaped
  twice; a gather let go of gives every block back at once, past the buckets; a giant whose cast is ended from outside
  (`apex clear`) or a server stopping (`GreatPuppetService.settleAll`, before the apex state is dropped) settles what
  it owes first; a frail pane the web could not cut stops it; only bodies it killed count against the three it dices.
- Not built: a player striking a string by hand (`GreatPuppetEntity.strike` exists, nothing calls it yet), and the
  ready hands are still drawn beside the wielder while the giant's hands are in the sky.
- Tests: `CradleWebTest`, `GiantTest`, `DicedTest`, `PuppetSpectacleGameTests` (`kinesis_puppet_9..12`: the web cuts and
  dices, the giant stands and comes down when eight strings are cut, the ground comes back when it is let go of).
  Debug: `/magical-debug puppet cradle | giant [slam|stamp|fall|cut <n>]`, `/magical-debug finisher dice`.
- Network version 39. All three phases are built.

## Left out, on purpose

- Anything from the Authority's lies, belief or dreams, and any control of another player past two seconds.
- Puppets that stay for good: that is a summoner's kit, and Soul has the golem.
- Strings as a block or an item.
