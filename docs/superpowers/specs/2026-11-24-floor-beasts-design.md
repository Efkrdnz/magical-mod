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

## Build order

1. Ranks, resistance, size, rank-gated model parts. Pure tables, tested on exact numbers.
2. **Thunderhorn Wolf**, all five ranks: the widest spread of moves, so it tests the rank idea.
3. **Ironclad Bear**, all five: directional armour.
4. The rest in any order, two or three at a time.
