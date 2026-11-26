# Spatial & Tectonic - asset sheet

The spatial school is an instrument maker's school. Its subject is coordinates, and coordinates are not matter, so almost everything it draws is correctly a shader: a rift is an absence, a lane is a line of light, a fold is the world being re-addressed rather than a sheet of cardboard hinging over it. What the school does own physically is the small set of *tools* used to do the addressing - a gimbal, a clamp, a collet, a bezel - and those are machined, graduated, bolted brass and blue-steel objects at fixed sizes, which is the easiest possible case for geometry and the worst possible case for an untextured ring band. Tectonic Verdict sits in the same group for the opposite reason: it is the one skill here whose fiction says actual rock came out of the ground, and it is currently drawn as six identical smooth boxes. Every asset below is either that rock, or a piece of the instrument maker's kit; everything else stays light.

| Skill | Id | Tier | Verdict |
|---|---|---|---|
| Tectonic Verdict | `tectonic_verdict` | 4 | NEEDS_MODEL |
| Rigid Frame | `rigid_frame` | 2 | NEEDS_MODEL |
| Lead Shot | `lead_shot` | 2 | NEEDS_MODEL |
| Compression | `compression` | 1 | WANTS_MODEL |
| Space Walker | `space_walker` | 3 | WANTS_MODEL |
| Transposition | `transposition` | 0 | SHADER_IS_RIGHT |
| Shortreach | `shortreach` | 0 | SHADER_IS_RIGHT |
| Crease | `crease_fold` | 3 | SHADER_IS_RIGHT |
| Diaspora | `diaspora` | 4 | SHADER_IS_RIGHT |
| Sigil Forge | `sigil_forge` | 2 | SHADER_IS_RIGHT |
| Sight Line | `sight_line` | 2 | SHADER_IS_RIGHT |

Five geometry files in total, and one of them (`spatial_gimbal.geo.json`) is shared by two skills with two skins, so the modelling load is four objects.

---

### Tectonic plate (hinging rock slab, one side of the jaw)
`src/main/resources/assets/magical/models/entity/fusion/tectonic_plate.geo.json`
**Priority** P0 | **Kind** terrain | **Skill** Tectonic Verdict (`tectonic_verdict`, tier 4)

A slab of ground ripped loose along a molten seam and hinged upward. Sculpt it as three stepped sections plus a lip, getting THICKER toward the seam, not toward the tip: the lip that meets its twin is the heaviest part of the plate, the hinge end is thin and torn. The top face is the old ground surface - keep it flat-ish, scuffed, with two or three shallow shelves where it fractured. The underside is fresh rock, blockier and more irregular, and it is the face the player sees most of the time because the plate tilts toward them. Break the outer edge with a ragged step every two or three blocks so the plate never presents a straight line longer than about a third of its width. No manufactured surfaces anywhere - no bevels, no uniform chamfers, nothing that reads as a panel. Model ONE side only; the renderer mirrors it, because the code already carries a side of -1/+1.

What is drawn today is the single worst case in the mod. `FusionPainters::tectonicPlate` emits ONE `FxMesh.slab()` per construct at scale (1.2, 0.6, 7.0) - a box 2.4 blocks across the seam normal, 0.6 tall and 14.0 long along the seam - and the skill spawns six of them, three steps per side at 1.17, 3.50 and 5.83 blocks out. The placement is actually correct; the three steps stay coplanar on the hinge arc. The fault is entirely material and silhouette. The three steps are the same box repeated, so the outer tip and the crushing lip are indistinguishable and the jaw has no lip to read as jaws. The colour is `ColorRole.DIM` of the registered `0xB0532A`, i.e. `#942B0E`, a uniform brick red with no value range at all, and a slab of rock with a single value has no self-shadowing, so in daylight the top face, the flank and the underside are the same pixel and the 80-degree hinge - the entire animation - is invisible.

The outline alone must say "a piece of the ground came up" and, as the pair closes, "these are jaws". Two things must survive at 20 blocks: the ragged stepped outer edge, and the thickened crushing lip. If the lip is not visibly the thickest part of the plate, two rising slabs read as a trapdoor rather than a mouth. Most often seen first-person from roughly 10 blocks behind the seam and slightly above, with the two plates closing edge-on toward the crosshair - so the profile that carries the skill is the plate seen along the seam axis at 40 to 80 degrees of tilt, which is exactly the view in which a constant-value slab disappears.

| | |
|---|---|
| Silhouette | Three stepped sections plus a thickened crushing lip; ragged outer edge, torn thin hinge end |
| Size | True 14.0 blocks along the seam x 7.0 hinge-to-tip x 0.6 thick. AUTHOR AT HALF SCALE, 8 px per block: 112 x 6 x 56 px (x = along the seam, y = up, z = hinge-to-tip); renderer applies a uniform scale of 2.0. Write that 2.0 in the file's description block so nobody re-derives it. Rest pose lying flat, hinge line at the origin, +X along the seam, +Z toward the tip, +Y up - the baker negates y, so author +Y up and let the loader flip it |
| Bones | `root` > `hinge` > `seg0` > `seg1` > `seg2` > `lip` |
| Animation | `root` sits at the seam and never rotates. `hinge` takes the whole lift: 0 to 80 degrees about model +X over RISE=20 ticks, driven off the entity's existing value channel (the skill already writes `angle = radians(min(1, since/20) * 80)`), eased so the last 5 degrees take a third of the time - rock is heavy and arrives slowly. `seg1` lags `hinge` by 2 ticks and `seg2` by 4, each overshooting about 4 degrees and settling over 3; that lag is the only thing that sells seven blocks of mass and it costs one lerp per bone. On the crush tick (`since == RISE`) `lip` jolts -3 degrees and returns over 4 ticks while the whole plate shakes +/-0.06 blocks along the seam normal for 6 ticks. Through HOLD=40 the hinge breathes +/-0.5 degrees at about 0.08 rad/tick - strained, not alive. On expire the hinge falls 80 to 0 over 10 ticks with no ease at all and a 2-tick settle at the bottom |
| Texture | 256 x 128, Box UV only. Scorched basalt heated from below: weathered and dusty on the old top surface, sharp and paler on every fresh break. The four parts (`seg0`, `seg1`, `seg2`, `lip`) are each about 112 x 6 x 14 px, whose Box UV footprint is 2*(14+112) = 252 wide by (14+6) = 20 tall; four of those stack to 252 x 80 and leave 48 rows for the lip's extra fracture detail. `tectonic_plate_glow.png` is the same 256 x 128 and FULLY TRANSPARENT except the crack network on the seam-facing flank and the lip fracture faces in `#FE958C` with a `#D46F6E` fringe, plus a handful of single-pixel embers near the hinge on the top face. Keep glow pixels under about 8 percent of the painted area - `RenderType.eyes` blends rather than adds, and a plate that glows along its whole length becomes light again, which is the exact failure being fixed |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#1A0000` | INK | The shadowed underside, the interiors of every crack, and a 1px line under each step; this is what gives the plate a silhouette in daylight |
| `#942B0E` | DIM | Rock body mid tone: the outer flanks and the shaded half of the top face |
| `#B0532A` | BASE | The registered skill colour; dust-lit upper edges, the tip, anywhere light catches the old ground surface |
| `#D46F6E` | BRIGHT | Fresh fracture faces along the crushing lip and the torn hinge end, freshly split and paler than the weathered top |
| `#FE958C` | HOT | Molten glow inside the crack network, on the seam-facing flank and the lip only; the ONLY colour in `tectonic_plate_glow.png` |
| `#5DA8FF` | ACCENT | One scribed hairline along the hinge line, a single pixel row, saying this is a spell and not a block |

**Wiring** - Delete `FusionPainters::tectonicPlate` and its `CustomPainters.register("tectonic_plate", ...)` line; keep `tectonicSeam` and its registration untouched, because the seam is heat and stays a shader. In `TectonicVerdictSkill.profile()` drop `.silhouette(Silhouette.custom("tectonic_plate", 7.0F).forModes(1))`. Keep the six `SolidConstructEntity` boxes exactly as they are for collision (they already carry `setSolid(since > 2)`) and add one render-only construct per side carrying the hinge angle in `setValue`, with `setMode(MODE_PLATE)` so `drawMode` stays 1. `EldritchModels` has `FOLDER` hardcoded to `"models/entity/eldritch"` - generalise it into a loader that takes a folder root and register a second instance for `"models/entity/fusion"`, then give the plate a poser shaped like `EldritchPose` that writes `hinge`/`seg0..seg2`/`lip` rotations by name.

---

### Spatial gimbal (three-ring armature with ratchet head) - SHARED with Compression
`src/main/resources/assets/magical/models/entity/spatial/spatial_gimbal.geo.json`
**Priority** P1 | **Kind** construct | **Skill** Rigid Frame (`rigid_frame`, tier 2) and Compression (`compression`, tier 1)

ONE model serving two skills, because the source already describes one object twice: `RigidFrameSkill`'s javadoc says brass armature and `CompressionSkill`'s says three-ring gimbal. Three nested rings at visibly different diameters, each a flat band with a raised outer rim and a shallow groove down its centre, carried in yokes at the poles - two lugs and a visible pivot pin per ring, because the yokes are what make it an instrument instead of three hoops. The outer ring carries graduation ticks cut into its rim, one every 18 degrees, with every fifth longer. At the centre a small rectangular core block hangs in a slot off the innermost ring. Riding the top of the outer ring is the ratchet head: a short barrel drum with three flat faces bearing one, two and three cut marks so the click count is readable at a glance, and a pawl arm hinged behind it that drops into the notch between faces.

Rigid Frame draws the whole object; Compression draws ONLY `ratchet_drum` and `ratchet_pawl` and keeps its rings procedural, because those rings scale continuously from 0.5 to 3.4 blocks and no fixed model does that honestly. Nothing polished to a mirror - dull the ring faces, scratch the pivot lugs. This is the material anchor for the whole spatial school: every other asset here (clamp, collet, portal bezel) is machined and graduated in the same language, so the five read as one instrument maker's work.

Today `SpatialPainters::rigidFrame` emits three `FxMesh.ring(32, 0.06)` hoops all at radius 0.55 - literally the same circle drawn three times in different planes, with no thickness cue, no yoke, no bolt and no graduation. Seen edge-on, which is most of the time, each collapses to a line and the gimbal reads as a scribble. Worse, the hub keeps precessing after the lock (nothing in the painter reads the `Lock` boolean for the hub rings), which contradicts the one word the skill is about.

The outline must read as a mechanism even when all three rings are edge-on, which is the failure case the current version dies on - the yokes, the core block and the pawl arm are what survive that angle, so make the yokes chunky, let the core block stand proud of the innermost ring, and let the pawl arm stand clear of the drum in profile with a real 18 degrees of travel. Seen mostly from behind the caster at 3 to 5 blocks in third person, and from below in first person when the caster looks down at their own chest; for Compression, down the crosshair at the aim point 5 to 14 blocks out.

| | |
|---|---|
| Silhouette | Three nested rings in chunky yokes, a proud core block, a ratchet head standing clear at the top |
| Size | 1.4 x 1.4 x 1.4 blocks - 22 x 22 x 22 px at 16 px per block, renderer scale 1.0. Outer ring radius 0.55 (matching the `hubRing` radius the painter already uses), mid 0.42, inner 0.30. Ratchet head 0.5 long x 0.5 tall x 0.3 deep (8 x 8 x 5 px), drum axis along +Z, pawl lying back along -X, riding at (0, 0.55, 0) in the gimbal frame. Rest pose: outer ring in XZ (lying flat), mid in XY, inner in YZ - a gimbal at rest with nothing rotated, origin at the ring centre, which sits at the caster's chest (the hub entity already spawns at feet + 1.2) |
| Bones | `root` > `ring_outer`, `ring_mid`, `ring_inner`, `core_block`, `ratchet_drum`, `ratchet_pawl` |
| Animation | RIGID FRAME: during the 10-tick telegraph the rings precess at exactly the rates the painter uses today - `ring_outer` +1.5 deg/tick about Y, `ring_mid` -1.05 deg/tick about Y, `ring_inner` +0.6 deg/tick about Z. On the lock tick (`t == TELEGRAPH`, already synced as the `Lock` boolean in `ctx.data`) all three snap to axis-aligned rest over 3 ticks and then STOP DEAD, `ratchet_pawl` drops 18 degrees into its notch in 1 tick and rings +/-3 degrees for 2, and `core_block` drops 0.05 blocks and holds. That dead stop is the whole read of the skill and the current version has none of it. On expiry the three rings spring apart 0.15 blocks along their own normals over 4 ticks and fade. COMPRESSION: rings and `core_block` are not drawn. CLICK_SPACING is 2, so the three clicks land at ticks 2, 4 and 6 and the whole ratchet sequence is over in six ticks - do not spread it. Per click: `ratchet_pawl` lifts 18 degrees about +Z on the click tick and drops on the next, `ratchet_drum` steps 120 degrees about +Z over those same 2 ticks with a hard ease-out (-120 under sneak, the cheapest possible tell for reversed polarity). Then NOTHING MOVES for the remaining 80 ticks of the gauge's life, with the face carrying the reached click count left uppermost - the persistent readout, not the six-tick animation, is why this model earns its place |
| Texture | 64 x 64, Box UV only, at `src/main/resources/assets/magical/textures/entity/spatial/spatial_gimbal_brass.png`. Brass, cast and worn - a value range across every band, never a flat fill, because a flat brass ring is the current bug in a new hat. The three drum faces must be unmistakably different at a glance: one, two and three marks cut deep in `#432502`. `spatial_gimbal_brass_glow.png` is the same size and fully transparent except the roughly 20 single-pixel graduation marks in `#FFFFF0` and the core slot hairline in `#B4F1FF`. A brass armature that glows all over is light again |

**Palette** (brass skin)

| Hex | Role | Where |
|---|---|---|
| `#432502` | INK | The groove down each ring band and the shadow under every yoke lug |
| `#BD9D72` | DIM | The shaded half of each ring body and the undersides of the lugs |
| `#D9C58E` | BASE | Rigid Frame's registered colour; the ring bodies and yokes, the dominant tone |
| `#FDE1D2` | BRIGHT | The polished raised outer rim of each ring and the pivot pin heads |
| `#FFFFF0` | HOT | The graduation ticks cut into the outer ring's rim; these and nothing else go in the glow |
| `#B4F1FF` | ACCENT | The spatial hairline running the length of the core block's slot |

**Wiring** - Replaces the first loop of `SpatialPainters::rigidFrame` - the three `hubRing` `FxMesh.ring(32, 0.06)` emits and their 96-quad budget line - and is also the model Compression loads. The per-victim strut/clamp loop below it is untouched until `rigid_frame_clamp` lands. The `.silhouette(Silhouette.custom("rigid_frame", 6.0F))` line in `RigidFrameSkill` stays; the painter keeps its name and draws the model for the hub while still emitting struts. Needs the same loader generalisation as `tectonic_plate`: `EldritchModels`' hardcoded `FOLDER` becomes a parameter and a second instance is registered for `"models/entity/spatial"`. The lock state is already in `ctx.data` as the boolean `Lock`, so no new sync is needed.

---

### Lead shot collet (four-jaw glass chuck holding a slug)
`src/main/resources/assets/magical/models/entity/spatial/lead_shot_collet.geo.json`
**Priority** P1 | **Kind** weapon | **Skill** Lead Shot (`lead_shot`, tier 2)

A small four-jaw chuck in glass, holding a dark lead slug. Four tapered jaws close around the slug with their tips meeting at the nose; behind them a short collar with a ring groove where the jaws seat. Each jaw is a wedge, thick at the collar and knife-thin at the tip, with a flat outer face so light catches one jaw at a time as the collet rolls. The slug is a stubby cylinder with a flat base, clearly visible between the jaws and clearly a different material: heavy, opaque, matte. Glass here means near-white with a hard bright lip and a visible dark refraction line down each jaw's inner face - not a flat pale wash, which is what the current spike cluster amounts to. Machined and graduated in the same language as `spatial_gimbal`, so the sharpshooter's round and the spatial instruments read as one maker's work.

The javadoc names a collet - a four-jaw chuck holding a frozen round - and what is drawn is a burr. `FxMesh.spikeCluster(4)` distributes its spikes on a golden-angle spiral over a sphere, so the four jaws point in four arbitrary, asymmetric directions, none of them related to the flight line, and the object has no axis at all. There is no collar, no mouth, and above all no round: the one thing a collet exists to hold is missing, so the only dark mass that could give the object a silhouette against sky is absent, and a pale glass burr at 0.35 blocks reads as a speck of dust. The seed spin is static per entity, so it does not even roll.

Correcting the obvious assumption: the collet does NOT fly away from the player. When a runner is targeted it spawns at that runner's bounding-box centre and lerps to the predicted point, so the common view is BROADSIDE, crossing the screen 10 to 40 blocks out - only the no-target fallback (start = eye + look * 1.5) sends it away down the crosshair. So the profile that carries the object is the side view: four jaws must read as four tapered wedges closed around something visibly darker than they are, with the collar reading as a distinct band. Arrange the jaws at 90 degrees about the axis rather than on the golden-angle spiral, which also makes the end-on fallback view read as a cross instead of a disc; that single change is the whole fix over `spikeCluster`.

| | |
|---|---|
| Silhouette | Four tapered wedges shut around a visibly darker slug, with a distinct collar band behind them |
| Size | 0.7 blocks long x 0.35 across x 0.35 deep - 11 x 6 x 6 px at 16 px per block. Slug 0.16 x 0.16 x 0.3 blocks (3 x 3 x 5 px). Rest pose: axis along +Z with the jaw mouth at +Z (the direction of flight), jaws shut, collar at the origin, slug centred just behind the mouth. The entity's own radius is `BURST * max(0.5, size / 1.5)` and is the burst volume, not the collet - do not scale the model by it |
| Bones | `root` > `jaw_0`, `jaw_1`, `jaw_2`, `jaw_3`, `slug` |
| Animation | `root` rolls +6 degrees/tick about +Z for the whole flight while the entity lerps start to end; `entity.value()` already carries the 0..1 travel fraction, so the poser needs no new sync. The jaws do NOTHING until the last 4 ticks - that stillness is the "held" half of the skill, and 4 is the floor because the life is only LEAD=10 ticks. Then: on the first of those four ticks `jaw_0` and `jaw_2` swing open 55 degrees about their own outward hinge at the collar; on the second `jaw_1` and `jaw_3` follow; `slug` drops back 0.1 blocks along -Z as the first pair releases; the last two ticks hold fully open. On expiry the entity fires the existing SHOCK_RING impact at the end point |
| Texture | 32 x 32, Box UV only - four jaws, a collar and a slug is six cubes and they fit. Glass with a lead core: the jaws need a hard bright lip, a dark refraction line and a genuine value range across their width, or they vanish. `lead_shot_collet_glow.png` is transparent except the collar hairline in `#82E8FF` and one pixel at each of the four jaw tips - five or six lit pixels total. The slug must NEVER appear in the glow; the instant it glows it stops being lead |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#4A5673` | INK | The slug; the one dark mass in the whole object and the only reason a glass collet has a silhouette at all against daylight sky |
| `#C4CEE3` | DIM | The shaded inner face of each jaw and the collar behind the ring groove |
| `#E0F6FF` | BASE | The registered colour; the glass jaw bodies |
| `#FFFFFF` | BRIGHT | The jaw lips and one specular streak down each jaw's flat outer face |
| `#82E8FF` | ACCENT | A single pixel row ringing the collar, the one coloured line on the object |

**Wiring** - Replaces the `.silhouette(Silhouette.body(Silhouette.Form.SPIKE_CLUSTER, FxKinds.Body.GLASS, 4, 0.35F))` line in `LeadShotSkill.profile()`. The SHARD_DIAMOND orb and the 0.4 glyph disc stay - they belong to the spell's circle, not to the object. Nothing in the handler or behavior changes; the model is oriented by the entity direction, which the handler already sets to `(end - start).normalize()`. Loaded from `models/entity/spatial/` by the generalised model loader.

---

### Rigid frame clamp (split ring with turnbuckle)
`src/main/resources/assets/magical/models/entity/spatial/rigid_frame_clamp.geo.json`
**Priority** P2 | **Kind** construct | **Skill** Rigid Frame (`rigid_frame`, tier 2)

The brass collar that closes on a locked victim at the far end of each strut. A split ring in two jaws, each jaw stepped around the arc as five short cubes rather than one curved band (Box UV has no other way to curve), with a thickened boss where the strut socket enters, joined by a turnbuckle whose threads face the hub. Two witness marks, one on each jaw, that line up only when the clamp is shut - that alignment is the read for "locked". Same brass sheet language as `spatial_gimbal`, more scuffed: this is the part that actually touches something.

At 6 to 12 blocks, around a mob's waist, the clamp is small and the only thing that reads is the gap - open versus shut. Keep the split wide at rest (25 degrees) and keep the turnbuckle standing clearly outside the ring's circle so the clamp never becomes a plain hoop again. Seen from the caster's position, along the strut, in third person while the pack is dragged.

| | |
|---|---|
| Silhouette | A split hoop with a visible gap and a turnbuckle standing outside its circle |
| Size | Authored at 1.0 block across x 0.4 tall x 1.0 deep - 16 x 6 x 16 px at 16 px per block - and scaled per victim by `bbWidth * 1.4` (the painter currently passes `bbWidth * 0.7` as a ring radius, so the diameter factor is twice that). Rest pose: the split ring lying in the XZ plane, the split and the turnbuckle facing +X, which the renderer points at the hub. Origin at the ring centre |
| Bones | `root` > `jaw_left`, `jaw_right`, `turnbuckle` |
| Animation | 25 degrees open while the frame telegraphs; on the lock tick both jaws swing to 0 over 4 ticks and stay shut for the duration, with `turnbuckle` taking a quarter turn about Z as they close and then never moving again. When a strut snaps because `SafeSpotSearch.liftClear` returned null, the jaws fly open 40 degrees over 2 ticks and the clamp is dropped. No idle spin at all - the hot clamp ring spinning at `ctx.age * 3.0` today is exactly what makes a locked thing look unlocked |
| Texture | 64 x 64, Box UV only (not 32 - ten jaw cubes plus the turnbuckle and two sockets do not fit a 32 sheet), matching `spatial_gimbal_brass.png` exactly so the two read as one machine. `rigid_frame_clamp_glow.png` transparent except the witness marks |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#432502` | INK | The split gap between the jaws and the thread shadows on the turnbuckle |
| `#BD9D72` | DIM | The jaw undersides and the inner face that meets the victim |
| `#D9C58E` | BASE | The jaw bodies and the strut socket bosses |
| `#FDE1D2` | BRIGHT | The turnbuckle threads and the raised rim of each jaw |
| `#FFFFF0` | HOT | The two witness marks that align when shut; the glow layer is these four or five pixels and nothing else |

**Wiring** - Replaces the two `FxMesh.ring(24, 0.08)` clamp emits inside the per-victim locked branch of `SpatialPainters::rigidFrame`, including the `Axis.YP.rotationDegrees(ctx.age * 3.0)` spin on the hot one. The `FxMesh.tube()` strut emit between hub and clamp stays procedural - its length is set per victim and unbounded, and a stretched modelled strut is just a tube with extra steps. Loaded from `models/entity/spatial/`.

---

### Spatial gimbal - blue-steel skin (Compression's ratchet head)
`src/main/resources/assets/magical/textures/entity/spatial/spatial_gimbal_steel.png`
**Priority** P2 | **Kind** construct | **Skill** Compression (`compression`, tier 1)

NO NEW GEOMETRY. This is the second skin of `src/main/resources/assets/magical/models/entity/spatial/spatial_gimbal.geo.json`, which is specified in full under Rigid Frame. Compression draws only that model's `ratchet_drum` and `ratchet_pawl` bones and leaves the three rings and the core block to the existing additive painter. The skin is machined pale blue-steel with visible tool marks on the drum faces - tight tolerances, cold, the opposite of Rigid Frame's cast and worn brass, so the same object reads as a different instrument in a different hand. The three drum faces must be unmistakably different at a glance: one, two and three marks, cut deep.

The rings themselves are fine and stay light - they are a field being applied and they must scale continuously from 0.5 to 3.4 blocks, which no fixed model does honestly. What fails is the ratchet. The skill's whole identity is THREE CLICKS, and nothing in the drawing clicks: the rings precess smoothly at a constant rate and simply change radius, so a player watching cannot tell click two from click three, which is the one that damages. And because CLICK_SPACING is 2, all three land inside six ticks and the gauge then sits unchanged for eighty - there is no record on screen of where it stopped. A click needs a tooth to click against, and the case for this head is not the six-tick animation but the eighty ticks afterwards, where a drum face left uppermost is a persistent readout.

The only thing the outline has to sell is the pawl lifting and dropping, and afterwards which drum face is uppermost, seen against a victim's body at about 5 blocks. Seen from the caster's eye down the crosshair, first person, at the aim point 5 to 14 blocks out (`aimRange` is 14).

| | |
|---|---|
| Silhouette | A pawl arm standing clear of a three-faced drum; readable up/down travel and a readable uppermost face |
| Size | No geometry to author. The head is 0.5 blocks long x 0.5 tall x 0.3 deep (8 x 8 x 5 px at 16 px per block) within `spatial_gimbal.geo.json`, riding at (0, r, 0) in the gauge frame where `r = clamp(0.5 + 1.6 * scale, 0.5, 3.4)`, counter-rotated against the outer ring's `ctx.age * 2.5` precession so it stays at the top of the gauge instead of orbiting with it |
| Bones | `ratchet_drum`, `ratchet_pawl` |
| Animation | Nothing moves between clicks - that stillness is what makes a click a click. CLICK_SPACING is 2 and CLICKS is 3, so the clicks land at ticks 2, 4 and 6 and the whole sequence must fit six ticks: on each click tick `ratchet_pawl` lifts 18 degrees about +Z and `ratchet_drum` begins a 120-degree step about +Z with a hard ease-out; on the following tick the pawl drops and the step completes. Under sneak the drum steps -120 degrees instead. On the third click the pawl's drop is held one extra tick to punctuate the damage. Then the head is frozen for the remaining ~80 ticks with the reached count uppermost |
| Texture | 64 x 64, Box UV only, sharing `spatial_gimbal.geo.json`'s UV layout exactly so the two skins are interchangeable. Machined pale blue-steel; the cut marks in `#044673` against `#BEFFFF`. `spatial_gimbal_steel_glow.png` is fully transparent except the single witness mark on the uppermost face |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#044673` | INK | The tooth shadows between the drum faces and the notch the pawl drops into |
| `#7EBEE3` | DIM | The drum barrel's shaded half and the pawl's underside |
| `#9AE6FF` | BASE | Compression's registered colour; the pawl arm, the yoke and the drum body |
| `#BEFFFF` | BRIGHT | The three graduation faces of the drum and the pawl's top edge |
| `#E8FFFF` | HOT | The witness mark on whichever face is currently uppermost; the glow layer is this mark alone |
| `#B4F1FF` | ACCENT | One hairline along the pawl's hinge pin |

**Wiring** - An added emit at the end of `SpatialPainters::compression`, after the three ring emits and before the `OrbPainter.billboard` HEX_LENS core, drawing only the ratchet bones of `spatial_gimbal`, positioned at (0, r, 0) in the gauge frame and counter-rotated against the ring precession. The three rings, the HEX_LENS core and the whole of `CompressionSkill.profile()` stay exactly as they are - nothing is deleted. The click index is already synced: the behavior calls `entity.setExtra(click)` alongside `entity.setValue(scale)`, so the poser reads the count from the entity's extra channel and the drum angle follows it directly.

---

### Space portal bezel (standing surveyed aperture)
`src/main/resources/assets/magical/models/entity/spatial/space_portal_frame.geo.json`
**Priority** P2 | **Kind** architecture | **Skill** Space Walker (`space_walker`, tier 3)

A standing frame with the rift stretched inside it. NOT cut stone - masonry and a sky-blue palette cannot both be true. This is a machined instrument in the same family as `spatial_gimbal`, the clamp and the collet: a milled bezel in four members - two jambs, a lintel, a sill - with a stepped rebate on the inner edge where the aperture sits, a full-length chamfer on that inner edge so there is a lit line separating bezel from rift, four corner keys standing slightly proud where lintel meets jambs, and graduation marks along the lintel's face, one per 0.1 block of aperture width. The lintel is deeper front-to-back than the jambs so the top edge catches light at a three-quarter view. Surface is anodised blue-steel with tool marks, not polished; the rebate is a harder, cooler metal than the members around it.

Two faults today, and they are the mod's known pair. `RenderType.lightning()` writes depth, so water and glass disappear behind the portal, exactly the bug already fixed for the subspace boundary. And the portal has no silhouette: three additive planes and three spinning hoops, so at noon against sand there is nothing to walk toward - a doorway that is only light is a glare. The aperture itself is fine; what is missing is anything opaque. The breathing width and height (a sine on age) compound it - a doorway that pulses reads as an effect rather than a thing that was placed.

An opening is recognised by its proportions before anything else, so the jambs must be thick enough - 0.25 blocks - to catch light on their outer faces at three-quarters, and the lintel must overhang. The outline must be the one opaque thing in the image and must survive noon against sand. Seen from 6 to 10 blocks at a three-quarter angle, third person, walking toward it.

| | |
|---|---|
| Silhouette | A standing four-member bezel with an overhanging lintel and a lit chamfer separating it from the rift |
| Size | 2.1 blocks wide x 3.1 tall x 0.25 deep - 34 x 50 x 4 px at 16 px per block - with the aperture opening 1.7 x 2.8 inside it, matching the renderer's width and height constants exactly. Members: each jamb 0.25 x 3.1 x 0.25 (4 x 50 x 4 px), lintel 2.1 x 0.25 x 0.30 (34 x 4 x 5 px), sill the same as the lintel. Rest pose: the frame standing in the XY plane, +Z the side the caster opened it from, origin on the ground at the frame's horizontal centre; the renderer already rotates by `-portalYaw` |
| Bones | `root` > `sill`, `jamb_left`, `jamb_right`, `lintel` |
| Animation | Over the 12-tick open (`open = age / 12`, already in the renderer) the four members arrive in order: `sill` slides up out of the ground over 3 ticks, then `jamb_left` and `jamb_right` rise out of the sill over 6, then `lintel` drops onto them over 2 with a 1-tick settle. Then NOTHING MOVES from tick 12 to tick 520 - a doorway that breathes is a mistake, and the counter-spinning hoops and the sine on width and height are that mistake. From 520 to 600 it unbuilds in reverse over the existing 80-tick fade: lintel lifts, jambs sink into the sill, sill goes last |
| Texture | 128 x 64, Box UV only - a jamb's footprint is 2*(4+4) = 16 wide by 54 tall and the lintel's is 76 by 8, which will not fit a 64 sheet. It must read as milled metal with a stepped rebate, not as a lit tube: the bezel's entire job is to be the one opaque object in the picture. `space_portal_frame_glow.png` is transparent except the four corner keys in `#D6FFFF` and a broken run covering about 30 percent of the chamfer's length; the jamb and lintel faces carry no glow at all |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#003F73` | INK | The inner rebate, the face the aperture is cut into, and the shadow under the lintel overhang |
| `#6CB7E3` | DIM | The outer faces of both jambs and the underside of the lintel |
| `#88DFFF` | BASE | The registered skill colour; the bezel's main body |
| `#ACFBFF` | BRIGHT | The chamfer running the full inner edge, the line that separates bezel from aperture |
| `#D6FFFF` | HOT | The four corner keys; the glow layer is these and a broken run along the chamfer |
| `#B4F1FF` | ACCENT | The graduation marks on the lintel face (this is the real ACCENT slot, `Palette.derive`'s second argument for variant 0; the renderer's hardcoded `0x78DFFF` is the ovals' tint and is being deleted with them) |

**Wiring** - An added pass at the top of `SpacePortalRenderer.render`, before the rift planes. The three `drawPlane` calls on `MagicalRenderTypes.spatialRift()` stay untouched - the aperture is the shader and it is right - except that the sine terms on width and height should go, because a fixed bezel around a pulsing hole reads as a fitting problem. The three `drawOval` loops on `RenderType.lightning()` are deleted: they are the depth-writing bug and the bezel replaces what they were reaching for. Loaded from `models/entity/spatial/`; the open/close fraction comes from the existing `state.age` against the 12-tick open and the 520/80 fade already in the renderer, and state already carries `portalYaw`.

Held at P2 deliberately: it is the weakest of the five, and if the backlog has to shrink this is the one to drop.

---

## Left as shader, deliberately

**Transposition** (`transposition`, tier 0) - There is no object in this skill. What is depicted is a relation: two addresses trading contents, drawn as two strands that cross, one column per address, one flash where they meet. A modelled version would have to invent a machine that does the swapping, and inventing a prop to explain a topological operation is how spell effects become clutter. The braid also lives for a handful of ticks at arbitrary length between two arbitrary points, which is exactly what additive filaments are good at.

**Shortreach** (`shortreach`, tier 0) - The word "tape" is a metaphor and the thing that persists is a rule, not an object: the reach clamp lives on the victim as a stat, and what is drawn is the moment of touch. That moment happens at melee range in a volume half a block deep - below the size at which a model reads, and at a distance where a modelled cuff would clip through the victim's arms every frame, because these are arbitrary vanilla mobs with no bone contract. The honest caveat: the 60-tick debuff has no lasting marker, and if that ever needs fixing the right answer is a status chip through `ClientStatusState`, not geometry on the mob.

**Crease** (`crease_fold`, tier 3) - The subject is space itself being folded, and geometry is the one thing that cannot depict it. A modelled fold would be a sheet - a literal piece of cardboard hinging over the ground - and the moment it is a sheet the player reads a physical object being placed on the world rather than the world being creased, which inverts the fiction. Note the contrast with Tectonic Verdict, which is built from this skill and does get a model: there the fiction says actual rock came up, here it says the ground stayed where it was and the coordinates moved.

**Diaspora** (`diaspora`, tier 4) - A crack in space with a variable number of arms, one per victim, decided at cast time and synced as an int the shader reads, is a procedural fact; a model has a fixed arm count by construction. Beyond that, the subject is a wound in the air and a set of holes, both of which are absences, and the only way to draw an absence is to draw what is visible through it - which is what the LENSED_STARS rift interior already does. The exits settle it: they open wherever a body happens to land, at arbitrary angles, for 30 ticks.

**Sigil Forge** (`sigil_forge`, tier 2) - The skill's own verb is INSCRIBE. A rune is a mark cut INTO a surface, so it is two-dimensional by definition, and its one required property is that it lies perfectly on whatever it was cut into - a wall, a ceiling, a stair, a slope. A modelled sigil is a plate hovering a fraction of a block off the surface, z-fighting when flush and floating when not, and it cannot conform to an arbitrary aimed face at all. The "forge" in the name is the Runewright's craft, not an anvil that appears in the world.

**Sight Line** (`sight_line`, tier 2) - A hitscan lane is the archetypal shader case: a line of light 0.06 blocks wide and up to 40 long, its length decided at cast time by where the ray stopped, alive for twelve ticks, with no surface, shadow or weight. A modelled tracer would be a 40-block tube stretched to a per-cast length and would look exactly like a stretched tube. The dash-train taper already does the one useful job, which is to say which end the shot came from.
