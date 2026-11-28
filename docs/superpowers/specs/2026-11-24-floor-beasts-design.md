# Floor Beasts: the list and the ranks

Draft, 2026-11-24. Real animals, each with one magical rule, in five ranks. They live on the tower
floors. **Out of scope for now:** spawning, which floor holds what, drops, the portal.

## Rules every beast follows

1. **One rule each**, taken from something the real animal does.
2. **The answer is on its body.** What it can do, and how spent it is, can be seen by looking.
3. **A rank adds a move, not only numbers.** Someone who knows the Dire can tell in five seconds that
   they are facing an Ancient.
4. **The answer never disappears.** What beats the Feral still works on the Apex; it is only harder
   to reach. No rank is simply unbeatable.

## The five ranks

Called ranks because Tier is a skill's, Grade is a circle's and Level is a player's.

| | I **Feral** | II **Dire** | III **Elder** | IV **Ancient** | V **Apex** |
|---|---|---|---|---|---|
| In one line | The animal, with one spell | The rule in full | It changes the ground | It reacts to you | It changes the fight |
| Size (× the animal) | 0.9 | 1.2 | 1.7 | 2.4 | 3.5 |
| Health (base) | 40 | 80 | 150 | 280 | 500 |
| Heavy hit (base) | 6 | 12 | 20 | 30 | 45 |
| Move speed | ×1.0 | ×1.1 | ×1.2 | ×1.35 | ×1.5 |
| Warning before a heavy hit | 30 ticks | 24 | 20 | 16 | 12 |
| Resists its own element | 0% | 25% | 50% | 75% | **immune** |
| Holds (root, sleep, polymorph, exile) last | full | full | half | quarter | none |
| Defence | none | none | one habit (armour, pool, guard) | **reacts**: a dodge or an answer, on a cooldown | reacts several times, until spent |
| Signature | none | none | none | none | **apex**: goes through wards, needs a Tier 4+ answer |
| Look | dull, one part | second part, eyes lit | markings glow | everything glows, matter falls off it | crown part, its element around it always |
| Name colour | grey | white | blue | violet | gold, lettered |

Sizes in the table are the default; a beast's own entry wins where it gives one.

Against the player's numbers: health is fixed at 20 and the default barrier is 180, so about 200 to
spend. A Feral's heavy hit is 3% of that and an Apex's is 22%. The Ascendants run 180-560 health and
14-29 melee, so an Apex beast stands beside an Ascendant and the ranks below Ancient do not.

**Role** multiplies the base, so a pack of wolves is not a pack of bears:

| Role | Health | Damage | Beasts |
|---|---|---|---|
| Brute | ×1.6 | ×1.2 | Ironclad Bear, Gravetusk Boar |
| Hunter | ×1.0 | ×1.0 | Ashmane Lion, Tidemaw Crocodile, Deepcoil Serpent |
| Stalker | ×0.6 | ×1.3 | Glass Mantis, Rimeplume Owl |
| Caster | ×0.8 | ×0.9 | Mirror Crane, Lantern Moth, Hourglass Widow |
| Pack | ×0.5 | ×0.7 | Thunderhorn Wolf, Pallbearer Crow |

**Weakness** is ×1.5 at every rank and never shrinks.

All numbers are first guesses to be tuned in play.

## How resistance works

The mod has no lightning attribute to resist (`MagicAttribute` has FIRE but nothing for lightning),
but every skill already carries `SpellNature`s for the Space laws. A beast's element is a set of
natures, plus a school where natures cannot say it (Soul, Dark, Spatial). A spell of several natures
is averaged over them, as the Space laws already do. Vanilla fire and lightning damage count as
COMBUSTION and PLASMA. A MYTHIC skill is resisted only by a beast whose element names its school.

Almost no player skill is PLASMA today (Fallen Sun is the one written exception in `SpellNatures`),
so lightning immunity mostly matters against vanilla lightning and other Thunderhorns; **fire
immunity is the one players will feel.** Lightning skills added later would work here unchanged.

## One model per beast

Each beast is one Blockbench model whose parts are named by the rank that shows them (`horn_2`,
`plate_3`, `crown_5`), one texture and one glow texture. The rank sets the base of vanilla's `scale`
attribute, so the hitbox, reach and step height grow with the picture (a status that resizes a body
is a modifier on top and keeps working). Twelve models, not sixty.

## Ages

Built for the Thunderhorn, 2026-11-27 (names as written, the Apex at every age, generated placeholder
coats). **Rank is how strong a beast is; age is how it fights.** A second, smaller axis
beside the rank: a young beast leans on its body (fast, hard-hitting, quick to strike again, weaker
magic), an old one on its rule (slow, softer blows, stronger and more frequent magic). Every beast
has the three ages; the rank tables above are untouched by them.

| | **Yearling** | **Prime** | **Grizzled** |
|---|---|---|---|
| In one line | All body | The rank as written | All rule |
| Move speed | ×1.15 | ×1 | ×0.85 |
| Physical hits (bite, charge, dash, swipe) | ×1.15 | ×1 | ×0.85 |
| Physical clocks (bite, dash, streak, dodge, charge) | ×0.9 | ×1 | ×1.1 |
| Spell hits (bolts, strikes, arcs, trails, signature) | ×0.85 | ×1 | ×1.15 |
| Spell clocks (cast cooldowns, gauge refill) | ×1.1 | ×1 | ×0.9 |
| Health | balances the trade (below) | ×1 | balances the trade |
| Size, on top of the rank's | ×0.92 | ×1 | ×1.05 |
| Name | "Yearling Elder Thunderhorn Wolf" | no word | "Grizzled Elder Thunderhorn Wolf" |

### Four rules

1. **An age never adds or removes a move.** The moveset is the rank's (rule 3 of the list above:
   someone who knows the Dire can tell in five seconds that they face an Ancient). Age moves numbers
   and habits only.
2. **An age never touches what the rank owns**: the warning before a heavy hit, resistance to the
   element, how long a hold lasts, whether its spells go through wards, its level for Telekinesis's
   kill check. A Grizzled Feral is still a Feral.
3. **An age is a trade, not a buff.** Its threat stays the Prime's (below), so rank stays the one
   difficulty dial and floors keep choosing ranks, not ages.
4. **The age is on the body** (rule 2), on channels the rank and the gauge do not use: size within
   the rank, coat, posture and pace. The gauge stays the gauge.

### Health balances the trade

Each beast declares its **physical share** `s`, 0..1: how much of its damage is body rather than rule.
Its threat is health times damage rate, and an age's damage rate is

`rate = s × (physical hit / physical clock) + (1 − s) × (spell hit / spell clock)`

so its health factor is `1 / rate`, and the threat of every age is exactly the Prime's. Health
therefore moves with the beast's nature: an old **bear** (body-heavy, `s` = 0.75) has lost its blows
and keeps more hide (×1.11), while an old **wolf** (rule-heavy, `s` = 0.35) has more magic than ever
and is frailer for it (×0.91). Move speed and size are outside the formula: they are how it fights,
and they make a Yearling harder to pin and a Grizzled easier to catch.

For the Thunderhorn, `s` = 0.35 (the bite and the dash against bolts, strikes, arcs, trails and the
Overcharge):

| | Yearling | Prime | Grizzled |
|---|---|---|---|
| Physical rate | 1.278 | 1 | 0.773 |
| Spell rate | 0.773 | 1 | 1.278 |
| Damage rate (`s` = 0.35) | 0.949 | 1 | 1.101 |
| Health factor | ×1.053 | ×1 | ×0.908 |
| Elder health (75 at Prime) | 79.0 | 75 | 68.1 |

### Habits

Age also sets what the beast prefers to do, through its AI's choices rather than new moves:

- **Yearling** closes in: it chases to bite range, prefers the bite, dash and streak whenever they are
  ready, and casts mostly when it cannot reach.
- **Prime** fights as it does now.
- **Grizzled** keeps its distance: it holds at 8 to 14 blocks, backs off when something comes within
  4 while its horns are lit, and prefers the call and the spit; it bites only what reaches it.

So a pack reads at a glance: the grizzled one hangs back and calls the lightning, the yearlings run
you down. That is also the order to answer them in.

### The look

- **Size**: ×0.92 and ×1.05 on the rank's scale (the hitbox follows). No two ranks overlap at any
  age: the biggest Feral (0.84 shoulder) is smaller than the smallest Dire (1.01).
- **Coat**: an age variant of the texture, same UV, one per beast:
  `thunderhorn_wolf_yearling.png` (sleeker, brighter, no scars) and `thunderhorn_wolf_grizzled.png`
  (grey muzzle and jaw, frosted back, scars across the hide). Until those are painted, a script
  writes placeholders from the base texture (lightened fur for the yearling, greyed muzzle and back
  for the grizzled), so the age reads in a capture from day one.
- **Posture and pace**: the idle and walk play at ×1.2 for a Yearling and ×0.85 for a Grizzled, a
  Yearling carries its head and tail higher and a Grizzled its head lower, all set in code over the
  same keyframes, with no new animations.
- **Glow**: brighter with the rule's strength: ×0.8 for a Yearling, ×1.15 (clamped) for a Grizzled.

### Data and commands

`BeastAge` in the pure core (`YEARLING`, `PRIME`, `GRIZZLED`: the table above and
`healthFactor(s)`); each beast's rules name its `s`. The entity saves `Age` by name (default Prime,
so every wolf saved before this loads as Prime) and syncs it. `/summon magical:thunderhorn_wolf ~ ~ ~
{Rank:3,Age:"grizzled"}`. Tests: `BeastAgeTest` (the table, threat equal to the Prime's for every `s`
from 0 to 1, no two ranks overlapping in size at any age), game tests for what an age sets.

### Open questions

1. **The words.** Yearling / Grizzled, or something else? "Grizzled Elder" reads old twice; the rank
   names stay as they are.
2. **The Apex at every age?** An old Apex that barely moves and fills the sky with lightning, or a
   young one that is all streaks and bites. Proposal: yes, the Apex can be any age.
3. **The coats.** Will you paint the two variants per beast, or should the generated placeholders
   stay as the real thing for now?
4. **Spawning.** When spawning is built, a pack mixes ages (Prime the most common). Proposal:
   ages roll per beast, floors choose only ranks.

---

# The list

"Opening" is when to hurt it.

## 1. Thunderhorn Wolf (pack)
**The animal:** wolves hunt by relay, cutting off where you will run.
**The rule:** lightning runs *between* wolves and along the path each one ran.
**Element:** PLASMA, COMBUSTION, HEAT. **Weak to:** GROUNDED.
**Gauge:** lit segments on the horns. Each dash or dodge spends one.
**Opening:** horns dark: it is an ordinary wolf until they relight. A lightning rod draws its bolts at
every rank, but an Ancient's or Apex's bolt melts the rod.

| Rank | Shoulder | What it does |
|---|---|---|
| I Feral | 0.8 | One stub horn. Spits a straight bolt and calls a strike on where you stand (the ground crackles first). Runs like a wolf. |
| II Dire | 1.1 | Two horns. The bolt forks in two. Three strikes march in a line. A 6-block dash you can watch. |
| III Elder | 1.6 | Branching horns. Arcs jump to any wolf within 10 blocks and hurt what stands between. Dashes 10 blocks and leaves a live trail for 2 seconds. Struck ground stays charged. |
| IV Ancient | 2.3 | Lightning chains to 3 bodies. **Dodges:** a spell about to land finds it 4 blocks aside, once every 3 seconds. Trails last 3 seconds. |
| V Apex | 3.2 | Immune to fire and lightning. Moves as lightning: 3-5 instant zigzag steps in half a second, gone and there, every leg left burning in the air. Chains to 6 bodies and back. Up to 4 dodges in a row. **Signature, Overcharge:** every trail still hanging detonates at once. |

## 2. Ironclad Bear (brute)
**The animal:** a bear drops to all fours to protect itself and rears up to strike.
**The rule:** plates. Magic does nothing to its back plate.
**Element:** GROUNDED. **Weak to:** nothing while plated. Heat a plate, then chill it, and it shatters.
**Gauge:** cracks glowing in the plates.
**Opening:** rearing up bares the belly. From Elder up, baiting its charge into a wall cracks the head
plate. On all fours it cannot be pushed or thrown.

| Rank | At the back | What it does |
|---|---|---|
| I Feral | 1.3 | Back plate only. A claw swipe and a rearing slam. Sides and front are just bear. |
| II Dire | 1.8 | Flank plates: side hits bounce until three heavy blows crack a plate off. Short charge. |
| III Elder | 2.6 | Head plate: on all fours every side is covered. Slam throws a ring of stone. A plate left alone 10 seconds grows back. |
| IV Ancient | 3.8 | Magic that strikes the back is **kept**: the seams light, and the next slam gives it all back as a ring. Turns to show you its back when you cast. |
| V Apex | 5.5 | Sealed on all sides; rears for 1 second only. Throws its plates and calls them home through you. **Signature, Ironfall:** leaps, and every plate lands before it does. |

Tier 4+ magic passes the plates at every rank (the mod's rule: the apex answers only to the apex).

**Built 2026-11-27**, with these readings of the table (the user's defaults):
- A hit lands on the plate facing where it came from: the rear 120 degrees, or anything from more than
  50 degrees above, is the back; the sides are the flanks; the front is the head, or the belly while
  rearing (an Apex only has a belly plate). A hit with nowhere it came from (fire, a fall) meets no plate.
- The back plate stops all magic and lets a blow of the body through at half. The other plates turn a
  hit under 6 away entirely and let a heavy one through at half. Three heavy blows (ten ticks apart at
  least) take a plate off; the back counts only blows of the body, the others count heavy magic too.
- Heat (a heat or fire hit) then cold within 5 seconds shatters the struck plate; the cold goes through whole.
- From the Elder a broken plate left unhit 10 seconds grows back.
- The stone ring changes no block: chunks of the ground drawn hopping along its front, hurting and
  throwing what is on the ground (a jump clears it).
- The Ancient keeps what its back stops, up to twice its heavy hit, and its next slam gives it all back
  on the ring as magic. It turns its back for 1.5 seconds on a spell of its quarry's within 12 blocks.
- The gauge: each plate's crack glows by its cracks, and a plate one blow from coming off is drawn twice.
- The Apex throws its six moving plates (four back bands and both rib plates) out round its quarry;
  they hang, then come home along a curve through wherever the quarry stands. Its back and flanks are
  bare while they are away. The Ironfall drops the same plates edge-down in a ring round the landing
  before the bear comes down jaws-first on its quarry.
- Physical share 0.75 for the ages: a Yearling bear has 0.87 of the Prime's health, a Grizzled one 1.11.

## 3. Gravetusk Boar (brute)
**The animal:** a boar that has started does not stop.
**The rule:** every hit it takes makes it heavier: harder hitting, harder to move, slower to turn.
**Element:** FALLING. **Weak to:** LIQUID (soft ground: it sinks).
**Gauge:** it sinks visibly into the ground and its tusks darken.
**Opening:** few big hits instead of many small ones; step aside late, because a heavy boar cannot turn.

| Rank | What it does |
|---|---|
| I Feral | A charge. Gains weight up to 3. |
| II Dire | Weight to 6. A heavy charge throws what it meets. |
| III Elder | Stamps: everything within 6 blocks is pulled down and toward it. |
| IV Ancient | **Sheds its weight onto you** when struck hard: you cannot jump for 3 seconds. |
| V Apex | Gravity turns over around it: bodies lift 10 blocks, hang, and fall at its full weight. **Signature, Tombweight:** one charge at every weight it has gathered. |

## 4. Ashmane Lion (hunter)
**The animal:** the mane shows how strong the lion is, and the roar carries for miles.
**The rule:** the mane *is* its fire. It grows as it burns things and is spent by roaring.
**Element:** COMBUSTION, HEAT. **Weak to:** LIQUID (douses the mane).
**Gauge:** the length of the mane. **Opening:** right after a roar, or doused.

| Rank | What it does |
|---|---|
| I Feral | Smoking mane. Burning swipe, spits an ember. |
| II Dire | Roar: a cone that sets bodies alight. |
| III Elder | Leaps, leaving fire where it left and where it lands. Takes mane from burning ground. |
| IV Ancient | **Answers fire:** a fire spell that hits it lengthens the mane, and it roars back. |
| V Apex | White mane, heat field around it. Immune to fire. **Signature, Sun Roar:** a closing ring of fire with one gap, where the mane is thinnest. |

**Built 2026-11-27**, with these readings (the user's defaults): shoulder 1.0/1.4/2.0/2.8/3.8; the mane is a
value 0..12 shown as four collars, fed 1 by each body it sets alight, 1 a second on burning ground from the
Elder and 3 by a fire spell from the Ancient, grown back a point every 3 s while dry, spent 4 by a roar and
wholly by the Sun Roar, halved by water. Its fire scales x0.5 (bare) to x1.25 (full); at level 0 it resists
nothing and cannot roar, and for 3 s after a roar it cannot roar again. Answering fire is for spells only
(vanilla fire is resisted by rank), once in 6 s. The Sun Roar's ring is radius 16 closing over 4 s; its gap
is behind the lion (where the mane is thinnest: the back of the neck), 30 degrees plus 15 for each level
below full. The heat field reaches 3 + scale blocks. Physical share 0.5 for the ages.

## 5. Rimeplume Owl (stalker)
**The animal:** it flies in silence and its eyes cannot move, so it turns its whole head.
**The rule:** whatever it looks at freezes while standing still. Moving thaws.
**Element:** COLD. **Weak to:** HEAT.
**Gauge:** which way its head is turned. **Opening:** break its line of sight and it must land to look again.

| Rank | What it does |
|---|---|
| I Feral | Gaze slows. Silent swoop. |
| II Dire | Feather shards that stick in the ground as ice. |
| III Elder | Rime spreads under its gaze; ground you stood on turns slick. |
| IV Ancient | False eyes on both wings: three gazes. **Turns its head** the moment you cast behind it. |
| V Apex | Whiteout: only its eyes show. Immune to cold. **Signature, Dead Stillness:** all that has not moved for a second and a half is frozen solid. |

**Built 2026-11-28.** The gaze is a cone where the head points (it turns at a rank's rate, so
circling outruns it), and each body carries a chill: watched and still it climbs, moving drains it
in a second. It slows (an attribute, so players too), frosts the screen, and from the Dire freezes
and bites. The Feral's only slows. It gazes only standing; out of its sight it flies to a perch that
can see you. The Dire's quills stick in the ground as ice; the Elder's slick ground is real packed
ice, borrowed and given back; the Elder also screeches, shattering what it froze; the Ancient's
wing eyes are two more cones while they are open; Dead Stillness roots what stood still in a block
of ice. Heights 0.9 to 3.3 blocks to the head.
Its showpieces, asked for after: **Frostfall** (from the Elder: up high over its quarry, a falcon's
stoop onto it and a nova of ice spikes; the Apex's three rings) and the **Glacial Gaze** (from the
Ancient: the stare made a beam that sweeps through its quarry as the head turns, freezing through
what it touches and leaving ice along the ground).

## 6. Tidemaw Crocodile (hunter)
**The animal:** waits unseen in water, drags, and rolls.
**The rule:** it brings its own pools, and cannot be hit while under one.
**Element:** LIQUID. **Weak to:** COLD (a frozen pool traps it).
**Gauge:** number of pools. **Opening:** when it surfaces to bite.

| Rank | What it does |
|---|---|
| I Feral | One pool. Bite and drag. |
| II Dire | Death roll: held and spun until you hurt it or it is done. |
| III Elder | Three pools; goes under in one and comes up in another. |
| IV Ancient | **Goes under** when a spell is about to land. The tide pulls all bodies toward its pools. |
| V Apex | Floods the whole ground ankle deep: everywhere is its pool. **Signature, Undertow:** every body in water is dragged to the jaws at once. |

## 7. Deepcoil Serpent (hunter)
**The animal:** snakes hear poorly and feel vibration through the ground.
**The rule:** blind. It strikes whatever made the most noise: casting, sprinting, landing.
**Element:** GROUNDED. **Weak to:** SOUND (stuns it).
**Gauge:** its head points at what it hears. **Opening:** be quiet, or make noise somewhere else (a
Song, a Riff note, an illusion with the Sound sense).

| Rank | What it does |
|---|---|
| I Feral | Lunges at the last loud thing. |
| II Dire | Spits venom at where the last spell was cast. |
| III Elder | Burrows; a ridge runs through the ground toward noise. Coils round a spot you stood in. |
| IV Ancient | Sends a pulse through the ground that finds even the silent. **Sheds its skin** to escape one killing hit. |
| V Apex | Fifty blocks long, three coils at once. **Signature, Hush:** ten seconds where the first one to cast is swallowed. |

## 8. Mirror Crane (caster)
**The animal:** cranes dance in pairs, each mirroring the other.
**The rule:** returns spells thrown at it, and spends a feather on each.
**Element:** RADIANT. **Weak to:** KINETIC (breaks feathers).
**Gauge:** bright feathers in the fan. **Opening:** waste its feathers on your cheapest spell.

| Rank | Feathers | What it does |
|---|---|---|
| I Feral | 1 | Returns a projectile the way it came. A thin ray. |
| II Dire | 2 | Returns it *aimed at you*. |
| III Elder | 3 | Two cranes pass a spell between them, stronger each time, then let it go. |
| IV Ancient | 5 | Returns beams too. **Splits** what it returns into three. |
| V Apex | 8 | Four mirror images, one real (the real one casts a shadow). **Signature, Last Dance:** casts every spell it has returned this fight, together. |

## 9. Glass Mantis (stalker)
**The animal:** sways like a leaf and strikes faster than sight.
**The rule:** clear as glass until someone casts within 8 blocks.
**Element:** Spatial school. **Weak to:** SOUND (glass shatters). RADIANT shows it.
**Gauge:** cracks in its body. **Opening:** cast on purpose to reveal it, then use blades.

| Rank | What it does |
|---|---|
| I Feral | One slash, then visible for 3 seconds. |
| II Dire | A crossing pair of slashes. |
| III Elder | A cut hangs in the air for 2 seconds and cuts whoever touches it. |
| IV Ancient | **Steps through its own cuts:** hit it and it is standing at an older one. |
| V Apex | Glass body throwing rainbows, scythes 4 blocks long. **Signature, Bisect:** one flat cut across the whole ground at a height it shows first. Jump or crouch. |

## 10. Lantern Moth (caster)
**The animal:** drawn to light, shedding dust.
**The rule:** eats light and grows; starves in the dark.
**Element:** RADIANT. **Weak to:** COMBUSTION (the dust explodes).
**Gauge:** its size and the glow of its belly. **Opening:** fight it without light magic, burn the dust.

| Rank | What it does |
|---|---|
| I Feral | Follows the brightest thing. Dust that blurs sight. |
| II Dire | Eats light magic and grows a step. |
| III Elder | A false lantern that lures; the dust hangs in clouds. |
| IV Ancient | **Bursts into small moths** when struck hard and gathers again. |
| V Apex | Twelve blocks of wing. **Signature, Eclipse:** drinks all light near it, then gives it back in one flash that hurts whoever is looking. |

## 11. Hourglass Widow (caster)
**The animal:** the black widow wears an hourglass.
**The rule:** time runs slow in her webs, for you and for your spells.
**Element:** Spatial school. **Weak to:** COMBUSTION (webs burn).
**Gauge:** sand running in the hourglass. **Opening:** while the glass turns over she cannot act.

| Rank | What it does |
|---|---|
| I Feral | Web shot: slow. |
| II Dire | A web that stops projectiles in the air. |
| III Elder | Lets the stopped ones go, back at you. |
| IV Ancient | **Rewinds herself:** returns to where she was, with the health she had, 3 seconds ago. Once per turn of the glass. |
| V Apex | A web over the whole ground. **Signature, Turn the Glass:** everyone is put back where they stood 3 seconds ago; she is not. |

## 12. Pallbearer Crow (pack)
**The animal:** crows remember faces and gather around their dead.
**The rule:** every crow that dies makes the rest stronger, against its killer only.
**Element:** Soul and Dark schools. **Weak to:** the Light school.
**Gauge:** pale rings on each crow, one for each death remembered.
**Opening:** kill them together in one burst, or let someone else take the grudge.

| Rank | What it does |
|---|---|
| I Feral | Pecks; marks the killer. |
| II Dire | Dives at the marked all at once. |
| III Elder | Steals mana with each peck. |
| IV Ancient | **Funeral:** three crows around a dead beast raise it once, at half health. |
| V Apex | The flock folds into a single crow with a 9-block wingspan. **Signature, Procession:** everything you killed in this fight walks out of it once. |

**Held back for later:** Hollow Stag (walks through conjured things), Faultstep Elephant (talks through
the ground), Galestoop Falcon (dives from out of sight), Veil Fox (is not where it looks).

---

## Decisions this makes

- **Rank replaces the floor strength table for beasts.** That table (×2 to ×24 health, mana barrier,
  elites) was drafted for floor monsters on 2026-10-06. Applying both would give a floor 10 Apex Bear
  500 × 1.6 × 24 = 19,200 health. Later, a floor chooses *which ranks* it holds; beasts have no
  separate elites.
- **Two Apexes never stand together.** Wolves and crows bring lower ranks around one.
- **Lightning and fire never edit blocks or spread.** Bolts are vanilla's lightning drawn visual-only.
  Fire on the ground and the crocodile's water are effects, not blocks. A melted lightning rod is the
  one exception, and it follows `mobGriefing`.
- **Teleport steps are checked leg by leg** for footing, so a wolf never steps into a wall or off an
  island by accident. Its ordinary dashes are not, so it can still be baited over an edge.
- **Beast spells carry natures**, so Space laws work on them: a vacuum puts out a mane and deafens a
  serpent. An Apex signature still answers to laws; it is not MYTHIC.
- **Age is a trade, not a tier.** Its health balances its damage so its threat is the Prime's, and
  it touches nothing the rank owns, so a floor never has to price ages (section "Ages").

## Build order

1. Ranks, resistance, size, rank-gated model parts. Pure tables, tested on exact numbers.
2. **Thunderhorn Wolf**, all five ranks: the widest spread of moves, so it tests the rank idea.
3. **Ages** (section "Ages"): `BeastAge` in the pure core, then on the wolf - numbers, habits,
   size, posture, glow, and placeholder coats until the painted ones arrive.
4. **Ironclad Bear**, all five ranks and three ages: directional armour. Built 2026-11-27.
5. The rest in any order, two or three at a time. The Ashmane Lion was built 2026-11-27, the Rimeplume Owl 2026-11-28.
6. **The arena and the showpieces** (2026-11-27, asked for after the lion): two sides of any beast
   (and golems) set on each other with a health bar a side and the winner said
   (`/magical-debug beast versus`), and one big move each: the wolf's **Bolt Lance** (it becomes its
   lightning and runs through its quarry - once, back again at the Ancient, a three-line star at
   the Apex) and **Skyfall** (up as lightning, down as the strike, from the Ancient), the bear's
   **Fault Line** (the ground split toward its quarry, spikes thrust up behind the front, from the
   Elder) and the lion's **Blaze Rush** (a burning sprint through its quarry that costs the mane,
   from the Dire). Details in CLAUDE.md, section "Floor beasts".
