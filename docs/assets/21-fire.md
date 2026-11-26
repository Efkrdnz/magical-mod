# Fire & Forge - asset sheet

Fire is the school where the shader is most often right and most spectacularly wrong, and the split is clean: the flames, the smoke, the heat brands and the burning walls are light, and every one of them is correctly a shader; the things the fire made are matter, and every one of them is currently a glowing box. The school's palette is `SchoolMaterial.FIRE` - a ramp from near-black char through deep oxide red into orange and a pale ash grey - and the single rule that governs every model below is that the crust is dark and only the seams glow. Additive light over daylight sand clips to white by construction, so a fire asset that is bright all over has no silhouette at noon and no mass at any hour. Dark matter lit from within is the only composition in this school that reads at both ends of the day, and it is what the seven models here exist to supply.

| Skill | Tier | Verdict | Asset |
|---|---|---|---|
| Smokestack (`smokestack`) | 0 | SHADER_IS_RIGHT | - |
| Slag Roller (`slag_roller`) | 0 | NEEDS_MODEL | `slag_boulder.geo.json` (P1) |
| Heated Iron (`heated_iron`) | 0 | SHADER_IS_RIGHT | - |
| Wildfire (`wildfire`) | 1 | SHADER_IS_RIGHT | - |
| Flare Ring (`flare_ring`) | 1 | SHADER_IS_RIGHT | - |
| Magma Vent (`magma_vent`) | 2 | NEEDS_MODEL | `magma_column.geo.json` (P1) |
| Bloodshout (`bloodshout`) | 2 | SHADER_IS_RIGHT | - |
| Ash Effigy (`ash_effigy`) | 3 | NEEDS_MODEL | `ash_effigy.geo.json` (P0) |
| Anvil Fall (`anvil_fall`) | 3 | NEEDS_MODEL | `forge_anvil.geo.json` (P0) |
| Cinder Chariot (`cinder_chariot`) | 3 | NEEDS_MODEL | `cinder_wheel.geo.json` (P0) |
| Crucible (`crucible`) | 4 | WANTS_MODEL | `crucible_rib.geo.json` (P2) |
| Fallen Sun (`fallen_sun`) | 4 | WANTS_MODEL | `sun_shell.geo.json` (P2) |

Every model below targets a new folder, `src/main/resources/assets/magical/models/entity/fire/` with textures alongside at `src/main/resources/assets/magical/textures/entity/fire/`. Neither exists yet - today `models/entity/` and `textures/entity/` hold only `eldritch/` - so the first asset in this group creates them. Three code changes are shared prerequisites and are repeated in each wiring note because each asset is blocked on them independently:

1. `EldritchModels.FOLDER` is hardcoded to `"models/entity/eldritch"`. Generalise it to scan a folder list, or add a sibling loader for `fire`.
2. `ProfileRendererShell` needs the model hook that `EldritchConstructRenderer` already has: draw the FX first with the FX radius zeroed, then the baked model.
3. All models are Box UV only, x as written, y negated, z as written, degrees keeping their sign. A rotated cube becomes its own part. Bones are addressed by name from Java, and every glow sheet must be alpha 0 wherever the object does not glow, because `RenderType.eyes()` blends rather than adds.

---

### Forge anvil (cart-sized, hung and dropped)
`src/main/resources/assets/magical/models/entity/fire/forge_anvil.geo.json`
**Priority** P0 | **Kind** weapon | **Skill** Anvil Fall (`anvil_fall`, tier 3)

The skill draws `Silhouette.body(SLAB, METAL_BANDS, 3, 1.1, 0.7)`, which reaches `BodyPainter`'s SLAB branch and emits `FxMesh.slab()` at (1.1, 0.7, 1.1) - `paramB` is 0 so the thinning branch never fires - giving a literal six-quad box 2.2 x 0.7 x 2.2 under one flat `ColorRole.BASE` tint on the depth-writing `shardBody()`. It is a cube, and worse, a cube rotated the wrong way. The word in the skill's own name is ANVIL, one of the most instantly recognisable silhouettes in Minecraft, and what the player sees is a flat orange box: no horn, no waist, no base flare, no face. The uniform tint means there is no top-versus-side value difference either, so the 7-block drop reads as a rectangle scaling down the screen. And SLAB is in `ProfileRendererShell.isTravelForm` while `AnvilFallSkill` spawns the entity with direction `Vec3(0, -1, 0)`, so `orientAlong` rotates the box to put its local +Z straight down - the slab mesh's 0..1 height axis ends up horizontal and the box hangs on its side. Fourteen ticks of that, stationary, at the player's own chosen aim point, is the longest uninterrupted look the player gets at any object in this school.

Build a London-pattern blacksmith's anvil scaled to cart size: a wide splayed base, a waisted body, a flat face with a hardy hole and a pritchel hole, a conical horn at one end and a square heel at the other. The proportions are the whole job. The waist must be genuinely narrow, about 55% of the base width, because the pinch between base and face is what makes the silhouette legible at 22 blocks, and the horn must taper over at least a third of the total length. Eight cuboids: base, two base-flare wedges, waist, body plus face as one block, heel, and the horn as two tapering boxes with the second carrying a few degrees of pitch so the taper does not read as a staircase. The metal is worked iron, dark and hammered, not glowing; the heat lives in the face where it has been struck and in a few seams in the waist.

| | |
|---|---|
| Silhouette | Unmistakably an anvil - horn, waist, splayed base - from directly side-on, because the hang is at eye level 7 blocks above the aim point and the player looks at it from 10-22 blocks and slightly below. The underside is seen only during the drop and can be plain. The horn and heel must never be the same length; that asymmetry is what tells the eye which way it points as it rotates during the hang. |
| Size | 2.4 blocks long horn-to-heel x 1.4 tall x 1.2 wide (38 x 22 x 19 px). Deliberately longer than the current 2.2 x 0.7 x 2.2 box and twice as tall, because a 0.7-tall anvil has no waist to show. The hit radius in `AnvilFallSkill` is `entity.radius() * 1.6` and is independent of the drawn size, so nothing rebalances. Rest pose: base flat on y = 0, horn pointing +Z, origin at the centre of the base footprint so the slam lands on the ground plane. |
| Bones | `root` (only) |
| Animation | The anvil is rigid and pretending otherwise would be worse, so all motion is `root`. During the 14-tick hang it yaws 1.2 degrees per tick and carries a 3-degree pitch-and-roll wobble on a 9-tick period whose amplitude decays as the hang progresses - the anvil is visibly straining against whatever holds it. `entity.setValue(tickCount / (float) HANG)` is already that hang fraction and arrives on `ProfileRendererShell.State.value`, so the poser has it for free. Two ticks before the drop `root` snaps level and the wobble goes to zero; that stillness is the tell and is what gives a target the frame to step out. During the 10-tick fall `root` holds perfectly level and square to the horn's original yaw - it must not tumble, because a tumbling anvil reads as debris. On impact it compresses 0.12 blocks in y over 2 ticks and springs back. That is the whole slam. |
| Texture | `forge_anvil.png` 64x32 opaque, Box UV only. The model must read as dark iron first and hot iron second - the current version's mistake is that it is orange, and an orange anvil is a lantern. Hammer-peen dimpling on the face, vertical casting flash down the waist, pitting on the base. `forge_anvil_glow.png` 64x32, alpha 0 over the body, base and horn, carrying only the face's warm band, the two holes and a few waist seams; glow coverage must be well under 15% of the sheet. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#690000` | INK | The anvil body, base and horn: dark worked iron, 80% of the silhouette |
| `#E3420E` | DIM | The hammered bevels on the base flare and the top edges of the waist |
| `#FF6A2A` | BASE | The face, the struck surface, warmest along the horn side (the skill's registered colour) |
| `#FFAC8C` | HOT | The hardy hole, the pritchel hole and a hairline along the face's leading edge, glow sheet only |
| `#9A8A80` | ACCENT | Scale and ash caked in the base flare's inner corners, base sheet only |

**Wiring** - Replaces `Silhouette.body(SLAB, METAL_BANDS, 3, 1.1F, 0.7F)` in `AnvilFallSkill.profile()`. Critically, the model hook must NOT inherit SLAB's `isTravelForm` `orientAlong` behaviour here: this entity's direction is `Vec3(0, -1, 0)` and orienting the anvil's +Z straight down is precisely the bug, so the model must be drawn in world-yaw-only orientation with the horn's yaw fixed at spawn. The `SPARK_STREAK` CLOUD swarm stays - those are sparks shaken loose during the hang - and the `CRACK_WEB` impact mark stays, because a modelled ground crack would be worse than the decal. `BodyPainter`'s SLAB branch keeps its other callers. Needs the generalised geo-model loader and the `ProfileRendererShell` model hook.

---

### Ash effigy (wicker-and-ash double of the caster)
`src/main/resources/assets/magical/models/entity/fire/ash_effigy.geo.json`
**Priority** P0 | **Kind** creature | **Skill** Ash Effigy (`ash_effigy`, tier 3)

On landing, `EffigyEntity.create(..., 2.0F * bundle.radius(), 12, 40.0F, seed)` is drawn in mode 1 as `Silhouette.swarm(FIGURE, ASH_FLAKE, 90, 0.6, 2.0)` plus an `EYE_SLIT` billboard at a fixed +1.75. `SwarmPainter`'s FIGURE case places 90 puffs at `y = hash * height` with a radius picked from three hardcoded bands - 0.16 above 82% of height, 0.32 between 60 and 82%, 0.24 below - each puff sized `height * 0.14`. A three-band radius profile is not a body. There are no arms, no legs, no shoulders and no head: the "head" band is narrower than the "chest" band, which is the only proportion information present, so the player sees a person-height cloud with an eye floating in it. The puffs are camera-facing, so the thing has no silhouette from any angle and no consistent outline as the camera moves. That is fatal for a gameplay reason and not only an aesthetic one: this entity has 40 HP, mobs are being taunted onto it, and the player must read at a glance whether their decoy is still standing and how hurt it is. A cloud cannot express structural damage. And because `ASH_FLAKE.dark()` is true the swarm goes to `smokeVeil()`, a darkening blend, so the failure at range is not a bright wash but the opposite - a grey-brown smudge with almost no contrast against dark terrain or at night, which is exactly when a decoy matters most.

Build a humanoid figure the size of a player: a hollow wicker frame packed with compressed ash, a scarecrow or a bog-body, not a statue and not a person. Keep proportions player-like so it works as a decoy at distance - 4px limbs, an 8x8 head, an 8x12 torso - and make everything slightly wrong up close: arms hang straight and a fraction too long, the head is a smooth featureless ovoid with no jaw, the legs are bound together at the shin. Build the torso as a cage of seven thin vertical staves with 1px gaps between them so the hollowness is structural rather than painted; ash packs the gaps in the lower torso and thins out toward the shoulders. The only feature on the head is a single horizontal slit where the eye goes.

| | |
|---|---|
| Silhouette | Must read as a person from 20 blocks and as obviously not a person from 5 - straight hanging arms, bound legs, a headless-smooth skull. Seen dead level at 10-20 blocks over the shoulder of a caster who has just run away from it, so the front and three-quarter profiles carry everything; it never needs a good top or bottom. |
| Size | 2.0 blocks tall (32 px) x 0.6 across the shoulders (10 px) x 0.35 front-to-back (6 px). The 2.0 matches the FIGURE silhouette's `sizeB`, which `withRadius` leaves untouched, so the drawn height does not change. Rest pose: feet on y = 0, facing +Z, arms hanging at the sides, origin at the centre of the footprint. |
| Bones | `root` > `torso` > (`head` > `eye`, `arm_l`, `arm_r`), `leg_l`, `leg_r` |
| Animation | `root` eases its yaw toward the nearest taunted hostile over about 8 ticks, so the decoy always faces whatever it has pulled - that alone sells it as a lure. `torso` carries a 2-degree sway on a 70-tick period; `arm_l` and `arm_r` swing passively off that sway at a quarter amplitude and a 6-tick lag, because dead weight lags. On each hit taken, `torso` takes a 12-degree yaw jolt away from the damage direction decaying over 6 ticks, and `head` lags it by 3 ticks so the skull lolls - that is the damage feedback the cloud cannot give. An integrity fraction (current HP over 40) slackens every joint: at 0.5 the arms hang 8 degrees further out and the torso pitches 6 degrees forward; at 0.25 the legs buckle 10 degrees and the torso pitches 14. On death `root` drops 0.3 blocks over 3 ticks while all six child bones rotate into a collapse and the existing ash burst plays over the top. `eye` is a zero-size anchor bone that the `EYE_SLIT` billboard parents to, so the eye tracks the head instead of floating at a fixed +1.75. All damage state is expressed by bone pose only - there is no per-bone emissive channel and no texture swap, so do not spec one. |
| Texture | `ash_effigy.png` 64x64 opaque, Box UV only. Must read as dry grey ash and dead woven grass: matte, fibrous, zero specular. `ash_effigy_glow.png` 64x64, alpha 0 over every wicker and ash pixel, carrying only the eye slit plus a scatter of coals in the torso gaps. Keep the coal pixels sparse enough that the figure still reads grey, not orange, at noon - under 8% of the sheet. Do not plan a second damage-state sheet: the loader registers one texture per model name and the poser has no sheet-swap path. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#040000` | INK | The deep shadow inside the torso cage, seen through the stave gaps |
| `#7E6264` | DIM | The ash packing in the lower torso and the bound shins |
| `#9A8A80` | BASE | The wicker staves, limbs and skull: the colour of the whole silhouette (the skill's registered colour, and `SchoolMaterial.FIRE` ramp variant 3, which `.palette(3)` already selects) |
| `#BEA6C4` | BRIGHT | Dusty highlight on the top surfaces of the shoulders and skull |
| `#FF4E21` | ACCENT | The eye slit and the hottest coals in the lower-torso stave gaps, glow sheet only (FIRE ramp variant 2) |
| `#FF7A45` | ACCENT | The cooler coals scattered through the torso gaps, glow sheet only (FIRE ramp variant 0) |

**Wiring** - Replaces `Silhouette.swarm(FIGURE, ASH_FLAKE, 90, 0.6F, 2.0F).forModes(1)` in `AshEffigySkill.profile()`. The mode-0 in-flight ash ball and the `ASH_FLAKE` trail stay exactly as they are - a thrown fist of ash genuinely is a cloud. The `EYE_SLIT` orb stays but re-parents from `.withOffset(1.75F)` to the model's `eye` bone. `SwarmPainter`'s FIGURE case becomes unreferenced by this skill; check the other schools before deleting it. The poser needs the entity's current and max health, which `EffigyEntity` has but `ProfileRendererShell.State` does not carry - route it through the existing `state.phase` integrity channel rather than adding a field. Needs the generalised geo-model loader and the `ProfileRendererShell` model hook.

---

### Cinder wheel (ridden molten cartwheel)
`src/main/resources/assets/magical/models/entity/fire/cinder_wheel.geo.json`
**Priority** P0 | **Kind** construct | **Skill** Cinder Chariot (`cinder_chariot`, tier 3)

`Silhouette.custom("cinder_chariot", 1.1)` reaches `FusionPainters.cinderChariot` on a `RollingBodyEntity` in vehicle mode. The painter's orientation work is correct - it translates up by the radius, orients along travel, rotates YP 90 so the wheel plane contains the travel direction, then rolls by `ZP(-ctx.extra)` where `extra` is the synced `ROLL = degrees(distanceRolled / r)`, so the roll is speed-linked and does not slip. What it then emits is the problem. The wheel has no width: `FxMesh.ring` builds all its quads in local XY at z = 0, so the rim is a zero-thickness washer spanning radius 0.90 to 1.30, and the emit's z-scale of 1.0 multiplies zero by one. From directly behind - the rider's own third-person camera, and the single most common view of this object in the entire game - the wheel presents an edge and effectively disappears. The "spokes" are `FxMesh.spikeCluster(8)`, which distributes tapered crossed quads over a golden-angle sphere and is then flattened to 0.15 in z; that is a squashed sea urchin, not a set of spokes. The hub is another flat washer. It is a ridden vehicle carrying the player for up to 360 ticks and it is drawn as three flat discs in two colours.

Build a heavy cartwheel cast in slag: a broad iron-shod rim with a real cleated tread, a felloe of six curved segments behind it, eight square-section spokes, and a barrel hub with a protruding axle boss on both faces. The rim must have genuine width - that is the entire fix - and the tread must be cleated rather than smooth, because cleats are what make the roll legible at speed. Build the felloe as six short cuboids at 60-degree yaw increments so the rim is a visible polygon rather than a circle, which suits the block aesthetic and gives the outline the straight chords it needs. The hub is the one place that should look molten: a bright core with the spoke roots socketed into it, so heat visibly runs from the centre outward along the spokes and cools before it reaches the rim. That heat gradient must be painted into the texture, not animated.

| | |
|---|---|
| Silhouette | Must read as a wheel from behind at 4-6 blocks - the rider's own camera - so the rim's width and the tread cleats do the work, not the face-on spoke pattern. A wheel seen edge-on is a bar, and the current version fails exactly there; the cleats breaking that bar's outline are what rescue it. Face-on views happen only when another player watches you ride past. |
| Size | 2.2 blocks diameter x 0.5 blocks wide (35 px diameter x 8 px wide), matching the painter's real radius of `s.sizeA()` = 1.1 and its rim band of 0.90 to 1.30 blocks. Rim 0.28 blocks thick radially; spokes 0.12 square; hub 0.55 diameter x 0.7 long. Rest pose: wheel plane in local XY with the axle along local Z, origin at the hub centre - the painter already translates up by the radius and rolls about local Z, so keep that contract and the model drops straight in. |
| Bones | `root` > `hub`, `rim` > `tread`, `spoke0` .. `spoke7` |
| Animation | `root` rolls about the axle by the entity's synced ROLL angle, which `RollingBodyEntity` already computes as `degrees(distanceRolled / r)` and delivers on `state.value` - the existing rotation is correct and must be preserved verbatim, not replaced. `root` also banks: roll it about the travel axis by up to 12 degrees proportional to the steering delta (the difference between the rider's look yaw and the wheel's heading), which is the single cheapest change that will make it feel ridden. `rim`, `tread` and the eight spoke bones are rigid children and do not move during normal riding; do NOT spec a per-spoke glow chase, because the pipeline draws one static `_glow.png` on `RenderType.eyes()` for the whole model and has no per-bone emissive parameter - the heat gradient from hub to rim belongs in the texture. On dismount, `rim` and `tread` scale to 0.6 over 6 ticks while the eight spokes splay outward 20 degrees and `hub` scales to 1.4, so the wheel comes apart into the ember ring rather than blinking off. |
| Texture | `cinder_wheel.png` 64x64 opaque, Box UV only. The rim reads as cold iron tyre over cast slag; the tread cleats must be the darkest pixels on the model so they read as silhouette breaks against the ground. `cinder_wheel_glow.png` 64x64 carries the hub, the spoke sockets and the inner-rim heat line and nothing else - the tread and the outer rim must be alpha 0, because a glowing tread against the ground at night is the one thing that would make the wheel read as a hoop of light again, which is where it started. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#4A0000` | INK | The rim's outer face and the tread cleats: cooled iron, the colour of the silhouette |
| `#C42A00` | DIM | The felloe segments and the outer two thirds of each spoke |
| `#E0521C` | BASE | The spoke roots and the hub barrel (the skill's registered colour) |
| `#FF947E` | HOT | The hub core and the socket where each spoke enters it, glow sheet only |
| `#FF4E21` | ACCENT | A thin heat line along the inner rim, brightest directly under the hub where the load is, glow sheet only |

**Wiring** - Replaces `Silhouette.custom("cinder_chariot", 1.1F)` in `CinderChariotSkill.profile()`; `FusionPainters.cinderChariot` and its `CustomPainters.register("cinder_chariot", ...)` line go away. Keep the `THREAD_KNOTS` rein filament - it is a light-thread by design and connects the wheel to the rider's hands - but re-anchor it from the hardcoded `hub.add(f.scale(radius * 0.8))` to the model's `hub` bone. The `EMBER_CLUSTER` trail and the `EMBER_FIELD` impact stay. The bank angle needs the steering delta, which `RollingBodyEntity` computes in its vehicle branch but does not sync; either add it to the synced ROLL neighbourhood or derive it client-side from the rider's look. Needs the generalised geo-model loader and the `ProfileRendererShell` model hook.

---

### Slag boulder (crusted rolling rock)
`src/main/resources/assets/magical/models/entity/fire/slag_boulder.geo.json`
**Priority** P1 | **Kind** prop | **Skill** Slag Roller (`slag_roller`, tier 0)

A `RollingBodyEntity` with real gravity, step-up, wall reflection and a synced roll angle is drawn through `BodyPainter`'s BOULDER branch as `FxMesh.boulder(seed)`: an 8x5 UV sphere, 40 quads, every vertex multiplied by a hash-derived scale in 0.82..1.12 with its y remapped to `(y*0.5+0.5)*scale` so the ball is base-anchored at y = 0, under one flat `ColorRole.BASE` tint on `shardBody()`. Three faults, all verified in source. First, a per-vertex hash jitter on a UV sphere is noise, not fracture: there are no flat facets and no edges for light to catch, so at 40 quads it reads as a wobbling blob rather than stone. Second, one uniform tint means there is no cooled crust against a molten seam, which is the single most important read for slag. Third, the roll axis and the pivot are both wrong. BOULDER is not in `ProfileRendererShell.isTravelForm`, so the pose is never oriented along the travel direction and `Axis.XP` is therefore the world X axis - a boulder travelling along +X spins about its own direction of travel like a coin on edge and never rolls at all. And because `FxMesh.boulder` remaps y to 0..1, that rotation happens about a point at the bottom of the rock, so it pivots about its own footprint instead of its centre.

Build a roughly spherical mass of cooled slag the size of a hay bale, from flat fracture facets rather than a smooth ball - blast-furnace clinker, not a cannonball. Sculpt from 11 cuboids at assorted yaw and pitch: one large core block, four mid-size shoulder blocks breaking the equator, six small chips clinging to the surface. Each rotated cube becomes its own part under `GeoModelBaker`, which is fine and is how the faceting is achieved. The surface reads as two materials at once: a dull black-brown crust that has given up its heat, split by deep seams where the molten interior still shows. Keep the deepest seams on the equator, because that band is what sweeps past the camera as it rolls and is what sells the rotation. One shallow crater on the crust so the shape is not rotationally ambiguous.

| | |
|---|---|
| Silhouette | The outline must say "broken rock, heavy, rolling" - at least three visibly straight chords in profile plus one protruding chip, never a clean circle. Almost always seen third-person from behind and slightly above as it recedes along the ground, so the top and the trailing shoulder carry the silhouette; the underside is never seen and can be a single flat face. |
| Size | 1.2 blocks across (19 x 19 x 19 px at 16px = 1 block), matching the current emitted diameter of 2 x `sizeA` 0.6. Rest pose: origin at the CENTRE of the rock, lowest facet at y = -9.5px. This is deliberately not the base-anchored convention `FxMesh.boulder` uses; centring the origin is half the fix for the pivot bug. |
| Bones | `root` > `shell`, `chip_north`, `chip_east`, `chip_south`, `chip_west`, `chip_top` |
| Animation | `root` carries the whole rock. Every tick the poser rotates it about `cross(up, normalize(velocityXZ))` by the entity's already-synced ROLL angle (`RollingBodyEntity.ROLL = degrees(distanceRolled / r)`); because the origin is now the centre, that is a true roll, and because the axis is derived from velocity it is no longer the world X axis. On spawn `root` scales 0.2 -> 1.0 over 3 ticks. `shell` and the five `chip_*` bones sit flush and do nothing for the whole life. On expire (the ember-ring burst) the five chips translate outward along their own surface normals by 0.35 blocks and rotate 25-40 degrees over the closing 4 ticks while `shell` scales to 0.5, so the shatter is the rock coming apart rather than a puff appearing. When horizontal speed drops below 0.04 the roll rate goes to zero. No emissive animation is specified anywhere here: the glow is one static `_glow.png` on `RenderType.eyes()` and the pipeline has no per-bone emissive channel. |
| Texture | Two PNGs, 32x32 each, Box UV only. `slag_boulder.png` is opaque and must read as clinker or basalt: hard-edged noise, no soft gradients, value contrast carried by facet rather than by shading, legible at noon with the glow contributing nothing. `slag_boulder_glow.png` has alpha 0 over EVERY crust pixel and carries only the seam channels, the crater floor and the ember flecks - `RenderType.eyes()` blends rather than adds, so a non-zero alpha on a crust pixel tints the rock instead of lighting it, and a leaky glow sheet reproduces exactly the fog-blob failure this model exists to fix. Add a row for this pair to the same test that holds the eldritch placeholders (`EldritchGlowTexturesTest`) asserting the crust region is fully transparent. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#420000` | INK | The crust: the outward faces of every facet, ~70% of the silhouette's area |
| `#BC1F00` | DIM | The shoulders of each facet where crust thins, a 1px border on every seam |
| `#D8471A` | BASE | The seam channels themselves and the crater floor (the skill's registered colour in `MagicContent`) |
| `#FF897C` | HOT | The hottest 2-3 px at the bottom of the deepest equatorial seams, glow sheet only |
| `#FFB15A` | ACCENT | Sparse ember flecks on the crust, glow sheet only (`SchoolMaterial.FIRE` ramp variant 1) |

**Wiring** - Replaces `Silhouette.body(BOULDER, MAGMA_ROCK, 8, 0.6F)` in `SlagRollerSkill.profile()`; `BodyPainter`'s BOULDER branch and `FxMesh.boulder()` stop being reached for this skill. The poser needs the entity's velocity, which `RollingBodyEntity` has but `ProfileRendererShell.State` does not currently carry - add it to `State` alongside direction. Keep the `SPARK_STREAK` trail and the `EMBER_FIELD` impact exactly as they are. Needs the generalised geo-model loader and the `ProfileRendererShell` model hook.

---

### Magma column (erupted basalt pillar)
`src/main/resources/assets/magical/models/entity/fire/magma_column.geo.json`
**Priority** P1 | **Kind** terrain | **Skill** Magma Vent (`magma_vent`, tier 2)

Mode 1 spawns a `SolidConstructEntity` drawn through `BodyPainter`'s PRISM branch: `FxMesh.prism(6)` yaw-rotated by `seed * 5.6`, emitted at (0.8, 4.0, 0.8) in literal block units, one flat `ColorRole.BASE` tint on `shardBody()`. `FxMesh.prism(6)` is a mathematically perfect hexagonal extrusion - six identical rectangular faces, constant radius top to bottom, a flat top, a razor-sharp bottom edge intersecting the ground plane, one uniform colour. That is a traffic bollard, not erupted basalt: no taper, no rubble skirt where it broke through, no shear on the top. The caps are built as degenerate quads with `(0,1,0)` repeated at both ends of each wedge, so the top face is a six-way fan of zero-area slivers that z-fights. And because it is a `SolidConstructEntity` the player literally stands and walks on it, so it is examined from one block away - the exact distance at which perfect symmetry and a flat additive tint are most obviously wrong.

Build a hexagonal basalt column heaved up through the ground as three 26px-wide cuboids sharing one origin at 0, 60 and 120 degrees of yaw - that gives a true hexagonal cross-section from cuboids alone, and each rotated cube becomes its own part under the baker. Taper the shaft: full width at the base, 88% at the top, so it reads as pushed up rather than dropped in. The top is not flat - shear it with a separate cap cuboid pitched 10 degrees and offset 8px, so the silhouette against the sky has a diagonal. Ring the base with a collar of six small rubble cuboids at varied yaw, half-buried, which is what hides the razor ground intersection the prism has today. Molten material shows only in the vertical joints between the hex faces and in a pool on the sheared top. Two further cuboids, `spall_a` and `spall_b`, are shallow slabs lying flush against two of the hex faces at mid height; they are invisible as separate objects at rest and only read when they peel off during the crumble.

| | |
|---|---|
| Silhouette | Straight-sided pillar, broken tilted head, debris skirt. The cap tilt is the single feature that separates it from a manufactured post, and the rubble skirt is what says "it came from below". Most often seen from ground level at 4-8 blocks while the caster circles it for cover, so the vertical joints and the cap tilt carry it; a top-down view happens only while standing on it. |
| Size | 1.6 blocks across the flats x 4.0 blocks tall (26 px x 64 px), matching the existing `sizeA` 0.8 / `sizeB` 4.0 exactly so nothing in `MagmaVentSkill`'s numbers changes. Rest pose: origin at the centre of the base footprint, base at y = 0, cap tilt toward +Z. |
| Bones | `root` > `shaft` > (`cap`, `spall_a`, `spall_b`), `collar` |
| Animation | On spawn `root` sits at y = -4.0 (fully below the floor) and eases to y = 0 over `RISE` = 4 ticks with a quadratic ease-out, so the column heaves rather than pops; the mode-0 `CRACK_WEB` telegraph covers the ticks before that, so the rise reads as its consequence. `collar` is scaled to zero until tick 2 of the rise, then snaps to full with a 0.15-block downward jolt - that is the moment the ground breaks. `cap` carries a 0.4-degree-per-tick yaw drift about `root` for the whole stand so a static pillar is never perfectly still. Over the last 12 ticks of life, `spall_a` rotates 30 degrees and `spall_b` 45 degrees outward about their lower edges while both translate 0.4 blocks down - the column sheds skin as it crumbles - and `root` sinks to y = -0.6 over the final 6 ticks rather than vanishing. |
| Texture | `magma_column.png` 64x64 opaque, Box UV only, one sheet covering `shaft`, `cap`, `collar` and both spalls. Must read as vesicular basalt: fine dark pitting, hard facet edges, no soft gradients. `magma_column_glow.png` 64x64, alpha 0 over every hex-face pixel, opaque only along the vertical joints, the cap pool and a handful of collar embers - if the faces glow at all the pillar becomes a lava lamp and stops reading as cover. Glow coverage should be under 20% of the sheet. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#690000` | INK | The hex faces: the dark basalt that is 75% of the silhouette |
| `#E33200` | DIM | Facet edges and the upper third of each vertical joint, cooled but not cold |
| `#FF5A1C` | BASE | The vertical joints between hex faces and the pool on the sheared cap (the skill's registered colour) |
| `#FF9C7E` | HOT | The 2px core of each joint and the centre of the cap pool, glow sheet only |
| `#FFB15A` | ACCENT | Ember specks on the rubble collar, glow sheet only |

**Wiring** - Replaces `Silhouette.body(PRISM, MAGMA_ROCK, 6, 0.8F, 4.0F).forModes(1)` in `MagmaVentSkill.profile()`; the `BodyPainter` PRISM branch and `FxMesh.prism()` stop being reached here. The mode-0 `CRACK_WEB` telegraph and the `EMBER_CLUSTER` billboard at +4.1 both stay - the billboard is heat haze off the top and is correctly a shader. PRISM is not in `isTravelForm`, so no orientation change is needed. Needs the generalised geo-model loader and the `ProfileRendererShell` model hook.

---

### Crucible rib panel (slag upright with glass pane)
`src/main/resources/assets/magical/models/entity/fire/crucible_rib.geo.json`
**Priority** P2 | **Kind** architecture | **Skill** Crucible (`crucible`, tier 4)

At tick `WINDUP` = 24 the controller spawns twelve `SolidConstructEntity` panels on a circle, each with `setDirection` pointing radially outward and 30 HP. Each draws the raw `new Silhouette(BODY, SLAB, OBSIDIAN, 1.6F, 5.0F, 1, 24, BASE, 1.0F, "")`, which reaches `BodyPainter`'s SLAB branch and emits `FxMesh.slab()` at (1.6, 5.0, 1.6 * 0.12) because `paramB` is 24 and the >20 branch fires - so 3.2 wide x 5.0 tall x 0.384 deep. Each of the twelve walls is therefore a featureless glowing box. It has no rib, no frame and no panel division, and because it is one uniform additive tint on `shardBody()` it is exactly as bright square-on as at the limb - the same fault the subspace boundary work diagnosed, at a smaller scale. The player is meant to read each panel's individual health, because breaking one is the escape route, and a flat box cannot show integrity at all. The glyph billboard at +2.5 is currently doing the job of telling the eye a panel is there.

Build one twelfth of the kiln wall: a heavy slag upright on the left edge, a lighter one on the right, cross-ties at a third and two thirds height, and two glass panes filling the openings between them. The slag ribs are the structure and must read as cast, crude metal-stone: square section, a slight outward flare at the foot where they were poured against the ground, a knurled inner face. The panes are thin, slumped and uneven, like glass that was never flat - give each a shallow outward bow and let the bottom edge sag two pixels thicker than the top. Because twelve of these ring a circle, build it with its own centre at the origin and its outward face along +Z so the existing `setDirection` orientation applies unchanged; keep the left and right ribs subtly different so twelve copies do not read as a repeated tile.

| | |
|---|---|
| Silhouette | From outside, a ladder of solid uprights with holes - the player has to see at a glance where the glass is, because that is what they break to get in or out. Seen almost always from ground level at 6-12 blocks while circling the kiln, so the vertical ribs and the cross-ties carry it entirely; the top and bottom are never read. |
| Size | 3.2 blocks wide x 5.0 tall x 0.4 deep (51 x 80 x 6 px), matching the current emitted 3.2 x 5.0 x 0.384 so the twelve-panel circle geometry is unchanged. Ribs 0.35 blocks square; panes 0.12 blocks thick. Rest pose: base at y = 0, outward face toward +Z, origin at the centre of the base edge. |
| Bones | `root` > `rib_left`, `rib_right`, `tie_lower`, `tie_upper`, `pane_lower`, `pane_upper` |
| Animation | `root` starts at y = -5.0 and rises to 0 over `WINDUP` = 24 ticks on an ease-out, so the twelve panels visibly heave out of the ground during the counter window - that rise IS the telegraph and is what a counter is aimed at. Once sealed, nothing moves: no idle sway, because a kiln that breathes reads as soft. The panel's integrity fraction (`SolidConstructEntity` health over 30, already carried on the `state.phase` channel `BodyPainter` reads) drives the panes and only the panes: at 0.6, each pane gains a 4-degree outward bow; at 0.3, `pane_lower` rotates 18 degrees outward about its lower edge and drops 0.2 blocks; at 0, both panes scale to zero and only the rib frame remains, which is exactly the statement "this wall is now a gap you can walk through". At the shatter, `root` translates 1.2 blocks along its own +Z and pitches 35 degrees outward over 8 ticks while all children splay. Damage is expressed by pose alone - there is no texture-phase or emissive channel a poser can step, so the crack progression must be modelled into the bow and the drop, not into the sheet. |
| Texture | `crucible_rib.png` 64x64 opaque, Box UV only. Ribs read as cast slag - rough, matte, pitted; panes read as slumped glass - smooth with a few long vertical striations and a sagged lower edge. `crucible_rib_glow.png` 64x64 carries the pane fill at a low value, the rib inner face, the crack lines and the foot flare; every outer rib face pixel must be alpha 0, or twelve panels together turn the kiln into a lamp and the `MAGMA_CRACKS` field behind them stops being visible at all. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#690000` | INK | The inner faces of the ribs and the deep shadow behind the panes |
| `#E31400` | DIM | The rib bodies: the colour the silhouette reads as |
| `#FF3C10` | BASE | The knurled inner rib face and the crack lines in the glass (the skill's registered colour) |
| `#FF7E72` | HOT | The pane fill, a thin warm wash so the glass is visibly a different material from the rib, glow sheet only |
| `#FFB15A` | ACCENT | The cast flare at the foot of each rib and the pour drips, glow sheet only |

**Wiring** - Replaces the raw `new Silhouette(BODY, SLAB, OBSIDIAN, 1.6F, 5.0F, 1, 24, BASE, 1.0F, "").forModes(1)` line in `CrucibleSkill.profile()`. The mode-0 `MAGMA_CRACKS` CYLINDER field, the `EMBER_FIELD` mark and the `GLASS_SPLINTER` impact all stay untouched - those are the kiln, and a fully modelled kiln would be a stone drum that kills the sense of a field. Drop the `Silhouette.glyph(0.9).withOffset(2.5F)` on mode 1 once the model exists. Keep SLAB's `isTravelForm` orientation behaviour for the model hook: the panel genuinely wants its +Z along `setDirection`. `BodyPainter`'s SLAB branch keeps its other callers. Needs the generalised geo-model loader and the `ProfileRendererShell` model hook.

This is P2 and not P1 because a Crucible is short-lived and the panels are read at 6-12 blocks, not at arm's length.

---

### Sun shell (broken crust of molten glass over the plasma core)
`src/main/resources/assets/magical/models/entity/fire/sun_shell.geo.json`
**Priority** P2 | **Kind** construct | **Skill** Fallen Sun (`fallen_sun`, tier 4)

Mode 1 is `Silhouette.body(SPHERE, GOLD, 16, 1.5)`, which reaches `BodyPainter`'s SPHERE branch and emits `FxMesh.sphere(16, 8)` - 128 quads, translated up by its own size so the centre sits at y = 1.5, one flat `ColorRole.BASE` tint on the depth-writing `shardBody()`. A 128-quad sphere at one flat tint is a disc from every angle: no limb, no terminator, and in daylight it clips to a featureless bright circle, so "solid sun of molten glass" arrives as a bloom sprite with no readable position for the player to fight around. There is also a real bug, not taste: the mode-0 beam painter draws its filament links from a hardcoded core of `Vec3(0, 1.5, 0)`, which is the exact centre of a sphere of radius 1.5 drawn on `shardBody()` (`COLOR_DEPTH_WRITE`), so the first 1.5 blocks of the focal beam are occluded by the sun's own far hemisphere and the beam appears to begin in mid-air outside the body.

The plasma, the heat rings and the focal beam must stay shader - a fully modelled sun would be a gold ball and would look cheaper than what is there. What is missing is a crust. Build a shell of eight curved plates and one cap arranged around the sphere and deliberately NOT closing it - the gaps between plates matter as much as the plates, because that is where the plasma shows through and where the focal beam leaves. Each plate is a shallow, slightly irregular slab of cooled glass-slag, thicker at its centre than at its edges, with broken rather than cut edges. Vary them: three large enough to carry the silhouette, three medium, two small, with two overlapping at a lip so the shell reads as accreted rather than manufactured. Sit the plates 0.1 blocks proud of the plasma sphere's surface so there is a visible dark gap under every edge - that gap is what turns a bright ball into an object. The cap sits on top and is the one unbroken plate, because the sun landed on its underside.

| | |
|---|---|
| Silhouette | A ragged circle, never a clean one: at least four plate edges must break the circumference and the gaps between them must read as notches at 20 blocks in daylight. Read almost entirely from ground level at 8-20 blocks while the player circles it dodging heat rings, so the equatorial plates carry everything; the cap is seen only from a rooftop. |
| Size | 3.2 blocks overall diameter (51 px), plates 0.15 blocks thick (2-3 px), sitting 0.1 blocks proud of the existing 1.5-radius plasma sphere. Rest pose: origin at the sphere's centre. The SPHERE silhouette already translates up by its own size, so that 1.5-block lift stays in the wiring and must not be baked into the model. |
| Bones | `root` > `plate0` .. `plate7`, `cap` |
| Animation | `root` turns 0.25 degrees per tick about Y - deliberately slow, and it is the poser that supplies it, because the shader has no clock of its own. `plate0`..`plate7` breathe: each translates 0.06 blocks outward along its own normal and back on the 20-tick cadence the heat ring uses, phase-offset by n/8, so the shell pulses on exactly the beat it purges and the visual is coupled to the mechanic rather than decorating it. Whichever plate's normal is closest to the current beam direction hinges 35 degrees outward about its lower edge over 6 ticks and stays open while the beam fires, so the beam leaves through a gap in the crust instead of punching out of a solid sphere. On expire all nine plates fall inward toward the centre over 8 ticks. All of this is bone transform only: no plate has an emissive ramp, because there is no per-bone emissive channel - the aperture reading brighter when a plate opens comes from the plasma behind it being uncovered, which is free. |
| Texture | `sun_shell.png` 64x64 opaque, Box UV only. The plates must read as thick, cloudy, slumped glass over cooled slag - not gold, not metal. `sun_shell_glow.png` 64x64 is alpha 0 over every plate face and carries only the 2px border along each broken edge plus the gap rims, so the shell reads dark against the plasma and the light appears to come from behind it. That inversion is the entire point of the asset and the one thing the flat-gold sphere cannot do. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#691300` | INK | The broken edges and the undersides of every plate: the dark notches that make the silhouette |
| `#E38B14` | DIM | The outer face of each plate, cooled crust |
| `#FFB330` | BASE | The plate centres where the glass is still translucent (the skill's registered colour) |
| `#FFF592` | HOT | A 2px border along every broken edge and along the gap rims, glow sheet only |
| `#9A8A80` | ACCENT | Ash and slag caked on the cap's upper surface, base sheet only |

**Wiring** - Sits on top of, not instead of, `Silhouette.body(SPHERE, GOLD, 16, 1.5F).forModes(1)` in `FallenSunSkill.profile()` - the plasma sphere stays, the `HEX_LENS` billboard stays, and the whole mode-0 `FusionPainters.fallenSun` beam painter stays. Two code changes ship with it and should land FIRST, independently, because they fix the visible bug without any art: move the beam's core origin in both `FallenSunSkill.behavior()` and `FusionPainters.fallenSun` off `Vec3(0, 1.5, 0)` to the shell's open aperture (or, before the shell exists, to the sphere's surface at 1.5 + radius along the beam direction) so the beam stops being occluded by the sun's own depth-writing far hemisphere; and stop the plasma sphere writing depth where the shell covers it, or crust and core will z-fight across the 0.1-block gap. The poser needs the beam direction, which is already synced as BX/BY/BZ on `ctx.data`. Needs the generalised geo-model loader and the `ProfileRendererShell` model hook.

This is P2 rather than P1 because the occlusion bug is a two-line code fix that should land on its own schedule and delivers most of the legibility win without any modelling.

---

## Left as shader, deliberately

**Smokestack** (`smokestack`, tier 0) - Smoke is a particulate volume, and the property the player must read is "I cannot see through this", which is occlusion. A churning veil of 48 camera-facing puffs on `smokeVeil()` (a darkening blend, because `SMOKE_PUFF.dark()` is true) delivers exactly that, and it is the one fire skill in this group that survives daylight without washing out. A modelled smoke column is a cylinder of alpha-planes: hard edges at grazing angles, a fixed density that cannot express the gameplay radius, and it reads as a prop. Nothing here is a noun you could pick up.

**Wildfire** (`wildfire`, tier 1) - Fire is light, and the cell-by-cell structure is what makes the skill read: the player is watching a FRONT propagate across geometry, and the information they need is which cells are new (bright, tall tongues) and which are spent (dark crust). A per-cell `burn = age/60` driving both the tongue height and the crust mix delivers that in eight quads; a modelled flame is a fixed shape that cannot express burn age, and modelled flames are the canonical cheap-looking asset in the genre. Two real defects here are painter bugs, not assets: `WildfirePainter` translates to `Vec3.atBottomCenterOf(p)`, then translates (-0.5, 0, -0.5) to a block corner, then emits an already-centred slab at half-extent 0.5, so every cell's carpet straddles the corner instead of the block; and both the crust and the tongue are anchored to block centres with no surface normal, so a wildfire climbing stairs has its tongues clipping the riser. Both are a few lines.

**Flare Ring** (`flare_ring`, tier 1) - Every element is fire or heat - eruptions, walls of flame, glowing ground marks - and none of it is a noun you could pick up. A modelled wall of flame is the single most dated-looking asset in the genre. The geometry that matters is the triangle the player draws, which is player-authored and changes every cast, so it cannot be an authored model by definition. There is a real defect, but it is a shader defect: `FlareTriangleRenderer`'s only consumer is `RenderType.lightning()`, which writes depth, so water and glass disappear behind a flare wall - exactly the fault the subspace dome had. Port it to a non-depth-writing premultiplied type and give the wall an inverted-Fresnel alpha so it has a limb, as `SubspaceOptics` does. No Blockbench work.

**Heated Iron** (`heated_iron`, tier 0) - The brand is heat living on someone else's armour, and the victim can be a zombie, an iron golem, a spider or a player in full netherite. A static model has one shape and would clip catastrophically on three of those four, which is exactly why a generic CAGE was chosen. The honest fix for "it reads as a box" is not geometry but making the `SCALE_PLATES` field conform: swap CAGE for an ellipsoid fitted to the victim's real bounding box - the current code does not fit it at all, emitting a literal 1.0 x 1.8 x 1.0 cage regardless of who is wearing it - which is a one-line change to make this FIELD scale with the entity. The skill is also about a number, armour halved and damage scaling with armour, and a heat wash over the armour is the honest depiction of that.

**Bloodshout** (`bloodshout`, tier 2) - Downgraded from the previous pass's WANTS_MODEL, deliberately. Bloodshout is a roar: sound, force and aggro. The javadoc says TAUNT_SELF / SELF / AGGRO_SPHERE and never mentions a standard, a banner or any object at all - the planted pole is something `ClassPainters.bloodshout` invented, not something the design asked for. Building a Blockbench war standard would be spending a modeller's afternoon making the invention permanent, and a prop that appears and vanishes on a two-second shout is a decoration that competes with the one thing the player must read, which is the aggro radius. The correct fix is subtraction: delete the pole and the banner sheet from `ClassPainters.bloodshout`, keep the `SHOCK_RING`, the `EMBER_CLUSTER` and the `HEARTBEAT` overlay, and let the roar be a roar. If design later decides the Berserker should plant something, that is a new design decision and gets its own spec then - it is not an asset debt owed today.
