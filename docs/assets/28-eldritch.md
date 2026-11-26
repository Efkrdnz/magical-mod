# Eldritch (real models already) - asset sheet

The Eldritch school is the one place in the mod where a skill is already drawn by real Bedrock geometry instead of by quads: `EldritchConstructEntity` carries a model name, an anchor and a scale, `client/model/eldritch/EldritchModels` loads `assets/magical/models/entity/eldritch/*.geo.json` as a reload listener, and `EldritchConstructRenderer` poses the named bones every frame out of `EldritchPose`. That is why this group's verdicts are unusual: nothing here needs a new pipeline, and the shader work is largely correct - the INK_STAIN on the broken ground, the halo an eye sheds, the shell of cells over a warded back, the ink cloud around a caller. What is missing is the art. All three shipped models come out of `scripts/eldritch-placeholders.py`: six stacked boxes for a tentacle, one cube with a dot on it for an eye, two boards and three pegs for a maw. The motion is finished and the matter is not - the CCD solver bends a limb that has no taper, the gaze ease rolls a die, the gape opens a sandwich. The school's look is wet teal muscle read against daylight terrain: dark hide, a mid-value working face, one narrow bright accent, and an almost entirely unlit glow map. Everything below is authored to that.

| Skill | Tier | Verdict | Asset |
|---|---|---|---|
| Grasp of the Deep (`grasp_of_the_deep`) | -5 | NEEDS_MODEL | `tentacle.geo.json` (P0) |
| Unblinking Eye (`unblinking_eye`) | -5 | NEEDS_MODEL | `eye.geo.json` (P0) |
| Hungering Maw (`hungering_maw`) | -5 | NEEDS_MODEL | `maw.geo.json` (P0) |
| Skin of the Deep (`skin_of_the_deep`) | -5 | NEEDS_MODEL | `ward.geo.json` (P1) |
| Tendril Lash (`tendril_lash`) | -5 | NEEDS_MODEL | `lash.geo.json` (P2) |
| Call of the Deep (`call_of_the_deep`) | -5 | NEEDS_MODEL | `great_eye.geo.json` (P2, variant of `eye.geo.json`) |

Every glow map in this school answers to `EldritchGlowTexturesTest`: a glow file must share its body file's dimensions, must glow somewhere, and may not contain a pixel with alpha > 0 whose r+g+b is under 96 - `RenderType.eyes()` blends in 1.21.4, so an opaque dark pixel paints the body black. `GeoModelParser` accepts Box UV only and throws `GeoFormatException` naming the offending bone the moment it meets a per-face uv object; the fix for that is in Blockbench's export settings, not in the file. Coordinates are x as written, y negated, z as written, with rotation degrees keeping their sign, and a cube carrying its own `rotation` becomes its own `ModelPart` in `GeoModelBaker`.

---

### Tentacle (six-link grasping limb)
`src/main/resources/assets/magical/models/entity/eldritch/tentacle.geo.json`
**Priority** P0 | **Kind** creature | **Skill** Grasp of the Deep (`grasp_of_the_deep`, tier -5)

A thick, boneless arm of wet muscle that erupts out of soil and closes on a body. Sculpt it as a strong single taper - heavy and planted at the base, whip-thin only in the last link - with a rounded triangular cross-section rather than a square one: broad and slightly flattened on the back, narrower and ridged on the front where the suckers sit. Each of the six links gets a raised ring at its top where the next link seats, so the chain reads as segmented flesh and the CCD bends fall on visible joints rather than on smooth tube. Two rows of suckers run the whole length of the front face, largest at the base, shrinking with the taper, each a small raised ring with a dark hole in it - these are the only hard-edged detail on the model and they are what says "this thing grips". Nothing is symmetric front-to-back: the back is plain hide, the front is the working surface. This is the base sculpt of the school's limb family - `lash.geo.json` is authored by re-proportioning it, so build it clean and keep the source file.

| | |
|---|---|
| Silhouette | The outline alone must say "a limb that grips", so the taper has to be aggressive and the base thick enough to look anchored - the placeholder's 4 px stalk reads as wire. Most-read angle in play: first person, caster looking down at a victim 4-6 blocks ahead (AIM_RANGE is 20 but the eruption is placed BESIDE_GAP 0.75 blocks off the victim's edge), so three-quarters from above, where the silhouette is the whole curve of the chain and the sucker rows ride the inside of that curve. At 20 blocks the sucker rows are gone and the taper alone carries it. |
| Size | 24 px tall (1.5 blocks at scale 1). Grasp spawns at scale = size*potency, i.e. 1.0 to 1.5 (`EldritchService.MAX_POTENCY` is 1.5F), so 1.5-2.25 blocks in play; Call's child grasps come in at 0.8F*potency. Base cross-section 6x6 px, mid 4x4, tip 2x2. HARD CONTRACT: bone pivots must sit at exactly y = 0, 4, 8, 12, 16, 20. `EldritchConstructRenderer.SEGMENT_LENGTH` is 4.0F and `EldritchPose.chain`'s cyclic-coordinate-descent assumes every link is that length, so different spacing makes the tip miss its target; that constant is the one number shared between the art and the code. Each `segN`'s cubes must live entirely inside its own 4 px of y (plus at most 0.5 px of seam overlap), because `grown()` scales the segments in one at a time and geometry reaching into the next link's span will shear during the eruption. The CCD only runs when the target is inside SEGMENTS*SEGMENT_LENGTH = 24 px of chain space (target distance is divided by `state.scale` before the solve, so 1.5 blocks at scale 1, 2.25 at full potency); beyond that the chain goes straight and points. Rest pose: standing along +Y from the origin, front face on -Z (`EldritchPose` bends toward -Z), every seg bone at rotation [0,0,0] - a non-zero rest xRot is ADDED to the solver's answer and offsets every grab. |
| Bones | `root` > `seg0` > `seg1` > `seg2` > `seg3` > `seg4` > `seg5` |
| Animation | Every frame `EldritchConstructRenderer.tentacle` writes `segment.xRot = rest.xRot + pitch[i]` from `EldritchPose.chain`, and a uniform xScale/yScale/zScale from `EldritchPose.segmentScale`. With a victim held (anchor GROUND, target non-null) the chain solves by CCD_PASSES = 10 passes so the tip lands on the target, each joint clamped to MAX_BEND 2.0 rad, with the idle sway folded back in at SWAY_ON_HOLD 0.25. With nothing held it sways only: amplitude TENTACLE_SWAY 0.35 rad scaled by (i+1)/6 down the chain at SWAY_RATE 0.12 rad/tick. Over the first FORM_TICKS = 12 ticks `grown()` scales `seg0`..`seg5` in one after another, so the limb grows out of the ground link by link. The last DISSOLVE_TICKS = 12 fade the whole body's vertex alpha. yRot and zRot are always written back to the rest pose, so any twist authored into a seg bone is discarded - all curvature must be available in pitch alone. |
| Texture | 64x64 for both files: `textures/entity/eldritch/tentacle.png` (body, `RenderType.entityTranslucent`, lifecycle alpha in the vertex colour) and `tentacle_glow.png` (drawn again over it on `RenderType.eyes`, which BLENDS rather than adds in 1.21.4). Both files must be the same dimensions - `EldritchGlowTexturesTest.glowLayersShareTheirBodySize` asserts it. Every pixel of the glow map that is not glowing must be alpha 0: the test counts any pixel with alpha > 0 whose r+g+b is under 96 as an opaque-dark failure, and separately fails a glow map that glows nowhere. Box UV only. It must read as wet muscle, not stone: value dark on the back running to mid on the flanks, sucker rows the only hard-edged detail, no outline anywhere. Glow map contents: the sucker rims and the seam creases between segments in `#5FEFD0` at roughly 60% alpha, and nothing else - under 8% of the sheet lit. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#06322A` | INK, `SchoolMaterial.ELDRITCH` variants[3] | The texture's ground colour, the crevices between the segment rings, the shadowed underside |
| `#1A7A66` | DIM, variants[2] | The plain hide on the back and flanks, the largest area on the sheet |
| `#2FBF9E` | BASE, variants[0], and the registered colour of `grasp_of_the_deep` in `MagicContent` | The mid-value flesh band along the front and the raised sucker rings |
| `#5FEFD0` | BRIGHT, variants[1] | Sucker centres and the wet seam line down the front; the only pixels that also appear in the glow map |
| `#03201B` | INK darkened about 40% | The hole inside each sucker; never in the glow, because a hole that glows stops being a hole |

**Wiring** - Drops straight in with no Java change. `EldritchModels` is a `SimplePreparableReloadListener` that scans `assets/magical/models/entity/eldritch` for `*.geo.json` by folder rather than by a name list, so an export appears at the next F3+T; `EldritchConstructRenderer` already routes MODEL_TENTACLE through `posture()` to `tentacle()` and addresses SEGMENT_BONES by name (a bone it cannot find is skipped silently). The one condition is the 4 px pivot spacing - otherwise `EldritchConstructRenderer.SEGMENT_LENGTH` must move with it. It replaces the output of `scripts/eldritch-placeholders.py`'s `tentacle()`, which should stop writing this file once the real art lands. No `Silhouette` call goes away: `GraspOfTheDeepSkill.profile()`'s `Silhouette.mark(INK_STAIN, 1.2F)` is a ground stain, not an attempt at the limb.

---

### Lidless eye (hanging watcher)
`src/main/resources/assets/magical/models/entity/eldritch/eye.geo.json`
**Priority** P0 | **Kind** creature | **Skill** Unblinking Eye (`unblinking_eye`, tier -5)

A single unsupported eyeball hanging in the air, damp and slightly flattened front-to-back like a lens rather than a true ball. Build the body from three crossed boxes - a wide one, a tall one and a deep one, nested about the same centre - so that the silhouette breaks its own corners and reads round at distance; one cube will always read as a die. The front third of the ball is the cornea: it must bulge very slightly proud of the sclera so there is a value break where the iris begins, and the iris is a flat plate set just off the -Z face so the pupil can scale against it without intersecting the body. Two heavy lids sit above and below, authored in their fully-open pose swung back off the ball, meaty enough to read as flesh rather than as cards. No stand, no tether, no back detail - the back is the plainest surface on the model, because the thing always turns to face what it is looking at. This is the school's eye sculpt: `great_eye.geo.json` is authored from this file, so keep the source project.

| | |
|---|---|
| Silhouette | A ball on nothing. There is no stand and no tether, so the outline is a circle and the entire read is the iris-to-sclera value step inside it; the rounding is the whole job, and three crossed boxes rather than one cube is the difference between an eye and a floating dice at 20 blocks. Most-read angle: straight on, from the caster who placed it, because gaze easing turns it to face whatever it watches and the caster is usually what it last turned from. It is placed WALL_GAP 0.7 blocks off whatever it was aimed at, within AIM_RANGE 12, so it is often read against a wall at close range where a flat back face would be visible - do not leave the back unfinished. |
| Size | 14x14x12 px core (0.875 x 0.875 x 0.75 blocks at scale 1); spawned at scale = size*potency, so 0.875 to 1.3 blocks in play. Body pivot at [0,8,0], so the ball's centre hangs 8 px above the entity position. Pupil plate 6x6x1 set at z = -7 on bone `pupil`, pivot [0,8,-6]. Lids 14x7x1 each, pivots [0,14,-6] and [0,2,-6]. Rest pose: pupil facing -Z (`EldritchPostureTest.anEyeTiltsItsPupilUpTowardWhatStandsAboveIt` bakes the shipped file, applies gazePitch 0.6 and asserts the body's local -Z direction has y < -0.3, i.e. tilts up in the y-down model frame), body bone at rotation [0,0,0] - the renderer writes `body.xRot = rest.xRot - gazePitch`, so a non-zero rest permanently cants the stare. |
| Bones | `root` > `body` > `pupil`, `lid_upper`, `lid_lower` |
| Animation | `body.xRot = rest.xRot - state.gazePitch`; `body.yRot` is written back to rest, and the yaw onto the mark is applied to the whole model by `creature()` as `Axis.YP.rotationDegrees(180 - gazeYaw)`. Both angles ease at GAZE_LAG 0.15 through `EldritchPose.ease`, which wraps the short way round, so the eye rolls onto a mark rather than snapping to it. `pupil.xScale` and `pupil.yScale` run `EldritchPose.pupil`: 0.6 while it holds a mark, 1.0 while it does not, plus a 0.05 breath at 0.08 rad/tick - zScale is NEVER written, which is why the pupil must be a flat plate and not a ball, or it squashes in two axes and stays fat in the third. `lid_upper.xRot` and `lid_lower.xRot` = `rest.xRot * open`, where open = min(grown over FORM_TICKS 12, dissolve over the last DISSOLVE_TICKS 12). That multiplication is the sharpest contract on this model: the AUTHORED rest rotation is the fully-open pose and rotation ZERO is the shut pose, so the lids must be modelled open and must close the ball exactly when their rotation reaches 0. The skill never blinks; the lids only open on arrival and shut on dissolve. |
| Texture | 128x128 for both files, raised from the placeholder's 64 - `GeoModelParser` reads `texture_width`/`texture_height` straight off the description so any size works, and three crossed boxes plus two lids will not fit a 64 sheet. `textures/entity/eldritch/eye.png` and `eye_glow.png`, identical dimensions (`EldritchGlowTexturesTest` asserts that, and it already covers the name `eye`). Box UV only. The sclera must read as damp membrane: no outline, value variation and faint veins only, running slightly darker toward the lids. Glow map contents: the iris ring at full alpha with a 1 px bleed into the sclera, and nothing else - the pupil and the lids stay fully transparent, because the eyes render type blends, so an opaque dark pixel there paints the body black and the test fails on it. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#06322A` | INK, variants[3] | The socket crease where the lids meet the ball, and the shadowed lower third of the sclera |
| `#1A7A66` | DIM, variants[2] | The veined outer sclera, the largest area on the sheet |
| `#5FEFD0` | BRIGHT, variants[1], and the registered colour of `unblinking_eye` in `MagicContent` | The iris ring |
| `#8FF5E0` | BRIGHT lifted, and the registered colour of `call_of_the_deep`, so the two eyes read as one family | The wet specular highlight at the upper-left of the cornea, one small hard blob |
| `#02150F` | INK darkened | The pupil, an absolute hole, and the darkest value anywhere in the school |

**Wiring** - Drops straight in - `EldritchConstructRenderer.posture` already routes MODEL_EYE to `eye()` and addresses `body`, `pupil`, `lid_upper` and `lid_lower` by name, skipping any it does not find. No Java change. It replaces `scripts/eldritch-placeholders.py`'s `eye()`. Keep `UnblinkingEyeSkill.profile()`'s `Silhouette.orb(BILLBOARD, THIN_HALO, 0.9F)`: that is the light the eye sheds, which is the one thing a shader does better than geometry. The RIPPLES/SPORE_DOTS/IRIS_CLOSE impact also stays - it is a flash on arrival.

---

### Hungering maw (ground jaws)
`src/main/resources/assets/magical/models/entity/eldritch/maw.geo.json`
**Priority** P0 | **Kind** creature | **Skill** Hungering Maw (`hungering_maw`, tier -5)

A lamprey's mouth set into the earth: two heavy jaws hinged at the back, opening like a bear trap made of flesh. Each jaw is a wedge that is thick at the hinge and thins toward the lip, not a flat slab - the taper is what stops it reading as a lid. Set two staggered rows of teeth into each jaw, angled inward toward the throat, sizes alternating large-small along the row and largest at the front where the bite closes; a Bedrock cube carrying its own `rotation` becomes its own `ModelPart` in `GeoModelBaker` (and a cube with a rotation but no pivot is rotated about its own centre by `GeoModelParser`), so the teeth can and should be canted rather than stood straight. Behind the tooth rows build a short throat - a ring of inner lip and then a closed dark box - so the open maw occludes what is behind it instead of showing daylight. The outer hide of both jaws is plain and dark: everything interesting faces inward.

| | |
|---|---|
| Silhouette | It rises out of the ground, so the silhouette is half a shape and what actually reads is the line of teeth against the floor. At `HungeringMawSkill.AIM_RANGE` 16 blocks the whole construct is under 40 px tall on screen, so the gape angle and the tooth line are the entire read and every other surface is texture. Most-read angle: first person, caster looking down and forward at the ground it opened in - the top jaw is seen from outside and the bottom jaw from inside, so the inner surfaces are the finished ones. |
| Size | 24 px wide per jaw x 24 px long (1.5 x 1.5 blocks at scale 1), jaw thickness 4 px at the hinge tapering to 2 at the lip; shut overall height about 8 px. Spawned at scale = size*potency, so 1.5 to 2.25 blocks across in play, against a BASE_BITE of 1.8 blocks. HARD CONTRACT: both jaws keep pivot [0,3,6] and the jaw body runs 24 px forward along -Z to z = -18. `EldritchPostureTest` transforms a local point (0,0,-24) from each hinge and asserts the upper tip rises by more than 4 px and the lower sinks by more than 4 px at half gape (age 12 of windup 24), and that on the snap (age 27, snap 24) the upper tip is back within SHUT_TOLERANCE 3 px of rest - so the hinge position and the jaw's forward length are both pinned by a test that bakes the shipped file. Rest pose: jaws SHUT and interlocked, both bones at rotation [0,0,0] - the renderer writes `rest.xRot -/+ gape`, so rest IS the shut pose and the interlock has to be modelled, not rotated into place. The closed seam sits at y = 3 px, i.e. at ground level, because the anchor is ANCHOR_GROUND. |
| Bones | `root` > `jaw_upper`, `jaw_lower` |
| Animation | `EldritchPose.jaws`: the gape factor ramps 0 to 1 over the synced `windup` (BASE_WINDUP 24 ticks divided by the caster's speed, floored at 6), holds at 1 for the duration, then from the synced `snap` tick falls linearly to 0 across SNAP_TICKS = 3 and chatters afterwards - CHATTER 0.12 * abs(sin(1.4t)) decaying at exp(-0.06t). That factor times MAX_GAPE 0.9 rad (51.5 degrees) is subtracted from `jaw_upper.xRot` and added to `jaw_lower.xRot`, so both hinge about [0,3,6] and open symmetrically about the ground seam. Nothing else on this model moves: the maw does not sway, does not turn after placement, and has no gaze. Its whole performance is one slow open, one wait, one snap and a shudder, which is why the tooth interlock at rest has to be exact. |
| Texture | 128x128 for both files (the placeholder is already 128, keep it). `textures/entity/eldritch/maw.png` and `maw_glow.png`, same dimensions - `EldritchGlowTexturesTest` already covers the name `maw`. Box UV only, and with two staggered tooth rows per jaw the UV budget is tight: pack the teeth as one shared strip and reuse the same uv offset for repeated sizes, the way the placeholder already reuses uv [0,60] across its nubs. Glow map contents: a thin line along the gum where each tooth is set, plus a faint ring at the inner lip; the throat itself stays fully transparent, so the dark behind the teeth stays dark. Nothing on the outer hide glows, and no pixel of the glow map may be opaque and dark (alpha > 0 with r+g+b < 96 fails the test). |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#06322A` | INK, variants[3] | The outer hide of both jaws, the plain dark that makes everything inside read |
| `#1A7A66` | DIM, variants[2], and the registered colour of `hungering_maw` in `MagicContent` | The gum ridge the teeth are set into |
| `#2FBF9E` | BASE, variants[0] | The wet inner lip just behind the teeth |
| `#D9E8E0` | `#5FEFD0` desaturated and lifted to bone | The teeth; the one place in the school allowed an off-teal colour, and it must carry the hardest value contrast on the sheet because a mouth reads by its teeth |
| `#02150F` | INK darkened | The throat behind the second tooth row, pure void |

**Wiring** - The model drops straight in - `posture()` already routes MODEL_MAW to `maw()` and addresses `jaw_upper` and `jaw_lower` by name. The Java change that goes with it is a deletion: remove the `Silhouette.rift(Form.DISC, IRIS_MOUTH, 1.0F, 1.0F, VOID_BLACK)` line from `HungeringMawSkill.profile()`, because once real jaws exist that disc is a second mouth painted over the first. Keep `.impact(FxKinds.Mark.MAW, Smoke.INK_BLOOM, Overlay.FLASH)` - that fires on the snap and is a flash, which is what the shader is for. Replaces `scripts/eldritch-placeholders.py`'s `maw()`.

---

### Back ward (lamprey stub)
`src/main/resources/assets/magical/models/entity/eldritch/ward.geo.json`
**Priority** P1 | **Kind** creature | **Skill** Skin of the Deep (`skin_of_the_deep`, tier -5)

A short, thick stub of the same flesh as the tentacle, ending in a permanently gaping lamprey mouth - a ring of inward-raked teeth around a dark hole. It is stout, not whip-like: roughly as wide at the head as at the root, with one shallow waist in the middle so it reads as a creature rather than a peg. Rib it across its length with three or four shallow bands, the only surface detail it can afford at this size and the one thing still legible at 0.75 blocks. The head flares slightly outward, like a suction cup turned into a mouth, and the mouth hole is a real recess so it stays dark from every angle. No eye, no barb, no taper to a tip: this thing's entire job is to be a mouth on a stalk on someone's back. It shares the six-segment rig and the sheet conventions with `tentacle.geo.json`, so build it in the same session, but it is its own sculpt - a scaled tentacle cannot grow a mouth.

| | |
|---|---|
| Silhouette | Seen almost exclusively from behind the wearer - in third person, or by an opponent - and never by the wearer, whose set is hidden in first person by `state.hiddenFromWearer`. Up to eight fanned 28 degrees apart is a crown, so each outline must be simple enough that eight together do not become soup: one waist, one flare at the mouth, nothing on the sides. The flare is what gives the crown its rhythm, so it has to survive at the smallest count (2) and the smallest scale. |
| Size | 12 px tall (0.75 blocks) at an authored scale of 1.0, base 5x5 px, waist 4x4, mouth head 6x6 with a 3x3 recess. Bone pivots at y = 0, 2, 4, 6, 8, 10 - the 4 px spacing does NOT apply here, because `EldritchConstructRenderer.tentacle` computes hasTarget as `(state.target != null && state.anchor != ANCHOR_OWNER)`, and a ward is always ANCHOR_OWNER, so the CCD branch never runs and `EldritchPose.chain`'s link-length assumption is never exercised. Rest pose: standing along +Y, mouth facing -Z (the sway bends toward -Z), every seg bone at rotation [0,0,0]. Six seg bones are still required even though the ward is short: `tentacle()` calls `EldritchPose.grown` with the constant `EldritchPose.SEGMENTS` = 6 rather than with the model's bone count, so a four-bone model would finish growing at two-thirds of the form time and then sit still for the rest of it. |
| Bones | `root` > `seg0` > `seg1` > `seg2` > `seg3` > `seg4` > `seg5` |
| Animation | The same `EldritchConstructRenderer.tentacle` poser. Anchor OWNER forces hasTarget false, so the ward only sways - TENTACLE_SWAY 0.35 rad scaled (i+1)/6 at SWAY_RATE 0.12 rad/tick - and grows in over FORM_TICKS 12, scaling `seg0`..`seg5` in one at a time so each ward sprouts out of the back. `wards()` offsets each copy's age by seedOffset = i*11 ticks so the fan does not sway in lockstep. Wards are removed one at a time as `extra` drops on a hit; nothing animates the loss today, which is a natural place for a future one-shot but is not part of this asset. |
| Texture | 64x64 for both files: `textures/entity/eldritch/ward.png` and `ward_glow.png`, identical dimensions. Box UV only. The whole model fits comfortably at 64 and should stay there - up to eight instances are on screen at once and it is the least important object in every frame it appears in. Glow map contents: the tooth ring only, a hoop 1-2 px thick; everything else alpha 0. Keep the lit fraction tiny - eight glowing mouths on a player's back at night must not turn the player into a lamp. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#06322A` | INK, variants[3], and the registered colour of `skin_of_the_deep` in `MagicContent` | The ward's whole outer hide; deliberately the darkest thing in the school because it is a silhouette read against its wearer's back and must not compete with them |
| `#1A7A66` | DIM, variants[2] | The ribbed underside and the waist |
| `#2FBF9E` | BASE, variants[0] | The flared lip of the mouth |
| `#5FEFD0` | BRIGHT, variants[1] | The ring of teeth inside the mouth; the only pixels in the glow map |
| `#02150F` | INK darkened | The recess behind the teeth |

**Wiring** - Needs a little Java. Add `MODEL_WARD = "ward"` to `EldritchConstructEntity` beside MODEL_TENTACLE/MODEL_EYE/MODEL_MAW; have `SkinOfTheDeepSkill` spawn MODEL_WARD at about 1.0F*potency instead of MODEL_TENTACLE at 0.35F*potency, since the ward is authored at its true size. In `EldritchConstructRenderer` three places key on MODEL_TENTACLE and must accept MODEL_WARD: the `hiddenFromWearer` test in `extractRenderState` (or the wards stop hiding from their own wearer in first person), the wards branch in `render()` (or they are drawn as a single centred construct instead of a fan), and `posture()`, which needs `case MODEL_WARD -> tentacle(state, baked, age)` or the wards are drawn rigid and un-grown. Also add `"ward"` to `EldritchGlowTexturesTest.NAMES`, which is a hardcoded `{tentacle, eye, maw}` array - a new model is otherwise outside the glow contract entirely. Keep `SkinOfTheDeepSkill.profile()`'s `Silhouette.field(DOME, ORGANIC_CELLS)` - that is the shell of light over the wards, not an attempt at them.

---

### Tendril lash (barbed shoulder whip)
`src/main/resources/assets/magical/models/entity/eldritch/lash.geo.json`
**Priority** P2 | **Kind** creature | **Skill** Tendril Lash (`tendril_lash`, tier -5)

A long, thin barbed whip that grows out of the wearer's shoulder - the same flesh as the grasp tentacle but a different animal: half the thickness, three times the length, barbed instead of suckered. Author it by duplicating the finished `tentacle.geo.json` and re-proportioning, so the hide, the segment rings and the texture language carry over and the two obviously belong to one creature. The taper is near-linear rather than aggressive, because a whip must look like it carries its energy to the tip; only the last link narrows hard, into a flattened spade-shaped barb. Along the outer edge of the shaft set a single row of short backward-raked barbs, one or two per link, sized to catch light along the silhouette rather than to be seen individually. The root end is a ragged flare where it tore out of the shoulder, not a clean stump.

| | |
|---|---|
| Silhouette | Whipping out of the right shoulder through a 60-degree arc in front of the caster, so in first person it is mostly seen edge-on and foreshortened: the read is the arc of the taper and the barbs catching light along the outer edge. Its outline must be distinguishable from Grasp of the Deep's at a glance - thinner, much longer relative to its width, barbed rather than suckered - or two of the six skills in the school look like the same spell. Most-read angle: first person, over the caster's right shoulder at the middle of the whip. |
| Size | 78 px along the chain, six links at 13 px (4.9 blocks at scale 1), 4x4 px at the base, 1x2 px flattened at the barb tip. It is safe to depart from the 4 px link spacing here, and necessary: `EldritchConstructRenderer.tentacle` computes hasTarget as `(state.target != null && state.anchor != ANCHOR_OWNER)`, and a lash is always ANCHOR_OWNER, so it never enters the CCD branch and SEGMENT_LENGTH never applies to it. That freedom is what lets the drawn whip finally cover the 5-block arc it hits. The spawn scale must move from 0.6F*size*potency to about 1.0F*size*potency to match. Rest pose: standing along +Y from the origin, front (the direction the sweep bends toward) on -Z, every seg bone at rotation [0,0,0] - the poser writes `segment.xRot = rest.xRot + pitch`, so a rest bend is added to the sweep. |
| Bones | `root` > `seg0` > `seg1` > `seg2` > `seg3` > `seg4` > `seg5` |
| Animation | The same `EldritchConstructRenderer.tentacle` poser with the target branch off: the chain sways at TENTACLE_SWAY 0.35 rad scaled (i+1)/6 at SWAY_RATE 0.12 rad/tick, grows in over FORM_TICKS 12 and dissolves over the last DISSOLVE_TICKS 12. On top of that `lashSweep` adds 1.3 * sin(pi * age/whip) rad to `seg0` alone, so the whole whip sweeps through one forward arc and back over the synced `whip` ticks (BASE_WHIP 12 divided by speed, floored at 4), then the construct's remaining WITHDRAW_TICKS 8 run out. Because the sweep is applied only at the base, the tip lags through the arc for free - the taper and the link count are what make that lag read. Note the sweep does not scale with whip length, so the arc the art must survive is a fixed 1.3 rad at the root. |
| Texture | 128x128 for both files: `textures/entity/eldritch/lash.png` and `lash_glow.png`, identical dimensions. Box UV only. Long thin cubes pack efficiently, so stack the six links as one vertical strip and give the barbs a single shared 4x2 uv offset reused for every instance. Glow map contents: barb tips and the terminal spade only, roughly 3% of the sheet lit, everything else alpha 0. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#06322A` | INK, variants[3] | The ground colour and the shadowed inner edge of the shaft |
| `#1A7A66` | DIM, variants[2] | The shaft's main hide |
| `#3FD9B4` | The registered colour of `tendril_lash` in `MagicContent`, sitting between variants[0] and variants[1] | The raised ridge running the outer edge that the barbs grow from |
| `#5FEFD0` | BRIGHT, variants[1] | The barb tips and the spade at the end; the only pixels in the glow map |
| `#02150F` | INK darkened | The tear at the root where it came out of the shoulder |

**Wiring** - Needs a small amount of Java. Add `MODEL_LASH = "lash"` to `EldritchConstructEntity`; have `TendrilLashSkill` spawn MODEL_LASH instead of MODEL_TENTACLE and raise the scale from 0.6F*size*potency to about 1.0F*size*potency so the drawing covers BASE_LENGTH. In `EldritchConstructRenderer.render`, the shoulder branch (the `else if` on MODEL_TENTACLE + ANCHOR_OWNER that follows the wards branch) must also accept MODEL_LASH, and `posture()` needs `case MODEL_LASH -> tentacle(state, baked, age)`. Check the `hiddenFromWearer` test while you are there: it keys on MODEL_TENTACLE + extra > 0, so a lash is already exempt and must stay exempt - a lash from your own shoulder is meant to be seen. `lashSweep` reads the synced `whip` off `state.data` and needs no change. Add `"lash"` to `EldritchGlowTexturesTest.NAMES`. Finally, drop the strand count in `TendrilLashSkill.profile()`'s `Silhouette.filament` from 3 to 1 and keep it purely as the ink wake the whip leaves behind - three strands beside a real tendril is four tendrils.

---

### Great eye (the caller) - a variant of eye.geo.json, not a new creature
`src/main/resources/assets/magical/models/entity/eldritch/great_eye.geo.json`
**Priority** P2 | **Kind** creature | **Skill** Call of the Deep (`call_of_the_deep`, tier -5)

MERGED ASSET: do not sculpt this from scratch. Duplicate the finished `eye.geo.json` and re-proportion it. Two changes and no others. First, flatten the ball further front-to-back so it reads as a lens rather than a marble at 2 blocks across. Second, make the lids genuinely heavy - thick, drooping hoods that cut a lens-shaped aperture out of the circle rather than sitting flush like eyelid cards; that is the only change the great eye actually needs, because it is the only one motivated by how it is seen (backlit against sky rather than lit against a wall). A crown of four to six much smaller pupils pressed into the sclera around the great iris, each a tiny recessed plate parented rigidly to `body`, is optional flavour to make the caller its own creature; skip it if the schedule is tight. If this file is never made, shipping `eye.geo.json` at scale 1.4 is a correct and acceptable result for this skill - that is the whole reason it is P2.

| | |
|---|---|
| Silhouette | It hangs EYE_HEIGHT 2.6 blocks over the caster's head, read against open sky and therefore almost always backlit, so it has to survive as a pure silhouette with all interior value lost: the heavy hoods cutting a lens out of a circle is the entire read, and is the one thing the small eye's proportions do not deliver. Most-read angle: from a third party looking at the caster, not from the caster, who mostly sees it from below and behind - so the underside of the ball and the inner face of the lower hood are load-bearing surfaces, not throwaways. |
| Size | 22x22x18 px core (1.375 x 1.375 x 1.125 blocks at scale 1), spawned at about 1.4 rather than the current flat 2.5F, giving roughly 1.9 blocks across - a presence over the caster that still does not clip a cave ceiling at EYE_HEIGHT 2.6. Body pivot [0,12,0]. Great pupil plate 8x8x1 on `pupil`, pivot [0,12,-9]. Hoods 22x11x2 each, pivots [0,20,-9] and [0,4,-9]. Any lesser pupils are 3x3x1 plates parented to `body` with no pivot constraint, because Java never addresses them. Rest pose: great pupil facing -Z, `body` at rotation [0,0,0]; hoods authored in their fully-open pose with a non-zero x rotation, reaching the fully-shut pose at rotation 0. |
| Bones | `root` > `body` > `pupil`, `lid_upper`, `lid_lower` |
| Animation | Identical to the small eye, driven by the same `EldritchConstructRenderer.eye` - which is the point. `body.xRot = rest.xRot - gazePitch` with `body.yRot` restored to rest and the whole model yawed by `creature()` as `Axis.YP.rotationDegrees(180 - gazeYaw)`, both eased at GAZE_LAG 0.15 so it rolls onto a pulse's victim rather than snapping. `pupil.xScale` and `pupil.yScale` from `EldritchPose.pupil`, 0.6 holding a mark and 1.0 idle plus a 0.05 breath at 0.08 rad/tick, with zScale never written - so the great pupil must be a flat plate. `lid_upper.xRot` and `lid_lower.xRot` = `rest.xRot * min(grown over 12, dissolve over the last 12)`, so the authored rest rotation is fully open and zero is shut. Any crown of lesser pupils is deliberately NOT in the bone list: `posture()` only ever addresses root/body/pupil/lid_upper/lid_lower, so parenting the crown to `body` makes it a rigid child that rides the gaze at zero animation cost. The construct also tracks its owner between ticks through `state.ownerOffset` while holding its height above them. |
| Texture | 128x128 for both files: `textures/entity/eldritch/great_eye.png` and `great_eye_glow.png`, identical dimensions. Box UV only. Reuse the eye sheet's layout wherever the geometry carried over, and pack any lesser pupils onto one shared 3x3 offset reused for every instance. The hoods must read as thick flesh from the outside and wet from the inside, since the caster sees the inside of the lower hood most of the time. Glow map contents: the great iris ring at full alpha, each lesser pupil's iris at about 50%, and nothing else - a hooded lid that glows reads as plastic, and any pixel with alpha > 0 and r+g+b < 96 paints the body black and fails the glow test. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#06322A` | INK, variants[3] | The heavy hoods, the largest dark mass on the model and the whole of its silhouette work |
| `#1A7A66` | DIM, variants[2] | The veined sclera |
| `#2FBF9E` | BASE, variants[0] | The irises of any lesser pupils |
| `#8FF5E0` | The registered colour of `call_of_the_deep` in `MagicContent` and the school's brightest value | The great iris ring |
| `#02150F` | INK darkened | The great pupil and each lesser pupil's centre; the darkest value in the school and the reason the iris reads at all |

**Wiring** - The one-line fix that does not need this file: change the 2.5F scale literal in `CallOfTheDeepSkill`'s spawn to about 1.4F. Do that regardless. For the variant, add `MODEL_GREAT_EYE = "great_eye"` to `EldritchConstructEntity` and spawn that instead; `posture()` needs `case MODEL_GREAT_EYE -> eye(state, baked, age)`. The non-obvious part is in `extractRenderState`, where TWO separate MODEL_EYE equality checks decide an eye's facing: the `anchor == ANCHOR_OWNER && !MODEL_EYE.equals(state.model)` guard that otherwise forces a construct to the owner's body yaw, and the `state.yaw = MODEL_EYE.equals(state.model) ? state.gazeYaw : wantedYaw` line. A great eye is ANCHOR_OWNER, so if either check is missed it is yaw-locked to the caster's shoulders and never turns to look at what it is grasping, which is the single thing it does. Add `"great_eye"` to `EldritchGlowTexturesTest.NAMES`. Keep `CallOfTheDeepSkill.profile()`'s `Silhouette.swarm(CLOUD, INK_BLOOM, 24, 1.6F)` - the ink cloud around the caller is the shader earning its place - and the VORTEX_SPIRAL/INK_BLOOM/HEARTBEAT impact with it.

---

## Left as shader, deliberately

No skill in this school is wholly shader-owned - all six depict a creature and all six are already on the model pipeline - so the record here is of the Silhouette calls that survive the model landing, plus the one that does not.

- **Grasp of the Deep, `Silhouette.mark(INK_STAIN, 1.2F)` on AIM_SURFACE** - kept. A stain on the ground where the earth broke open is a decal, and a flat quad is exactly what a decal wants. Its CRACK_WEB/INK_BLOOM/TUNNEL impact is a flash on the squeeze, the one job the shader owns outright.
- **Unblinking Eye, `Silhouette.orb(BILLBOARD, THIN_HALO, 0.9F)` on EYE_FORWARD** - kept. That is the light the eye sheds, not the eye; a shader can give it a halo, it just cannot give it a circumference. The RIPPLES/SPORE_DOTS/IRIS_CLOSE impact stays with it.
- **Hungering Maw, `Silhouette.rift(DISC, IRIS_MOUTH, VOID_BLACK)`** - DELETED, the only such call in the group. It is not accompanying the jaws, it is competing with them: a fake shader mouth painted on the same spot as the real one, and a black disc that cannot occlude stays black even when something walks into it. The MAW/INK_BLOOM/FLASH impact on the snap is kept.
- **Skin of the Deep, `Silhouette.field(DOME, ORGANIC_CELLS, 1.1F, 2.0F)`** - kept. A shimmer of protective light over the wards is a field, and a field is the one thing the shader vocabulary genuinely owns.
- **Tendril Lash, `Silhouette.filament(TRAIL, INK_TENDRIL, 3, 0.05F)`** - kept but reduced from 3 strands to 1, as the ink wake the whip leaves behind. Three strands beside a real tendril is four tendrils.
- **Call of the Deep, `Silhouette.swarm(CLOUD, INK_BLOOM, 24, 1.6F)` on SKY** - kept. A cloud of ink around a calling eye is exactly the job of a smoke billboard, and the VORTEX_SPIRAL/INK_BLOOM/HEARTBEAT impact goes with it.
