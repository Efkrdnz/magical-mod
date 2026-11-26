# Void & Decay - asset sheet

Void is the school of absence: a hole, a silence, a stain, a thing eaten. Almost all of that is correctly drawn with shaders, because absence has no surface and a decal or a dark field is the honest tool for it. The school fails in exactly one place, and it fails there repeatedly - wherever something has to *bite*. Teeth, shards, rims and machinery are matter, and the generic body path renders matter as flat crossed quads: `BodyPainter`'s `SPIKE_CLUSTER` is a Fibonacci sphere of directions, each spike two crossed quads collapsing to a coincident tip, so it has no closed volume, no facets, no thickness, and it points its spikes *away* from whatever it is meant to close on. Three skills in this group draw their solid part with that one call, and a fourth copies the same crossed-tube trick for an orbiting body. The fix is small and it is shared: one fang, one shard, one bezel, one frame, one rim arc, one armature - six sculpts, two of which serve two skills each.

| Skill | Tier | Verdict |
|---|---|---|
| Hollow Maw (`hollow_maw`) | 0 | NEEDS_MODEL |
| Hushwing (`hushwing`) | 0 | NEEDS_MODEL |
| Gravemoons (`gravemoons`) | 1 | NEEDS_MODEL |
| Antithesis (`antithesis`) | 2 | WANTS_MODEL |
| Gullet of the Deep (`gullet_of_the_deep`) | 3 | NEEDS_MODEL |
| Fallen Firmament (`fallen_firmament`) | 4 | WANTS_MODEL |
| Black Orrery (`black_orrery`) | 3 (fusion) | NEEDS_MODEL |
| Leech Cut (`leech_cut`) | 2 | SHADER_IS_RIGHT |
| Contagion (`contagion`) | 2 | SHADER_IS_RIGHT |
| Total Eclipse (`total_eclipse`) | 4 (fusion) | SHADER_IS_RIGHT |
| Vault of Avarice (`vault_of_avarice`) | -4 | SHADER_IS_RIGHT |

Seven asset files, four of them P0. Two are shared: `void_fang.geo.json` serves both Gullet of the Deep (sixteen instances, full size) and Hollow Maw (eight instances at 0.36), and `void_shard.geo.json` serves both Gravemoons (three orbiting) and Black Orrery (its biting node, at 1.4x).

## Shared plumbing

Three code changes are paid for once and are prerequisites for every asset in this sheet. They are repeated in each **Wiring** line as "shares the three pieces of shared plumbing" rather than restated.

1. `EldritchModels.FOLDER` is the string literal `models/entity/eldritch`. Generalise the reload listener to scan `models/entity/**` and key entries by `<folder>/<name>`, so a painter can ask for `void/void_fang`.
2. `FxContext` carries pose, buffers, age, life, seed, phase, extra, data, origin, direction and lod, but not `packedLight` - although `ProfileRendererShell.render(state, poseStack, buffer, packedLight)` is handed one and drops it. Thread it onto `FxContext` so a model painter can call `ModelPart.render` the way `EldritchConstructRenderer.creature` does, instead of guessing `FULL_BRIGHT`.
3. `EldritchConstructRenderer` passes `color = (alpha << 24) | 0xFFFFFF` - untinted white - so a model takes its colour entirely from its texture. Pass `profile.color(role)` into that argument instead. One neutral fang texture then serves both Hollow Maw's `#5A1C6E` ramp and the Gullet's `#24102E` ramp.

No `MODEL` family is added to `Silhouette`. Every asset here hangs off `Silhouette.custom("<name>", size)` and a bespoke painter, which is the cheap hook and is already how three of these skills draw.

---

### Iris bezel (the ring the fangs hinge on)
`src/main/resources/assets/magical/models/entity/void/hollow_maw_bezel.geo.json`
**Priority** P0 | **Kind** construct | **Skill** Hollow Maw (`hollow_maw`, tier 0)

A ring of obsidian that eight fangs socket into, plus one throat plate closing it off behind. The ring is a bezel and not a hoop: a flat outer face, a chamfer, and an inner lip with eight shallow sockets cut into it, so from any angle there is a solid band of material with an obvious front and back and the fangs have somewhere to sit. The throat plate is a flat octagon standing a little behind the ring plane, present only so the silhouette is never see-through in the rest pose; it is the only piece allowed to be pure black. This file holds no fangs - the eight teeth are instances of `void_fang.geo.json` (specified under Gullet of the Deep) placed and rotated by the painter, scaled to 0.36 of its authored length. Keep the whole thing small enough to be held in one hand; it hangs about a block forward of the caster's fist.

What it replaces: `Silhouette.body(SPIKE_CLUSTER, Body.OBSIDIAN, 7, 0.45F)` - seven Fibonacci directions, fourteen quads, a sea urchin. Teeth on a mouth line a rim and point inward; that cluster radiates every spike outward from one centre, so the fangs point away from the thing they bite and one of the seven goes straight back through the caster's hand. It also animates nothing: the behaviour syncs a bite fraction as `entity.setValue(min(1, t/10))` and the cluster reads only `ctx.seed` for a yaw, so a mouth meant to close over ten ticks is a static starburst that simply disappears.

| | |
|---|---|
| Silhouette | The outline alone must say *aperture*: an unbroken circular band with eight notches breaking its inner edge, readable as a black cutout against a bright sky. The chamfer is what keeps the band from thinning to a line at a glancing angle - it catches a different tone from the face, so the band survives as two pixels rather than one. Read head-on and slightly below, in first person, with the caster's own arm entering frame from the lower right: the lower-right quadrant of the band and its two sockets are the closest-read pixels in the asset. |
| Size | Ring outer diameter 1.75 blocks (28px), inner diameter 1.15 blocks (18px), band depth 0.25 blocks (4px), chamfer 0.06 blocks (1px) on the front edge. Eight sockets on the inner lip, each 0.3 blocks wide (5px) and 0.06 deep (1px). Throat plate a regular octagon 1.2 blocks across (19px), 0.06 thick (1px), its face 0.2 blocks (3px) behind the ring plane. Author with the ring lying in the XY plane, front face toward -Z (matching `maw.geo.json`, whose jaws hinge at +Z and open toward -Z), origin at the ring centre, geometry straddling y=0 rather than standing on it - this is the one asset here that hangs in the air instead of rooting to the ground. |
| Bones | `root` > `ring`, `throat` |
| Animation | `root` holds the entity's direction and, in the last 6 ticks of life, scales to zero about the ring's own axis so the maw closes and shrinks rather than fading out. `ring` is otherwise static except for a roll kick: each projectile eaten (`entity.extra()`, 0..4) rolls it 15 degrees about the aim axis and lets it settle over 4 ticks - that count must be added to the synced state first, see wiring. `throat` scales 0.7 to 1.0 over the 4 ticks after the bite at tick 10. The eight fang instances are what actually close: each pivots on its socket from -55 degrees (authored open) to +10 degrees (shut past its neighbours), eased by `ctx.extra`, with an overshoot to +18 at tick 10 settling back to +10 over 4 ticks. The two fangs nearest an eaten projectile's entry bearing snap a further 8 degrees inward for 3 ticks. |
| Texture | 32x32, Box UV, `texture_width`/`texture_height` 32. Obsidian: near-black volcanic glass with broad flat conchoidal facets and a hard tonal step between them - no noise, no grain, no dither, because dither at this size is mush at 20 blocks. `hollow_maw_bezel_glow.png` fully transparent except for the inner lip's 1px band in `#A85ED0`, drawn continuous so the closed mouth reads as a single ring of light with the teeth crossing it. If the palette tint from shared plumbing item 3 lands, author the body map value-only and let the palette supply the hue. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#5A1C6E` | BASE | The chamfer and the socket walls - the mid tone separating outer face from inner lip |
| `#3E0052` | DIM | The ring's outer face and the bulk of the band, most of the silhouette |
| `#7E38B2` | BRIGHT | A hairline along the inner lip where the fangs sit, on the body texture |
| `#A85ED0` | HOT | Glow only: that same inner-lip line, a 1px band all the way round |
| `#000000` | INK | The throat plate, front and back |

**Wiring** - replace `Silhouette.body(Form.SPIKE_CLUSTER, FxKinds.Body.OBSIDIAN, 7, 0.45F)` in `HollowMawSkill.profile()` with `Silhouette.custom("hollow_maw", 0.9F)` and a new painter in `VoidPainters` that draws this bezel plus eight `void_fang` instances. Keep the `Silhouette.rift(PANE, IRIS_MOUTH, VOID_BLACK)` line unchanged - the black interior behind the teeth is genuinely absence and should stay a shader; it becomes the interior seen through the closing teeth. `HollowMawSkill` syncs the eaten count only through `entity.setExtra`, which `ProfileRendererShell.State` does not carry - fold it into the synced `CompoundTag` if the ring kick is wanted. Shares the three pieces of shared plumbing.

---

### Void shard (obsidian splinter, shared with Black Orrery)
`src/main/resources/assets/magical/models/entity/void/void_shard.geo.json`
**Priority** P0 | **Kind** prop | **Skill** Gravemoons (`gravemoons`, tier 1), and Black Orrery (`black_orrery`, tier 3) at 1.4x

A splinter of volcanic glass, longer than it is wide, with a blunt heavy end and a chisel point. Build it asymmetric on purpose - no two long faces the same width, the point offset from the axis, one flank sheared flatter than the others - so that as it tumbles its outline is never the same twice; that irregularity is the entire reason to model it rather than draw it. Three chips are modelled as separate cubes sitting flush in the shard's flank, seams closed at rest, so a shatter has something to throw and a spent shard has something to open. Surface wants broad flat conchoidal breaks meeting at hard edges, the way glass actually fractures; round nothing. Do not author a second shard for the Orrery - this file is its node.

What it replaces: `VoidPainters.gravemoons` emits `FxMesh.tube()` twice at 0.16 x 0.16 x 0.55, the second copy yawed 90 degrees - a plus sign, four quads. Two crossed boxes have no facets, no fracture planes and no point, and because both are square in section the outline is identical from every direction, so the `Axis.YP(age*7 + i*120)` / `Axis.XP(age*4)` tumble is invisible: it spins and never appears to turn. Nothing shows wear either, so the skill's whole resource - three strikes per shard - is invisible to the person spending it. This shard is on screen continuously for at least 60 ticks orbiting at head height, which is the longest and best-lit look any Void T0-T1 asset gets.

| | |
|---|---|
| Silhouette | Splinter, not stick: wide at one end, tapering off-centre to a point, with at least one concave notch in the profile so it can never be mistaken for a cylinder. Read from the side at 2.2 blocks, at chest height, orbiting, so the profile in the long-axis plane is what matters - but it must be thick enough through that the half-revolution where it faces the camera end-on still shows a lump rather than a dot. |
| Size | 0.62 blocks long (10px), 0.34 across the wide flank (5-6px), 0.26 through (4px). Three chips 0.1 blocks (1-2px) each. Author with the long axis along Y, the point at -Y, the widest flank toward -Z, origin at the shard's centre of mass rather than at its top - the tumble must not look like it is swinging from a string. Second asset here that straddles y=0 instead of standing on it. |
| Bones | `root` > `core`, `chip0`, `chip1`, `chip2` |
| Animation | `root` takes the orbit position from the existing `GravemoonsSkill.shardOffset` and the tumble the painter already applies, `Axis.YP(age*7 + i*120)` and `Axis.XP(age*4)` - keep both, they were correct and simply had nothing worth turning. `core` is the shard body. As strikes accumulate, `chip0..chip2` ease outward along their own outward normals by up to 0.04 blocks and tip 10 degrees, opening visible seams, one chip per strike taken, so a shard on its last life is visibly coming apart. On shatter the three chips are thrown along those normals at 0.12 blocks per tick with a tumble of their own while `core` scales to zero over 6 ticks. In the Black Orrery the same model spins about its own long axis at the 5 degrees a tick the painter already applies, and kicks 20 degrees against that spin for 4 ticks on each bite. |
| Texture | 32x32, Box UV, `texture_width`/`texture_height` 32. Obsidian: flat black-violet planes, a hard tonal step between adjacent facets, one clean specular streak per face and nothing else - no speckle. `void_shard_glow.png` transparent except for the hairline crack in `#8961B7`, authored as three separable segments along the shard's length so the poser can reveal them one at a time; unlit segments are simply transparent in the glow file until they are drawn. If the palette tint lands, author the body map value-only so the Orrery's `#5B3A8C` ramp can reuse the same file. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#3B1F55` | BASE | The highlight strip along each long edge where two facets meet, 1px |
| `#1F0039` | DIM | The shard body, the large flat fracture faces, most of the silhouette |
| `#000000` | INK | The deepest recessed facets and the chip seams, so a seam reads as a gap and not as a line |
| `#5F3B99` | BRIGHT | The chisel point's last 2px, on the body texture |
| `#8961B7` | HOT | Glow only: a hairline crack running the shard's length, in three separable segments |

**Wiring** - `VoidPainters.gravemoons` keeps its whole structure: the `shardOffset` loop, the alive mask, the 0.64 reversed radius, the `Filament.ROPE` orbit ring on `filamentDark` (the orbit path stays a shader - a drawn orbit is a line of force and geometry would only fatten it). The two `FxMesh.tube()` emits inside the loop are replaced by a `ModelPart` render of `void/void_shard`. `Silhouette.custom("gravemoons", 2.2F)` is unchanged, since the painter is still bespoke. One sync change is required for wear to show: `GravemoonsSkill.syncShards` writes only `Alive` and `Rev`, so the three `strikes_i` ints must join the synced `CompoundTag`. Shares the three pieces of shared plumbing.

---

### Void fang (one tusk, shared by Gullet and Hollow Maw)
`src/main/resources/assets/magical/models/entity/void/void_fang.geo.json`
**Priority** P0 | **Kind** creature | **Skill** Gullet of the Deep (`gullet_of_the_deep`, tier 3), and Hollow Maw (`hollow_maw`, tier 0) at 0.36x

A single curved tusk: a thick root swelling out of the ground, a shaft that curves inward over its length, and a broad chisel tip. Mass is the brief - this is read from across a clearing and mass is what survives the distance - so keep it heavy rather than needle-like. Cut two or three deep flutes down the front face so the curve is legible from the side as a sequence of highlights rather than as one flat taper. A low irregular collar of broken ground surrounds the root as a separate bone, hiding the seam where the fang meets whatever block it stands on; without it a fang rooted on grass and a fang rooted on stone both look wrong. This one file serves both skills: the Gullet instances it sixteen times at full size with the collar shown, Hollow Maw instances it eight times at 0.36 scale with the collar scaled to zero and its bezel's socket doing the same hiding job. Sculpt it standing straight up, uncurved at the root and leaning only slightly at the tip, so the poser owns the lean.

This is the group's worst offender, because the hole is real and the mouth is not. `ConjuredTerrainService` genuinely deletes six layers of blocks in an octagon, so the player is looking at a true 6-block shaft with clean cubic block faces - and hovering in its mouth is `Silhouette.body(SPIKE_CLUSTER, Body.OBSIDIAN, 16, 1.4F)`: a 2.8-block ball of sixteen flat spines radiating in every direction, including straight up and straight down into the pit they are supposed to line. Half of them are inside the ground. None is at the rim, where teeth belong. Against honest chunk geometry the flat triangles have no thickness and no shading, which is why they look worse here than anywhere else they are used. And the skill's whole rhythm - open, hold, chew on the 10-tick damage beat, close bottom-up, snap - is carried entirely by block restoration, because the cluster reads nothing from the behaviour and moves at none of those moments.

| | |
|---|---|
| Silhouette | A tusk: thick at the base, curving, tapering to a point, with a broken collar at the foot. Sixteen of these on the Gullet's rim must read as a ring of teeth from directly above and as a picket of them from ground level, so the curve has to be pronounced enough to survive at 20 blocks - if it reads as a straight spike the whole ring reads as a fence. Most often seen from ground level at 12 to 24 blocks looking slightly down into the pit, the near-rim fangs silhouetted against the black shaft behind them, outline the only shape information available. At Hollow Maw's 0.36 scale the same outline is read at arm's length in first person, which is the check that the flutes are not too fine. |
| Size | 1.4 blocks tall (22px), matching the size `GulletOfTheDeepSkill.profile()` already writes for the body silhouette; 0.45 across the base (7px), 0.28 through (4-5px), tapering to a 2px chisel. Collar 0.6 blocks across (10px), 0.2 tall (3px) - 0.6 and not more, because sixteen fangs on a radius-3.48 rim are 1.37 blocks apart and the collars should nearly touch, not overlap. Author rooted at the origin pointing straight up +Y, the front face (the one curving inward, toward the pit centre) toward -Z matching `maw.geo.json`, collar centred on the origin at y=0. |
| Bones | `root` > `fang` > `barb`; `collar` |
| Animation | Sixteen instances around the octagon at the entity's radius, each yawed to face the pit centre, all phases driven off `entity.tickCount`. During the 20-tick telegraph `root` translates from -1.4 to 0 on Y - the fang shoulders up out of the ground - staggered by index so the ring erupts as a wave, and `fang` tips 35 degrees inward once it clears. Through the chew, `fang` flexes 6 degrees in and out on the 10-tick damage beat the behaviour already runs, in antiphase between odd and even indices so the ring looks like it is working rather than breathing. `barb` is the tip's last third and lags the shaft by one tick, which is what makes the chew look wet. As the pit closes bottom-up over `CLOSE`=12, `root` retracts in the same staggered order. At the final bite all sixteen snap inward to 55 degrees in 2 ticks and hold 4 while the victims are thrown. `collar` never rotates; it only scales up as the fang emerges. For Hollow Maw the same bones serve a different clock: `root` is fixed to its socket on the bezel, `collar` scales to zero, and `fang` rotates from the authored rest to -55 degrees (open) and back to +10 (shut), driven by `ctx.extra`, the bite fraction the skill already writes as `min(1, tickCount/10)`. |
| Texture | 64x64, Box UV, `texture_width`/`texture_height` 64 - larger than the other small assets because this one is read at distance and the flutes must survive it. Wet obsidian: black-violet planes with a broad soft specular down each ridge. `void_fang_glow.png` transparent except for the tip's inner edge and the one front flute line in `#725290`, which gives the ring a legible inward-pointing direction from above at night. Author the body map VALUE-ONLY (neutral dark violet-grey, no saturation commitment) so the palette tint lets one file carry both this skill's `#24102E` ramp and Hollow Maw's lighter `#5A1C6E` ramp; without that tint, author on the `#24102E` ramp below and accept that Hollow Maw's teeth are a shade darker than its bezel. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#24102E` | BASE | The ridges between the flutes on the front face, and the collar's broken ground |
| `#080012` | DIM | The fang's shaft, the bulk of the silhouette |
| `#000000` | INK | The flutes' recesses and the gum line where the shaft meets the collar |
| `#482C72` | BRIGHT | The wear polish on the inward-facing surface of the tip, on the body texture |
| `#725290` | HOT | Glow only: the inner edge of the chisel tip and a thin line up the front-most flute |

**Wiring** - replace `Silhouette.body(Form.SPIKE_CLUSTER, FxKinds.Body.OBSIDIAN, 16, 1.4F).withOffset(0.1F)` in `GulletOfTheDeepSkill.profile()` with `Silhouette.custom("gullet_rim", 1.4F)` and a painter in `VoidPainters` that instances this model sixteen times on the octagon's rim. Keep both other silhouettes unchanged: `Mark.MAW` stays as the ground stain under the ring, and the `CYLINDER` / `Field.VOID_INK` field stays as the throat. The ring radius is the entity radius (`CUSTOM` does not auto-scale, so read it explicitly off `ctx`); the fang length stays the authored 1.4 as it does today. The phase timings above map one-to-one onto the `TELEGRAPH`=20 / chew / `CLOSE`=12 constants already in the class, so no new sync is required. Shares the three pieces of shared plumbing.

---

### Orrery armature (hub, gimbal rings and arm)
`src/main/resources/assets/magical/models/entity/fusion/black_orrery_armature.geo.json`
**Priority** P0 | **Kind** construct | **Skill** Black Orrery (`black_orrery`, tier 3, fusion of `gravemoons` + `rigid_frame`)

The machine at the centre: a dense hub sphere held inside three concentric rings on gimbals, with one straight arm reaching out toward the node's bearing. The rings are flat bands - wide in the plane of the ring, thin through it - so each reads as a ring from the side and nearly disappears edge-on, which is what makes counter-rotation legible. Graduate the outer ring with etched ticks along its outer face, longer every fifth, the way an armillary sphere is graduated; that etching is the single detail turning three hoops into an instrument. Each ring meets its neighbour at a small collar with a visible pin so the gimbal is a believable joint rather than an intersection, and the arm is square in section with a slight taper and reads as a separate part, because it alone does not turn. Build it as tarnished brass gone black, not as stone - this asset's job is to be the one manufactured object in a school of broken rock, and its sole companion out on the orbit is a raw obsidian shard.

An orrery is a named machine, and none of it is present today: one flat dashed circle, no hub, no gimbals, no arm, and a node made of the same two crossed boxes Gravemoons uses. The centre of the machine is literally empty, so the effect reads as a tractor beam with tethers rather than as machinery - and because the dashed ring is drawn on `filamentBeam` it is also the brightest thing in a Void skill, so the one element that does exist is louder than the school allows while the machine it belongs to is absent. It sits at the caster's chest for at least 50 ticks with the camera free to orbit it: the best possible condition for geometry and the worst for billboards.

| | |
|---|---|
| Silhouette | Three nested circles at three different tilts around a solid ball, with one straight line breaking out of the group to one side. That reading has to hold when a ring is edge-on, and it does, because the three are at different tilts and never all edge-on at once - which is why the authored tilts matter more than the band profile does. Seen from 3 to 6 blocks at chest height in third person as the caster turns with captives swinging around them, so it is read from every bearing over the skill's life and must have no bad angle and no flat back. |
| Size | Outer ring 1.2 blocks diameter (19px), mid 0.95 (15px), inner 0.7 (11px); band 0.12 wide (2px) and 0.06 through (1px). Hub sphere 0.4 blocks (6px). Arm 0.9 long (14px), 0.1 square (1-2px). Collars 0.1 blocks (1-2px). Author with the outer ring flat in the XZ plane, the mid ring tilted 23 degrees about X, the inner tilted 55 degrees about Z, the arm along +X, the hub at the origin, the whole thing straddling y=0 - the painter hangs it at the caster's chest, which the entity position already is (feet + 1.2). |
| Bones | `root` > `hub`, `ring_outer`, `ring_mid`, `ring_inner`, `arm` |
| Animation | `ring_outer` turns about its own axis at the captives' orbit rate - `BlackOrrerySkill` already fixes that at `2*PI/REVOLUTION` (60) per tick, negated when the synced `Rev` flag is set - so the machine and the carousel are locked to the same clock, which is the entire point of the model. `ring_mid` counter-turns at 0.6x about its tilt and `ring_inner` at 1.7x, both about their own axes, so the three never align. `arm` holds world bearing 0, where the node lives, so it always points at the bite. `hub` pulses 1.0 to 1.08 over 4 ticks each time a captive crosses the node. Through the 10-tick `TELEGRAPH` the whole armature unfolds: all three rings start flat and coplanar and roll up to their authored tilts while `root` scales 0.6 to 1.0. |
| Texture | 64x64, Box UV, `texture_width`/`texture_height` 64. Blackened brass: a fine lathe grain running around each band rather than along it, a soft broad highlight instead of the hard specular the obsidian assets get, and slight tonal variation between the three rings so they do not read as one extruded shape. `black_orrery_armature_glow.png` transparent except for the graduation marks and the hub seam in `#A97CEE` - the arm's ACCENT inlay stays on the body texture, unlit, so only the instrument's readings glow and not its structure. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#5B3A8C` | BASE | The graduation marks etched along the outer ring's outer face |
| `#3F1270` | DIM | The three ring bands, the bulk of the machine |
| `#000000` | INK | The hub sphere, the collars and the pins |
| `#7F56D0` | BRIGHT | The pins' heads and the arm's root collar, on the body texture |
| `#A97CEE` | HOT | Glow only: the graduations' fill and one seam around the hub's equator |
| `#A57DFF` | ACCENT | The arm's inlay, keeping the arm visually separate from the rings it passes through |

**Wiring** - `FusionPainters.blackOrrery` keeps its `DASH_TRAIN` orbit ring, its per-captive `INK_TENDRIL` tethers and its ground `VORTEX_SPIRAL`; the armature is drawn at the hub, where nothing is drawn today, so nothing is removed for this file. Separately, replace the two `FxMesh.tube()` emits at 0.2 x 0.2 x 0.7 at `translate(radius*form, 0, 0)` with a `ModelPart` render of `void/void_shard` at 1.4x - no new file, and it makes the fusion's parentage visible. The orbit rate and the `Rev` flag are both already available (`REVOLUTION` is a constant in `BlackOrrerySkill`, `Rev` is in the synced tag); the bite is not - `PastNode` lives per-captive inside `serverData`'s `Captives` `ListTag` and never reaches the client, so add a one-tick bite pulse to the synced tag alongside the `V` id array and `Rev` if the shard is to kick and the hub to pulse. Consider dropping the dashed ring from `filamentBeam` to `filamentDark` once the armature exists: with a real machine present, the beam-bright circle will fight it. Shares the three pieces of shared plumbing.

---

### Ink moth (one of the flock)
`src/main/resources/assets/magical/models/entity/void/hushwing_moth.geo.json`
**Priority** P1 | **Kind** creature | **Skill** Hushwing (`hushwing`, tier 0)

One small moth: a fat furry thorax, a stub abdomen, and a pair of broad triangular wings that are the entire asset. Make the wings wider relative to the body than a real moth's, because at flock distance the wing is the only part that will ever be more than one pixel. Give each wing a nearly straight leading edge and a scalloped trailing edge - the contrast between the two is the only shape information that survives, and it is what stops forty of them overlapping into a cloud of paper darts. The body is deliberately crude, one tapered cube for the thorax and a smaller one for the abdomen, since it is never read at more than a few pixels; all the authoring effort goes into the wing outline and its two-tone map. Sculpt it wings-flat, as a moth at rest on a wall, because flat is the midpoint of the flap and keeps the poser's rotation symmetric.

Today the flock is `Silhouette.swarm(CLOUD, Smoke.ASH_FLAKE, 44, 1.6F)` in `ColorRole.INK`: forty-four camera-facing squares on a hashed ball, each rolled in the camera plane. Forty-four flakes at one tint are a cloud of soot, and soot is exactly what the design says this is not. No puff has any world orientation, so the swarm has no grain: it cannot bank, it cannot flutter, and it does not turn when the flock turns. When it reaches a head and clings there it reads as the mob catching fire. At 20 blocks it is indistinguishable from the `ASH_FLAKE` smoke half the school's impacts already throw, so the one T0 skill whose identity is a creature has no creature in it. Demoted to P1 on an honest reading of the complaint: this is a shader failing to be a creature, which is real, but it is not a shader pretending to be a solid object the way the two spike clusters are, and its payoff at play distance is the least certain of the seven.

| | |
|---|---|
| Silhouette | A V of two wings with a dark lump between them, at four or five pixels tall, and nothing else. Seen almost always as part of a mass hanging around a mob's head at eye height with the player 5 to 12 blocks away and looking head-on, so what must be judged is the silhouette of twenty of these overlapping, not of one - build a test scene with twenty scattered in a 1.6-block ball before calling the wing done. |
| Size | AUTHOR AT 4x AND SCALE DOWN IN CODE: build a 20px wingspan in Blockbench and have the painter apply a uniform 0.24 scale, which makes 1-2px cubes tractable and gives the moth four times the texel density it would otherwise get. True in-world size is wingspan 0.3 blocks (5px), each wing 0.14 x 0.09 and 1px thick, thorax 0.1 x 0.07 x 0.07, abdomen 0.09 long. Author with the wings flat in the XZ plane at y=0, head toward -Z, origin at the thorax centre. |
| Bones | `root` > `thorax` > `wing_left`, `wing_right`, `abdomen` |
| Animation | Place instances on the same hashed scatter `SwarmPainter`'s default branch already uses, seeded off `ctx.seed` so every client agrees. `wing_left` and `wing_right` pivot at the thorax and rotate about the local Z (spine) axis from +70 degrees up to -20 degrees down at roughly 3 Hz, each instance phase-offset by its index hash so the flock never beats in unison - `EldritchConstructRenderer.wards` already does exactly this by passing a per-instance `seedOffset` into the pose; copy it. `root` yaws and pitches to the instance's own drift direction, the difference between its scatter position this frame and last. While the flock clings (the entity within 1.2 blocks of the target's eye, which the behaviour already tests) the flap amplitude drops to 15 degrees and the frequency doubles into a shiver, and the instances orbit the head rather than drifting. `abdomen` lags the thorax by two ticks on yaw so the body whips. |
| Texture | 32x32, Box UV, `texture_width`/`texture_height` 32, every instance sharing it. Must read as moth scale: soft, powdery, matte, no specular anywhere - this is the one asset in the group that must not look like stone or metal. `hushwing_moth_glow.png` transparent except for the two eye-spots, one per wing, 1px each, in `#C9ACFF`; that pair is what makes a flock at night read as a scatter of tiny paired lights rather than as a fog bank. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#7B6AA8` | BASE | The dusty scale band across the middle of each wing, the one lighter stripe that makes a wing read as a wing |
| `#5F428C` | DIM | The wing membrane, the bulk of both wings |
| `#00001C` | INK | The thorax, the abdomen, and a dark band along each wing's outer third |
| `#9F86EC` | BRIGHT | The fine hairs at the thorax's leading edge, a single pixel row |
| `#C9ACFF` | HOT | Glow only: one small eye-spot per wing |

**Wiring** - replace `Silhouette.swarm(CLOUD, ASH_FLAKE, 44, 1.6F)` in `HushwingSkill.profile()` with `Silhouette.custom("hushwing", 1.6F)` plus a retained `Silhouette.swarm(CLOUD, ASH_FLAKE, 28, 1.6F)` for the shed dust - the flakes become the dust the moths shed, which is what sells the hush. The new painter draws 18 moth instances at full lod on the same hash scatter (`SwarmPainter.hash` is package-visible and should be lifted to a shared helper so moths and dust occupy the same volume). Eighteen, not forty-four: each instance is a five-bone `ModelPart.render` and forty-four of those is a different order of cost from forty-four quads. Below `ctx.lod` 0.5 drop to 8 and let the ash carry the rest. `budget(1)` must be re-measured against `FxBudget` once model instances are emitting, since `FxBudget.countQuads` no longer describes the work. Note that the swarm's `sizeA` is overwritten by the entity radius via `ProfileRendererShell.scalesWithRadius` but `CUSTOM` is not, so the new painter must read the radius off `ctx` rather than off `s.sizeA()`. Shares the three pieces of shared plumbing.

---

### Mirror stile (the pane's frame)
`src/main/resources/assets/magical/models/entity/void/antithesis_frame.geo.json`
**Priority** P1 | **Kind** construct | **Skill** Antithesis (`antithesis`, tier 2)

A thin rectangular frame bounding the pane, with two small feet where it meets the ground. The member is a machined rectangular section - flat outer face, a chamfer, a narrow inner lip the glass appears to seat into - and it must read as a manufactured edge, hard and straight, in deliberate contrast to every other Void asset here, which is broken rock. The two vertical stiles are slightly deeper than the top and bottom rails so the frame has a grain and does not read as four identical sticks. Asymmetry is the one job the feet do: they splay only on the caster's side, the side you may walk through, giving the object a legible front and back at a glance. Keep it spare - the pane is the star and the frame is punctuation.

The sheen is right and the edges are wrong. A 5 by 4 block sheet of `Field.MIRROR_SHEEN` with nothing bounding it has no boundary the eye can find: its alpha falls off toward the rim, correct for a reflective surface and fatal for a placed object, so the player cannot tell where the pane ends and therefore cannot tell what will be mirrored and what will walk past. The skill is a positional tool with a front and a back - the caster passes through and enemies do not - and a rectangle whose corners fade out communicates neither. Standing behind it the pane is close to invisible; at a glancing angle it is a smear on the air. The glass must stay a shader; a modelled mirror surface would be strictly worse. What is missing is the one solid part: a frame saying an object was placed here, where its edges are, which way it faces, and that it stands on the ground rather than floating.

| | |
|---|---|
| Silhouette | A hard unbroken rectangle standing on two feet, and nothing else. At any angle the four members must stay at least one pixel wide, which is what the chamfer buys: seen edge-on it catches a different tone from the face and the frame stays a line instead of disappearing. Most often read from 6 to 10 blocks on open ground at a three-quarter angle, as the caster circles to put it between themselves and a shooter, so the four corner joints are the most-looked-at pixels in the asset. |
| Size | Outer 5.2 x 4.2 blocks (83 x 67 px), matching the entity's half-width 2.5 and half-height 2.0 with a small overhang. Member 0.18 wide (3px) and 0.12 deep (2px); the two vertical stiles 0.16 deep (2-3px) against 0.1 for the rails. Feet 0.5 long (8px), 0.14 wide. Author in the XY plane, front face toward -Z (the painter turns it to the entity's direction, i.e. facing the caster), the bottom rail's underside at y=0 so the feet sit on the grid floor, origin at the centre of the bottom rail; the painter then lifts it by the half-height, matching the entity centre. One uniform scale of `max(0.5, size)` is exactly correct here - `AntithesisSkill` writes `radius = 2.5F * max(0.5, size)` and `value = 2.0F * max(0.5, size)`, the same factor on both, so no non-uniform scale path is needed. |
| Bones | `root` > `frame` > `rail_top`, `rail_bottom`, `stile_left`, `stile_right`, `foot_left`, `foot_right` |
| Animation | Static at rest, as `SpinSignature.STATIC` already promises - this is a placed object and a swimming frame would be worse than none. Three one-shots only. On placement the feet swing down from flush to splayed over 6 ticks while `frame` scales from 0.9 to 1.0. When something is reflected or bounced, the nearest of the four members bows 0.08 blocks toward the pane's centre and rings out over 8 ticks, so the frame reports where the hit landed; the projectile branch already fires `SpellFx.barrierHit` with a contact point, and the living-enemy branch will need the same call added or a one-tick hit bearing folded into the synced tag. Over the last 20 ticks of life the four members retract toward the centres of their own spans and the feet lift, so the pane is taken away rather than faded away. |
| Texture | 64x64, Box UV, `texture_width`/`texture_height` 64. Machined metal: flat tone, one crisp highlight along each chamfer, no grain and no pitting - it must not read as stone or as glass or it will merge with the sheen it is supposed to bound. `antithesis_frame_glow.png` transparent except for the inlay line in `#EABDFF`, drawn continuous all the way round, so at night the frame is a closed rectangle of light - the clearest possible statement of where the reflecting surface ends. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#9C7BE6` | BASE | The inner lip the glass seats into, running the full perimeter |
| `#06005A` | INK | The member's outer face and both feet, an almost-black violet metal |
| `#8053CA` | DIM | The chamfer on the caster's side only, which is what makes the safe face distinguishable from the mirroring face |
| `#C097FF` | BRIGHT | The contact patch under each foot |
| `#EABDFF` | HOT | Glow only: a 1px inlay line down the centre of each member's outer face |

**Wiring** - add `Silhouette.custom("antithesis_frame", 2.5F)` to `AntithesisSkill.profile()` alongside the existing `Silhouette.field(WALL, MIRROR_SHEEN, ...)` and `Silhouette.mark(HEX_CELLS, ...)`; neither of those changes. The new painter needs the entity's own facing, which `ProfileRendererShell` puts into `ctx.direction`, and one uniform scale of `radius/2.5`. Shares the three pieces of shared plumbing.

---

### Firmament rim (one arc of the lid's edge)
`src/main/resources/assets/magical/models/entity/void/firmament_rim.geo.json`
**Priority** P2 | **Kind** architecture | **Skill** Fallen Firmament (`fallen_firmament`, tier 4)

One straight bar that is a twelfth of the disc's edge, instanced twelve times into a dodecagonal rim. In section it is a wedge: thick at the outer face, thinning inward, so the lid looks heaviest where you see its edge and vanishes into the flat underside where the shader takes over. The outer face is not flat - break it with two or three shallow steps along its length, like strata, so a 24-block circle does not read as a machined hoop. Three drips hang from the underside near the outer edge, each a tapered tongue of the same stone, and they are what connect the modelled rim to the shader tendrils already falling behind them. Everything about this piece is bulk and edge; there is no detail worth putting in below about 4 pixels, since it is never seen closer than 12 blocks.

A ceiling with no edge. `Mark.INK_STAIN` is a decal - flat, two-dimensional - so a 24-block-wide lid the player is meant to crouch under has zero thickness: from ground level as it comes down it is a line, and from outside the radius it simply is not there. The `INK_TENDRIL` columns are the only thing giving the descent any volume, and they hang from a rim that does not exist. The skill's one physical promise, that a body taller than the 1.5-block gap is pinned against something, has nothing to be pinned against, so the crush reads as an invisible force rather than as a slab. The underside stays a shader and should: a black plane overhead is the one place a non-additive stain genuinely is the right tool, and the tendrils are force, not matter. P2 because the skill still reads at a glance today - it only fails in profile, where every other asset here fails head-on.

| | |
|---|---|
| Silhouette | Seen from ground level from outside the radius, the ring of twelve bars is the entire skill: a hard horizontal line with visible thickness and three drips breaking its underside. That line must survive, so the outer face has to stay several pixels tall at 30 blocks, and the steps along it are what stop the whole circle reading as a single extruded shape. From directly underneath, the twelve bars frame the black, and the corner between outer face and underside is the only thing distinguishing a lid from a hole in the sky. |
| Size | 6.21 blocks long (99px - the chord of a 30-degree arc at the 12-block radius, `2 * 12 * sin(15 degrees)`), 0.9 blocks tall at the outer face (14px) tapering to 0.35 (6px) at the inner edge, 0.5 deep (8px). Drips 0.6 to 1.1 long (10-18px), 0.2 across. Author with the bar along X, its underside at y=0, its outer face toward -Z, origin at the bar's centre, drips hanging into -Y. Because it is authored at exactly the 12-block radius the skill spawns with, the painter needs no scale at all - only the twelve 30-degree yaws and the form factor. |
| Bones | `root` > `rim`, `drip0`, `drip1`, `drip2` |
| Animation | Twelve instances on a ring, each yawed 30 degrees from the last, the ring's radius multiplied by the same form factor `VoidPainters.firmament` already computes so the rim grows in and dissolves out with the stain instead of popping. `root` falls with the entity, which the descent already handles. `drip0..drip2` scale on Y with the live height, `ctx.extra` divided by the 18-block `START_HEIGHT`, so the drips are long while the lid is high and pull up short as it settles into the 1.5-block gap - and they sway on exactly the `Mth.sin(age*0.06 + i*1.7)` the painter's tendrils already use, so modelled drips and shader tendrils move as one system. When a body is pinned against the underside, the nearest segment's rim dips 0.1 blocks and returns over 10 ticks. Through the 20-tick dissolve each segment scales to zero on Y starting from the outer face, so the lid thins away rather than blinking out. |
| Texture | 128x32, Box UV, `texture_width` 128 and `texture_height` 32 - a long thin atlas suiting a long thin bar. Dense matte ink-stone: no specular at all, because a highlight would make the lid read as glass and this thing must read as weight. `firmament_rim_glow.png` transparent except for the bevel line in `#7C52A4`, and that line must be authored BROKEN - dashes of 6 to 10px with gaps - so at night the rim reads as a heavy edge catching a little light rather than as a neon hoop. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#2E1042` | BASE | The bevel between the outer face and the underside, the single line that gives the lid its thickness |
| `#120026` | DIM | The outer face, the one read from beyond the disc |
| `#000000` | INK | The underside face, the surface you look up into, matched to the `INK_STAIN` the painter already lays there |
| `#522C86` | BRIGHT | The steps' upper lips on the outer face, on the body texture |
| `#7C52A4` | HOT | Glow only: a broken, intermittent line along the bevel |

**Wiring** - add the twelve rim instances inside `VoidPainters.firmament` itself rather than as a second silhouette: the painter already owns the form factor, the radius and the live height, and splitting them would let the rim and the stain drift apart. Nothing is removed - the `INK_STAIN` underside, the ground `VORTEX_SPIRAL` shadow and the lod-scaled tendrils all stay exactly as they are. Note `throughTerrain(true)`: the profile is drawn through walls, which is correct for a sky object but means the rim needs the same render-type treatment the rest of the painter gets rather than a plain depth-writing `ModelPart` render - this is the one asset here that cannot simply call `RenderType.entityTranslucent`, and it is part of why it is P2. Shares the three pieces of shared plumbing.

---

## Left as shader, deliberately

**Leech Cut** (`leech_cut`, tier 2) - a cut is not an object; it is the absence of tissue along a line, present for eight ticks. The two-strand `Filament.VEIN` helix already reads as something drawn out of a body rather than fired at one, and because `FILAMENT/HELIX` is in `ProfileRendererShell.lengthFromRadius` its length follows the synced radius, so the behaviour's per-tick `setRadius` gives the skill its whole grammar of open-and-close. There is no weapon in this skill - only a hitscan line from the eye - so a modelled blade would be a lie about the mechanic, and it would give the player an object to look at exactly when the skill wants them looking at their own health bar. The `HEARTBEAT` first-person overlay is carrying the feedback correctly.

**Contagion** (`contagion`, tier 2) - owns no matter of its own: it is a marking laid onto other people's bodies, and every one of those bodies is already a model. The veins climbing a mob and the sag between two carriers are the clearest possible picture of a network on one shared clock, and they scale to any number of carriers for free, which geometry would not. A Plaguedoctor's lancet was considered as a small WANTS_MODEL prop for the moment of the cast and rejected: the cast is an instant hitscan, the lancet is never drawn today, and a six-tick prop is a new idea rather than a fix for something that currently fails.

**Total Eclipse** (`total_eclipse`, tier 4, fusion) - an occultation is the absence of light inside a ring of light, and it is the one thing in this survey genuinely made of nothing. Every element is the correct tool: a dark plasma core cannot be modelled because a model has a lit face and the whole point is that it has none; the corona is light; the `Lens.GRAVITY_LENS` between disc and ground is a distortion of what is behind it, which geometry cannot express at all; and the ground pair of `INK_STAIN` and `SHOCK_RING` is how you show a moving boundary on arbitrary terrain. It sits beside Fallen Firmament here and the two split on one question: the Firmament is a lid you crouch under and a lid has an underside, whereas the Eclipse is a shadow you stand in and a shadow has no edge to model. One correction to an earlier pass, which claimed the sky disc is an `FxMesh.square()` rotated flat and therefore "a square, not a disc, at a shallow angle": it is not. `rendertype_plasma_orb.fsh` opens with `p = texCoord0*2-1`, `r = length(p)`, and `if (r > 1.0) discard` - every orb kind is cut to a circle in the fragment shader at every viewing angle, and no disc mesh is owed to `FxMesh`.

**Vault of Avarice** (`vault_of_avarice`, tier -4) - there is no shader here to be wrong. It has no `SkillModule`, no `profile()`, no entity and no painter: `MagicCastContentKept.register` wires it through `SkillCastRegistry.selfManaged`, and the press either opens `GreedVaultMenu` or, when sneaking, calls `GreedVaultService.depositAll`. This is a menu bound to a key - a banking action, not a spell - and the only thing that ever appears on screen is a container GUI. Modelling anything for it would mean inventing a world-space effect the skill does not have and does not want. If it is ever felt to be too silent, the fix is a HUD flourish on the vault numeral and a sound on deposit, both of which belong in `client/hud` and `MagicalSounds`, not in Blockbench. Listed so the survey is complete, not because anything is owed.
