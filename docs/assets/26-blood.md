# Blood - asset sheet

Blood is the one school in the mod that already solved the user's complaint before it was raised. Its
effects are not additive glow pretending to be matter: they are opaque, depth-writing voxel fields on
`MagicalFxRenderTypes.shardBody()`, flushed first in `flushOrder()`, drawn through a shader branch
(`rendertype_shard_body.fsh`, `kind == 12`) that was deliberately stripped of its worley, fresnel,
specular and lambert terms because they "read as a wet gem, and a wet gem is what made a field of
cubes look like a heap of different-coloured beads instead of blood". What is on screen occludes,
has a daylight silhouette and casts the right shape. The school also thinks in pigment rather than in
exposure: `#F23B47` is blood still running, `#C81E2E` is blood that has set, `#7A1020` is old blood
left on the ground. Those are material decisions, and they are why almost nothing here needs a
Blockbench file. The single exception is the one skill whose name is a noun you could pick up.

| Skill | id | Tier | Verdict |
|---|---|---|---|
| Blood Manipulation | `blood_manipulation` | -1 | SHADER_IS_RIGHT |
| Vein Walk | `vein_walk` | -1 | SHADER_IS_RIGHT |
| Open Vein | `open_vein` | -1 | SHADER_IS_RIGHT |
| Crimson Spear | `crimson_spear` | -1 | WANTS_MODEL |
| Coagulate | `coagulate` | -1 | SHADER_IS_RIGHT |
| Blood Rite | `blood_rite` | -1 | SHADER_IS_RIGHT |
| Blood Sacrifice | `blood_sacrifice` | -1 | SHADER_IS_RIGHT |

One asset. The school is otherwise complete.

## Assets

### Crimson spear head (clotted leaf point)
`src/main/resources/assets/magical/models/entity/blood/crimson_spear_head.geo.json`
**Priority** P2 | **Kind** weapon | **Skill** Crimson Spear (`crimson_spear`, tier -1)

The material is right and the silhouette is wrong. `BloodShapeGeometry.expand` emits a constant
rectangular cross-section - `WALL 0.12F` and `THICKNESS 0.06F` at `BASE_PITCH 0.06D` give rows = 2
and lanes = 2, so 0.12 x 0.12 blocks, under two pixels, held for the whole 2.5-block length, and the
wall extrudes upward from the spine only. A skill that is called a spear in its lang string and its
own javadoc emits something with no point, no taper, no head and no direction: a hairline stripe from
the side, and nose-on down the flight line - the angle the thrower spends the entire flight looking
at, because `hand()` forms the field off to the throwing side so it flies as a line beside the aim -
a two-by-two square of cubes coming at the camera. A thrown weapon whose tip is unreadable reads as a
beam. The fix is not a taper in `expand()`: two cubes wide down to one is a sub-pixel change at any
real range. The shaft is fine and should stay voxels, because the whole payoff is that it shatters
into a battery pool through its own per-cube dissolve, which no rigid mesh can do. It is the last
half-block that is missing.

Build it as a short leaf-shaped point of set, half-clotted blood, sculpted to sit on the leading end
of a liquid shaft: a flattened diamond in plan, widest about a third back from the tip, tapering to a
point forward and narrowing at the rear to a collar that is exactly the shaft's 2x2-cube
cross-section so the seam cannot be seen. It must read as blood gone thick and tacky, not as steel -
no fuller, no rivets, no straight machined edges; the two long edges carry one cube's worth of
asymmetry between left and right, the way a clot dries. Two short barbs sweep back from the widest
point, low and close to the body, modelled as part of the blade rather than as separate limbs. Mass
sits forward: heavy at the shoulder, thin at the tip. Four to six cubes total - it is drawn at
roughly half a block long, and any more detail is invisible before it is thrown and gone after. This
is deliberately not a full spear model: a rigid 2.5-block spear would kill the shatter and would say
"weapon" where the design says "your blood".

| | |
|---|---|
| Silhouette | The outline alone must answer one question: which end is the point. Nose-on down the flight line is the camera angle it spends nearly all its life at, so the front-on read matters most - the barbs must break the shaft's 2x2 outline into a small arrowhead, so at 20 blocks the silhouette is a chevron rather than a dot. Side-on at the gather, in first person at the hand, is the second angle, and there the shoulder-to-tip taper is what sells it. Never symmetrical top-to-bottom and left-to-right at once, or it reads as a machine part. |
| Size | Pixels are the authority and blocks are derived: 9px long on Z, 4px across on X at the barbs, 2px thick on Y - 0.5625 x 0.25 x 0.125 blocks at 16px per block. The rear collar is exactly 2x2px, matching the shaft's emitted cross-section. Rest pose: point along +Z, collar at the origin, flat of the blade in the XZ plane. Do not assume the renderer can use +Z raw - the shaft is projected through `BloodShapeGeometry.project` with `basis(yaw, pitch)`, and `expand()` extrudes the wall upward from the spine only, so the head must be placed at the far spine node and lifted by half of `WALL` (0.06 blocks) to sit centred on the bar rather than hanging under it. Export convention: x as written, y negated, z as written, rotation degrees keep their sign; a rotated cube becomes its own part. |
| Bones | `root` > `blade` |
| Animation | Two bones, not four, because there is no bone poser on this path - `BloodPainters` is a custom FX painter, not the `EldritchPose` machinery, and every degree of freedom is new Java someone has to write. `root` is the collar and carries the whole head: the painter sets its orientation from the same `BloodShapeGeometry.basis(yaw, pitch)` the field already uses, so head and shaft can never drift apart, and scales it for the two one-shots. Over `FORM_TICKS = 6`, while the blood gathers at the hand, `root` scales 0 -> 1 with a slight overshoot around tick 4. `blade` is the only moving child: it slides forward 2px into the collar across the same six ticks, so the point is the last thing to arrive. In flight both are static - the entity's own motion is the animation, and a spinning or wobbling head would fight a straight shaft. At impact, across `SHATTER_TICKS = 8`, `root` scales 1 -> 0 on the same curve as the field's `dissolveSpread` (3.0F), so the head leaves with the shatter rather than blinking out a frame early. The barbs are static geometry on `blade`, driven by nothing. |
| Texture | 64x32, Box UV only - `GeoModelParser` rejects a per-face uv object outright, and 32x32 is too small: a single 9x4x2 box needs about 22x11px of box-UV net, so four to six cubes will not fit. This head is **not** drawn on `shardBody`. It goes through the geo path, which `EldritchConstructRenderer` draws on `RenderType.entityTranslucent(texture)` - a lit render type applying vanilla directional diffuse from `packedLight`. Do not bake directional light into the texels the way the shaft's flat-tint BLOOD branch would require; paint a near-flat material with only soft ambient occlusion in the creases, or the head is shaded twice. Surface reads matte, thickened and tacky, with wetness implied by one bright edge rather than a broad highlight. `crimson_spear_head_glow.png` at the same 64x32 must be fully transparent everywhere except a 1px line along each cutting edge and the tip at `#E8425E` - the glow layer goes on `RenderType.eyes()`, which blends rather than adds, so opaque black there is not neutral, it is a black stripe. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#C81E2E` | Set blood - `VoxelStyle.SHELL.rgb()` / `BloodHarvestRenderer.BATTERY_RGB` | The body of the head; the school's existing colour for blood that has stopped moving |
| `#E8303C` | Running blood - `VoxelStyle.SPEAR.rgb()` | Two pixels at the rear collar only, so the head meets the shaft's colour exactly at the seam |
| `#8A0B1E` | `SchoolMaterial.BLOOD` ramp index 2 (DIM) | Underside of the blade and the inner faces of both barbs - the surfaces a key light never reaches |
| `#4A0710` | `SchoolMaterial.BLOOD` ramp index 3 (INK) | One-pixel lines in the barb roots and the crease down the spine, darkest recesses only |
| `#E8425E` | `SchoolMaterial.BLOOD` ramp index 1 (BRIGHT), also `MagicContent`'s registered `CRIMSON_SPEAR` colour | The cutting edges and the last two pixels of the tip, nowhere else on the base texture |

**Wiring** - Nothing goes away: `BloodVoxels.paint` with `VoxelStyle.SPEAR` keeps drawing the shaft
and `Silhouette.custom("crimson_spear", 4.0F)` stays as it is. Three changes. (1) The loader:
`EldritchModels` hard-codes `FOLDER = "models/entity/eldritch"` (line 31), so it will never see this
file - either generalise that `SimplePreparableReloadListener` to take its folder as a constructor
argument and register a second instance on `models/entity/blood`, or add a sibling listener beside
it; either way it must stay a reload listener so F3+T reloads an export live. (2) The draw: extend
the `"crimson_spear"` painter in `client/renderer/fx/paint/custom/BloodPainters.java` so that after
`BloodVoxels.paint` it reads the same `BloodFieldData` off `ctx.data`, takes
`BloodShapeGeometry.basis(yaw, pitch)` and the far spine node, lifts by `WALL/2`, and draws the baked
head through the same `GeoModelBaker.Baked` path `EldritchConstructRenderer` uses. (3) The material
seam, which is the real execution risk: `entityTranslucent` is lit and `shardBody`'s BLOOD branch is
not, so a head drawn at the world's `packedLight` goes dark in shade while the shaft beside it stays
flat `#E8303C`. Pass `LightTexture.FULL_BRIGHT` for the head so the two halves match, and verify at
midnight and at noon before calling it done. The entity, the render type for the shaft, the
`ProfileRendererShell` binding for `MagicalEntities.SPELL_EFFECT` and the shatter logic in
`CrimsonSpearSkill` all stay untouched.

## Left as shader, deliberately

**Blood Manipulation** (`blood_manipulation`) - Two independent reasons, either alone sufficient.
The silhouette is authored by the player at cast time in the stroke editor and clipped server-side
through `BloodShapeGeometry.clip`, so there is no fixed shape for a model to be; a `.geo.json` is a
rest pose, and this skill's rest pose is whatever the player last drew. And it is already matter:
`shardBody` is non-additive and depth-writing, flushes before every glow layer, and the BLOOD branch
is `base = tint; alpha = 1.0` with no worley, fresnel, specular or lambert, and a dissolve of
`keep = step(k, w)` so the field actually finishes leaving. Opaque, face-lit, occluding geometry that
happens to be generated rather than authored. A Blockbench export would only take away the ability to
be drawn. (Budget 3 puts the effective cap at the full 1800 cubes, not 1350.)

**Vein Walk** (`vein_walk`) - A body coming apart into blood and running somewhere is a transition,
not an object; there is no moment at which a modelled thing exists. The physical part already goes
through `BloodHarvestRenderer` onto `shardBody` with `COLOR_DEPTH_WRITE`. The additive
`LIQUID_ROPE` filament is correct where it is used - a thin connective streak between two chests for
a handful of ticks is exactly the case where additive light beats geometry, and a modelled tube of
blood hanging between two points would read as a rubber hose.

**Open Vein** (`open_vein`) - A wound is a hole, and a hole has no geometry to export. What the skill
actually produces, falling drops and a spreading pool, is already real occluding voxels with a
reversed-flight motion model (`BloodBleedMotion.fall`) written specifically so the drops leave the
body rather than appear near it, and `BloodHarvestMotion.dryOut` erodes the pool rim-first. The ten
additive droplet billboards are the spray at the cut, which is the one part that genuinely is light:
a drop three pixels wide catching sun is better served by an additive quad than by a cube.

**Coagulate** (`coagulate`) - The strongest no-asset case in the school; a model would actively
destroy the mechanic. `BloodVoxels` reads `source.integrity()`, computes `top = |target.y| / wall`
and erodes everything above the integrity line with an `INTEGRITY_EDGE 0.08F` soft band beneath it,
so the shell wears down continuously from the top as the barrier drops. A `.geo.json` is a fixed set
of cubes; expressing that would mean slicing the model into bands and hiding them stepwise, visibly
stepped on every hit and strictly worse than 600 clots dissolving individually. The material is
already exactly right - `#C81E2E` against `#F23B47` reads as clotted before anything has moved - and
the geometry is opaque and depth-writing, so it occludes and holds a daylight silhouette.

**Blood Rite** (`blood_rite`) - There is no noun in this skill. It is a held action, and its two
visual halves are already split along the right seam: the drops in flight are additive billboards
because a drop catching light is light, and the blood once it lands is opaque voxels at `#C81E2E`
because a puddle is matter. The profile's own comment says as much - "the blood is the pool entity's
to draw: the drops fall out of the caster into it." Modelling anything here means modelling a wound
or a stream, and both are worse as meshes. The HEARTBEAT overlay and DISC_GLOW core carry the pulse,
which is a rhythm rather than an object.

**Blood Sacrifice** (`blood_sacrifice`) - A pact is an agreement, and an agreement has no body. The
obvious false negative is not there: the Crimson Vessel, the one noun the school names repeatedly,
has no world representation at all - a counter on `PlayerMagicState` surfaced through the HUD, with
no entity, renderer, item or model anywhere in the tree. Answering "the ritual needs something" by
authoring an altar or a bowl would be inventing content the design never asked for. The honest
reading is that the seal is under-cued, not under-modelled: sealing empties a hundred blood, ten
hearts of true damage, and grants up to sixteen boons and sixteen prices, and the world shows one
`SoundEvents.TOTEM_USE` at volume 0.6F pitch 0.5F (`BloodSacrificeService` line 180). The fix is code
against systems that already exist - at the moment `BloodSacrificeService.seal` succeeds, spend the
emptied Vessel visibly as `BloodHarvestEntity` cubes leaving the caster on the existing `shardBody`
path, plus a first-person VIGNETTE and a real cue beside the totem sound. None of that is a
Blockbench file and none of it belongs on an asset backlog.

Two code defects found during this audit, neither of them artwork:

- `BloodSacrificeSkill` declares `Silhouette.custom("blood_sacrifice", 2.0F)` but `BloodPainters.register()`
  registers only `blood_manipulation`, `crimson_spear` and `coagulate`. The declaration is dead today
  (the handler returns `CastResult.HANDLED` after `BloodSacrificeService.open`, so no `SpellEffectEntity`
  is ever spawned), but `CustomPainters` line 29 falls through to a visible fallback, so it would
  silently render an `OrbPainter` PLASMA billboard at half size the day anything does spawn one.
  Register it or delete it.
- The seal cue budget above.
