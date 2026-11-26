# Authorities, Dimensions & World Props - asset sheet

The Authorities are the mod's endgame, and almost all of them are correctly made of nothing. An
Authority legislates - it writes a law about gravity, it declares a cost worldwide, it lowers a
threshold - and a law has no body. Space is a transparent wall you must see the world through; Mana
is arithmetic applied to everybody's spells at once; Chaos is a number sitting on a block; Soul is a
relation between two points that may be a thousand blocks apart. Four of the group's skills are menus
that emit nothing at all. So the shader-only verdict dominates here more than in any other school,
and in two places - the subspace boundary and the singularity - the shader-only decision is already
argued for in the code and must be recorded as a decision rather than left as an omission.

What is missing is the matter that stands *next to* the law. Chaos's whole counterplay is that an
opponent can count the stress you have pressed into the ground, and a drifting particle cloud cannot
express a number. Mana's central object is a book, and the book is invisible. Space's pocket chamber
has a masonry alcove with a flat plate of light standing in front of it. And the world props that
ride along with this group - the final boss, the shrine that starts the fight, the training dummy,
the porcelain shell, the ritual core, the gate - include the two worst assets in the mod: a god drawn
as a vanilla Steve in a 203-byte white fill, and a training dummy drawn as the same Steve dyed beige.
Nine assets. Three of them are the difference between a mechanic being readable and not.

Eight of the nine need one shared prerequisite: `client/model/eldritch/EldritchModels.java` hardcodes
`FOLDER = "models/entity/eldritch"`. Generalise it into a shared `GeoModels` registry keyed by family
folder (`eldritch`, `space`, `unwaking`, `prop`, `arcane`, `chaos`, `mana`) before any of this lands,
or every asset in this sheet has to live in the eldritch folder. Only the Unwaking shrine escapes it,
because it is a vanilla block JSON.

## Verdict summary

| Skill / prop | Id | Tier | Verdict | Asset |
|---|---|---|---|---|
| Create Subspace | `create_subspace` | -6 | SHADER_IS_RIGHT | - |
| Manipulate Space | `manipulate_space` | -6 | SHADER_IS_RIGHT | - |
| Pocket Dimension | `pocket_dimension` | -6 | NEEDS_MODEL | Pocket exit door (P1) |
| Spatial Arsenal | `spatial_arsenal` | -6 | SHADER_IS_RIGHT | - |
| Singularity | `singularity` | -6 | SHADER_IS_RIGHT | - |
| Dimensional Guillotine | `dimensional_guillotine` | -6 | SHADER_IS_RIGHT | - |
| Open the Ledger | `open_ledger` | -6 | NEEDS_MODEL | The Ledger (P1) |
| Writ | `writ` | -6 | SHADER_IS_RIGHT | - |
| Mana Form | `mana_form` | -6 | SHADER_IS_RIGHT | - |
| Burden | `burden` | -6 | NEEDS_MODEL | Stress grain (P0) |
| The Fracture | `fracture` | -6 | SHADER_IS_RIGHT | - |
| The Last Grain | `last_grain` | -6 | SHADER_IS_RIGHT | covered by stress grain |
| Criticality | `criticality` | -6 | SHADER_IS_RIGHT | covered by stress grain |
| Soul Vow | `soul_vow` | -6 | SHADER_IS_RIGHT | - |
| Soul Valley | `soul_valley` | -6 | SHADER_IS_RIGHT | - |
| The Unwaking God | prop | - | NEEDS_MODEL | Unwaking God (P0) |
| Unwaking Shrine | prop | - | NEEDS_MODEL | Shrine altar (P2) |
| Training Dummy | prop | - | NEEDS_MODEL | Canvas pell (P1) |
| Polymorph Shell | prop | 3 | NEEDS_MODEL | Porcelain hare (P0) |
| Sacrificial Core | prop | - | WANTS_MODEL | Core housing (P2) |
| Astral Gate | prop | - | WANTS_MODEL | Gate mouth (P2) |
| Magic Opponent | prop | - | SHADER_IS_RIGHT | - |
| Wrenched Item | prop | - | SHADER_IS_RIGHT | - |

---

### Porcelain hare (glazed shell, six crack states)
`src/main/resources/assets/magical/models/entity/arcane/porcelain_hare.geo.json`
**Priority** P0 | **Kind** creature | **Prop** Polymorph Shell - the entity
`MagicalEntities.POLYMORPH_SHELL` (`entity/fx/PolymorphShellEntity`), which is **not** a registered skill:
there is no `polymorph_shell` id in `MagicContent`. It is spawned by Arcanum Hare
(`arcanum_hare`, tier 3) at `ArcanumHareSkill.java:115` and worn by the polymorphed **victim**, so the
shell and the cast share one mesh - see the collision note in
[README.md](README.md) and the Arcanum Hare spec in [25-arcane.md](25-arcane.md).

A hare rendered as an ornament rather than as an animal: sitting upright on its haunches, ears laid
back along the spine, forepaws tucked, in smooth glazed ceramic with the soft fat curves of a moulded
figurine. Every form is simplified toward the mould - the haunch is one swelling plane, the chest one,
the skull one - with a visible seam line running from the crown of the head down the spine and along
each flank where the two halves of the mould met. That seam is deliberate: it is where the first crack
starts. It is hollow, and it should look hollow - the base is open and slightly recessed, the walls
read thin at the ear tips. It is not cute; it is still, and it is wrong, because there is a creature
inside it.

This is the purest instance of the complaint that started this survey. `ClassPainters.arcanumHare`
builds the hare out of one 12x6 UV sphere torso, one 10x5 sphere head, two `FxMesh.column` ears and
four `FxMesh.slab` stub legs, all in flat `ColorRole.BRIGHT` ivory on `shardBody()` with no shading
term at all - a glow being asked to be glazed ceramic, which is the one material that is most about
surface and least about light. There is no ear thickness, no haunch, no shoulder, nothing that could
hold a specular highlight. And the mechanic's only health bar is unreadable: six cracks are expressed
as ONE `FxMesh.ring` round the waist getting brighter, so the player cannot count cracks, cannot see
where the shell is failing, and learns how close it is to breaking by counting their own hits. A crack
is damage to a surface, and there is no surface here to damage.

| | |
|---|---|
| Silhouette | Must read as "hare" instantly, because the player has to understand that the mob they were fighting is now this. The two features that carry it are the laid-back ears (which break the egg shape at the top) and the haunch line (which makes the base wider than the shoulders). Seen at three to twelve blocks, level or slightly above; the shell hops away from its attacker, so the three-quarter rear is the most common angle in play and the spine seam must be legible from it. At silhouette it must not be mistakable for a vanilla rabbit. |
| Size | 0.65 tall x 0.4 wide x 0.55 deep blocks (10.5 x 6.5 x 9 px) sitting, ears adding 0.2 (3 px) along the back - roughly twice the 0.32 the painter's torso currently spans, because the current object is under-scale for a thing that used to be a mob. Haunch box 0.36 x 0.26 x 0.34; chest 0.26 x 0.28 x 0.24; skull 0.22 x 0.2 x 0.24; each ear 0.07 x 0.28 x 0.04. Rest pose sitting, facing +Z, origin at the base centre on the ground. |
| Bones | `root` > `body` > `head` > `ear_left`, `ear_right`; `body` > `haunch_left`, `haunch_right` |
| Animation | Mostly rigid - it is porcelain, and porcelain does not squash. The hop is `root` only: a 9-tick arc with no limb motion at all, driven off the existing HOP synced float, which is exactly what sells it as an ornament being moved rather than an animal running. `head` rotates in 15-degree steps toward the nearest attacker, snapping rather than easing, on a 20-tick minimum interval - a doll turning to look. `ear_left`/`ear_right` take a 2-degree damped follow off `root` so the hop has a trailing beat. The crack count is the real animation and it is on the texture, not the bones: each of the six cracks spreads from the mould seam over 6 ticks when the CRACKS accessor increments, and at five the body takes a permanent 1-pixel 4 Hz tremor. At six, every bone separates along the seam over 4 ticks and the shell is gone. |
| Texture | 64x64. Glaze is about value transition, so this is the one place a soft two-to-three-step ramp per curved plane is correct rather than banded. Author the crack states as a single layered PNG and export SIX body files, `porcelain_hare_crack0..5.png`, swapped by the CRACKS accessor rather than composited at runtime, so a crack can never half-apply. Six matching glow files `porcelain_hare_crack0..5_glow.png` carry only the crack lines at that count and nothing else - `crack0_glow` is an entirely transparent image, and that is correct. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#F2FAFF` | high-value step of the registered `arcanum_hare` colour | the glaze field, the bright ceramic the whole object is made of |
| `#B8E8FF` | the registered `arcanum_hare` colour itself | shadowed undersides of the haunch, chin and ear roots, and the recessed hollow base |
| `#72E4FF` | ARCANE ramp variant 0 | the mould seam line, and the first two cracks as they spread from it - cool and thin, like something showing through |
| `#5FE0D0` | ARCANE ramp variant 2 | cracks three through five, widening and shifting colour so the count is readable by hue as well as by area |
| `#B4A0FF` | ARCANE ramp variant 3 | the faint crazing across the glaze at rest, and the flare along every crack edge at the sixth |

**Wiring** - `MagicalClientEvents` line 192 stops binding `POLYMORPH_SHELL` to `ProfileRendererShell::new`
and binds a dedicated renderer that draws the geo model and selects the body and glow texture from the
CRACKS accessor. Keep the profile FX as an underlay the way `EldritchConstructRenderer` does -
`ProfileRendererShell` with the FX radius zeroed - so the sigil still reads without wrapping the ceramic
in a glow. `ClassPainters.arcanumHare` and its `CustomPainters.register("arcanum_hare", ...)` line both
delete, and `ArcanumHareSkill.profile()` drops its `Silhouette.custom("arcanum_hare", 0.6F).forModes(1)`
call; the `.forModes(0)` hex-lens billboard for the windup stays, because that half is light and is
correct. Requires the shared `GeoModels` loader, with a `models/entity/arcane` folder.

---

### Stress grain (the countable unit of the Pile, one model, three textures)
`src/main/resources/assets/magical/models/entity/chaos/stress_grain.geo.json`
**Priority** P0 | **Kind** prop | **Skill** Burden (`burden`, tier -6) - and the visual answer for `last_grain` and `criticality` too

One dense mineral chip, built as three boxes so a modeller can actually cut it at this size: a 3x2x3px
core box, one 2x1x2px box set on top and rotated 30 degrees on Y, and one 3x1x2px wedge box tilted 20
degrees on X across the base. That gives six readable planes and one clear flat "up" face without
pretending to a facet count nothing this small can carry. It is heavy-looking and wider than it is tall,
as if it settled where it landed. No smoke, no halo, no trail: the grain's whole job is to be an object
that is simply there, in a quantity you can count. ONE geo file serves every state - a slack site and an
over-capacity site are the same mesh with a different texture, never a second model, because two meshes
at three pixels would be indistinguishable anyway and would double the loader's work for nothing.

Two failures are being fixed. First, `PileService.paint` uses `ParticleTypes.WITCH` as a primary
identity, which `SKILL_CREATION_NOTES` forbids outright, and purple smoke reads as a lingering potion
effect rather than as load. Second and worse: the counterplay for the entire Authority of Chaos is
stated to be that stress is visible to everyone, so an opponent can break the block it sits on or hit
the body carrying it - but a drifting mote cloud cannot express a NUMBER, and the number is the only
thing that matters. Four stress on a stone block and one stress on it look identical. The `n/cap`
actionbar readout only exists for the wielder, aimed at one site, so the defender - the person the
visibility is supposedly for - gets nothing they can count. An hour of patient seeding is invisible to
its victim, which turns the most deliberate build-up in the mod into an ambush. The mote pass is also
capped at `MOTE_SITE_CAP` per tick, so a large Pile is not even fully drawn.

| | |
|---|---|
| Silhouette | At four to twenty blocks the outline must read as a small hard lump with corners, distinguishable from a spark at a glance. But the silhouette that actually matters is the CAIRN, not the grain: n grains nested on the site's top face, and the height of that little pile is the number. One grain is a nub, two is a pair, four is a visible heap, and past capacity the top grain sits off-centre and overhanging, which is the tell that the site is about to give way. Read from standing eye height looking down at ground sites, and level-on at grains riding a body's shoulders. |
| Size | 0.22 x 0.17 x 0.22 blocks (3.5 x 2.75 x 3.5 px) - big enough that the three boxes are separable on screen. Cairn stack pitch is 0.055 blocks (0.9 px), NOT the grain height: grains nest into each other like gravel, so the tallest legal site (unbreakable, capacity 8, plus one over) is 9 * 0.055 + 0.17 = 0.66 blocks and still clears the block above it. Anything that stacks at grain height would be 1.5 blocks tall and would bury the site. Rest pose: flat base box down, longest axis along X, origin at the base centre so the poser can drop it straight onto a block's top face. |
| Bones | `root` |
| Animation | Rigid - the poser places instances, it does not deform them. Placement is the animation: on Burden the new grain drops from 0.35 blocks above the site over 5 ticks with a single 1-pixel bounce and then STOPS DEAD, and the stopping is the point. Each instance holds a fixed yaw and a fixed 12-degree tilt hashed from its index so a cairn never looks extruded. Over capacity, the topmost instance leans 22 degrees off the stack axis and the whole cairn takes a 1-pixel jitter at 2 Hz - the only motion a loaded site ever has, and it is what Criticality then plays on every cairn in sight at once. When the site gives way, every instance is flung along its fault direction over 6 ticks and removed. A slack site is static and never jitters. |
| Texture | 16x16, three files over the one model: `stress_grain.png` (four flat values, no noise - at 3.5px any texture detail turns to mush), `stress_grain_over.png` (identical but the upper-plane rim is `#FF9BEC`), `stress_grain_slack.png` (identical to the first with a `#2C0524` cleave line corner to corner). Two glow files to match: `stress_grain_glow.png` lighting only the rim texels (about 8 of them) and `stress_grain_over_glow.png` with the same texels in `#FF9BEC`. The slack state uses a fully transparent third glow file rather than skipping the `eyes()` pass, so the three states go through identical code. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#5E0A4C` | CHAOS ramp variant 3 | the grain body, the deep unlit mineral the object is made of |
| `#C81FA6` | CHAOS ramp variant 2, and the registered `last_grain` colour | the two upper planes, so the grain has form without emitting |
| `#FF4FD8` | the registered `burden` colour, CHAOS ramp variant 0 | a thin rim on those upper planes only, the one emissive element at rest |
| `#FF9BEC` | CHAOS ramp variant 1, and the registered `fracture` colour | reserved entirely for the over-capacity state: the leaning top grain's rim steps up to this, so "about to go" has its own colour and not just its own angle |
| `#2C0524` | a darker step of `#5E0A4C` | the cleave line on the slack texture, and the contact shadow band on every grain's lowest pixel so a cairn does not float |

**Wiring** - `PileService.paint` stops calling `level.sendParticles(ParticleTypes.WITCH, ...)` and
instead syncs the Pile's site-to-stress map to nearby clients (it is already a sparse map and is never
saved, so a small dirty-set payload is enough) - which also retires `MOTE_SITE_CAP`, since a mesh
instance costs nothing per tick. A client-side renderer walks that map and instances the grain once per
stress unit at the nested stack pitch, leaning the top instance when n > `ChaosCapacity`, slack texture
when the site is within `Pile.SLACK_TICKS`. Keep the `n/cap` actionbar line for the wielder's aimed site -
it is the precise reading and the cairn is the ambient one. Requires the shared `GeoModels` loader, with
a `models/entity/chaos` folder. This one asset is the complete visual answer for `burden`, `last_grain`
AND `criticality`; none of the other three Chaos skills needs anything of its own.

---

### The Unwaking God (hero creature, arena scale and 210x)
`src/main/resources/assets/magical/models/entity/unwaking/unwaking_god.geo.json`
**Priority** P0 | **Kind** creature | **Prop** The Unwaking God (final boss, 36000-point encounter pool, fifteen phases)

A tall, narrow figure built from smooth carved planes rather than musculature - something that was
made, not born, and has been still long enough to have settled. The proportions are deliberately not
human: the legs are long, thin and barely articulated because it does not walk (the entity has no
gravity and zero movement speed), the torso is a single elongated column with a forward stoop that only
straightens at AWAKE, and the arms are the expressive half of the whole design - roughly 1.6x human
length, with an extra joint above the wrist so a gesture has a curve in it. The head is a featureless
tapered mask with no mouth, tilted 25 degrees down in DORMANT and SLEEPING; its only feature is a
single horizontal seam that opens at AWAKENING. Across the chest, shoulders and outer arms run deep
inlaid channels, CUT AS GEOMETRY and not painted - 2px recessed boxes between the plates - because at
210x a painted line is a smear and a modelled groove still has an edge. Those channels are also the
mechanism for UNBODYING: the plates they bound are separate cubes on their own bones, so the body comes
apart along lines that were visible the whole fight. Silent, weightless, and at rest it should look
less like a creature waiting and more like architecture that has not been told to move yet.

The final boss of the mod is currently a Steve in a blank white fill - `UnwakingGodRenderer` extends
`HumanoidMobRenderer` with a vanilla `PlayerModel` wearing a 203-byte opaque white texture. Every fault
follows from that one fact. It has a player's proportions, so a god with a 36000 pool is exactly as big
as the person fighting it. It has a player's joint set - shoulder and nothing else - so
`UnwakingSceneryRenderer.pose()` drives the sweep that cuts the world, the palm that summons converging
suns and the fists that close a null horizon entirely from `rightArm.xRot/zRot` and `leftArm.xRot/zRot`,
and the `GESTURE_WIND` 40 ticks of wind-up the player is supposed to read is a 32x32 cuboid tilting. The
GIANT passage is not the distant paper doll it looks like on paper: a 1.8-block figure scaled by
`GIANT_SCALE` 210 at `GIANT_DISTANCE` 300 subtends more than the whole viewport, so the player is
standing under a 370-block Steve whose six boxes and 64x64 texture are magnified until one texel covers
several blocks of apparent surface. Fifteen phases all look identical. Worst of all, the DOMAIN_BODY and
`hiddenBody()` states, the unbodying and the reforming, have nothing to unbody FROM - the body that comes
apart is the same six boxes it always was.

| | |
|---|---|
| Silhouette | The outline alone must say "not a person" in the first half second, from across the arena floor and again filling the sky in the GIANT passage. The three features that do that are the arm length, the stoop, and the mask head with no shoulders-to-neck transition. Two angles are load-bearing: low three-quarter from the arena floor looking up (the whole fight), and dead-on front at world scale, where the code turns it to face back down its own bearing so gestures read front-on rather than in profile. Keep the negative space between the arms and the torso generous - a human silhouette with arms at its sides is a solid blob, which is exactly the current problem. |
| Size | 3.6 blocks tall x 1.3 wide across the shoulders x 0.85 deep (58 x 21 x 14 px), stooped; 4.0 blocks (64 px) when it straightens at AWAKE. Arms 2.1 blocks (34 px) shoulder to fingertip; upper arm 0.9, forearm 0.8, hand 0.4. Head mask 0.5 x 0.6 x 0.45. Plate boxes minimum 4px on their shortest side. Texture space 128x128. Rest pose: standing, arms hanging, head tilted 25 degrees down, facing +Z, origin between the feet. Everything is multiplied by `GIANT_SCALE` 210, so every seam channel must be at least 2px deep as real geometry - a 2px groove becomes 26 blocks of visible shadow at that scale, which is the whole reason it works. |
| Bones | `root` > `hips` > `body` > `chest` > `plate_chest_left`, `plate_chest_right`, `plate_back`; `chest` > `neck` > `head` > `mask_upper`, `mask_lower`; `chest` > `arm_right` > `forearm_right` > `hand_right`; `chest` > `arm_left` > `forearm_left` > `hand_left`; `hips` > `leg_right`, `leg_left` |
| Animation | Phase-driven, all procedural, no keyframes in the file. DORMANT/SLEEPING: `head.xRot` +25, `body.xRot` +12, arms hanging, mask shut, nothing moving at all - a boss that idles is a boss that is awake. AWAKENING: over 60 ticks `body` straightens to 0, `head` lifts to 0, and `mask_upper`/`mask_lower` part by 14 degrees each, the one moment the seam opens. AWAKE onward: a 6-second 2-degree sway on `chest.zRot` and nothing else, so every real motion is a gesture. The three pose values `ClientUnwakingEncounter.bodyPose` already sends map to `arm_right` + `forearm_right` combinations rather than to a single shoulder angle, so a raised arm now has an elbow in it. UNBODYING and REFORMING are what the plate bones exist for: `plate_chest_left`, `plate_chest_right` and `plate_back` translate out along their own normals to 0.5 blocks and rotate 20-40 degrees over the 60-tick cinematic, held open through the trials (`hiddenBody`), and drawn back over REFORMING's first 40 ticks - which is also exactly when `damageable()` turns back on, so the plates closing IS the tell that it can be hit again. DEATH: `hips` drops, `body` folds forward 70 degrees, `arm_right` swings back, plates all release at once. `UnwakingSceneryRenderer.pose()` drives the same bones for the GIANT passage: sweep lifts `arm_right` and brings `forearm_right` through the cut, palm pushes both hands forward, fists closes both arms across `chest` - all now with a forearm, so a gesture reads as a gesture and not as a rotating box, and the 40-tick wind-up finally has a joint to wind. |
| Texture | 128x128, Box UV only. Deliberately LOW-detail: at 210x a texel spans several blocks, so paint only large flat value blocks - three values of `#E9E7E2` (lit top planes, side planes, underside) with hard boundaries that fall on box edges rather than mid-face, and no gradients, noise or painted panel lines anywhere. Every line the player is meant to see is a modelled groove instead. Two glow files: `unwaking_god_glow.png` with the `#FFD166` channel interiors and mask interior, everything else fully transparent (it draws on `RenderType.eyes()`, which blends, so a non-transparent field washes the body); and `unwaking_god_final_glow.png`, identical geometry in `#C997FF`, swapped at `UnwakingPhase.enraged()`. Keep the existing `textures/entity/unwaking_god.png` path alive until `UnwakingSceneryRenderer`'s mirror path is confirmed to be its only remaining user. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#E9E7E2` | `UnwakingAssaultRenderer.INK`, verbatim | the carved plane surfaces, the body's whole field, so the figure and the domain's backdrop are demonstrably one material |
| `#161821` | the same file's `DARK_INK` | inside faces of the cut seam channels and the contact shadow under every overhang; also the colour the whole model lerps toward under `ClientUnwakingEncounter.inversion()`, which the texture must survive |
| `#FFF4DB` | `UnwakingHazardRenderer.WHITE` | a one-pixel highlight along the top arris of every plate and the crown of the mask - the only thing giving form on an otherwise valueless white body |
| `#FFD166` | `UnwakingHazardRenderer.GOLD`, the encounter's hazard colour | the light inside the seam channels and behind the opened mask seam, so the body glows in the same language its attacks warn in |
| `#C997FF` | `UnwakingHazardRenderer.VIOLET`, reserved for move-defence hazards | the seam light only in FINAL/enraged, via the swapped glow texture; the player learns "violet means you cannot block this" from the hazards and then reads it on the body |

**Wiring** - `UnwakingGodRenderer` stops extending `HumanoidMobRenderer` and stops baking
`ModelLayers.PLAYER`; the nested `WhiteBipedModel` is deleted and its phase logic moves into a poser
class alongside `client/renderer/eldritch/EldritchPose` (same shape: static rest pose in the file, bones
addressed by name, driven every frame). `UnwakingSceneryRenderer`'s single static `figure` field must
split in two - `giant()` takes the new god model and the new poser, `mirror()` keeps its own vanilla
`PlayerModel` and the player's own skin, because those copies are reflections of the player and are
correct. `UnwakingSceneryRenderer.pose()` is rewritten against the new bone names and gains the forearm
term. Requires the shared `GeoModels` loader, with a `models/entity/unwaking` folder.
`UnwakingHazardRenderer` is untouched - it is a debug hitbox view, not a visual.

---

### Pocket exit door (freestanding lost-space doorway)
`src/main/resources/assets/magical/models/entity/space/pocket_exit_door.geo.json`
**Priority** P1 | **Kind** architecture | **Skill** Pocket Dimension (`pocket_dimension`, tier -6)

A doorway standing free in front of the room's north alcove: a frame of dressed dark stone on a shallow
threshold slab, with the black wall visible around its outside edge. The jambs are square-section posts
with a chamfer on the inner arris so the opening reads as cut rather than drawn, and they carry a lintel
that oversails them by two pixels at each end - that overhang is the whole reason it reads as built. A
single leaf is hung on the left jamb on two strap hinges and stands permanently ajar at about 100
degrees, thick enough (2px) that its edge is visible, so the opening is unambiguously an opening and the
player never has to guess whether it is shut. The stone is visibly quarried, not smooth: two-pixel course
lines across the jambs, a worn dish in the middle of the threshold where a thousand exits have crossed
it. Nothing on it glows except the inlay running the inside face of the frame. The existing veil quads
keep filling the opening behind it, so the frame surrounds light rather than replacing it.

`SpacePocketPortalRenderer.renderDoor` is eight overlapping passes of additive line work at width
`radius*1.42` by height `radius*3.3` - roughly 400 quads: two veil quads, four 44-segment jagged rings
each on its own phase, SIX nested `frame()` rectangles with alternating cyan line colours faking a door
frame, thirteen swaying horizontal strands standing in for a leaf, twenty-four twinkling diamonds, ten
vertical strands, five chevrons and one pulsing outer frame. Six concentric additive rectangles is a
drawing of a door frame made out of light, and light has no jamb, no thickness and no hinge side, so at
any angle other than dead-on it collapses to a bright smear. It is also the single most important object
in the room - it is the way out, and the player exits by WALKING INTO it (the trigger box is
`getBoundingBox().inflate(1.45, 1.8, 1.45)`, with no interaction prompt) - so the one thing the object
must communicate is "this is a threshold you step through", and a flat plate of light communicates the
opposite. It stands in front of a real 5x5 alcove cut into a real wall by `SpacePocketService.buildRoom`,
so the player has a built opening right behind it to compare it against.

| | |
|---|---|
| Silhouette | The outline alone must say "doorway" from across the 37-block chamber: a hard rectangle of frame with a darker rectangle inside it, sitting on a plinth wider than the posts, with the leaf standing off to one side breaking the symmetry. The oversailing lintel and the plinth are the two features that separate it from a picture frame. Seen almost always from the front and slightly below - the player spawns at room centre one block up and walks at it - so the underside of the lintel and the top face of the threshold are both in shot and must be modelled, not assumed away. |
| Size | 2.8 wide x 4.5 tall x 0.5 deep blocks (45 x 72 x 8 px), which fills the 5x5 alcove behind it properly and matches the 2.06 x 4.79 the additive door currently claims. Clear opening 1.9 wide x 3.5 tall (30 x 56 px) - inside the 1.8-block vertical reach of the trigger box, so the player crosses the threshold at the moment the frame says they do. Threshold slab 3.2 x 0.125 x 0.8 (51 x 2 x 13 px). Leaf 1.9 x 3.5 x 0.125. Rest pose: leaf ajar at 100 degrees off the frame plane, frame normal facing +Z (the door faces south into the room), origin at the centre of the threshold's top face so the entity position sits on the floor. |
| Bones | `root` > `threshold`, `frame` > `lintel`, `frame` > `hinge` > `leaf`, `frame` > `inlay` |
| Animation | `root` holds the entity yaw and nothing else. On spawn the whole model fades up over 12 ticks on the alpha the renderer already computes as `fade`, and `inlay` brightens over the same 12 ticks - no new server state, no proximity check, no per-tick logic. Idle: nothing moves; a door that breathes is a door you do not trust, and the vortex light in the opening is already doing all the moving this object needs. On the despawn path (`clearOldExitDoors`) `hinge.yRot` eases from 100 to 0 over 6 ticks so the leaf shuts, then the model fades out over 6 - a door that vanishes open never looked like it was closed behind you. That is the complete animation: two fades and one shut. |
| Texture | 64x64. Must read as cold dressed stone under a flat `0xF000F0` light - the pocket has no sun, so all the form has to be painted, with a two-value step between the lit top faces and the shaded side faces. `pocket_exit_door_glow.png` carries ONLY the jamb/lintel inlay strip, the two hinge pins and the threshold dish; every other texel fully transparent, or the `RenderType.eyes()` pass washes the stone (`EldritchGlowTexturesTest` is the pattern to copy). |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#0B0D14` | frame and jamb stone, the darkest value | reads against the room's BLACK_CONCRETE shell by being slightly bluer, not lighter |
| `#1E1230` | taken from the room's own CRYING_OBSIDIAN trim | course lines, hinge straps and the leaf's field, so the door belongs to the chamber |
| `#5DA8FF` | the registered `pocket_dimension` colour, SPATIAL ramp variant 3 | the inlay strip on the inner face of both jambs and the lintel underside - the only emissive pixels on the asset |
| `#82E8FF` | SPATIAL ramp variant 2 | the threshold's worn dish and the two hinge pins, a step hotter than the inlay so the eye lands on the floor first |
| `#B4F1FF` | SPATIAL ramp variant 1 | a one-pixel highlight along the top arris of the lintel and the leading edge of the leaf, so the leaf's thickness is visible from the side |

**Wiring** - `SpacePocketPortalRenderer.renderDoor()` deletes entirely, all eight passes. Its helpers
`veil()`, `frame()`, `line()`, `jaggedRing()` and `diamond()` are shared with `renderTear`, so keep the
ones `renderTear` calls (`veil`, `jaggedRing`, `line`) and delete `frame()` and `diamond()`, which only
the door used. The `MODE_EXIT_DOOR` branch draws the geo model, then one veil quad in the opening so the
threshold still glows. `renderTear` and `MODE_ENTRY_PORTAL` are untouched - a tear in space is a wound in
the air and stays a shader. This asset is where the shared `GeoModels` loader work should land first,
since eight of the nine assets in this sheet wait on it.

---

### The Ledger (open book, shoulder-borne)
`src/main/resources/assets/magical/models/entity/mana/mana_ledger.geo.json`
**Priority** P1 | **Kind** prop | **Skill** Open the Ledger (`open_ledger`, tier -6)

A heavy open ledger hovering at the wielder's left shoulder, tilted as if being read over. Two thick
page blocks (4px each) splay from a central spine, the outer edges slightly convex so the block of paper
reads as many leaves rather than one slab; the spine is a raised ridge with two sewn bands across it.
The covers are stiff board wrapped in dark hide, oversailing the pages by one pixel on all three open
edges - that lip is what stops it reading as a folded card. A ribbon marker trails from the head of the
spine, and a single clasp strap hangs loose from the fore-edge of the lower cover. The written surface is
the only bright thing on it: eight rule-lines with short ticks of writing, and the number of lit rows is
the number of spells witnessed.

The Authority's central object is currently invisible. `ManaLedgerService` toggles a flag and pushes
actionbar lines; the book exists only as a page in `client/WritOverlay`, drawn while the Writ key is
held. A wielder standing with the Ledger open looks identical to one standing with it shut, which breaks
the skill's own fiction twice over: the description says "keep your book open", and the counterplay is
supposed to be that other casters know they are being witnessed before they spend a spell in front of
you. An actionbar line on the wielder's own screen is not a tell - the person it is aimed at never sees
it. This is not a shader failing to be a model, it is no visual at all, which is worse. It is also the
cheapest big win in the group: one small prop, always in the same place relative to the shoulder, always
seen at conversational range by exactly the people who need to read it.

| | |
|---|---|
| Silhouette | From outside, at six to fifteen blocks, the outline must read as an open book in profile - a shallow V of paper on a darker board, with the spine ridge and the trailing ribbon breaking the symmetry so it cannot be mistaken for a floating page or a map. Almost always seen from the side and slightly behind the wielder, because the person who most needs to read it is the caster standing opposite. The caster's own first-person view is not the important angle and the model should not be tuned for it. |
| Size | 0.44 wide open x 0.34 deep x 0.09 thick blocks (7 x 5.5 x 1.5 px) at rest, drawn at 1.0 scale beside the shoulder. Covers 0.22 x 0.34 x 0.02 each; page blocks 0.20 x 0.32 x 0.025 each. Rest pose: open flat with the spine along X, pages facing +Y, so the pose code only has to tilt it rather than unfold it. |
| Bones | `root` > `spine` > `cover_left` > `page_left`; `spine` > `cover_right` > `page_right`; `spine` > `ribbon`; `cover_left` > `clasp` |
| Animation | `root` is anchored to the wielder's left shoulder and holds a slow 3-degree sway on `zRot` with a 4-second period plus a 0.02-block bob, so the book has weight without flapping. Opening: `cover_left`/`cover_right` `xRot` from +85 to -12 and `page_left`/`page_right` from +80 to -8 over 16 ticks, easing out - closing runs it backwards over 10, and that pair of states is the whole point of the asset, because it is the only thing an opponent can read. Every time a spell is witnessed, `page_right` does a single 6-tick flick (`zRot` to -14 and back) and the glow layer steps up one rule-row. At `ManaLedger.MAX_WRITS` the flick is replaced by a 3-tick shudder on `spine`, so "full" is legible without a message. `ribbon` lags `root` by two ticks on a damped follow; `clasp` swings freely off `cover_left` with the same lag. |
| Texture | 32x32, tiny and legible - the rule-lines must survive being three pixels tall on screen, so paint them as solid single-texel rows rather than dithered. Author eight discrete rule-rows and export the glow as NINE files, `mana_ledger_rows0..8_glow.png`, one per lit-row count, selected by `ManaLedger.witnessed().size()` clamped to 8 - swapping a texture is cheaper and cannot half-apply the way a runtime tint can. In every one of them only the `#FFE7A8` rows are opaque; the hide covers, ribbon and clasp are fully transparent, and `rows0` is an entirely transparent image. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#F0F4FF` | the registered `open_ledger` colour | the page field, the brightest surface on the model |
| `#E6ECFF` | the registered `writ` colour | the shadowed inner gutter and the page block's edge striations, tying the book to the Writ it authorises |
| `#FFE7A8` | `WritOverlay.PAGE_COLOR` verbatim | the rule-lines and the rows of written ticks, so the object in the world and the page in the overlay are demonstrably the same page |
| `#9AB8FF` | ARCANE ramp variant 1 | the hide covers and the sewn spine bands |
| `#72E4FF` | ARCANE ramp variant 0 | the clasp, the ribbon and the spine ridge highlight |

**Wiring** - New: a client-side layer on the player renderer, the way vanilla draws a cape, driven by
`PlayerMagicState`'s ledger-open flag (which already syncs) and `ManaLedger.witnessed().size()` for the
lit row count. No entity, no network traffic beyond what already flows. Requires the shared `GeoModels`
loader, with a `models/entity/mana` folder. None of `ManaLedgerService`'s actionbar lines need to
change; they stop being the only signal.

---

### Training dummy (canvas-and-straw pell)
`src/main/resources/assets/magical/models/entity/prop/training_dummy.geo.json`
**Priority** P1 | **Kind** prop | **Prop** Training Dummy

A practice pell: a squat cross-braced post driven into a heavy sand-filled base, wearing a stuffed
canvas torso lashed at the waist and the shoulders. The torso is a barrel of sacking with visible seam
stitching and straw escaping at the neck and the wrists; the crossbar is a plain timber arm running
through the shoulders, with a blunt stub at each end where a limb would be - no hands, no legs. The head
is a smaller stuffed sack cinched with cord, blank apart from a painted target ring on the chest and a
second on the sack. It should look hit: the canvas dented on the strike side, the ring's paint worn
through in the middle, a dark scuff band at chest height. Nothing on it is symmetrical about the vertical
- the lashings are wound at different heights on each shoulder - because a symmetrical prop reads as a
character.

`TrainingDummyRenderer` bakes a `PlayerModel` from `ModelLayers.PLAYER` and calls `renderToBuffer`
directly with `DefaultPlayerSkin.getDefaultTexture()` and an ARGB tint of `SAND` 0xFFD9C9A8, with no
`setupAnim` call anywhere in the class - it is Steve, dyed beige, standing in the raw rest pose. The
javadoc is right that it must not animate, but rest-pose Steve does not read as a practice target - it
reads as a player standing very still, which is actively confusing in a mod that also spawns
`MagicOpponentEntity` as an actual player clone with a real skin. Two things that are mechanically
opposite (one is a meter, one fights back) are drawn as the same humanoid in the same pose, differing
only by tint. The tint is also doing the work a model should do: "canvas over straw" is stated in the
source and delivered as a uniform multiply over a skin that still has a face on it.

| | |
|---|---|
| Silhouette | Must never be mistakable for a person from any angle, at any range, and specifically must not be mistakable for the MagicOpponent clone that may be standing next to it. The two features that guarantee that are the horizontal crossbar arm with blunt stubs (a T, not a Y) and the wide conical base - a human has neither. Read from the front at four to ten blocks, standing, because the player walks up to it and swings, and the readout hangs above it so the head must not compete with the text. |
| Size | 1.9 tall x 0.95 wide across the crossbar x 0.5 deep blocks (30 x 15 x 8 px). Base 0.9 across, 0.3 tall (14 x 5 px). Torso barrel 0.6 x 0.75 x 0.5 (10 x 12 x 8 px). Head sack 0.35 x 0.4 x 0.35. Crossbar 0.95 x 0.12 x 0.12. Rest pose: upright, facing +Z, origin at the base centre on the ground, no articulation. Total height must stay under the 2.4 blocks the readout hangs at so the sack never overlaps the title row. |
| Bones | `root` |
| Animation | None, by design, and that is the point of the asset. The only permitted motion is a 4-tick, 3-degree damped tilt of `root` away from the hit direction when damage lands, settling back - which is not animation of the dummy but acknowledgement of the blow, and it must finish inside the time the readout takes to update so it never competes with the number. The parry and QTE toggles get a static change rather than a moving one: the parry tag lights the chest ring, the QTE tag lights the sack ring, both as glow-texture states, so the header row above its head and the object below agree without either moving. |
| Texture | 64x64. Woven canvas needs texel-level noise to sell it, which is affordable here because the dummy is always looked at from close range - this is the one asset in the sheet that can carry fine detail. Four glow files, `training_dummy_glow_none/parry/qte/both.png`, each lighting only the ring or rings whose toggle is on and fully transparent everywhere else; `_none` is an entirely transparent image, which is the common case. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#D9C9A8` | `TrainingDummyRenderer.SAND`, the tint's rgb | the canvas sacking of the torso and head, the field of the whole model |
| `#A8987B` | a darker value step of `#D9C9A8` | the shaded underside of the barrel, the seam stitching and the fold shadows, so form is painted rather than tinted |
| `#6E6350` | the darkest step of the same | the timber post, the crossbar, the lashing cord and the scuff band at chest height |
| `#F7D774` | `TrainingDummyRenderer.HEADER_INK` | the painted target rings on the chest and the sack, lit when the corresponding toggle is on, matching the header tag above its head exactly |
| `#E6EEF8` | `TrainingDummyRenderer.LINE_INK` | the escaping straw at the neck and wrist stubs - the one cool value on an otherwise warm object, so the prop separates from sand and desert terrain |

**Wiring** - `TrainingDummyRenderer` drops the `PlayerModel` field, the `ModelLayers.PLAYER` bake, the
`SKIN` constant and the `SAND` tint from `render()`, and draws the geo model in the same pose frame it
already sets up (yaw, `scale(-1,-1,1)`, translate to feet - note the geo path needs its own origin
handling, so the -1.501 translate goes). Keep `lines()` and the `State` fields exactly as they are; the
readout is the correct half of this renderer and must not move, since it is what the whole prop exists to
display. `state.parry` and `state.qte` select the glow texture. Requires the shared `GeoModels` loader,
with a `models/entity/prop` folder.

---

### Unwaking shrine (altar block, non-cube, three states)
`src/main/resources/assets/magical/models/block/unwaking_shrine.json`
**Priority** P2 | **Kind** architecture | **Prop** Unwaking Shrine

A low altar that does not fill its block: a stepped plinth of pale dressed stone rising to a chamfered
upper stage, with a shallow square dish sunk into the top face. Four short buttresses at the corners,
each stopping one pixel short of the plinth's edge so the silhouette has notches in it and never reads as
a cube from any angle. The vertical faces carry the same inlaid seam lines as the god's plates - the
shrine is made of the same material as the thing it wakes, and that is the only lore the object has to
tell. The dish is dark and dead when the encounter is not ready; the seam lines run down from the dish's
rim to the plinth base like something has been draining out of it for a very long time. Every element is
axis-aligned and every dimension lands on a whole pixel, because this is a vanilla block model and it
gets no rotation.

The file is currently two lines of JSON: parent `minecraft:block/cube_all`, `textures.all =
minecraft:block/quartz_block_bottom`. There is no block entity renderer and no blockstate property. A
full cube of vanilla quartz is indistinguishable from decoration, and there is nothing on it that says
press me, nothing that says what state the encounter is in, and nothing that distinguishes an armed
shrine from one whose fight is already running. The most consequential interaction in the mod is a
right-click on a block the player has no reason to right-click. It is also the cheapest asset in this
sheet by a wide margin, and the only one that needs no Bedrock geometry and no loader work.

| | |
|---|---|
| Silhouette | Must not be a square. The notched corners, the stepped profile and the fact that the top sits at 13 of 16 pixels rather than 16 are the three things that make it read as a made object and as something you approach. Seen almost entirely from a standing player's eye height at two to four blocks, looking down at maybe 25 degrees - so the top face and the dish are the primary read and deserve the detail budget, and the underside can be a single flat plane. |
| Size | Lower stage 14 x 5 x 14 px centred in the block (1,0,1 to 15,5,15). Upper stage 12 x 6 x 12 px (2,5,2 to 14,11,14). Cap 10 x 2 x 10 px (3,11,3 to 13,13,13). Dish sunk 2 px into the cap, 6 x 6 px centred. Four buttresses 3 x 9 x 3 px at (1,0,1), (12,0,1), (1,0,12), (12,0,12). Total 0.875 x 0.8125 x 0.875 blocks sitting on the floor. Not directional, no rotation. |
| Bones | none - vanilla block JSON elements, not a geo file |
| Animation | Rigid; it must never rotate, float or hover - it is masonry. All state lives in a blockstate enum property set by `UnwakingEncounterService`: DORMANT, READY, RUNNING, with three model variants pointing at three textures that differ only in the dish. Vanilla JSON block models have no per-face emissive in 1.21.4, so the dish glow comes from two things together: the READY and RUNNING textures paint the dish at full value, and `UnwakingShrineBlock` sets `lightLevel` from the property (0 / 7 / 5). If a true full-bright dish is wanted later, add a four-quad BER drawing only the dish face on `RenderType.eyes()` - do NOT try to express it in the JSON. |
| Texture | Three 32x32 files at `textures/block/unwaking_shrine_dormant.png`, `_ready.png` and `_running.png`, replacing `minecraft:block/quartz_block_bottom`. Identical apart from the 6x6 dish patch. Three values of `#E9E7E2` for top / side / chamfer plus the `#161821` seam lines, hard-edged, no dithering. No glow PNG - the state is carried by the texture swap and the block's light level, because the dish colour is state and not decoration. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#E9E7E2` | the encounter's INK | the dressed stone field on every face, the same material as the god |
| `#161821` | the encounter's DARK_INK | the inlaid seam lines, the chamfer shadows and the joint lines between the plinth stages |
| `#FFF4DB` | `UnwakingHazardRenderer.WHITE` | a one-pixel highlight on the top arris of each stage and each buttress cap |
| `#FFD166` | the encounter's GOLD | the dish interior in the READY state - the shrine armed and waiting to be pressed |
| `#69B8A1` | the encounter's SAFE teal | the dish interior in the RUNNING state; the one colour in the fight that means "this is not a threat", so a returning player can tell from ten blocks whether the run is still going |

**Wiring** - Replace the `cube_all` parent in `assets/magical/models/block/unwaking_shrine.json` with
authored elements, and add `assets/magical/blockstates/unwaking_shrine.json` with the three variants;
`models/item/unwaking_shrine.json` already parents to the base model and needs no change beyond pointing
at the DORMANT variant. `UnwakingShrineBlock` gains the enum property, `Properties.noOcclusion`, a
matching `VoxelShape` so the non-cube collides the way it looks, and a `lightLevel` lambda.
`UnwakingEncounterService.ready` sets READY; the run start and end set RUNNING and DORMANT. No entity
model loader involvement - this is the one asset in the sheet that needs no Bedrock geometry.

---

### Sacrificial core (housing, spike crown and dense heart)
`src/main/resources/assets/magical/models/entity/prop/sacrificial_core.geo.json`
**Priority** P2 | **Kind** prop | **Prop** Sacrificial Core - WANTS_MODEL

Three parts in one file. The HOUSING is a cracked basalt drum, irregular and octagonal, widest at the
base, its top third split open along four fissures so the hollow is visible. The CROWN is fourteen spikes
of dark crystalline bone erupting through the housing from inside on the same golden-angle directions the
renderer already computes - long, tapering, square in section rather than round, each with a visible root
where it has broken the stone and a hairline split running back down it; three are noticeably longer than
the rest so the crown is not a uniform urchin. The HEART hangs in the hollow: a compressed faceted ovoid,
matte and near-black, deliberately NOT emissive, so the light of the shells passing over it has something
to fall on. This is authored as Bedrock geometry and NOT as a vanilla block JSON, because fourteen
golden-angle spike directions are arbitrary three-axis rotations and the vanilla block model format allows
one axis at 22.5-degree steps - the crown is simply not expressible there.

This is the textbook hybrid the middle verdict exists for. The block model is parent `cube_all` on
`minecraft:block/magma`, so the ritual object has no identity of its own, and all the character lives in
an additive shader hovering inside it - which is doing the two things it is worst at. The "dense black
heart" of the javadoc is drawn pure white at alpha 250, so the densest object in the design is the
brightest pixel on screen; it cannot read as mass, because mass is defined by absorbing light, not
emitting it. The fourteen spikes are pairs of crossed flat quads fading to zero alpha at the tip, so they
have no thickness, no root, no end and no direction you can trust - they read as emission rays, and
because the whole assembly yaws at 0.75 deg/tick they sweep, which is the one thing a spike driven through
stone must not do. The swelling shockwave shells and the steady outer aura, by contrast, are exactly
right and must not be touched; a modelled shockwave would be strictly worse.

| | |
|---|---|
| Silhouette | The spike crown is the whole read: from ten blocks the outline must be a fat drum with fourteen thorns through it, unmistakable against a cube-shaped world. The widening base and the three long spikes are what keep it from reading as a mine or a sea urchin. Seen almost always level or from slightly above at three to eight blocks, and it is a ritual centrepiece, so the top opening and the heart inside it must be visible from a standing player's downward angle. |
| Size | Drum 0.75 x 0.5625 x 0.75 blocks (12 x 9 x 12 px), centred on the floor of its block space. Spikes: eleven at 0.25 blocks (4 px) long, three at 0.5 blocks (8 px), each 2 px square at the root tapering to 1 px, rooted at 0.15 blocks from centre exactly as `drawSpikes` does. Heart ovoid 0.22 x 0.19 x 0.22 (3.5 x 3 x 3.5 px), floating 0.375 blocks (6 px) up in the hollow. Total including the longest spikes stays inside 0.95 blocks so it never pokes a neighbouring block. |
| Bones | `root` > `drum` > `spike_00` .. `spike_13`; `root` > `heart` |
| Animation | `root`, `drum` and all fourteen spike bones are rigid and stationary, and that is the change - the current renderer yaws the entire assembly at 0.75 deg/tick and rolls it on a sine, which is the other half of why it reads as an effect rather than a fixture. Both rotations go away. Author each spike as its own BONE with a three-axis rotation rather than as a rotated cube inside a shared bone: the parser takes three-axis rotation on either, but a bone is what a Blockbench Bedrock export handles cleanly and is how `GeoModelBaker` prefers to receive it. `heart` keeps the existing `heartbeat()` term as a 0.022-block uniform scale pulse and nothing else - no rotation, no bob. The three shockwave shells and the outer aura keep running on `MagicalRenderTypes.sacrificialCore()` completely unchanged, now expanding out through a solid crown instead of through empty air, which is the whole payoff. |
| Texture | 64x64 for all three parts on one sheet, hard-edged and matte - basalt must not shine or it competes with the shells passing over it. `sacrificial_core_glow.png` lights only the fissure interiors and the fourteen spike splits, under 15% of texels, everything else fully transparent. The heart's texels are fully transparent in the glow file, which is the single most important line in this spec: its density is the whole reason the shells read. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#4A0710` | BLOOD ramp variant 3 | the basalt drum, the darkest and largest surface, matte |
| `#8A0B1E` | BLOOD ramp variant 2 | the fissure walls and the broken roots where the spikes have come through, one value up so the damage reads |
| `#C4122B` | BLOOD ramp variant 0 | the heart ovoid's facets: dense, saturated, and deliberately NOT emissive, so the shells have something to illuminate |
| `#E8425E` | BLOOD ramp variant 1 | the light inside the fissures and the hairline split along each spike - the only emissive pixels on the model |
| `#C33A32` | the shockwave shell colour the renderer already writes as (195,58,50) | the spike bodies, so the crown and the shells that pass through it are visibly one material |

**Wiring** - `assets/magical/models/block/sacrificial_core.json` stays a simple non-cube JSON plinth (or
stays magma - a lower call), because the interesting geometry cannot live there. In
`SacrificialCoreRenderer.renderCore`, delete `drawSpikes()` entirely, delete the first `drawSphere()` call
(radius 0.185, alpha 250) that makes the heart, and delete the two `mulPose` rotations at the top; draw
the geo model in their place, applying the heartbeat scale to the `heart` bone only. Keep the three
shockwave shells and the steady outer field exactly as they are. `SacrificialCoreSpecialRenderer` calls
the same `renderCore` and inherits the change for free. The block needs `noOcclusion` and a matching
`VoxelShape`. Requires the shared `GeoModels` loader, with the same `models/entity/prop` folder as the
training dummy.

---

### Astral gate mouth (the ring the vortex is a hole in)
`src/main/resources/assets/magical/models/entity/space/astral_gate_frame.geo.json`
**Priority** P2 | **Kind** architecture | **Prop** Astral Gate - WANTS_MODEL

A heavy ring standing in the block's facing plane, framing the vortex disc: an octagonal band of dark
worked stone with a square outer profile and a chamfered inner lip that turns back toward the funnel, so
the mouth visibly recedes and agrees with `FUNNEL_DEPTH`. Eight short keystones sit at the octagon's
corners, each standing 1 px proud of the band, and between them the band carries a recessed channel of
inlay running the full circumference. The ring is thicker at the bottom than the top - it is built, and
it was built to stand - and two stubby feet drop from the lower keystones to the host block, which is the
only place the ring touches anything. Nothing about it spins; the vortex behind it does all the moving,
and the ring's stillness is what makes that motion read as depth.

The vortex is genuinely good and is not the problem - `AstralGateRenderer.renderGate` emits a 10 x 36
mesh with differential twist, flux harmonics and a receding throat, and a modelled vortex would be
strictly worse. That is the false-positive trap on this entry and it is being refused. The problem is
that a 3-block disc hangs out of an untouched vanilla crying obsidian cube, so a thing three blocks
across is emitted by a thing one block across and looks like any other decorative block in the world. The
gate has no jamb, no mouth and no edge - the disc simply stops at the alpha rolloff, which is why the rim
needs flux harmonics to have any character at all. And seen from the side the disc is edge-on, so a player
walking past a gate sees nothing.

| | |
|---|---|
| Silhouette | Front-on, a ring with eight flats and a visible band thickness - the chamfered inner lip means the band's apparent width changes with viewing angle, which is what stops it being a flat annulus. From the side it is a thin standing hoop on two feet, and that profile is the one that matters most, because a player walking past a gate at an angle currently sees the disc edge-on and therefore sees nothing at all. Read at four to twenty blocks, level. |
| Size | Inner clear diameter 3.1 blocks (just outside the 3.0 the `PORTAL_RADIUS` 1.5 disc spans, so the rolloff dies behind the lip). Outer octagon 3.9 blocks across, giving a band 0.4 blocks (6.4 px) wide - wide enough to carry a chamfer, a recessed channel and proud keystones, where a 3.4-block outer would leave only 2.4 px and none of those features would fit. Depth 0.375 blocks (6 px). Keystones 0.35 x 0.35 x 0.44 at the eight corners, standing 1 px proud on the outer face. Feet 0.2 x 0.45 x 0.3. The 3.9-block span is +/-1.95 from the block centre and therefore still inside the existing `getRenderBoundingBox` `inflate(2.0)`, so no culling change is needed. Rest pose: standing in the XY plane, normal +Z, matching the frame `AstralGateRenderer` sets up after its FACING yaw, origin at the block centre. |
| Bones | `root` |
| Animation | Rigid and stationary, deliberately. The only change over the object's life is a 12-tick fade-up of the inlay channel when the gate first activates. Do not rotate it, do not bob it, and above all do not counter-spin it against the vortex: the ring exists to be the fixed thing, and the moment it moves the funnel stops reading as depth and the whole asset is wasted. |
| Texture | 64x64. Dark worked stone with hard value steps - the ring is backlit by the vortex through its own opening, so its front faces are in shadow and must be painted that way rather than relying on scene light. `astral_gate_frame_glow.png` carries only the inlay channel and the inner lip, everything else fully transparent. Share the sheet's stone values with `pocket_exit_door` so the two spatial doorways are demonstrably quarried from the same rock. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#1A1026` | a darker step of the crying obsidian the block currently wears | the band's outer faces and the keystones, the mass of the object |
| `#5DA8FF` | SPATIAL ramp variant 3, shared with the pocket exit door | the inlay channel running the full circumference - the only continuously lit element |
| `#82E8FF` | SPATIAL ramp variant 2 | the chamfered inner lip facing the funnel, catching the disc's own light so the mouth and the vortex agree |
| `#B4F1FF` | SPATIAL ramp variant 1 | a one-pixel highlight on the outer arris of each keystone, which is what gives the octagon its corners at range |
| `#88DFFF` | SPATIAL ramp variant 0 | the two feet and the contact where they meet the host block, tying the ring to its anchor |

**Wiring** - Draw it in `AstralGateRenderer.render` immediately before the existing `renderGate` call,
inside the same `pushPose` after the FACING yaw, so it inherits the facing for free. `renderGate` itself
is untouched - the mesh, the twist, the flux and the alpha rolloff all stay. `getRenderBoundingBox`
already inflates by 2.0 and covers the 3.9-block ring. `AstralGateSpecialRenderer` (the item view) should
take the ring too, since a gate in the hand currently looks like a spinning disc with no context. The
block's own `cube_all` model can stay crying obsidian or become a small plinth; that is a separate, lower
call. Requires the shared `GeoModels` loader, with the same `models/entity/space` folder as the pocket
exit door.

---

## Left as shader, deliberately

**Create Subspace** (`create_subspace`) - A subspace boundary is not matter; it is a surface you must see
the world through, from both sides, at radius 4 and at radius 32. Every property a Blockbench model would
add is a property this object must not have: a mesh has a fixed tessellation (`SubspaceLod` is a function
of distance/radius precisely because the silhouette error of an n-gon seen from its own centre has no
radius in it), it has a texture whose texel density would smear at radius 32, and it would need depth
write, which is exactly the bug that made water and glass vanish behind the old `lightning()` dome.

The optics were rewritten after this survey was taken (commit `571199a`), and the rewrite makes the
verdict stronger rather than weaker. The pane no longer carries visibility at all: it is
`SubspaceOptics.A_PANE`, a flat 3% tint, and everything legible is a **chamfer** - a lip darkening toward
`BODY` `#121A26` meeting a lip lightening toward `GLAZE` `#DCEBFF` at a one-pixel arris, whose worst case
over every background in the game has the closed form
`A_SHADOW*A_HIGHLIGHT*(GLAZE-BODY)/(A_SHADOW+A_HIGHLIGHT)` = 57 levels of 255
(`SubspaceOptics.chamferFloor`, pinned by `SubspaceVaultTest`). A chamfer measured in the same `fwidth` as
the stroke it borders is a screen-space quantity. It has no expression as a baked edge, because the whole
point is that it survives grazing incidence by blowing up together with the stroke.

Nor is the object static any more. The twelve ribs are wound by `twist = TWIST_BASE + TWIST_PER_LAW *
lawCount` (`SubspaceVault`, 0.45 and 0.075), so a rib leans about 23 degrees off vertical with nothing
written and about 52 with all twelve: **how much law is in force is legible from the silhouette**. A mesh
has one silhouette. Everything drawn on this wall is a reading - which way gravity runs, how many blocks
the radius is, which of twelve laws are written - and a reading must be generated from state, not baked
into a PNG. Model this and it becomes a bubble.

**Manipulate Space** (`manipulate_space`) - There is no object here at any point in the cast. The skill is
a selector, a notation and a mark on a wall that is itself correctly a shader. Its three outputs - the
columns, the rule flash, the boundary mark - are all text or a coloured slot, and a law about gravity has
no body to give it. Adding geometry would mean inventing a physical token for an abstraction, which is the
failure mode one step worse than the one this whole survey exists to fix.

**Spatial Arsenal** (`spatial_arsenal`) - It is a menu. The skill emits no world geometry of any kind; it
selects which other skill fires. There is no object to model, and modelling the wheel would be modelling a
HUD.

**Singularity** (`singularity`) - A black hole is defined by what it does to light passing it, and that is
a screen-space operation with no surface. The one thing a Blockbench mesh guarantees you is a surface with
a texture on it, which is precisely the wrong claim: a modelled singularity is a black ball, and a black
ball is a hole in the render, not a hole in space. The lens render type already carries the distortion, the
flattened counter-rotating lenses read as an accretion plane without being one, and the registered colour
0x050714 is deliberately darker than any texture could honestly be. If anything here is weak it is
`drawFormingOrbs`' 24 `lightning()` orbs, which is a shader quality question, not a medium question.

**Dimensional Guillotine** (`dimensional_guillotine`) - The triage rule names "a wound in the air"
explicitly, and that is the entire mechanic: there is no blade in this skill, nothing swings, and the name
is a metaphor for what the rift does to coordinates. Modelling a guillotine blade would be inventing an
object the design does not have, and a modelled rift is a contradiction - a rift is the absence of surface.
Three coplanar quads seen edge-on is one bright line, and a fourteen-block vertical plane gets seen edge-on
constantly, but the real fix is on the shader side and costs no art: give it the `FxKinds.Rift` path the
rest of the mod uses so the edge has a lip and the interior has parallax, and stop stacking three coplanar
copies to fake depth. Recorded here so nobody adds it to the backlog later.

**Writ** (`writ`) - A Writ is a declaration with worldwide extent and therefore, correctly, nowhere to
stand. It is tempting to promote it on the grounds that a writ is a piece of paper you could pick up, but
the paper it is torn out of is the Ledger, which is already specced, and the tearing is already expressed
there as `page_right`'s flick. A second torn-page prop would be the same object twice. The overlay is UI
and the law is arithmetic; there is nothing here that is matter.

**Mana Form** (`mana_form`) - The single clearest SHADER_IS_RIGHT in the mod, and the code already commits
to it: the implementation is literally `MobEffects.INVISIBILITY`. The skill's premise is the deletion of
the body - "nothing can strike flesh you no longer have". Authoring a mesh for it would restore exactly the
thing the mechanic just removed, and a player who can see a shape will try to hit it. Whatever this needs is
a full-screen and silhouette treatment of the absent body, not new geometry.

**The Fracture** (`fracture`) - The skill authors a data structure and nothing else; the 100-tick cooldown
exists purely so the sequence cannot be re-cut mid-cascade. The overlay is explicitly designed as five gates
rather than a third ring of dials so that three Authorities do not read as one, and that is a UI decision,
not a missing prop. What the Fracture does becomes visible in the shape of the cascade, and the cascade is
made of the grains specced under Burden.

**The Last Grain** (`last_grain`) - Deliberately no asset of its own, and the clearest merge in the sheet.
The grain this skill delivers is the same object Burden presses in, already specced there; a second,
visually distinct "last" grain would be inflation and would lie about the mechanic, whose entire point is
that this unit is indistinguishable from every other unit and only the ground underneath it differs. The
arrival flash "from nowhere" is light and belongs on a shader. Once the cairn asset lands, this skill needs
nothing: the reason it will read is that the player can see the stack was already leaning.

**Criticality** (`criticality`) - Criticality changes a threshold. There is no object, no projectile and no
region - it is a rule applied to arithmetic the player already built, and its magnitude is meant to be
entirely borrowed from that work. Once Burden's cairns exist this becomes the best-looking moment in the
Authority for free: every cairn in sight takes the over-capacity lean and the 2 Hz jitter at the same
instant, and then goes. That is a mass motion of existing instances, not a new asset. A bespoke shader wash
to mark the 200-tick window would be legitimate; new geometry would not.

**Soul Vow** (`soul_vow`) - Another selector. It draws a wheel and dispatches to a sub-vow; the sub-vow owns
whatever appears in the world. Modelling a menu is not a thing to do.

**Soul Valley** (`soul_valley`) - A vow between two souls is a relation, and the mod's established vocabulary
for a relation is a drawn circle, which is what this is, correctly, on both ends. The SOUL school's default
band is CHAIN_BAND and it would be tempting to hang a modelled chain between the two bound parties, but the
bond has no length limit and no path: `soul_valley` works across the world, so a chain would either be drawn
through terrain for a thousand blocks or would lie about the range. Two circles that both exist and both
pulse is the honest depiction of a link with no physical extent.

**Magic Opponent** (prop) - Recorded as a deliberate no-asset so nobody batches it with the Unwaking God on
the grounds that both are `PlayerModel`s. They are opposites. The god is drawn as a player because nobody
authored it anything else; the opponent is drawn as a player because it IS one - a copy of a specific
person, wearing their skin, carrying their name. Any authored model would destroy the only claim the entity
makes. The wide/slim selection off `PlayerSkin.Model` is correct and must survive the Unwaking work, since
that work touches `PlayerModel` baking in two files.

**Wrenched Item** (prop) - The object being drawn is whatever item was actually wrenched, and the renderer
correctly draws that item through `ItemRenderer.renderStatic`. Authoring geometry here would mean replacing
a real sword with a generic stand-in, which is backwards. The profile sigil around it is light and belongs
to the skill, not to the item. Included in the survey so the entity is accounted for rather than silently
skipped.
