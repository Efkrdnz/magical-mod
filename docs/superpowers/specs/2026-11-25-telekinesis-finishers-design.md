# Telekinesis finishers

A Brawl blow that kills does not simply kill: the ghost hands take the body and take it apart. Built 2026-11-25.

## What was decided

- **Always on in Brawl.** No mode, meter or stance. The kill is not predicted from damage: the game's own death is caught and put off.
- **Each creature's own matter**: flesh, rot, bone, ichor, iron, stone, slime, magma, ender, snow, plant, spirit, sculk. `finisherGore` (client) off: dust only.
- **Players: the show only.** They die at once, as ever; everyone else sees it done to their body.

## The finishers

| Finisher | Hands | Body |
|---|---|---|
| Rip | two | has a head: one hand holds the trunk, thumb and finger of the other pull the head off, spine and all |
| Flick | two | has a head: held, and a finger sends the head away |
| Squeeze | one or two | crushed until it bursts |
| Wring | two | tall: twisted opposite ways until it parts at the waist |
| Pull | two | long (spider, cow): front and back pulled apart |
| Pinch | one | small (chicken, rabbit): between thumb and finger |
| Draw | two | tall: laid over on its side in one hand, the head drawn out of the end of it between a thumb and a finger |
| Pop | one or two | has a head: hung by it from one hand that shuts all at once, then the rest is let fall |
| Split | two | tall: a hand on either side of the head, peeled in two from there down, both halves dropped |
| Snap | two | has a head: turned a little one way and then all the way the other, and dropped whole |
| Rend | two | a head and two limbs: an open palm to either side, touching nothing; lifted off the ground, spread, its limbs pulled off one after another and the head last |
| Click | one or two | a head and two limbs: lifted, and at a snap of the fingers everything comes off it at once |
| Whirl | one or two | a head and two limbs: a raised finger stirs, and it spins faster and faster until limbs, head and trunk fly off |
| Mash | one or two | anything: drawn to a point with no hand on it, kneaded into a ball in three squeezes, skin, flesh and bones showing, and let fall as one lump |
| Pierce | one or two | a chest at least 0.85 wide and 0.6 high (1.4 wide where there is no head): iron golem, warden, ravager and their like. The fist is drawn back, goes in at the front and out of the back, and comes out again; the body is turned to it and then back, so that its wielder sees through the hole |
| Toss | either | no head to be found: flicked away whole, bursts where it lands |
| Flatten | none | under a slam or a plunge |

Never the same one twice running when there is another. The server only says how many hands there are (`Grip`); which finisher is the client's, because a server has no models.

## Several at once

Whatever one punch, sweep or lunge kills dies together, up to eight (a slam still flattens). They are fanned out before the wielder, each in the order it stood from left to right and with room for its own arms; two are held nearer. One finisher is picked for all of them:

| Finisher | Bodies | Hands | What it is |
|---|---|---|---|
| Clash (favoured) | two | two, one on each | drawn apart, smashed together, drawn apart, smashed together and ground into one another between the palms until both burst |
| Knock | two, with heads | two, one on each | hung by the heads, the heads knocked together and then crushed; the bodies swing and fall |
| Mash (favoured from three) | any | two palms or a closing hand, touching nothing | drawn to one point before the wielder and kneaded into one ball, each body the side of it that it came from; one lump falls and lies there |
| Stack | two to four | a palm above, and one beneath | laid on one another like logs, pumped twice and pressed flat |
| Whirl | any | a finger, touching nothing | round where they meet, feet flung out, faster and faster, until they come apart |
| Club | three or more | one, on one of them | the rightmost taken by the legs, swung round the wielder through the others, each batted away as it is met and bursting where it lands, and thrown after them |
| Rend | any | two palms raised | all torn at once; a slime, which has nothing to pull off, goes to bits |
| Click | any | one | a snap of the fingers |

Each is its own death: its own source, loot and credit, and losing one does not spare the others. The server knows only the fan, so what drops drops at each body's own place in it.

Every body is on a stage of its own, square on to its wielder. Only two things are common to them, where they meet and the wielder's eyes, and the client tells every stage those again each frame, because the fan turns with the look. A lump gathers the faces of all of them and falls as one piece when the last is let go.

## Where it happens

One body is at the wielder's side, and it goes with them: `FinishPlace` says where, off their eyes, their look (pitch from 55 up to 35 down) and the body's size, on the right for a right hand's blow and on the left for a left one's. The stage is square on to their eyes. The server moves the real body there every tick, so loot drops where it was seen to die; the client draws it off the wielder's interpolated eyes, with the look eased over about a tick (`FinishFollow`). A wall in between brings it nearer. A wielder who is suddenly more than 24 blocks off, or whose side is outside the ticking chunks, ends it there. A player's show follows as well.

What is let go stays in the world: pieces do not follow.

## How a model is understood

1. The entity's own renderer is run once into a recorder that keeps every face it draws, layers, armour, held things and other mods' renderers included.
2. A layer that draws nothing (added to any `LivingEntityRenderer` the first time) walks the posed model as that happens and writes down each box and its part's path.
3. Each face goes to the box whose like-facing side it is nearest. "Inside which box" is not enough: the top of a breastplate is inside the head over it.
4. The surest head name any part has is the head (`PartNames`: exactly head; contains head; skull, face and the like; neck, jaw). Face parts (ears, snout, horns, mouth) go with it wherever they hang; trimmings do not count toward its size. Limbs stay stiff and kick from their joint until the death.
5. The boxes of a limb are found by name too (a sleeve's path runs through its arm), its joint is what its part turns on when that is on the box, and only limbs something was drawn of are kept.
6. `Anatomy` is four boxes (whole, core, torso, head) and the limbs; every hand place, hand size and cut is measured off it. A head that is most of the body is no head.

A renderer with no model parts (GeckoLib and others) is recorded whole and has no head, so it is tossed.

## The death

`LivingDeathEvent` at HIGHEST is cancelled, health set to 1, the body held without AI. While it is in the hands nothing hurts it (the void and `/kill` still do) and it hurts nobody. At the climax (27 ticks, 17 with one hand) the same damage source kills it: loot, experience and credit as ever. Something that buys the death back then spares it. The wielder dead, gone, or pressing again: at once. One finisher a wielder. Bosses (`c:bosses`), the dragon, the Unwaking, its clones and the training dummy are never put off.

## Switches

`telekinesisFinishers` (common, on), `finisherGore` (client, on). `/magical-debug finisher <name|any>` stages one on the nearest body and asks for it from then on; `all [name]` stages every body within 16 at once; Clash and Knock take the two nearest by themselves.
