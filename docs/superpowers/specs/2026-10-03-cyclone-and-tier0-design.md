> **Status: DESIGNED, NOT PLANNED, NOT IMPLEMENTED (2026-10-03).** No implementation plan exists yet and nothing is in code. It waits on the in-progress Tier 5 build (Final Judgement, Event Horizon, Equinox) and needs a plan before any implementation.
>
> **Document order: the base design first, then the DELTA, which OVERRIDES the base** (the delta replaces base sections 2, 3, 4.1, 4.5, 4.7 and 6). Copied from `.multimine/sessions/smuq2x0i901ocrc/plans/planmurgc9le0q54jk.md` (base) and `planmurgov9c0xyzp9.md` (delta).
>
> ## Final user decisions
> - Authorities become "Tier 0" behind a separate codex view, shown only to Authority holders; the internal tier stays -6.
> - The layers swap: -4 Eldritch, -5 Primordial (deepest).
> - Counter reach table by code tier `{2,3,4,4,5}`: only Tier 5 answers Primordial; Tier 3+ answers Eldritch.
> - Primordial (-5) is apex.
> - The five old Primordial skills (Fault Line, Skyfall, Caldera, Tsunami, Upheaval) are just removed; saves lose them.
> - The Primordial layer stays empty until future skills with simple, strong names (e.g. "Doom"), which are out of scope.
> - **Cyclone moves to positive Tier 5:** Water school; fusion of Heaven's Gaze + Rip Current; 700 damage, 280 mana, cooldown 7200; CYCLE name style; a charged hold of about 7 s that dispels on early release; reaches the sky limit, with stacked separately-rotating segments; tuning is Power (damage, radius and spin only) / Forming (charge time only) / Efficiency, and size can't be tuned; imbuing makes it more vicious, never bigger; **no shelter**: every block near it is worn down and orbits before being thrown out, zones reach 8 below the foot; existing owners keep it; the Wellspring damage multiplier is dropped.
> - Related: `docs/superpowers/specs/2026-10-02-apex-catastrophes-design.md` (on hold) and `plans/2026-10-02-apex-catastrophes.md`.

---

# PART 1 - BASE DESIGN (overridden where the delta in Part 2 says so)

# Tier 0 Authorities, Primordial as the dawn, and the Cyclone

Design only, no implementation plan. Standing decisions are taken as given: permanent terrain by default, caster and pets immune, a counter acquits the defender only, no mob casts at this scale, high explicit mana, vanilla look.

## 1. Tier and codex restructure

### 1.1 Authorities become "Tier 0"

**What the player sees.**
- The Skills tab already has an Above/Below toggle (`CodexLayout.belowToggle()`). Add a third toggle beside it, **Tier 0**.
- It is drawn only when the player holds an Authority (`state.authority() != null`, or owns any id in `MagicContent.AUTHORITY_SKILLS`). It is hidden, not greyed, for everybody else, so it does not advertise the hidden endgame.
- The codex then has three views:

| View | Shows |
|---|---|
| Above | Tiers 1 to 5 |
| Below | layers -1 to -5 |
| Tier 0 | one wide block, "Tier 0, Authority of X", and that Authority's skills in the usual emblem rows. Skill detail, tuning and loadout key cards work exactly as on the other views. |

**Code.**
- `MagicPyramidMenu`'s boolean below-flag becomes a three-value view (a data slot), and the new toggle gets one button id.
- The Below view stops drawing the -6 row:
  - drop `AUTHORITY_TIER` from `visiblePyramidTiers()`;
  - drop the `Math.max(count, -AUTHORITY_TIER)` terms in `MagicPyramidMenu:438` and `MagicPyramidScreen:1707`.
- The label is a lang key, `tier.magical.authority` = "Tier 0". It is not computed as code tier + 1, because code -1 is Blood. Authority skills are found by the set (`isAuthority(id)`), not by tier arithmetic.
- `CodexLayoutTest` gains the toggle's rectangle and checks that the Tier 0 view's hit-tests hold.

**What stays exactly as it is.** The stored code tier remains the sentinel `MagicPyramidMenu.AUTHORITY_TIER = -6`, because every rule already reads it correctly:

| Rule | Today, and still |
|---|---|
| `Apex.reaches` | false for negative tiers |
| `forbiddenReach` | an Authority counter reaches nothing |
| `matchesForbiddenDepth` | -6 is deeper than any reach, so nothing answers an Authority |
| `MagicCastingService:787` | the casting circle is not drawn at the hand for Authority skills |

"Tier 0" therefore means *outside the ladder*: an Authority neither pierces wards by tier nor can be answered. Only the label and the codex view move.

### 1.2 Negative layers

| Layer | Before | After |
|---|---|---|
| -1 | Blood | Blood |
| -2 | Dark | Dark |
| -3 | Sword | Sword |
| -4 | Primordial | **Eldritch** |
| -5 | Eldritch | **Primordial**: deepest, strongest |
| -6 | Authorities (a pyramid row) | sentinel only, shown as Tier 0 |

Changes this needs:
- Eldritch's six registrations move from tier -5 to -4; Primordial's from -4 to -5.
- Swap the two `tier.magical.below.4` / `.5` names.
- `PyramidLayersTest` pins the new order.
- Notice, Wellspring and everything else inside either school is untouched.

### 1.3 The counter ladder

Replace `min(FORBIDDEN_DEPTH_CAP, tier + FORBIDDEN_REACH_OFFSET)` with a table indexed by code tier, in the `TierTables` style (a demotion must not hand out buffs, and a table says it per tier):

| Counter (code tier, shown as) | Reach | Answers |
|---|---|---|
| 0 (T1) | 2 | Blood, Dark |
| 1 (T2) | 3 | + Sword |
| 2 (T3) | 4 | + Eldritch |
| 3 (T4) | 4 | + Eldritch |
| 4 (T5) | 5 | + **Primordial** |
| negative | 0 | nothing |

Consequences:
- Eldritch becomes answerable by Tier 3 and above. It was unanswerable before; that is the price of no longer being below Primordial.
- Only Tier 5 answers Primordial, and since counters acquit rather than cancel, that answer saves one defender.
- Authorities stay unanswerable (-6 is deeper than any reach).
- `ForbiddenMagicTest` restates the table.

### 1.4 Primordial joins the apex

Without this the "strongest attacks in the game" would be stopped by a Tier 5 ward, because `Apex.reaches` is false for every negative tier.

- New rule: `Apex.reaches(tier, boost)` is also true when `tier == PRIMORDIAL_LAYER (-5)`. Primordial damage, attributed through `SkillTargets.hurt`, pierces Ultimate Protection and needs an apex answer, which the depth table already makes Tier 5.
- Caster boost still never applies to a negative tier, so Blood, Dark, Sword and Eldritch never become apex.
- No mob casts Primordial: `MagicMobCastingService.canMobUse` refuses layer -5.
- Primordial names are lettered like Tier 5: `VisualProfiles.validate` requires a unique style and signature colour across the Tier 5 and Primordial rows together.

## 2. The Cyclone question, resolved

**Recommendation: Cyclone stays Primordial and is its flagship, built at a scale above positive Tier 5.**

Reasons:
1. "Remove almost all" needs a survivor. Cyclone is the only Primordial skill the user names and redesigns.
2. Its mechanics (reading the open sky, eating spells, `StormElement` feeding) are what makes Primordial Primordial. Moved to the positive ladder, it would take forbidden-school machinery with it and leave Primordial with nothing of its own.
3. Primordial is now the strongest school. Its flagship cannot sit below the school it came from without contradicting that.
4. The positive Tier 5 row is three fusion skills being built now. A fourth would need a recipe, and there is no wind school to put it in.

I read "a positive Tier 4 or Tier 5 skill" as the scale the user wants. If they meant placement literally, see open question 1.

## 3. Primordial's new identity and roster

**Identity.** Magic from before the gods: each skill re-enacts a moment of creation. The school keeps the **wellspring** (`Wellspring`, 0.5 to 1.5): the land where it breaks still sets the damage. It no longer sets the size.

**Scale against positive Tier 5:**

| | Tier 5 (Final Judgement, Equinox, Event Horizon) | Primordial |
|---|---|---|
| Reach | 40 to 64 | 64 to 128 |
| Height | 50 | up to the build limit |
| Blocks changed | 3k to 9k | 8k to 20k |
| Mana | 220 to 260 | 300 to 360 |
| Cooldown | 6000 | 9000 to 12000 |
| Answered by | Tier 4 or 5 (acquits) | Tier 5 only (acquits) |

**Remove** Fault Line, Skyfall, Caldera, Tsunami and Upheaval. Each is too small for the deepest layer. Their pure code is the starting material for the successors (`FaultPath`, `Ballistics`, `Shapes`, `MassCodec`, `PrimordialService`).

**Keep** Cyclone, rebuilt (section 4).

**Roster outline** (only Cyclone is designed in full here):

| Skill | Fantasy | Scale and verb | Heir of |
|---|---|---|---|
| **Cyclone** | The First Wind | A storm from the ground to the sky limit, steered; strips the land along its track. 4k to 12k blocks. | itself |
| **The Sundering** | Land divided from land | A rift 96 long along the gaze, opening to 8 wide and 24 deep. The two sides tilt apart as real slabs; bodies fall in. About 15k to 18k blocks. | Fault Line |
| **Worldforge** | The first mountain | A volcano of basalt, blackstone and magma rises at the aimed point (radius 24, 32 high, stays) and bombards a radius of 64 for 20 s. About 15k to 19k blocks placed. | Caldera, Upheaval |
| **Deluge** | The first sea | A drawn wall of water 24 high and 64 wide rolls 128 blocks along the gaze, carrying bodies and scouring soil and foliage to bare rock. No fluid is placed. 8k to 15k blocks. | Tsunami |
| **Starfall** | The sky's first stones | 20 s of real-block meteors (`MassCodec`) over a radius of 64 that follows the gaze, about 24 impacts, craters of radius 4 to 6. 6k to 10k blocks. | Skyfall |

## 4. Cyclone, fully designed

### 4.1 Identity and numbers

| | |
|---|---|
| Id | `cyclone` (kept, so saves keep it) |
| Name | Cyclone |
| School | Primordial |
| Code tier, grade | -5, 4 (`registerGraded`; grade 4 gives it the biggest cast circle) |
| Damage stat D | 700 |
| Mana | 300: 75 committed on press, 225 on touchdown. The whole 300 must be affordable at press. |
| Cooldown | 9000 ticks after a formed storm; 200 after a dispel |
| Life once formed | 400 ticks (500 if anchored) |
| Handler | `holdGated` (it bills itself) |
| Refused | where the site cannot see the sky (heightmap, as Skyfall does); in the Nether; in `dream` and `pocket_space`. Refusal costs nothing. |

### 4.2 The charge-hold

Base charge is **140 ticks** at Forming 0. The phases are fractions of the charge, so Forming tuning scales all of them together.

| Phase | Share of the charge | What forms |
|---|---|---|
| Gather | 0 to 30% | A dust devil at the site, which follows the crosshair (range 64). Cloud starts to gather overhead. Wind rises. |
| Rise | 30 to 85% | The site locks. Segments appear bottom to top, one every `(0.55 x charge) / N` ticks. The cloud shelf spirals at the crown. |
| Touchdown | 85 to 100% | The column joins ground to sky. Thunder and a flash. The counter is offered now to every player inside the shear ring. |
| Formed | at 100% | Release unleashes the storm. Holding on for more than 40 ticks unleashes it anyway. |

- **Releasing before 100% dispels it.** The column unravels top-down over 10 ticks, the 75 committed mana is lost, and the cooldown is 200, so a feint is not free.
- **While charging**, the caster moves at 40% speed, cannot sprint or cast anything else, and is not interrupted by damage.
- **Death, a stun, a silence, or a knock of 3 blocks or more dispels it**, exactly as an early release does.

### 4.3 Scale and zones

- **The column** runs from the foot to `min(level max build height - 8, foot + 256)`, about 256 blocks in the Overworld.
- **The drawn funnel is fixed:** foot radius 8, crown radius 32 (`Funnel` with `FOOT = 0.25`, curve 1.3), and a cloud shelf of radius 96 at the crown.
- **The zones are what Power scales**, by `R(p) = 1 + 0.03p` (0.67 to 1.33). They are measured at a body's own height against the funnel wall.

| Zone (Power 0) | Radius | Effect |
|---|---|---|
| Eye | inside the funnel wall (8 at the foot) | lift, orbit, fling; pulse damage |
| Shear | to 32 | inward pull 0.32 blocks a tick at 16, falling to 0.12 at 32; pulse damage |
| Debris band | 24 to 64 | where thrown blocks land |
| Gale | to 80 | tangential push 0.08, Slowness I, light damage; visual-only lightning |

- **Point of no return** is about 20 blocks, where the pull equals a sprint (0.28 blocks a tick).
- **Lift ceiling.** A body is never lifted above the throw band, 32 to 48 above the foot. It orbits there one to three turns and is then flung outward at 1.6 strength, landing 40 to 60 blocks out. Fall damage from about 35 blocks is the landing, not death from 250. Items and debris rise to the crown.
- **Airborne bodies** (elytra, flight) are pulled at double strength.

### 4.4 Damage

| Source | Amount | Pierces wards |
|---|---|---|
| Eye pulse | 0.06 D = 42 every 10 ticks | yes |
| Fling | 0.15 D on release from the crown, plus vanilla fall damage | yes |
| Shear pulse | 0.025 D = 17.5 every 10 ticks | yes |
| Debris strike | 0.05 D = 35 per block that lands on a body | yes |
| Gale | 7 every 20 ticks, unattributed weather | no |

- The wellspring (open sky round the site) multiplies damage and pull, 0.5 to 1.5. It does not change size or life.
- A body that stays in the eye for its whole time before the fling takes about 250 to 330, plus the fling and the fall.
- Element effects are today's switch in `pulse` (Ember ignites, Tide drowns and slows, Frost freezes, Blight withers, Crimson heals the caster, Arcane strips buffs, Deep roots, Radiant doubles against the undead), with `CycloneFeed.potency` at 1, 1.5 and 2.

### 4.5 Terrain: flying blocks

**What is torn.**
- **Eye footprint** (radius 8 at the foot): soft and loose blocks down to 3 deep: dirt, grass, sand, gravel, snow, leaves, logs, plants, planks, wool, glass, fences, anything not stone-like. Stone-like blocks within 3 of the axis lose their top layer.
- **Shear ring:** trees uprooted whole (log columns bottom to top, leaves with them), foliage, sand and gravel, and non-full blocks.
- **Never:** block entities, fluids and blocks beside them, portals, unbreakables, pocket shells, dreamscapes (the standing refusals).

**Where it goes.**
- One torn block in three becomes **debris**. The rest become crumb particles.
- Debris climbs a helix inside the column, orbits in the throw band, then flies a ballistic arc to land 24 to 64 from the axis.
- On landing it hits any body on its last 2 blocks of flight. It is placed as a real block if the cell is replaceable, holds no body and no block entity. That block is matter and drops nothing. Otherwise it bursts into crumbs and a small `EXPLOSION` puff.

**Modes:**

| Mode | Effect |
|---|---|
| LASTING (default) | the track, the bare stone and the strewn blocks stay; break and place events are posted |
| BORROWED | ledger; given back after 6000 ticks, debris returning first |
| COSMETIC | crumbs and the drawn debris only; no block changes |

**Budgets and counts.**
- Up to 48 tears and 4 landings a tick per storm, inside the global block bucket.
- Cap 12000 torn and 1500 placed per cast.
- Expected: about 4000 on plains along a 60-block track, up to 12000 through a forest.

### 4.6 Steering and modes

- **Steered** (plain release): the storm walks toward where the caster looks, ray to 96, at **0.15 blocks a tick**, with the existing small wander. Forming does not change this.
- **Anchored** (sneak held at release): it holds station, lives 500 ticks, pull +20%. Use it as a fortress breaker or a held choke point.
- **Wild:** the caster dies, leaves the 96-block leash, or is blinded or given Darkness. The storm keeps its last heading at 0.1 blocks a tick and its remaining life halves.

### 4.7 Why running fails, and what does work

**Fails:**
- Inside about 20 blocks the pull beats a sprint.
- Fleeing outward runs into the debris band, where the blocks land.
- The gale slows you.
- Soft cover is torn away.
- Flying is pulled twice as hard.
- It follows the caster's gaze.

**Works:**
- **Shelter under stone.** A body with 2 or more stone-like blocks above its head (within 4) is not pulled and takes no shear damage. Directly under the axis (within 3), even that is ground away.
- Run *early*, before you are within 20.
- Hit the caster during the 7-second charge (stun, silence, knock), which dispels it and wastes their mana.
- Blind the caster, which turns the storm wild.
- An apex counter at touchdown, which acquits one defender for the whole storm.
- Strangers' spells cannot feed or cleanse it (they are dispelled, as today).

### 4.8 Element feeding: more vicious, never bigger

`StormElement` and `CycloneFeed` are kept. The caster's own projectile spells feed it; anyone else's are dispelled with a clash. A calm storm still takes its colour from the land.

**Changes:**
- `CycloneFeed.widen` is removed: feeding never changes size. The spin is untouched too, because only Power sets the spin.
- Each stack makes the storm look worse:

| Stacks | Matter density | Lightning every | Clouds |
|---|---|---|---|
| calm | x1 | 60 ticks | grey |
| 1 | x1.5 | 40 ticks | toward the element's dark |
| 2 | x2 | 25 ticks | darker |
| 3 | x2.5 | 15 ticks | darkest |

- Segments switch to their element family's texture: dust, fire (ember-veined), water (rain-streaked), cold, dark (ink).
- Debris takes the element's dress:

| Element | Debris and storm dress |
|---|---|
| Ember | trails flame, lands in a fire puff (never a fire block) |
| Frost | rimed in snow |
| Tide | rain sheets in the gale |
| Maelstrom | portal swirl |
| Steel | crit sparks |
| Stone | one block in two becomes debris |

- Glowing elements (Ember, Radiant, Arcane) draw their segments full bright; the rest take world light.

### 4.9 The stacked-segment model

**Shape, in one pure class (`CycloneColumn`).** Both server and client read it, so at Power 0 what pulls is what is drawn. A test pins it.
- Segment count `N = ceil(height / 6)`, about 42.
- Segment *i* sits at height `h_i`, radius `r(h_i)` from the fixed `Funnel`.
- Variant: **band** for most of the column, a looser **wisp** every third segment, **shelf** at the crown.
- Spin: `w_i = w0 x (1.4 - 0.8 i/N)`, so the lower segments turn faster, as at a real tornado's narrow foot.
- Angle: `theta_i(t) = phase_i + w_i x S(p) x t`.
- Sway: the centre drifts by up to 3 blocks, growing with height, so the column snakes.

**Assets (vanilla look):**
- Three Blockbench Bedrock geo models: `cyclone_band` (a ring of 20 tilted cubes), `cyclone_wisp` (10 cubes), `cyclone_shelf` (wide flat slabs). All Box UV, on a unit radius, scaled per segment.
- Generated placeholders and 64x32 greyscale pixel-art wind-streak textures from a new `scripts/cyclone-models.py` (the `eldritch-placeholders.py` pattern), tinted per draw.
- Read by the existing `GeoModelParser` and `GeoModelBaker`, held by a `CycloneModels` reload listener (copy of `EldritchModels`, so F3+T reloads them).
- Drawn on vanilla `RenderType.entityTranslucent`.

**Debris is data, not entities.** The storm entity carries a synced ring buffer of up to 64 records (block state id, birth tick, seed, landing point), sent only on change. Each client positions every piece from the pure helix-and-arc function and draws it with `renderSingleBlock` at 0.8 scale (as `IllusionRenderer` and the `primordial_mass` painter do).

**Light:** none new. Lightning is vanilla's own `LightningBolt` with `setVisualOnly(true)`: no fire, no damage. **Zero shaders.**

**Matter, emitted on the client from synced state** (honouring the particle setting and the lens rules): `DUST_PLUME`, `CAMPFIRE_COSY_SMOKE`, crumbs of torn blocks (the server batches one cue per 4 tears), `RAIN` sheets in the gale, the element's own particle (`CycloneSkill.matter`).

**Performance limits:**
- About 42 segments x 20 cubes or fewer x 6 faces = 5000 quads, plus 64 blocks.
- LOD: half the cubes per band beyond 96 blocks from the camera; segments merged in pairs beyond 160.
- `getBoundingBoxForCulling` must cover the whole column and the shelf, or the storm vanishes when its foot leaves the frame.
- `shouldRenderAtSqrDistance` 384 squared; tracking range 20 chunks.
- One storm per caster, two per dimension.

### 4.10 The tuning rules, exactly

- **Rows:** the handler's `tuning()` returns `TuningView(damage=true, speed=true, size=false, duration=false, efficiency=true)` with labels **Power**, **Forming**, **Efficiency** (`screen.magical.tuning.storm_power`, `.storm_forming`, and `mana_mercy`).
- **Power** (the damage points `p`):

| Moves | How | Range |
|---|---|---|
| Damage | the standard `damageScale`: 1.30^p above zero, 1 + 0.22p below | as every skill |
| Gameplay radius, every zone in 4.3 | `R(p) = 1 + 0.03p` | 0.67 to 1.33 |
| Spin of every segment, and the orbit speed of caught bodies | `S(p) = 1 + 0.06p` | 0.34 to 1.66 |

  Spin is the only visual Power changes. The drawn radius and height never read `p`. Power keeps the standard mana and cooldown surcharge for damage points: that is what power costs, not a different effect (open question 4).
- **Forming** (speed points `s`): `charge = round(140 x 0.93^s)`, clamped to 60 to 280 ticks. Segments rise at the matching rate. It does **not** change cooldown, mana, drift speed or life. The handler overrides the standard resolve's speed terms.
- **Efficiency:** standard.
- **"Size cannot be tuned", enforced three ways:**
  1. The TuningView hides Size and Duration, and `MagicPyramidMenu` already refuses a point on a stat outside `MagicSkillTuningView.statsFor` (lines about 286 and 327).
  2. Old saves may hold Size or Duration points on Cyclone, because its view used to be the default. `PlayerMagicState` sanitises tuning on load: points on a stat outside a skill's view are zeroed and returned to the budget. This is a general fix, not a Cyclone special case.
  3. The handler never reads `stats.size()` or `stats.duration()`.
- `CycloneTuningTest` pins: 11 size points change nothing; the drawn funnel is identical at every `p`; spin is linear in `p`; Forming moves only the charge time.

### 4.11 Name style

`SkillNameStyle.cycle(100, 0.06F).bold()`: a pale rainbow turning along the name, because the storm takes any colour it is fed. Its signature colour is `FFB3B3`, which no other Tier 5 or Primordial skill uses.

### 4.12 Sound

| Moment | Sound |
|---|---|
| Charge | `ELYTRA_FLYING` looped, pitch climbing with the charge; `WEATHER_RAIN_ABOVE`; distant `TRIDENT_THUNDER` |
| Touchdown | `LIGHTNING_BOLT_THUNDER` with `WARDEN_SONIC_BOOM` at pitch 0.4 |
| Formed | a low roar (`ELYTRA_FLYING` at pitch 0.3, or a synthesized `storm_roar` from the synth scripts), audible to 128 blocks |
| Debris landing | the block's own place sound and a small explosion |
| Element | Ember `FIRE_AMBIENT`, Tide `WEATHER_RAIN`, Frost `POWDER_SNOW_STEP`, Maelstrom `PORTAL_AMBIENT` |
| Dispel | `ELYTRA_FLYING` with falling pitch, `FIRE_EXTINGUISH` |

## 5. Risks

1. **Players in the pull.** The server cannot set a player's velocity cleanly (the Space-law finding). Today's Cyclone forces it with `hurtMarked` every tick, which jerks. Reuse the client force-field route being built for Event Horizon: a pure pull function run on the player's own client from synced storm state, with the server keeping damage. Build Cyclone after Event Horizon's spike.
2. **A 256-tall entity.** Culling box, tracking range, render distance and LOD must all be right, or it pops in and out. Capture it from 150 blocks away.
3. **Terrain and lighting cost.** Up to 12000 tears, many opening columns to the sky. Hold the budgets; profile against the Tier 5 performance check.
4. **Removing five skills** that players own (question 2).
5. **Lethality.** The lift ceiling keeps the fling survivable; without it, everything caught falls 250 blocks.

## 6. Open questions

1. **Cyclone's home.** Primordial flagship at above-Tier 5 scale, or a positive Tier 5 fusion? *Recommend Primordial (section 2).* Choosing positive instead needs a recipe, a positive school (there is no wind school), and leaves Primordial without its spell-eating storm.
2. **What happens to the five removed skills in saves.** *Recommend: remove them now. On load, a removed id becomes Cyclone if the player lacks it; later, each successor is granted to whoever lost its predecessor (Fault Line to Sundering, Caldera and Upheaval to Worldforge, Tsunami to Deluge, Skyfall to Starfall).*
3. **Only Tier 5 answers Primordial, and Tier 3 now answers Eldritch.** *Recommend yes.* Eldritch loses its immunity because it is no longer the deepest.
4. **Power carries the usual mana and cooldown surcharge.** *Recommend yes.* Otherwise Power is free, and the user's "only" was about what power does to the storm.
5. **Shelter under 2 stone blocks stops the pull and the shear.** *Recommend yes.* It is the one way to survive without a skill, and it reads as a storm cellar.
6. **Letter the whole Primordial layer like Tier 5.** *Recommend yes.* It is how "strongest" reads in the codex and chat.


---

# PART 2 - DELTA (OVERRIDES Part 1)

# Delta to `planmurgc9le0q54jk`: the user's answers applied

This replaces sections 2, 3, 4.1, 4.5, 4.7 and 6 of that design. Everything not mentioned here stands: the Tier 0 Authority view, the layer swap, the counter table, the charge-hold, the zones, the stacked-segment model, the tuning rules and the sound.

## 1. Cyclone becomes a positive Tier 5

### 1.1 Identity

| | |
|---|---|
| Id | `cyclone` (unchanged, so saves keep it) |
| School, attribute | **Water**, `MagicAttribute.WATER` |
| Code tier, grade | 4, 4 (`register` with tier and grade 4) |
| Classifier set | added to `CREATED_SKILLS` |
| Damage stat D | 700, the largest of the Tier 5s; the user asked for "absolutely huge" |
| Mana | 280 |
| Cooldown | 7200 ticks after a formed storm; 200 after a dispel |
| Code location | `magic/skill/primordial/CycloneSkill` moves to `magic/skill/water/`, registered in `MagicCastContentWater` |

**Why Water.** There is no wind school. A tornado is weather, and Water already owns the weather and the pull: Leviathan Coil's undertow, Rip Current, Hail Volley, Drowning Bell. It also spreads the Tier 5 row across four schools: Gabriel (Light), Equinox (Fire), Event Horizon (Void), Cyclone (Water).

**Visual profile changes.**
- `.material(SchoolMaterial.PRIMORDIAL)` becomes Water's material.
- `.accent(Accent.NONE)`, because the storm throws all of its own matter.
- A new `.impact(...)` triple, distinct within the Water school, so `VisualProfiles.validate` loads.

**Tests.** `TierShiftTest` gains `cyclone` at (4, 4). The Tier 5 row becomes Gabriel, Equinox, Event Horizon and Cyclone.

### 1.2 How it is obtained

`consuming("cyclone", CYCLONE, MAGIC_ORIGINATOR, HEAVENS_GAZE, RIP_CURRENT)`

- **Heaven's Gaze:** a colossal eye in the sky whose beam glides wherever you look. It is literally the eye of the storm, steered by gaze.
- **Rip Current:** the current that drags you in.

**Collision check** against the existing recipes and the two planned ones:

| Recipe | Inputs |
|---|---|
| Gabriel | Sovereign Aegis + Judgement |
| Fallen Sun | Crucible + Cleansing Ray |
| Total Eclipse | Fallen Firmament + Glint |
| Tectonic Verdict | Magma Vent + Crease Fold |
| Equinox (planned) | Crucible + Leviathan Coil |
| Event Horizon (planned) | Fallen Firmament + Diaspora |
| Black Flames (preserving) | Wildfire + Abyssal Discharge |
| Scalding Geyser (preserving) | Magma Vent + Deluge Jet |
| Dawnwell (preserving) | Glint + Rip Current |
| Black Orrery (preserving) | Gravemoons + Rigid Frame |
| Cinder Chariot (preserving) | Slag Roller + Puppet Sigil |

- No pair collides.
- Heaven's Gaze appears in no other recipe.
- Rip Current is otherwise only in Dawnwell's preserving recipe, which keeps its inputs, so the two never compete.
- Both inputs are ordinary skills, not created skills or sub-skills, so `canAppearInSlot` accepts them.
- Lang: `screen.magical.fusion.cyclone.requirement` and `.loss`; rewrite `skill.magical.cyclone.desc`.

### 1.3 Name style

`SkillNameStyle.cycle(100, 0.06F).bold()`: a pale rainbow turning along the name, because the storm takes any element it is fed.

- Signature colour `FFB3B3`, against Gabriel `FFD700`, Equinox `FF8A3D` and Event Horizon `C9A6FF`.
- It is the only CYCLE on the row, so it passes both of `VisualProfiles.validate`'s checks (style and signature colour).
- CYCLE saturation is already held to 4.5:1 by `SkillNameStyleTest`.

### 1.4 The Primordial machinery

| Piece | Decision |
|---|---|
| Open-sky refusal (`PrimordialService.opensToSky`) | **Kept.** A storm needs a sky; refused for free where the site is roofed, and in the Nether. |
| Wellspring damage multiplier (0.5 to 1.5) | **Dropped.** "Costs the world" is Primordial's identity, and a Tier 5 should hit the same wherever it is cast. The action-bar wellspring line goes too. |
| Eating strangers' spells (`PrimordialService.read`, `inFlight`, `quell`, the clash, turning back real arrows) | **Kept.** It is Cyclone's signature. The "owner's Primordial effect is met, not eaten" branch becomes "the owner's own catastrophes are met": `caught.primordial()` becomes a catastrophe check. |
| `StormElement`, `CycloneFeed` (feeding by the caster's projectile spells, cleansing by Chaos) | **Kept**, minus `widen` as already designed. |
| The land colouring a calm storm (lava makes it Ember, water Tide) | **Kept.** Cheap, and it reads. |
| Forbidden-school side effects (`isForbidden` paths) | **Dropped** automatically by the school change. |
| Pure core (`Funnel`, `StormElement`, `CycloneFeed`, `MassCodec`) | Stays in `magic/primordial/` as a shared toolkit. Moving it is churn with no gain until Primordial has skills again. |

Apex: code tier 4 is apex with no new code. It pierces Ultimate Protection and needs an apex answer. Forbidden depth does not apply to a positive skill.

## 2. Terrain: nothing near the storm is cover

### 2.1 What breaks

Every carvable block, **whatever its hardness**, is worn down by exposure.

- **Never touched (the standing refusals):** block entities, fluids and blocks beside them, portals, unbreakables (`destroySpeed < 0`), pocket shells, dreamscapes.
- **Integrity** = `clamp(hardness x 6, 2, 60)` ticks of exposure. Vanilla's crack overlay shows it on the frontier blocks.

| Region (at Power 0) | Exposure rate | What it does |
|---|---|---|
| The **maw**: within the funnel wall at each height, plus 4 | 1.0 a tick | Every block at that height is torn. The **eye** also grinds downward: 8 deep at the axis, 3 at the rim of the foot. |
| The **shear band**: out to 24 from the axis | 1.0 at the maw, falling to 0.25 at 24 | Peels from the outside in. |

In the shear band:
- **Roofs** are peeled from the top: the top solid block of each column takes exposure, then the next, down to 4 below the column's top.
- **Walls** are peeled from the side facing the storm: a block whose face toward the axis has air in front takes exposure.

**What that means for cover:**
- Stone at the wall goes in 9 ticks; at 24 blocks, 36 ticks.
- Obsidian, at the cap of 60, goes in 3 s at the wall and 12 s at 24 blocks.
- A two-block stone ceiling 20 blocks out is gone in about 2 s. Then whoever is under it is exposed, and is being pulled anyway (2.3).

### 2.2 Orbit and throw: the flying blocks

- **Launch.** Every torn block becomes either an **orbiting block** (up to 4 a tick, while the orbit holds fewer than 256) or crumbs.
- **Orbit.**
  - A helix round the column, 2 to 6 blocks outside the funnel wall at its height.
  - Angular speed is that segment's spin, so it scales with Power exactly as the drawing does.
  - It climbs 0.15 to 0.3 blocks a tick and lives 40 to 100 ticks: one to three turns.
  - It strikes any body it passes through for 0.03 D, with a shove. Lifted bodies get hit by the debris around them.
- **Throw.** At the end of its life, or on reaching the throw band (32 to 48 above the foot), it is shot out along the tangent plus outward, at 1.2 to 1.8 blocks a tick.
  - Some ride to the crown shelf and fall from there.
  - It lands 24 to 96 from the axis.
- **Landing.**
  - It hits bodies on its last 2 blocks of flight for 0.05 D.
  - It is placed as a **real block** if the cell is replaceable and holds no body and no block entity. That block is matter and drops nothing. Otherwise: crumbs and a small explosion puff.
  - Ember-fed debris lands in a fire puff (never a fire block). Frost-fed debris is rimed.
- **Data, not entities.** Each orbit record is synced on the storm entity: block state, birth tick, seed, launch radius and height, about 16 bytes. Client and server compute every position from the same pure helix-and-arc function. The server checks orbit strikes every 2 ticks.

### 2.3 Zones are volumes

- Pull, damage and lift act on every body inside a zone, from **8 below the storm's foot** to the crown.
- Walls and roofs give **no immunity**. A body under rock is pulled against the rock and takes shear damage until the rock is torn away, then it is lifted.
- The only "under" escape is vertical distance: more than 8 below the foot, off the axis (the eye grinds 8 down at the centre), and before the storm arrives.

### 2.4 Caps and budgets (replace 4.5's numbers)

| Limit | Value |
|---|---|
| Tears per tick, per storm | 64 (stone included) |
| Orbit launches per tick | 4 |
| Orbit buffer | 256 records |
| Landings and placements per tick | 6 |
| Torn per cast | 16000 |
| Placed per cast | 2000 |
| Crack-overlay frontier per tick | 48 |

All of it sits inside the shared global block bucket. Deferred work waits; it is never dropped, and never delays damage.

**Expected counts:** about 5000 on plains along a 60-block track (eye about 16 wide x 5 deep, plus a peeled shear band); a town or forest reaches the cap. Lighting cost rises with it (risk 3 stands).

Terrain modes are unchanged: LASTING by default (break and place events posted), BORROWED (ledger, given back after 6000 ticks, orbiting debris returning first), COSMETIC (no block changes).

## 3. Counterplay (replaces 4.7)

There is no shelter. Four answers work, and Ultimate Protection is not one of them, because the storm is apex.

1. **Distance, early.** The point of no return is about 20 blocks, where the pull equals a sprint. The 7-second charge and the column climbing to the sky are visible from far away. Once formed, the storm walks 3 blocks a second against a sprint of 5.6, so whoever starts early gets out, through the debris and gale slow.
2. **Interrupt the charge.** A stun, silence, a knock of 3 blocks or more, or death, during the 7 seconds: the storm dispels and the caster loses the 75 committed mana.
3. **Blind the caster.** Blindness or Darkness on the caster (or killing them) turns the storm wild: it holds its last heading at 0.1 blocks a tick with half its remaining life, and can then be outrun.
4. **An apex counter at touchdown.** It acquits the defender for the whole storm: no pull, no damage, no orbit strikes.

Spells thrown at the storm are eaten, so it cannot be shot apart.

## 4. The empty Primordial layer

The user removed Fault Line, Skyfall, Caldera, Tsunami and Upheaval, and Cyclone leaves. Layer -5 is empty until the new "Doom"-style skills come (out of scope).

| Area | Effect |
|---|---|
| **Removed code** | The five `SkillModule`s and their registrations in `MagicCastContentPrimordial` (which becomes an empty list), their `MagicContent` constants, lang, emblems and profiles. |
| **Kept code** | `PrimordialService` (`carve`, `place`, `giveBack`, `unbury`, `opensToSky`) and `PrimordialScars`. They are the toolkit the catastrophes' BORROWED mode uses, and existing worlds hold scars in the ledger that must still come back (the generic orphan sweep handles them). Keep `PrimordialGameTests.borrowedGroundDropsNothingCarriesWhatHangsOnItAndBuriesNobody`; delete the per-skill tests. |
| **Saves** | Removed ids are simply lost; nothing is given back. The Implementer confirms that `PlayerMagicState.load` drops unknown ids from unlocked skills, loadouts, tuning and cooldowns; if not, filter on `MagicContent.get(id) != null` there. An equipped removed skill leaves an empty slot. |
| **Codex Below view** | No special code. `MagicContent.minTier()` derives from registered skills with a row, so it becomes -4 and the view shows four layers: Blood, Dark, Sword, Eldritch. Layer -5 reappears by itself the day a Primordial skill is registered. `tier.magical.below.5` keeps its name. |
| **`PyramidLayersTest`** | Pins -1 Blood, -2 Dark, -3 Sword, -4 Eldritch. Asserts that the Primordial school has no registered skills and that `PRIMORDIAL_LAYER = -5` is a named constant. "One school per layer" holds over non-empty layers only. |
| **Counter table** | Unchanged and approved: `{2, 3, 4, 4, 5}` by code tier. Reach 5 currently answers nothing extra; it is kept so the future skills drop straight in. `ForbiddenMagicTest` pins it. |
| **Apex clause for -5** | Kept: `Apex.reaches(tier, boost)` is true for `tier == PRIMORDIAL_LAYER`, and boost never applies to negatives. With no skills it fires for nothing; `ApexTest` pins it with a synthetic definition at -5. The mob gate (`canMobUse` refuses -5) stays too. |
| **`MagicSchool.PRIMORDIAL`** | Stays, with its `isForbidden` entry and `SchoolMaterial`. `StormElement.fed` still maps the school. |

## 5. Open questions

1. **Recipe.** *Recommend Heaven's Gaze + Rip Current.* The alternative, Heaven's Gaze + Leviathan Coil, reads even better (two vortices), but Coil is also an Equinox input, so a player would have to choose between the two Tier 5s.
2. **Players who already own Cyclone** (from the old Primordial route). *Recommend they keep it.* The id is unchanged, it is a dev-stage roster, and `/magical unlockall` and random rewards stop handing it out anyway because it is now a created skill.
3. **Wellspring dropped.** *Recommend yes*, keeping the open-sky refusal: a Tier 5 should hit the same wherever it is cast.
4. **Zones reach 8 below the foot**, so only real vertical distance, off the axis and early, escapes underground. *Recommend yes.* It honours "no roof saves you" without making the storm hit through 40 blocks of bedrock.
