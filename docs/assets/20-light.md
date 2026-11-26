# Light & Holy - asset sheet

Light is the school the shader path serves best, and most of this group should stay exactly as it is:
a ray, a dome, a column from the sky, a sigil drawn on the ground and a flash on an impact are all
illumination or inscription, and additive glow is the correct material for both. The failures here are
all the same failure in different clothes - the school keeps conjuring **objects** out of light (a
lantern, a hammer, a chain, an eye) and then drawing them as additive struts, cylinders and flat
annuli. Those objects are the ones a player looks *at* rather than *through*: they are held at arm's
length, worn by a mob being chased, strung between two bodies, or hung in a daylit sky. That is the
worst case for additive glow, because glow has no silhouette, no self-shadowing and no edge, and a
hammer without an edge is a lozenge. Six models fix the whole group; everything else is light and
stays light.

## Verdicts

| Skill | Id | Tier | Verdict | Assets |
|---|---|---|---|---|
| Glint | `glint` | 0 | SHADER_IS_RIGHT | - |
| Lantern Brand | `lantern_brand` | 0 | NEEDS_MODEL | `lantern.geo.json` |
| Alabaster Revelation | `revelation` | 1 | WANTS_MODEL | `lantern.geo.json` (shared) |
| Cleansing Ray | `cleansing_ray` | 2 | SHADER_IS_RIGHT | - |
| Prism Cascade | `prism_cascade` | 3 | SHADER_IS_RIGHT | - |
| Purification | `purification` | 3 | SHADER_IS_RIGHT | - |
| Heaven's Gaze | `heavens_gaze` | 4 | NEEDS_MODEL | `sky_eye.geo.json` |
| Divine Divider | `divine_divider` | 3 | SHADER_IS_RIGHT | - |
| Sovereign Aegis | `sovereign_aegis` | 4 | SHADER_IS_RIGHT | - |
| Ultimate Protection | `aegis_ultimate_protection` | 4 | SHADER_IS_RIGHT | - |
| Sanctuary | `aegis_sanctuary` | 4 | SHADER_IS_RIGHT | - |
| Perfect Seal | `aegis_perfect_seal` | 4 | SHADER_IS_RIGHT | - |
| Judgement | `judgement` | 4 | SHADER_IS_RIGHT | - |
| Gabriel | `gabriel` | 4 | SHADER_IS_RIGHT | - |
| Gabriel: Ultimate Protection | `gabriel_ultimate_protection` | 4 | SHADER_IS_RIGHT | - |
| Gabriel: Judgement | `gabriel_judgement` | 4 | SHADER_IS_RIGHT | - |
| Gabriel: Perfect Seal | `gabriel_perfect_seal` | 4 | SHADER_IS_RIGHT | - |
| Gabriel: Holy Field | `gabriel_holy_field` | 4 | SHADER_IS_RIGHT | - |
| Dawnhammer | `dawnhammer` | 2 | NEEDS_MODEL | `dawnhammer.geo.json` |
| Gilded Chain | `gilded_chain` | 3 | NEEDS_MODEL | `gilded_chain_link.geo.json`, `gilded_chain_cuff.geo.json`, `gilded_chain_stake.geo.json` |
| War Horn | `war_horn` | 2 | SHADER_IS_RIGHT | - |
| Unstable Compound | `unstable_compound` | 3 | WANTS_MODEL | `reagent_vial.geo.json` |
| Dawnwell | `dawnwell` | 2 | SHADER_IS_RIGHT | - |

Six model files in total: `lantern` serves two skills, `gilded_chain_link` serves two.

**Loader prerequisite, shared by every asset below.** `client/model/eldritch/EldritchModels.java:31`
hardcodes `private static final String FOLDER = "models/entity/eldritch"`, so nothing outside that
folder loads today. Generalise it into a folder-parameterised `GeoModels` reload listener (or register
a second instance for `light`), and give the light school a glow pass equivalent to
`EldritchConstructRenderer.java:162`'s `RenderType.eyes(entry.glow())` layer. F3+T live reload keeps
working either way. Every model here is Box UV only - `GeoModelParser` refuses a per-face `uv` object
and names the offending bone - and is authored in the frame `GeoModelBaker` bakes into: x as written,
y negated, z as written, rotation degrees keeping their sign.

---

### Light-school lantern (one model, hung and planted variants)
`src/main/resources/assets/magical/models/entity/light/lantern.geo.json`
**Priority** P0 | **Kind** prop | **Skill** Lantern Brand (`lantern_brand`, tier 0)

ONE model serving both Lantern Brand and Alabaster Revelation - do not fork it. A previous survey
proposed a second "surveyor's tripod" for Revelation, which is both a different object from the one
its own javadoc names ("a planted lantern sweeps a lighthouse blade") and a near-copy of this housing.
It is the same lantern with legs instead of a bail.

A squat pierced-brass lantern, wider than it is tall, built to read as a heavy object rather than a
delicate lamp: a four-sided housing with a chamfered cap and a flared drip skirt, each of the four
sides a separate hinged shutter thick enough at the edge to catch light, with a narrow vertical slot
cut through it so the core shows even when shut. The corner posts are the heaviest members - they are
what survives at distance when the shutters are lost to the glow, so keep them 2px square minimum. A
tapered bail loops off the cap and takes the chain; three short splayed legs sit under the skirt. The
bail is hidden for the planted variant and the legs are hidden for the hung variant, which is the
whole of the difference. Nothing is symmetrical top to bottom: the skirt is deeper than the cap, which
is what keeps it from reading as a floating dice.

What it replaces: `Form.CAGE`, which `BodyPainter` builds as a ring of thin additive struts round an
empty middle, 0.22 blocks across and 0.36 tall. That is a quarter of a block of hollow glow at head
height on a moving mob - in daylight the struts wash out and the object stops existing, at night it is
a smear. And because the cage has no shutters, the pulse (the one beat of the skill) has no visible
source: the `RAY_BURST` mark fires out of empty air 2.3 blocks above a zombie.

| | |
|---|---|
| Silhouette | Outline alone must say lantern: a broad flat-topped box with a wider skirt, bottom-heavy, never a cube. Hung, a narrow chain and bail loop above; planted, three short diverging legs below. The four shutter slots must break the housing's outline at the corners so that when the housing yaws for Revelation the eye reads rotation from the passing corner posts even with the facets blown out. Most often seen looking slightly UP at it from ten to twenty blocks (Lantern Brand rides above a mob the player is chasing), so the underside, the skirt and the lower shutter edges do the work and the cap almost none. |
| Size | 16px = 1 block. Housing 9 x 10 x 9 px (0.56 x 0.62 x 0.56 block), cap 11 x 3 x 11 px, skirt 11 x 2 x 11 px, each shutter an 8 x 9 x 2 px plate, core cube 5 x 5 x 5 px, bail a 5 x 5 x 2 px loop above the cap, three legs 2 x 5 x 2 px splayed to a 13px footprint. Skirt to top of bail ~19px (1.19 block); skirt to foot of legs ~20px. Rest pose: shutters closed and flush, bail axis along Z, legs vertical, hanging from the bail pivot at the top so the poser can swing the whole thing. `texture_width` 128, `texture_height` 128. |
| Bones | `root` > `bail`, `cap`, `housing` > `shutter_n` `shutter_e` `shutter_s` `shutter_w` `core`, `stand` |
| Animation | **Lantern Brand** (hide `stand`): `root` sits at the existing 2.3-block offset above the host and swings as a pendulum - the poser feeds it the host's horizontal velocity and it lags into a +/-7 degree lean about the axis across the motion, settling with an overshoot when the host stops. `bail` counter-rotates a third of that so the hook stays vertical while the box tilts under it. On every hazard pulse the four `shutter_*` bones hinge outward about their top edge from 0 to 70 degrees over 3 ticks and close over 6, and `core` translates 1px out through the open window on the same beat - that frame is where the existing `RAY_BURST` mark fires from. Sneak (reverse polarity) hinges the same shutters INWARD to -55 degrees, which is the entire read for inward pull and costs no new art. **Revelation** (hide `bail`): on the plant `root` drops 0.25 block over 3 ticks with a 1px rebound and `stand` splays from 0 to 12 degrees; `housing` then yaws continuously at exactly the FAN ribbon's sweep rate and in the same direction, negated for the sneak reverse - the poser must read ONE angle and feed both, or the drum and the blade disagree. `cap` yaws at a third of that the other way as a free mechanical tell. Shutters stay shut for Revelation; their corner posts are the ribs. Hinge angles are written in the y-down bake frame, so `EldritchPose`'s existing lid-hinge helper applies unchanged. |
| Texture | `assets/magical/textures/entity/light/lantern.png`, 128x128, Box UV only. Scuffed hot brass, not gold leaf: three value steps on the flats, a darker INK line down every corner post, horizontal tool marks on the skirt. `lantern_glow.png` is fully transparent except the core cube (all six faces, solid HOT), the slot cut in each shutter face, and a 1px HOT rim on the inside face of each shutter. Nothing on the posts, cap, skirt, legs or bail glows - the glow layer draws on `RenderType.eyes()`, which blends rather than adds, so any non-transparent pixel there is permanently lit and a lantern lit all over is a bulb again. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#FFCF6E` | BASE | Brass corner posts, cap and skirt. This is `lantern_brand`'s registered colour in `MagicContent` and the body must actually be it, not white. Revelation registers `#FFE2A0`, so the painter tints per skill off `profile.color(BASE)` and the texture is authored greyscale-neutral enough to take both. |
| `#FFEBB2` | BRIGHT | Shutter faces and the bail, one step up so the shutters separate from the posts when shut. (`Palette.derive` base + 36/28/68.) |
| `#FFFFD0` | HOT | The core cube and the inside faces of the shutters, the only near-white in the model. (base + 78/66/98.) |
| `#E3A752` | DIM | Underside of the skirt, the inner corners and the legs' inner faces; the shading that gives it mass in flat light. (base - 28/40/28.) |
| `#692F00` | INK | The slot cuts, the hinge lines, the leg edges and a 1px outline round every face; without this the brass has no drawn edge and dissolves into its own glow. (base - 150/160/140.) |

**Wiring** - `LanternBrandSkill.profile()` drops `Silhouette.body(Form.CAGE, Body.AMBER, ...)` and
`Silhouette.filament(Form.COLUMN, Filament.CHAIN, ...)`, keeps the `RAY_BURST` mark and the impact
triple, and gains `Silhouette.custom("lantern", 1.0F).withOffset(2.3F)`. New painter entry in
`LightPainters` drawing the baked model at 0.56 block housing width - 2.5x the current CAGE's 0.22,
which is the point - plus the hanger chain reusing `gilded_chain_link`. Needs the
folder-generalised loader and the light-school glow pass.

---

### Sky eye (colossal slit eye with lids)
`src/main/resources/assets/magical/models/entity/light/sky_eye.geo.json`
**Priority** P0 | **Kind** creature | **Skill** Heaven's Gaze (`heavens_gaze`, tier 4)

The javadoc says COLOSSAL SLIT EYE and what is delivered is a lens-shaped hole with white behind it.
A rift is the right primitive for a tear in space and the wrong one for an eyeball: it has no globe,
so it cannot turn, and an eye that cannot turn cannot track - which is the entire mechanic, since the
spot glides toward where the caster looks and nothing above sells that it is looking there. It has no
lids, so the open and the smite have no gesture and the painter's own `open` ramp at age 20-28 has
nothing to animate. And it is 4.4 blocks of additive white hung against the sky, the exact case where
additive has no silhouette at all: at noon it is invisible, at midnight it is a blob.

A colossal lidded eye with no head behind it: a flattened globe, a broad shallow iris, a horizontal
slit pupil, and two heavy lids meeting at a sharp lateral commissure so the closed shape is a lens
rather than a line. The globe is deliberately wider than it is tall - an eye seen from below
foreshortens hard and a spherical one reads as a moon. Build the globe as three boxes, not a sphere:
one main 70 x 38 x 42 px block plus two chamfer plates top and bottom, and let the texture paint the
round, which is the Minecraft way and keeps the Box-UV footprint inside one sheet. The lids are the
mass: thick at the lash edge, tapering where they wrap the globe, with three or four stepped folds cut
into the outer surface so at distance they read as brow and cheek rather than as two smooth shells.
The iris is a shallow inset plate, NOT a dome - it must be flat enough that the slit stays legible
when the eye looks 55 degrees off axis. It shares its bone rig exactly with the eldritch eye
placeholder so `EldritchPose`'s lid and gaze code drives both; it does NOT share the mesh, because
that one is a small round-pupilled floater and this is a slit-pupilled colossus.

| | |
|---|---|
| Silhouette | Closed, a horizontal lens - a pointed almond, wider than a shield. Open, that lens with a blunt bulge top and bottom where the lids have rolled back. Those two outlines must be unmistakable from each other at 40 blocks, because open-versus-shut is how the victim knows the smite is coming. The camera that matters is looking almost straight UP from beneath at 20-26 blocks, so the underside of `lid_lower` and the bottom third of the globe are what nearly every player ever sees: put the fold detail there and almost none on the top lid. |
| Size | 16px = 1 block, authored 1:1 - there is no cube-size limit in `GeoModelParser`, only a texture budget, so declare `texture_width` 256 / `texture_height` 256 and build at full scale. Globe 70 x 38 x 42 px (4.4 x 2.4 x 2.6 blocks) as one box plus two 70 x 6 x 36 px chamfer plates; `lid_upper` and `lid_lower` each a 74 x 8 x 46 px plate with a 74 x 4 x 20 px fold strip; iris a 32 x 32 x 4 px inset plate; pupil a 22 x 6 x 2 px slit. 4.4 blocks across matches the current rift `sizeA` of 2.2 exactly, so the skill's scale does not change. Rest pose: lids CLOSED and meeting on the horizontal midline, so "open" is the animated state; globe centred on the origin; gaze down -Z. |
| Bones | `root` > `globe` > `lid_upper`, `lid_lower`, `iris` > `pupil` |
| Animation | `root` hangs at the existing sky offset and holds its height; it never rolls. The painter's existing `open` term - `clamp((age - 20) / 8)` times the 12-tick tail - drives `lid_upper` from -100 to -8 degrees and `lid_lower` from +100 to +6 about their lash pivots, written in the y-down bake frame, which is what lets `EldritchPose`'s lid code be lifted rather than rewritten. `globe` yaws and pitches toward the synced `SX/SY/SZ` spot on a critically damped ease, clamped to 55 degrees so it can never turn inside out; `iris` inherits that and adds nothing of its own. `pupil` is a translate and never a scale - it slides 1px deeper into the iris as the victim's gaze meter fills - and on the smite the lids slam from open to closed in 2 ticks and reopen over 6, which is the flinch. At expiry the lids close and stay shut through the fade. |
| Texture | `assets/magical/textures/entity/light/sky_eye.png`, 256x256, Box UV only. The sclera is a dry pale gold with faint radial veining toward the commissure - it must read as tissue, not enamel. The lids are duller and browner with the folds picked out in INK so they have depth in flat light. `sky_eye_glow.png` is transparent over the whole globe, both lids and the pupil, and carries ONLY the iris ring and the 1px lash line. The pupil must be the darkest thing on the model: the glow layer draws on `RenderType.eyes()` which blends, so a non-transparent pupil there is a permanently lit headlight and kills the gaze read entirely. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#FFE04A` | BASE | The iris ring, the one saturated gold in the model. `heavens_gaze`'s registered colour in `MagicContent`; the profile derives every other role from it via `Palette.derive`, so these are computed, not chosen. |
| `#FFFC8E` | BRIGHT | The sclera; pale but NOT white, so the pupil and the lash edge both still have somewhere to go. (base + 36/28/68.) |
| `#FFFFAC` | HOT | The lash edge of both lids and the inner rim of the iris, the hottest solid on the model. (base + 78/66/98.) |
| `#E3B82E` | DIM | The underside of `lid_lower` and the lower third of the globe. This is the shading that stops a bright ball reading as a lamp when seen from below, and since that is the angle nearly every player sees, it is the most important colour in the list. |
| `#694000` | INK | The pupil slit (solid, no glow), the commissure, and the fold lines cut into both lids. (base - 150/160/140.) |

**Wiring** - drop `Silhouette.rift(Form.HORIZONTAL_SLIT_EYE, Rift.HORIZONTAL_SLIT_EYE, 2.2F, 4.5F,
RiftInterior.WHITE_LIGHT)` from `HeavensGazeSkill.profile()`; keep `Silhouette.custom("heavens_gaze",
26.0F)`. `LightPainters.heavensGaze` keeps both existing pieces - the two crossed `PLASMA_TUBE` cone
quads and the 12-ray `RAY_BURST` ground spot - and gains a baked-model draw at the cone's apex, taking
the gaze direction from the same `spot` vector the cone already computes so the pupil and the cone
cannot disagree. `FxBudget.countQuads(3)` will need raising to cover the model. Needs the
folder-generalised loader and the light-school glow pass.

---

### Dawnhammer (forge-light warhammer)
`src/main/resources/assets/magical/models/entity/light/dawnhammer.geo.json`
**Priority** P0 | **Kind** weapon | **Skill** Dawnhammer (`dawnhammer`, tier 2)

The group's clearest instance of the complaint. The skill is named after a hammer, its emblem is
`EmblemId.HAMMER`, its lang string says it conjures a hammer, and what appears is a stick with a
barrel on it: `FxMesh.column()` at 0.07 x 3.0 x 0.07 with `FxMesh.prism(8)` at 0.45 x 0.9 x 0.45 stuck
on the end. A real hammer's read is entirely in the head - the asymmetry between face and peen, the
flare of the cheeks, the collar where the haft goes through - and an octagonal prism has none of
those. It is rotationally symmetric about its own axis, so it looks identical at every point of the
swing and the weapon never appears to turn over. Emitted untextured and additive, the 0.07-thick haft
disappears in daylight entirely and the head becomes a bright edgeless lozenge. The swing is good; the
thing swinging is not.

A two-handed smith's warhammer whose head is deliberately asymmetric: a broad flat striking face
forward, a short blunt wedge aft, and flared cheeks so the head is widest across the strike axis. A
collar band wraps the haft where it passes through the eye, proud of both head and haft - that single
detail is what makes a hammer read as assembled rather than extruded, and it is the exact thing
`prism(8)` cannot have. The haft is square in section, not round: a square haft catches a specular
edge at every angle of the swing and a cylinder never does. It tapers slightly toward the grip and
ends in a flared butt so the hands have somewhere to stop. Keep the head chunky and the haft slim -
the ratio is the whole silhouette.

| | |
|---|---|
| Silhouette | An unmistakable T with one heavy end, and the head visibly LONGER along the strike axis than across it, so mid-swing the profile changes from a broad block to a narrow one and the weapon reads as turning over - the single failure of the current octagonal drum. The camera that matters is first person from behind the right shoulder looking down the haft at the head, so the striking face and the top of the collar are the read and the butt is almost never seen. |
| Size | 16px = 1 block. Haft 48px long (3.0 blocks, matching `FxMesh.column()`'s current 3.0 emit exactly so reach does not change) and 3 x 3 px in section; head 14px long on the strike axis, 12px across, 11px tall; collar 5 x 5 x 3 px; butt flare 5 x 2 x 5 px. Total 3.9 blocks. Rest pose: haft along +Y from a grip pivot at the origin, head at the top, striking face pointing -Z, which is the swing direction. `texture_width` 128 / `texture_height` 128 - the haft alone needs a 51px-tall Box-UV column and the head another 23, so a 64x64 sheet will not hold it. |
| Bones | `root` > `haft` > `collar` > `head` > `face_fore`, `peen_aft` |
| Animation | `root` pivots at the shoulder and carries the existing motion untouched: -70 degrees (raised behind) to +80 (slammed ahead) about local X over 10 ticks on `smoothstep(swing)`, so `ctx.extra` still drives everything and no new sync is needed. `haft` lags `root` by up to 8 degrees through the fast middle of the swing and snaps flush 1 tick before contact - that lag is what turns a rotating stick into a weapon with weight. `collar` counter-rotates 4 degrees against the haft so the head appears to be dragging the shaft rather than glued to it. `head` rolls 10 degrees about the haft axis across the swing so the flat face arrives square on the hit frame; `face_fore` and `peen_aft` are never driven and exist only so a future variant can swap either end. On contact `head` holds 3 ticks against a 3-degree overshoot, then `root` drops 0.2 block and the model fades over 4 ticks under the existing arc ribbon. |
| Texture | `assets/magical/textures/entity/light/dawnhammer.png`, 128x128, Box UV only. Hot-worked bronze and gold, not polished: three value steps on every flat, hammer dimples on the cheeks, a wrapped grip band on the lower haft picked out in INK. `dawnhammer_glow.png` is transparent over the haft, collar, peen, butt and cheeks and carries ONLY the striking face inset and its 1px runnel - the glow layer blends, so a hammer glowing all over is a torch and loses every bit of the mass this asset exists to create. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#FFD86A` | BASE | Head cheeks, peen and haft flats. `dawnhammer`'s registered colour in `MagicContent`; every role below is `Palette.derive` of it, so these hexes are computed from the code rather than picked. |
| `#FFF4AE` | BRIGHT | The collar band and the chamfers along every head edge, one step up so the assembly seams read. (base + 36/28/68.) |
| `#FFFFCC` | HOT | The striking face inset only, plus a 1px runnel round it. The only near-white in the model and it must stay confined to the part that hits. (base + 78/66/98.) |
| `#E3B04E` | DIM | The underside of the head, the aft cheek and the shaded haft faces. This is what makes it heavy in flat daylight and is the single most important colour here. (base - 28/40/28.) |
| `#693800` | INK | Every silhouette edge, the eye seam, the collar rivets and the grip wrap lines. (base - 150/160/140.) |

**Wiring** - `ClassPainters.dawnhammer` keeps its `FxMesh.arc(12, 0.86F, -70, sweep)` swept ribbon,
the fadeOut term and the quad count, and drops both `FxMesh.column()` and `FxMesh.prism(8)` along with
the `shardBody()`/`Body.GOLD` packed vertex. In their place it draws the baked model under the same
`FilamentPainter.orientAlong(ctx.pose, f)` plus `Axis.XP.rotationDegrees(angle)` it already builds.
`DawnhammerSkill.profile()` is unchanged - `Silhouette.custom("dawnhammer", 3.5F)` stays the hook.
Needs the folder-generalised loader and the light-school glow pass.

---

### Chain link (instanced along the leash, reused by the lantern hanger)
`src/main/resources/assets/magical/models/entity/light/gilded_chain_link.geo.json`
**Priority** P0 | **Kind** prop | **Skill** Gilded Chain (`gilded_chain`, tier 3)

A chain link is a torus: a closed loop of stock with thickness in two axes. `FxMesh.ring` puts every
vertex at z = 0 - it is a flat annulus with literally zero thickness along its own axis. So every
second link, being the one the painter rolls 90 degrees, is seen exactly edge-on and vanishes, and the
chain flickers between solid and half-missing as the camera moves, which is worse than a plain rope.
It is also 10 quads a link for a shape a proper 8-quad link beats outright.

One oval link of heavy gold stock, closed, with a visible weld flat on one side so instanced copies do
not look machine-identical when the code rolls alternate ones. Built as four bars - two long sides and
two short end bars stepped inward to suggest the curve - each square in section rather than round,
because a square section keeps a highlight edge at every roll angle and a round one goes to mush at
distance. The stock is thick relative to the link: this is a shackle chain binding two bodies, not a
necklace, so err heavy. The inner opening should be just wide enough to read as a hole at fifteen
blocks and no wider. Also serves as the lantern's hanger chain, replacing the three-strand `CHAIN`
filament there.

| | |
|---|---|
| Silhouette | A closed oval with a visible hole - if the hole closes up at distance the chain becomes a rope and the asset has failed, so the opening carries more weight than the stock thickness. Most often seen side-on from ten to twenty blocks while two mobs strain against each other; the taut case is seen along the run, where the alternating 90-degree rolls must read as a braided line rather than as a stack of coins, which is exactly what the flat annulus fails at now. |
| Size | 16px = 1 block. 7px along the run (0.44 block, matching the code's existing 0.45 link spacing so the `round(len / 0.45)` count arithmetic is unchanged), 5px across, 2px stock thickness in both non-run axes - the thickness in the second axis is the whole fix. Long side bars 7 x 2 x 2 px, end bars 2 x 2 x 5 px. Rest pose: long axis along +Z (the run direction), flat in the XZ plane, centred on the origin so the code's existing per-link translate and Z-roll keep working untouched. `texture_width` 32 / `texture_height` 32. |
| Bones | `root` |
| Animation | Rigid - `root` exists only as the required top bone and is never driven. The code instances `max(2, round(len / 0.45))` copies along the run and rolls every other copy 90 degrees about the run axis, exactly as `ClassPainters.chain` does today. Sag goes from `min(0.8, len*0.12)` to 0 as the leash goes taut, and the colour swaps from `profile.color(BASE)` to `profile.color(HOT)` on the same frame. No new motion code at all: this is a drop-in replacement for the `FxMesh.ring(10, 0.3F)` call and nothing else changes. |
| Texture | `assets/magical/textures/entity/light/gilded_chain_link.png`, 32x32, Box UV only. Worn gold: two value steps plus an INK edge, with a single darker scuff band so instanced copies have a repeating but non-uniform rhythm. `gilded_chain_link_glow.png` is transparent except the weld flat - the taut white-hot state is a vertex tint the painter already applies, not a texture, so the glow layer must stay nearly empty or the slack chain glows too and the taut tell disappears. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#FFD27A` | BASE | The stock on all four bars while slack. `gilded_chain`'s registered colour in `MagicContent`; the profile's `.palette(1)` only moves ACCENT, so BASE is the registered hex and the roles below are `Palette.derive` of it. |
| `#FFEEBE` | BRIGHT | The top face of each bar, the highlight that must survive the 90-degree roll. (base + 36/28/68.) |
| `#FFFFDC` | HOT | Tinted over the whole link by the painter when `Taut`, and permanently on the weld flat. (base + 78/66/98.) |
| `#E3AA5E` | DIM | The underside and the inner faces of the opening, which is what makes the hole read as a hole rather than as a dark texture patch. (base - 28/40/28.) |
| `#693200` | INK | The four corner edges of the stock and the weld seam. (base - 150/160/140.) |

**Wiring** - in `ClassPainters.chain`, replace `float[] ring = FxMesh.ring(10, 0.3F)` and its
`FxMesh.emit(..., 0.22F, 0.22F, 1.0F, rgb, 1.0F, packed)` with a baked-model draw at the same per-link
pose; the sag, the link count, the alternating `Axis.ZP.rotationDegrees(i % 2 == 0 ? 0 : 90)` and the
taut colour swap are all unchanged, and the `links*10` quad term drops to `links*8`.
`GildedChainSkill.profile()` keeps `Silhouette.custom("gilded_chain", 4.0F)`. Also consumed by the
lantern painter as the hanger. Needs the folder-generalised loader.

---

### Chain cuff (the shackle that closes on a body)
`src/main/resources/assets/magical/models/entity/light/gilded_chain_cuff.geo.json`
**Priority** P1 | **Kind** prop | **Skill** Gilded Chain (`gilded_chain`, tier 3)

The cuffs today are the same flat annulus at another radius - `FxMesh.ring(16, 0.12F)` emitted at 0.45
- so a shackle and a link are one object at two sizes and nothing at either end reads as CLOSED ON
something, which is the entire mechanic, since the point is that two bodies are bound.

A hinged shackle band that closes around a limb or waist, with a swinging hasp and a drop bolt. The
band is a broad flat ring of the same gold stock as the link - build it as eight short bars rather
than a smooth torus, which keeps the Box-UV footprint small and matches the faceted language of the
link - thickened at the hinge boss and at the hasp lug so it reads as engineered. The hasp is a
separate arm on a visible pin; the bolt is a short pin that drops through the lug once the hasp is
shut. One eyelet on the outside of the band is where the first link hangs, placed so the chain run
leaves tangentially and never through the band.

| | |
|---|---|
| Silhouette | Open, a C with an arm swung clear; closed, a closed ring with a lump at the hasp. That open-to-closed change over four ticks IS the rivet moment and must read at fifteen blocks, so the hasp arm has to be long enough to break the band's outline. Seen almost always from the side at mid distance while the bound pair struggles against the leash. |
| Size | 16px = 1 block. Band 8px outer diameter built from eight 3 x 2 x 2 px bars, hinge boss 3 x 3 x 3 px, hasp arm 5 x 2 x 2 px, bolt 1 x 3 x 1 px, eyelet 3 x 3 x 2 px. Roughly matches the current end ring's 0.45-block emit footprint. Rest pose: hasp OPEN at 70 degrees, band flat in the XZ plane, eyelet at +Z. `texture_width` 32 / `texture_height` 32. |
| Bones | `root` > `band` > `hasp` > `bolt`, `eyelet` |
| Animation | On the rivet, `hasp` swings from 70 degrees to 0 about its hinge pin over 4 ticks with a hard stop, then `bolt` translates down 1px over 1 tick and holds - the clack. `eyelet` yaws to face whichever way the chain actually runs, read from the same `d = to.subtract(from)` vector `chain()` already computes, so the first link never leaves the band sideways. When the leash goes taut, `band` rolls up to 12 degrees toward the pull and `root` translates 1px that way, which is the visible strain and the second half of the taut tell. `band` is otherwise static. |
| Texture | `assets/magical/textures/entity/light/gilded_chain_cuff.png`, 32x32, Box UV only. The same worn-gold treatment as the link so the two never disagree, plus a slightly burnished inner band face to suggest something has been rubbing in it. `gilded_chain_cuff_glow.png` carries only the bolt head and the 1px inner ring and is transparent everywhere else. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#FFD27A` | BASE | The band stock, matching the link exactly so cuff and chain read as one object. (`gilded_chain`'s registered colour.) |
| `#FFEEBE` | BRIGHT | The hinge boss, the hasp arm and the eyelet, so the moving parts separate from the band. (base + 36/28/68.) |
| `#FFFFDC` | HOT | The bolt head and a 1px ring on the inner face of the band, tinted over the whole cuff when `Taut`. (base + 78/66/98.) |
| `#E3AA5E` | DIM | The inner face of the band and the underside of the hasp. (base - 28/40/28.) |
| `#693200` | INK | The band edges, the hinge pin line and the lug seam. (base - 150/160/140.) |

**Wiring** - replaces the `FxMesh.emit(solid, ..., FxMesh.ring(16, 0.12F), 0.45F, 0.45F, 1.0F, rgb,
1.0F, packed)` end-ring loop at the bottom of `ClassPainters.chain`, drawn once at each of the two run
ends. The taut tint stays; the `+32` quad allowance covers it. Note that the same loop currently also
runs at the midpoint and stake ends of the sneak run - the painter must branch so a ground anchor gets
the stake instead of a cuff.

---

### Chain stake (the ground anchor for a missing end)
`src/main/resources/assets/magical/models/entity/light/gilded_chain_stake.geo.json`
**Priority** P2 | **Kind** prop | **Skill** Gilded Chain (`gilded_chain`, tier 3)

A heavy spike driven into the ground where a second hostile could not be found, and the third anchor
the sneak variant plants. Honest scoping note: unlike the link and the cuff, this is not repairing
something that looks wrong so much as replacing a flat ring lying in the grass with the object the
design already names - nearer new content than repair, which is why it sits at P2.

A square tapered spike with a broad struck head, a collar just under the head where a free-swinging
ring hangs, and a wedge flange partway down that stops it sinking. The head should be visibly
mushroomed from being hit, because that one detail is what says driven rather than placed. The ring is
the part that moves and must be clearly separate from the collar so the eye can see it swing.

| | |
|---|---|
| Silhouette | A hard downward wedge with a mushroomed top and one loose loop hanging off it - unmistakably a stake, never a post or a sword. Nearly always seen from standing height a few blocks away looking down, so the head, the collar and the ring do all the work and the buried part is never seen at all; do not spend geometry below the flange. |
| Size | 16px = 1 block. 14px tall total of which 4px sits below the ground line; spike 3 x 14 x 3 px tapering to a point, head 6 x 2 x 6 px, collar 4 x 2 x 4 px, flange 5 x 1 x 5 px, ring 5px outer diameter built from four 2 x 1 x 1 px bars. Rest pose: spike down -Y, head at the top, ring hanging at rest toward +Z. `texture_width` 32 / `texture_height` 32. |
| Bones | `root` > `spike` > `collar` > `ring` |
| Animation | On the plant, `root` starts 0.4 block above the ground and drives down over 3 ticks on an ease-in with a 1px rebound - the drive is the entrance, and without it a stake just appears. `ring` swings freely: the poser gives it a damped pendulum about the collar, kicked on the plant frame and kicked again whenever the synced `Taut` flag flips true, clamped to +/-45 degrees and hanging toward the chain run direction that `chain()` already computes. `spike` and `collar` are never driven. |
| Texture | `assets/magical/textures/entity/light/gilded_chain_stake.png`, 32x32, Box UV only. Same gold family as link and cuff, with the head noticeably brighter and rougher than the shaft. `gilded_chain_stake_glow.png` carries only the mushroomed head's top face and is transparent everywhere else. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#FFD27A` | BASE | The spike shaft and the flange, matching the link stock exactly. (`gilded_chain`'s registered colour.) |
| `#FFEEBE` | BRIGHT | The collar and the ring, the two parts nearest the chain. (base + 36/28/68.) |
| `#FFFFDC` | HOT | The mushroomed head only, still hot from being struck, tinted up when `Taut`. (base + 78/66/98.) |
| `#E3AA5E` | DIM | The buried quarter of the spike and the underside of the flange, so the stake reads as sunk rather than as resting on the surface. (base - 28/40/28.) |
| `#693200` | INK | The spike's four corner edges, the mushroom cracks in the head and the collar seam. (base - 150/160/140.) |

**Wiring** - `ClassPainters.gildedChain` already branches on the synced `SX/SY/SZ` for the sneak stake
and runs a second `chain()` from the AB midpoint to it. Draw this model at that position and at any
run end that is a ground anchor rather than a body, instead of the `FxMesh.ring(16, 0.12F)` end ring;
keep the chain runs themselves exactly as they are.

---

### Light-school lantern, planted variant (same file as Lantern Brand)
`src/main/resources/assets/magical/models/entity/light/lantern.geo.json`
**Priority** P1 | **Kind** prop | **Skill** Alabaster Revelation (`revelation`, tier 1)

The SAME model as Lantern Brand's - this entry exists to record the second consumer, not to commission
a second asset. Build it once. For this skill the poser hides the `bail` bone and shows `stand`, so
the object is a pierced-brass lantern standing on three short splayed legs with its four shutters
shut. The shut shutters' corner posts are the optic ribs: as the housing yaws they sweep past the eye
and carry rotation even when the facets are blown out by the 24-block ribbon leaving them. Knee-high
on purpose, so it never obscures the hostiles the sweep is revealing.

The sweeping blade is excellent and must not be touched. What it sweeps FROM is a 0.25-block pearl
strut cage on the floor, which at any distance is a bright dot, so the blade appears to pivot about
empty air - and the one piece of information the object should carry, which way it is turning (the
thing the sneak variant flips), is carried entirely by the ribbon and not at all by the source, so a
reversed sweep looks like a bug rather than a decision.

| | |
|---|---|
| Silhouette | Lantern-on-legs: three short diverging lines to a flared skirt, then one broad flat-topped box. The skirt must stay clearly wider than the legs' footprint or it reads as a stool. Almost always seen from standing height five to fifteen blocks away looking slightly down, so the cap, the top shutter edges and the skirt are the read and the legs foreshorten into a dark blob - do not spend detail on them. |
| Size | Identical to the Lantern Brand entry: 16px = 1 block, housing 9 x 10 x 9 px, cap 11 x 3 x 11, skirt 11 x 2 x 11, four 8 x 9 x 2 px shutters, 5 x 5 x 5 core, three 2 x 5 x 2 px legs splayed to a 13px footprint, `texture_width`/`texture_height` 128. Planted rest pose: legs vertical and un-splayed, housing at zero yaw with the model's +Z as the sweep's zero bearing, `bail` present in the file but hidden by the painter. |
| Bones | `root` > `cap`, `housing` > `shutter_n` `shutter_e` `shutter_s` `shutter_w` `core`, `stand` |
| Animation | On the plant, `root` drops 0.25 block over 3 ticks and `stand` splays its legs from 0 to 12 degrees with an overshoot, so the lantern reads as slamming into the ground rather than fading in. `housing` then yaws continuously at exactly the rate and direction of the `Form.FAN` RIBBON sweep, negated for the sneak reverse; the painter must read one sweep angle and drive both the ribbon and the housing from it, because a drum and a blade that disagree is worse than no drum. `cap` yaws at a third of the housing rate the other way as a free mechanical tell. Shutters and `core` are never driven here. At expiry `root` sinks 0.25 block over 5 ticks and the legs fold back to 0 as the profile fades. |
| Texture | The shared `assets/magical/textures/entity/light/lantern.png` at 128x128, Box UV only, plus `lantern_glow.png`. No second sheet. The alabaster-versus-brass difference between the two skills is delivered by the per-skill vertex tint from `profile.color(BASE)`, not by a fork of the art, so author the flats near-neutral with the value structure carried by the three steps and the INK lines. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#FFE2A0` | BASE | Housing corner posts, cap, skirt and legs. Revelation's own registered colour in `MagicContent`, applied as a vertex tint over the shared texture so one sheet serves both skills. |
| `#FFFEE4` | BRIGHT | The shutter faces and the cap chamfer, near-alabaster, one step off white. (`Palette.derive` base + 36/28/68, clamped.) |
| `#FFFFFF` | HOT | The core and the shutter slots, which is where the blade leaves the housing. (base + 78/66/98, fully clamped to white - accept it, this is the one place white is correct.) |
| `#E3BA84` | DIM | The legs' inner faces, the underside of the skirt and the shaded half of the housing, so it has a belly and does not read as a floating disc. (base - 28/40/28.) |
| `#694214` | INK | The shutter slot cuts, the leg edges and the skirt seam. (base - 150/160/140.) |

**Wiring** - `RevelationSkill.profile()` keeps the FAN ribbon and the DIM ground glyph and drops
`Silhouette.body(Form.CAGE, Body.PEARL, 1, 0.25F, 0.5F)`. Add `Silhouette.custom("lantern",
1.1F).withOffset(0.1F)`; the painter takes a variant flag so it hides `bail` and shows `stand`, and it
must read the same sweep angle the FAN filament uses. Same loader dependency as Lantern Brand.

---

### Reagent vial (clinging, with a visible fuse level)
`src/main/resources/assets/magical/models/entity/light/reagent_vial.geo.json`
**Priority** P2 | **Kind** prop | **Skill** Unstable Compound (`unstable_compound`, tier 3)

Read the draw modes off the entity before touching this, because the two silhouettes in the profile are
the opposite way round from the way they read: `SpellEffectEntity.effectDrawMode()` is `mode >> 1`, bit 0
being the sneak flag, so the `WINDUP`-length hand entity (mode never set, so 0) is **draw mode 0** and the
planted egg (`setMode((mine ? 1 : 0) | MODE_EGG)`, `MODE_EGG = 2`) is **draw mode 1**. So the thing riding
the carrier is the mode-1 `Silhouette.orb(Form.STACK, Orb.CHARGE_SPHERE, 0.9F, 3, 10)` - three stacked
charge spheres 0.9 blocks across - and the mode-0 0.3-block `LIQUID_DROP` billboard is the reagent in the
caster's own hand for the ten windup ticks.

That stack is what has to go. From any angle it is the same soft glowing ball, so it never reads as
ATTACHED - it hovers around the mob rather than clinging to it, and a 0.9-block stack swallows a small
carrier whole instead of sitting on one. The fuse is the entire mechanic - nothing hurries or delays it - and a
charge sphere carries no countdown at all, so an ally watching a fleeing mob walk a bomb into its friends
has no idea how long they have. That is a gameplay-legibility gap on top of the aesthetic one. The mode-0
windup drop stays exactly as it is: a splash of reagent in the hand for ten ticks is a splash, and
`LIQUID_DROP` is the right kind for it.

A squat stoppered flask barely bigger than a fist, made to look stuck on rather than held: a
rounded-square body with one deliberately flattened face where it has adhered, a short neck, a cork
stopper with a wire cage over it, and an inner sludge box that sits low in the body at rest. The
flattened adhesion face carries a thin spreading collar of set reagent, which is the detail that sells
clinging - without it the vial reads as floating beside the mob, which is the current failure. The
stopper is proud enough to break the body's outline, because it is the part that rattles and the
rattle is half the clock.

| | |
|---|---|
| Silhouette | A small heavy bottle with a clear neck step and a bump of stopper on top, seen against a mob's own body - so it must not merge into that body's outline: the neck-to-body step needs a full pixel and the stopper must break the roundness. Almost always seen in third person at five to fifteen blocks, side-on, while the carrier runs away from the player. The flattened face is against the mob and is never seen. |
| Size | 16px = 1 block. Body 7 x 6 x 7 px (0.44 x 0.38 x 0.44 block), neck 3 x 2 x 3 px, stopper 4 x 2 x 4 px, wire cage 5 x 3 x 5 px, adhesion collar an 8 x 1 x 8 px plate on the flattened face, sludge an inner 5 x 4 x 5 px box. Total 0.63 block tall. Rest pose: flattened face at -Z (against the carrier), stopper up, sludge sitting on the floor of the body. `texture_width` 32 / `texture_height` 32. |
| Bones | `root` > `body` > `stopper`, `sludge` |
| Animation | `root` sticks to the carrier at chest height and inherits POSITION ONLY, never rotation, so the vial stays upright while the mob turns - a bottle that rolls with a walk cycle reads as a decal. `body` rolls a slow 15 degrees per second about its own vertical axis, so the outline changes as the carrier runs and the object reads as a thing with sides rather than as the rotationally featureless ball it replaces. The clock is two cues that grow together, because one of them alone is unreadable at fifteen blocks: `sludge` translates upward through the FULL 4px of clearance inside the body over the fuse, so the fill visibly reaches the neck on the last quarter rather than creeping a pixel at a time; and `stopper` rattles about its neck pivot with BOTH amplitude and frequency rising linearly with the fuse, from +/-2 degrees at a slow beat to +/-9 degrees at a fast one. On the detonation frame the model is simply dropped as the existing `Overlay.FLASH` fires; nothing about the burst changes. |
| Texture | `assets/magical/textures/entity/light/reagent_vial.png`, 32x32, Box UV only. Thin green-cast glass with a 1px INK edge on every corner and a single vertical highlight strip per face; cork in flat brown with grain. `reagent_vial_glow.png` carries the sludge faces and the adhesion collar and nothing else - glass, cork and cage stay fully transparent there, because a glowing bottle is a lamp and glowing contents is a bomb. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#F0B843` | BASE | The reagent sludge, the only saturated thing in the model. `unstable_compound`'s registered colour in `MagicContent`; the `.palette(2)` on the profile moves ACCENT only, so the roles below are `Palette.derive` of this hex. |
| `#FFD487` | BRIGHT | The glass body and neck, pale and low-contrast so the sludge inside is what the eye lands on. (base + 36/28/68, red clamped.) |
| `#FFFAA5` | HOT | The top 1px of the sludge as it nears the neck, and the adhesion collar. (base + 78/66/98.) |
| `#D49027` | DIM | The shaded half of the glass and the underside of the body, which is what stops a small bright object reading as a spark. (base - 28/40/28.) |
| `#5A1800` | INK | The cork stopper, the wire cage and every glass edge. The cork being the darkest thing on the model is what makes the stopper read in silhouette. (base - 150/160/140.) |

**Wiring** - `UnstableCompoundSkill.profile()` keeps the mode-0 `Silhouette.orb(Form.BILLBOARD,
Orb.LIQUID_DROP, 0.3F, 2, 4)` for the windup drop in the hand and replaces the mode-1
`Silhouette.orb(Form.STACK, Orb.CHARGE_SPHERE, 0.9F, 3, 10).withSize(0.9F, 0.5F)` at
UnstableCompoundSkill.java:150 with `Silhouette.custom("reagent_vial", 0.63F).forModes(1)`. The painter
needs the fuse fraction and **it is already synced**: the egg's tick writes
`entity.setValue(entity.tickCount / (float) Math.max(1, entity.life()))` at
UnstableCompoundSkill.java:92, which arrives as `ctx.extra`, so drive `sludge` and the stopper rattle
straight off it with no new plumbing. Needs the folder-generalised loader and the light-school glow pass.

This skill is **not** the shared thrown flask of [22-water.md](22-water.md). Its handler is
`AIM_TARGET_HITSCAN`: nothing is thrown. `AimResolver` picks the carrier, the egg is spawned straight onto
it at `getY() + getBbHeight() * 0.6`, and its tick re-pins it there every frame. A tumbling bottle would be
a lie about the mechanic.

---

## Left as shader, deliberately

- **Glint** (`glint`, tier 0) - adversarially re-checked, because "bead" is a noun you could pick up.
  It survives on measured numbers rather than taste: `MagicContent` registers it with
  `baseDurationTicks` 14 and `baseSpeed` 0.9, so the object exists for 0.7s on a gravity arc, and the
  silhouette is `sizeA` 0.5 - under eight screen pixels at the twelve blocks you throw it from. At
  that size a modelled sphere resolves to a dull grey-gold dot with no readable edge, while
  `LENS_STREAKS` keeps the one property the fiction needs, which is that you cannot look straight at
  it. The airburst is light through air and has no silhouette by definition.
- **Cleansing Ray** (`cleansing_ray`, tier 2) - three hitscan rays are the skill. A ray has no matter
  in it and no self-shadowing to miss; its whole legibility is width, length and the instant it
  appears, all of which the filament beam already does correctly, including the thin-then-thick windup
  tell that gives the victim a frame to move. Modelling a beam produces a tube, and a tube gets a
  silhouette it should not have and reads as a plastic rod. The genuine weakness is that `RUNE_THREAD`
  at 0.09 width is thin against daylight - a width-and-shader fix, not an asset.
- **Prism Cascade** (`prism_cascade`, tier 3) - the most shader-native skill in the group, and the code
  already knows it. The mechanic is a path through space; the art job is making a polyline read as one
  committed shot rather than four disconnected lines, which the three-ribbon offset and the per-bounce
  flare do exactly. There is no object anywhere in it - the "prism" is the wall, and the wall is
  already modelled by Minecraft.
- **Purification** (`purification`, tier 3) - a rite is a drawing, and a drawing on the ground is what
  a shader-painted disc and a scripted circle are for. Checked on the noun axis because the emblem is
  a CHALICE, but no chalice is drawn and none should be: the fiction is that the caster inscribes
  something, and inscription has zero thickness by definition. A modelled font or altar would turn a
  rite into furniture and block the view of the people standing in it. The palette-1 choice to stay
  distinct from Gabriel's overlay is considered work, not neglect.
- **Divine Divider** (`divine_divider`, tier 3) - a shockwave is force made visible; it is air, not
  steel, and the lang string says severing wind. The sword is the player's held item and is already a
  model. The mod's own forge work reached this conclusion in writing: `ForgeWaveFront` is a
  shader-drawn surface of revolution precisely because a thrown sheet may not lean. The real defects
  are shader defects - `RenderType.lightning()` writes depth, which is why water and glass vanish
  behind the wave (the fault the subspace boundary was rewritten to fix), and 8 trail copies x 13 sway
  lines x the edge-streak loop is a quad budget nobody is counting. Neither is repaired by geometry.
- **Sovereign Aegis** (`sovereign_aegis`, tier 4) - a parent that draws nothing cannot draw it badly.
  A mode selector whose entire visual budget is the hold overlay and the cast circle, both UI.
- **Ultimate Protection** (`aegis_ultimate_protection`, tier 4) - a reaction, not an object: it exists
  only in the frames where something hit it, and a flash on impact is the case the shader path was
  built for. Drawing nothing at rest is a correct decision - a permanently visible bubble on a toggle
  would obscure the fight it protects you in. The clearest "the shader IS a flash effect" case here.
- **Sanctuary** (`aegis_sanctuary`, tier 4) - a dome is a shader problem and this repo proved it in
  writing, in `SubspaceOptics`: a constant-alpha sphere delivers the most coverage exactly where you
  need to see through it and the least where the silhouette lives, and no model fixes that because the
  fault is in the alpha distribution, not the vertices. The fix it wants is the same inverted-Fresnel
  pane on a premultiplied colour-write-only render type, plus getting off `lightning()`. A modelled
  shell has to pick a thickness, and a thick law barrier is a greenhouse.
- **Perfect Seal** (`aegis_perfect_seal`, tier 4) - same argument as Sanctuary, and here the cage lines
  are actively doing the right job: the read is a prisoner inside a lattice, and a lattice of hairlines
  is legible at exactly the distance a spectator watches a seal from. The nine stacked climbing rings
  already give the dome the graduated instrument quality the subspace boundary work argued for.
  Modelling the bars would fatten them into a birdcage and hide the thing being sealed.
- **Judgement** (`judgement`, tier 4) - seven stacked sigils and a column of light from the sky is the
  correct art for a verdict, and one of the few places where the sheer density of procedural detail
  earns its keep: the circles are drawings, not objects. There is no matter in the shot. The
  legitimate complaint is cost - many hundreds of quads per frame on a depth-writing render type -
  which is an optimisation job, not an asset job.
- **Gabriel** (`gabriel`, tier 4) - a selector with no geometry of its own. Re-checked because the name
  invites an angel and an angel is a creature, but nothing in the code or the design document ever
  depicts one, and inventing an archangel here is exactly the backlog inflation to avoid: a large
  creature asset nobody asked for, attached to a menu, with no entity to hang it on. If a winged figure
  is ever wanted it should be its own skill with its own entity, not retrofitted to a mode wheel.
- **Gabriel: Ultimate Protection** (`gabriel_ultimate_protection`, tier 4) - identical geometry and
  reasoning to the Aegis law it inherits from. It shares an entity and a renderer with
  `aegis_ultimate_protection`, so any change here is a change there.
- **Gabriel: Judgement** (`gabriel_judgement`, tier 4) - same entity, same renderer, same argument as
  `judgement`. Modelling it would also fork art between two skills that deliberately share one
  renderer.
- **Gabriel: Perfect Seal** (`gabriel_perfect_seal`, tier 4) - shares its entity and renderer with
  `aegis_perfect_seal` and inherits that verdict wholesale.
- **Gabriel: Holy Field** (`gabriel_holy_field`, tier 4) - the best-argued light effect in the group;
  leave it alone. A four-act inscription that draws itself on the ground over time, which is exactly
  what procedural circle geometry is for - a model cannot draw itself, and baking the phases into
  meshes would throw away the formation sequence, which is the whole performance. It is also the one
  renderer here that solved its depth problem properly, by drawing at a pre-entity stage instead of
  fighting `lightning()`. The impales are light entering a body.
- **War Horn** (`war_horn`, tier 2) - downgraded from a previous survey's WANTS_MODEL. A shout is SOUND
  and the blast is FORCE, and the deliverable of a shout is the cone, which the `CONE_SPOT` field
  already carries. Critically, nothing here is a shader pretending to be an object: the WANTS_MODEL
  test is "one solid part that currently reads as mush", and no solid part is drawn at all. The
  previous entry also rested on a 6-tick windup that does not exist - that trailing `6` in the
  registration is `barrierRestore` - and specced a `banner` bone the description never sized. A held
  instrument would be a nice first-person prop, but that is a hand-prop wishlist for a pass that does
  not exist yet, not an answer to the complaint. Cut deliberately, to keep this list all-real.
- **Dawnwell** (`dawnwell`, tier 2) - sixty hanging droplets is a particle problem and the swarm form
  is the right primitive; modelling them would mean sixty static meshes that cannot merge, split or
  catch light. The jet is liquid in motion and the ripples are a surface disturbance; neither has a
  silhouette to lose. Re-checked because the emblem is a WELL and a wellhead is masonry: no wellhead is
  drawn and none should be, because the fiction is water called out of the ground, not masonry built on
  it, and a stone rim would make a conjured spell read as a placed block.
