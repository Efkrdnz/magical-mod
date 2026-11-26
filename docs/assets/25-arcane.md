# Arcane & Class Utility - asset sheet

Arcane is the school of the diagram: a circle inscribed, a rule imposed, a promise that pays out later. Almost everything it does is notation rather than substance - a bearing frozen on someone else's head, a recorded position, a cut in the air, a field of inward-facing circles - and notation is exactly what `GlyphCirclePainter` and the band/planar kinds in `rendertype_glyph_ink.fsh` were built to draw. That is why most of this group stays shader, and the "Left as shader, deliberately" section at the bottom is longer than the asset list above it. The exceptions are the handful of places where the arcane school stops writing and starts *making*: a planted mineral, a carved control cross, a glass hourglass, a wall of ashlar, a porcelain figurine. Those five are nouns you could pick up, they stand still, and they are looked at for seconds at a time on terrain rather than sky - every condition under which additive glow fails at once. Five assets, two of them P0.

All five ride the eldritch school's Bedrock-geometry pipeline (`client/model/geo/GeoModelParser` + `GeoModelBaker`, loaded by `client/model/eldritch/EldritchModels`, posed procedurally by bone name). Box UV only; x as written, y negated, z as written; a rotated cube becomes its own part. Two pieces of shared plumbing are needed once and are listed under **Lodestone needle** - every other asset's **Wiring** refers back to it.

## Verdicts

| Skill | Id | Tier | Verdict | Asset |
|---|---|---|---|---|
| Living Bulwark | `living_bulwark` | 2 | NEEDS_MODEL | `living_bulwark.geo.json` (P0) |
| Arcanum Hare | `arcanum_hare` | 3 | NEEDS_MODEL | `arcanum_hare.geo.json` (P0) |
| Lodestone | `lodestone` | 0 | NEEDS_MODEL | `lodestone_needle.geo.json` (P1) |
| Puppet Sigil | `puppet_sigil` | 3 | NEEDS_MODEL | `puppet_cross.geo.json` (P1) |
| Echoes of Passage | `echoes_of_passage` | 4 | NEEDS_MODEL | `glass_hourglass.geo.json` (P1) |
| Arcane Snap | `arcane_snap` | 0 | SHADER_IS_RIGHT | - |
| Retrograde | `retrograde` | 1 | SHADER_IS_RIGHT | - |
| Arcane Exile | `arcane_exile` | 2 | SHADER_IS_RIGHT | - |
| Circle Arsenal | `circle_arsenal` | 4 | SHADER_IS_RIGHT | - |
| Iron Charge | `iron_charge` | 0 | SHADER_IS_RIGHT | - |
| Sunder Grip | `sunder_grip` | 1 | SHADER_IS_RIGHT | - |
| Arcane Grasp | `arcane_grasp` | 1 | SHADER_IS_RIGHT | - |
| Mana Bloom | `mana_bloom` | 2 | SHADER_IS_RIGHT | - |

---

### Living Bulwark (masonry over-suit with crenellated collar)
`src/main/resources/assets/magical/models/entity/arcane/living_bulwark.geo.json`
**Priority** P0 | **Kind** construct | **Skill** Living Bulwark (`living_bulwark`, tier 2)

Today this is the group's worst offender and the user's complaint in its purest form. `ClassPainters.livingBulwark` (ClassPainters.java:143, registered at 406) assembles a man from five boxes and a pentagon - two slab legs at half-extent 0.14, a slab torso, two slab arms placed half a block clear of centre with nothing joining them, a `prism(5)` head and a 7-plate `plateFan` mantle - about 60 quads, all `shard_body` with `Body.STONE`, every part but the head at flat `ColorRole.DIM`. It is drawn over the top of the live player model at melee range for 120 ticks with an enemy staring at it. There are no courses, no mortar, no seams and no self-shadow: the faux-facet term in `shard_body.fsh` is a noise function, not a normal map, and it cannot invent masonry. The mantle is seven coplanar sheets that become a line from the side. The javadoc describes fitted ashlar under a crenellated mantle; what is on screen is a cairn wearing a hat.

Stone is the archetype of matter, and this is stone at melee distance, standing still, for a long duration, being looked at by the one entity in the world most motivated to look at it. No motion to forgive the silhouette, no distance to hide the seams, and a design language made entirely of the small hard edges a fragment shader cannot fake. It is also the highest-leverage asset in the group, because it is the Warden's signature stance and it is on screen for whole fights.

Build the courses as real stacked boxes, not as texture: a torso of three boxes of visibly different heights (13x6x9, 13x5x9, 13x3x9) with a one-pixel step between them so the joint casts its own shadow, arms of two boxes each (4x7x4 over 4x5x4), legs of two each. Break the pattern at the shoulders with one long lintel box 15x2x9 that overhangs the torso by a pixel on each side. The head is a 9x8x9 flat-topped block with a 5x3x2 keystone wedge set into the brow face at inflate 0.1 so it stands proud. The collar is **eight** merlons, each a 3x4x3 box, two per side on a square 15x2x11 ring - eight axis-aligned merlons on a square collar rather than seven radial ones, because the loader's cubes are axis-aligned and a square crenellation reads more cleanly against Minecraft's own grid than a rotated fan does. The gaps between merlons are the entire silhouette and must be at least 2px wide. Knock one merlon short and chip one torso corner by a pixel: a bulwark that has never been hit is a garden ornament.

| | |
|---|---|
| Silhouette | Castle before person: a crenellated collar wider than the shoulders, a flat-topped head, square feet, no taper anywhere. The eight merlon gaps must survive at 20 blocks. Seen head-on by an enemy at 2-5 blocks, and in third person from behind by a caster standing in a doorway. |
| Size | 13 x 31 x 9 px = 0.8125 x 1.9375 x 0.5625 blocks; the merlon collar reaches 15px (0.9375 blocks) wide. Deliberately 1-2px proud of the vanilla player box on every axis, because the entity is snapped to `owner.position()` every tick and the stone must swallow the player model rather than z-fight with it. Rest pose standing, arms at the sides, feet together, +Z the caster's facing, pivot at the feet. |
| Bones | `root` > `torso` > (`head`, `mantle`, `arm_left`, `arm_right`), `root` > (`leg_left`, `leg_right`) |
| Animation | The existing `clamp(age/6)` uniform becomes a per-bone stagger so the wall builds course by course from the ground: legs, then `torso`, then arms, then `head`, then `mantle` last, each scaling on Y from 0 over about two ticks. After that almost nothing moves, and that is the point - an Immovable stance that sways is a lie about the mechanic. `mantle` takes the only recurring motion: the merlon ring turns 6 degrees about +Y and back over 6 ticks on each hit that refunds barrier, which makes the barrier gain visible without a number. `torso` leans 1-2 degrees toward whoever was just ejected and returns. Unplanted, the four limb bones copy the player's own limb angles so walking still reads; the sneak-planted mode freezes all four outright. |
| Texture | **128x128**, Box UV only - not 64x64. A 13x6x9 torso course alone claims a 44x15 patch and there are roughly twenty cubes including eight merlons, so 64x64 cannot pack it; this is the one asset in the group that needs the larger sheet. Fitted ashlar: hard-edged blocks of visibly different sizes, tight joints, a chipped corner or two, no rubble noise and no crystal facets. The renderer draws the body with `color = white \| alpha`, so every colour below must be painted in - nothing is tinted at runtime. `living_bulwark_glow.png` carries ONLY a hairline along the mortar seams and the brow keystone; every other pixel fully transparent. A wall that glows is a lantern, and the restraint here is load-bearing. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#7E7F9C` | DIM | The ashlar block faces - the broad mass of the model |
| `#9AA7B8` | BASE (registered skill colour, MagicContent line 183) | Mortar seams between courses, a thin line rather than a fill |
| `#BEC3FC` | BRIGHT | Lit top face of each merlon and the shoulder lintel course |
| `#E8E9FF` | HOT | The keystone wedge at the brow - the single near-white on the model and the only place the eye should land |
| `#04072C` | INK | Seam shadow, the recesses between the eight merlons, under the collar lip; this is where the daylight silhouette comes from |
| `#72E4FF` | ACCENT, `SchoolMaterial.ARCANE` variant 0 (the profile declares `.palette(3)`, so 3+1 wraps to 0) | A hairline in the brow keystone only; a cyan seam anywhere else turns the wall into a machine |

**Wiring** - Deletes `ClassPainters.livingBulwark` (ClassPainters.java:143) and its `CustomPainters.register("living_bulwark", ...)` line at 406; `Silhouette.custom("living_bulwark", 1.0F)` at LivingBulwarkSkill.java:151 becomes a model name on the stance entity, posed by bone name the way `EldritchConstructRenderer.creature()` does. The GROUND cast circle, the SLAM release and the CRACK_WEB / DUST / CRACKED_GLASS impact all stay. The entity already sits at `owner.position()` each tick, so no new sync is needed for placement; the barrier-refund tick is the one new thing that has to reach the client, for the mantle turn. Shares the loader widening and the `SpellEffectEntity` model+poser hook described under **Lodestone needle**.

---

### Arcanum Hare (glazed porcelain figurine, six crack shards)
`src/main/resources/assets/magical/models/entity/arcane/arcanum_hare.geo.json`
**Priority** P0 | **Kind** creature | **Skill** Arcanum Hare (`arcanum_hare`, tier 3)

The magic dog again in a different coat. `Silhouette.custom("arcanum_hare", 0.6F).forModes(1)` at ArcanumHareSkill.java:129 reaches `ClassPainters.arcanumHare` (line 298, registered at 410): roughly 140 quads of primitives - a `sphere(12,6)` torso, a `sphere(10,5)` head translated (0, 0.3, 0.28) away from it, two `column()` ears that are flat untapered 0.02-thick strips, and four `slab()` legs that never move. Two spheres, two strips and four boxes is a snowman. `PolymorphShellEntity` calls `victim.setInvisible(true)` (line 85), so this assembly is the only thing on screen; the head floats clear of the torso with nothing joining it, so from the side the hare has a visible gap in its neck. The six cracks - the entire counterplay of the skill - are one thin `ring(16, 0.12F)` of `Filament.VEIN` at radius 0.3 round the ankles, which reads as a puddle rather than as damage. Life is `max(20, duration) * clamp(120 / maxHealth, 0.3, 1.0)`: about 80 ticks for a 20 HP victim, so four seconds at close range, hopping in the open, with a real mob deleted from the screen.

A hare is a creature and a porcelain hare is a creature and an object at once, so it fails the triage twice over as a shader. It is the exact twin of `spirit_wolf`, the skill the user named by hand, and it fails for the identical reason: primitives assembled into an animal read as an assembly and never as an animal, because what makes an animal legible is the continuity of its outline and primitives have nothing but joins. Four seconds is short, but the comparison is against a vanilla mob model and it loses badly. It is also mechanically important - the shell is the only thing the enemy team can see of a transformed player, and the six cracks need to be countable on the body. **Whoever builds this should build `spirit_wolf` in the same session with the same glaze-and-coat treatment**, so the two class transformations read as one hand.

The body is ONE 7x6x9 box running haunch to shoulder, and the 5x5x5 head box is seated directly on its front-top face with no gap at all - the visible neck hole is the single worst thing about the current assembly and the fix is simply that the two boxes touch. Ears are two boxes each (2x4x1 with a 1x2x1 tip above) so they taper by a step, each rotated -25 degrees about X so they lie back along the skull; a rotated cube becomes its own part in the baker, which is expected and fine. Haunches are the largest single mass at 4x5x5 each and must visibly bulge past the body box - a hare is a coiled spring at rest. Forelegs are short 2x3x2 boxes tucked under the chest; the tail is a 2x2x2 box. Run a one-pixel mould seam down the spine and along the outside of each haunch as painted texture, not geometry: it is what makes it porcelain rather than alive. Six crack shards are six 2x2x1 boxes seated flush in the glaze at inflate -0.01 - three on the body, one per haunch, one on the skull - each on its own bone so it can kick out of alignment without a hole appearing behind it.

| | |
|---|---|
| Silhouette | Two raked ears and a bunched haunch, and nothing else is needed: at 20 blocks that outline is unmistakably rabbit and, because it is symmetrical and stiff-legged, unmistakably an ornament rather than a live animal. That double read is the whole joke of the skill. Seen from caster eye height at 5-15 blocks, side-on and mid-hop, because the shell hops away from whoever is nearest. |
| Size | 9 x 11 x 10 px = 0.5625 x 0.6875 x 0.625 blocks; the body proper is 6px (0.375 blocks) tall so it sits inside the entity's 0.6 x 0.6 box with only the ears allowed to overhang. Rest pose crouched, all four feet on the ground, nose on +Z, ears already rotated back 25 degrees in the rest file. |
| Bones | `root` > `body` > (`head` > (`ear_left`, `ear_right`), `foreleg_left`, `foreleg_right`, `haunch_left`, `haunch_right`, `tail`, `crack0`..`crack5`) |
| Animation | `root` carries the hop that `PolymorphShellEntity` already syncs as the HOP float (set to 1.0 on a hop, decayed 0.1 per tick, readable from the data tag as `"Hop"`): a launch that tips `body` nose-up 15 degrees with both haunches extending, a float, then a nose-down landing with the forelegs reaching first. `ear_left`/`ear_right` lag `root` by 2 ticks and swing wider the faster it moves - the ear lag is the single read of "harmless" and is worth more than every other motion on the model. `head` turns toward the nearest attacker between hops and holds. `tail` flicks on the landing tick. `crack0`..`crack5` are the counterplay made visible: `PolymorphShellEntity.effectValue()` already returns `cracks/MAX_CRACKS` as 0..1, so `crackN` rotates 2 degrees out of alignment for good once that value passes `(N+1)/6`, leaving a visibly broken figurine before the sixth shatters it. Six bones rather than six glow files, because the glow layer is a single static texture and cannot carry six states. |
| Texture | 64x64, Box UV only; about eighteen small cubes, which packs. Flat cream-white glaze with hard specular banding and a visible mould seam - a figurine, not an animal: no fur texture anywhere, no painted eyes beyond two dark dots, no pink. The renderer draws the body with `color = white \| alpha`, so the PNG carries all of it. `arcanum_hare_glow.png` carries ONLY the crackle veins radiating from the six shard positions; the glaze itself does not emit. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#FFFFFF` | HOT | Glaze specular banding along the skull, the spine and the tops of both haunches; porcelain's entire identity is a hard white highlight and this is where it lives |
| `#DCFFFF` | BRIGHT | Lit glaze across the flanks and the front of each ear |
| `#B8E8FF` | BASE (registered skill colour, MagicContent line 188) | Crackle veins spreading outward from each crack shard |
| `#9CC0E3` | DIM | Shaded underside, the inside of both ears, under the chin, the tail's far side |
| `#224873` | INK | The six crack lines themselves, the two eye dots, the painted mould seam down the spine and haunches |
| `#5FE0D0` | ACCENT, `SchoolMaterial.ARCANE` variant 2 (the profile declares `.palette(1)`) | A single thin glaze band round the neck join, which also hides the one seam the model cannot avoid |

**Wiring** - Deletes `ClassPainters.arcanumHare` (ClassPainters.java:298) and its `CustomPainters.register("arcanum_hare", ...)` line at 410; `Silhouette.custom("arcanum_hare", 0.6F).forModes(1)` at ArcanumHareSkill.java:129 becomes a model name on `PolymorphShellEntity`, which already syncs HOP as a float and CRACKS as an int and exposes both through `effectValue()` and the data tag, so the poser needs no new network work. The windup hex orb (`forModes(0)`), the HEX_CELLS sigil it hops on and the HEX_PULSE impact all stay shader; the VEIN waist ring is deleted along with the painter, since the crack bones replace it. Shares the loader widening and the `SpellEffectEntity` model+poser hook described under **Lodestone needle** - and pair this build with `spirit_wolf`, which is the identical fault in the same painter file.

---

### Lodestone needle (double-terminated magnetite spindle)
`src/main/resources/assets/magical/models/entity/arcane/lodestone_needle.geo.json`
**Priority** P1 | **Kind** prop | **Skill** Lodestone (`lodestone`, tier 0)

A lodestone is a mineral - the word names a rock - and the javadoc calls it a magnetite needle. What `LodestoneSkill.profile()` line 109 draws is `Silhouette.body(PRISM, Body.STONE, 6, 0.16F, 1.3F)`: a hexagonal post 0.32 blocks across and 1.3 tall with a faux-facet noise term on it, yawed by `ctx.seed*5.6`. No point at either end, no waist, no direction. It stands dead still in the open for `max(40, duration)` - at least 100 ticks - while the player deliberately watches arrows curve into it, which is the longest, most unforgiving look any Tier 0 skill gets. A glow that stands still is judged as an object.

Every condition that makes additive glow fail is present at once: no motion to forgive the silhouette, terrain rather than sky behind it, and the player's full attention for the whole duration. The pull field, the bend on each projectile and the swallow flash all stay shader - only the needle becomes matter.

A double-terminated magnetite spindle: a collar band at the waist with a stepped four-stage point rising from it and an identical point mirrored below. Build every taper as a stack of shrinking axis-aligned boxes - the loader accepts only Bedrock Box-UV cubes (`GeoModelParser` refuses per-face UV and models a cube as origin+size with an optional rotation), so there is no true chamfer and no lathe: **the step IS the taper**. Upper point from the collar top: 4x3x4, then 3x3x3, then 2x2x2, then a 1x1x1 tip, nine pixels in all; the lower point is the same four boxes mirrored. The collar is a 6x3x6 box with a second copy at inflate 0.1 to give it a hard proud rim, and that rim is the one edge separating the collar from the lobes. The six rune slots are painted on the collar texture, not modelled - six recessed cubes would cost six parts for two pixels of depth nobody sees at 8 blocks. The needle hangs in open air with nothing beneath it, so the underside of the lower tip must be finished.

| | |
|---|---|
| Silhouette | The outline alone must be a spindle - pointed at both ends with a visible pinch at the waist - and never a plain post. A hexagonal column and a hexagonal spindle are the same picture until the ends differ, so the stepped ends carry the entire read. Most often seen side-on at eye height from 6-12 blocks, standing perfectly still, while the player watches arrows bend into it. |
| Size | 6 x 21 x 6 px = 0.375 x 1.3125 x 0.375 blocks, split 9px upper point / 3px collar / 9px lower point. Rest pose: long axis on +Y with the upper point on +Y, bone pivots at the collar centre, which is the entity origin - the poser must be able to spin and tilt it about its middle, not about its feet. |
| Bones | `root` > (`spindle`, `collar`) |
| Animation | `root` carries a 0.04-block vertical bob on a slow sine and tilts up to 12 degrees toward whichever projectile is currently being bent, so the needle visibly aims at what it is eating. `spindle` (the eight lobe cubes) spins about +Y at a rate driven by the charges value already synced through `setValue(extra/6)`: slow at six charges, faster as they are spent, and turning the opposite way outright in the sneak repel mode - a needle reversing direction is the cheapest legible read of reversed polarity. `collar` counter-rotates about +Y at a fixed slow rate so the two turns visibly disagree. On the last charge `root` tips 30 degrees and scales to zero over 4 ticks; the renderer's own dissolve alpha handles the fade, so the scale is only there to make it fall rather than evaporate. |
| Texture | 64x64, Box UV only (the house standard - all three existing eldritch geo files declare `texture_width`/`height` 64). It must read as polished dark magnetite: near-black iron with a violet-blue sheen banded along the facets, not as arcane crystal and not as cobblestone; facet bands, no rubble noise. `EldritchConstructRenderer` draws the body with `color = white \| alpha`, so the model is NOT tinted by the palette at runtime - every hex below must be painted into the PNG by hand. `lodestone_needle_glow.png` carries ONLY the six painted collar rune slots and a one-pixel line down the leading edge of each lobe; every other pixel fully transparent, because `RenderType.eyes()` blends rather than adds and an opaque glow file flattens the whole needle into a lamp. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#6E7CE6` | BASE (registered skill colour, MagicContent line 122) | The collar band metal and the rune slot rims |
| `#9298FF` | BRIGHT | Lit facet faces of both lobes - the boxes catching the key light |
| `#BCBEFF` | HOT | The two point tips, the only near-white pixels on the model |
| `#5254CA` | DIM | Turned-away lobe faces and the magnetite body's shadow side |
| `#00005A` | INK | The seam between lobe and collar, the six painted rune slots, the underside of the lower tip |
| `#9AB8FF` | ACCENT, `SchoolMaterial.ARCANE` variant 1 | A cool secondary for the collar's inner face, if the artist wants two metals |

**Wiring** - Replaces `Silhouette.body(Form.PRISM, FxKinds.Body.STONE, 6, 0.16F, 1.3F)` at LodestoneSkill.java:109. The RUNE_THREAD ring filament, the HEX_CELLS / LENS_SPARKLE / HEX_PULSE impact and the AIM_SURFACE circle all stay. Two pieces of **shared plumbing**, needed once for this asset and the other four in this group:

1. `EldritchModels.FOLDER` is the hard-coded string `"models/entity/eldritch"` at EldritchModels.java:31, so it becomes a scan of `models/entity/**` (renaming the class `GeoModels`) or the file goes under the eldritch folder with a prefixed name - the former, since five assets need it.
2. `ProfileRendererShell` / `SpellEffectEntity` gain the model-name + bone-poser hook that `EldritchConstructEntity` / `EldritchConstructRenderer` already have (see `EldritchConstructRenderer.creature()`, which bakes, poses by bone name, draws `entityTranslucent` then `eyes`).

---

### Puppet control cross (five-peg bone yoke)
`src/main/resources/assets/magical/models/entity/arcane/puppet_cross.geo.json`
**Priority** P1 | **Kind** prop | **Skill** Puppet Sigil (`puppet_sigil`, tier 3)

`PuppetSigilSkill.profile()` line 171 declares five `Silhouette.filament(Form.LINK, Filament.THREAD_KNOTS, 5, 0.05F)` spans, all five starting from the single entity origin and ending at the victim, plus `Silhouette.body(CROSSED_BLADES, Body.BONE_IVORY, 2, 0.45F, 0.9F)` - which `BodyPainter` resolves to ONE tube of radius 0.099 and length 0.9 spinning about Z at 4 deg/tick. The behavior sets the entity's position every tick to `owner.getEyePosition() + look*0.9 - 0.2` on Y, so that tube rides 0.9 blocks in front of the caster's face for the whole duration. The five threads are the best thing in the skill and their origin undermines them: converging on one point, they read as a single frayed rope rather than five controls, and that point is occupied by a spinning ivory stick nobody will identify as anything. The design names a puppeteer; what is drawn is a stick, held at arm's length in front of the player's face.

The puppet itself is the victim - a real, fully modelled mob - so nothing needs authoring at that end. The matter is at the caster's end: the carved bar the five strings hang from. It is a noun you could pick up, the entity is already parked in front of the caster's eyes for the whole duration, and it is the single object that turns five glowing lines from a mess into "I am holding the controls". It also makes the filament fix possible for free, since five pegs give the threads five separate origins.

A marionette control bar in carved bone, built entirely from axis-aligned boxes because the loader takes nothing else: a long arm as a 10x2x2 cube running on X, a cross arm as a 2x2x8 cube running on Z, both lying in the same horizontal plane, and a 3x3x3 lashing cube at the crossing set to inflate 0.2 so it stands proud of both arms and reads as a cord wrap rather than a painted band. Five pegs stand on the top face as 1x3x1 cubes - one at each of the four arm ends and one at the crossing. Do not model drill holes; at 0.625 blocks across a one-pixel recess is invisible, so the hole is a dark two-pixel dot painted on each peg's top face and repeated in the glow map. There is no taper: the arms are constant section, and the read comes from the pegs breaking the outline, not from a profile curve.

| | |
|---|---|
| Silhouette | At 20 blocks the outline must be a cross with pins standing off it - that one image says "puppeteer" before anyone traces a thread. Read almost entirely in first person from just behind and above, hanging in front of the caster while the victim walks away down the aim line, so the top face and the five peg profiles carry the whole model and the underside is essentially never seen. |
| Size | 10 x 5 x 8 px = 0.625 x 0.3125 x 0.5 blocks; the bar is 2px of that 5 and the pegs the remaining 3. Rest pose: bar flat in the XZ plane, long arm on X, cross arm on Z, pegs standing on +Y (Blockbench +Y up as normal - the baker negates y on import). Pivot at the lashed crossing, which is the entity origin, already parked 0.9 blocks in front of the caster's eyes by the behavior. |
| Bones | `root` > `yoke` > (`peg0`, `peg1`, `peg2`, `peg3`, `peg4`) |
| Animation | `root` sits at the entity origin with a 0.03-block bob. `yoke` takes the caster's look yaw directly and pitches to the angle between the bar and the victim, so the bar is always aimed down the strings - that aiming is the whole animation and everything else is detail. Each `pegN` rotates 4 degrees about the arm's long axis on the tick its own thread pulls taut and springs back over 3 ticks, so walking the victim into a wall visibly loads the bar. On expiry `yoke` rolls 90 degrees about X and `root` scales to zero over 4 ticks. |
| Texture | 64x64, Box UV only; the whole model is eight small cubes, so it packs with room to spare. Old carved bone with a rune inlay, not glowing crystal: visible grain along each arm, one chipped tip. The renderer draws the body with `color = white \| alpha`, so the PNG carries every colour below - nothing is tinted at runtime. `puppet_cross_glow.png` carries ONLY the inlay line on the two top faces and the five peg-top dots; everything else fully transparent, or the bone stops being bone. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#EACEFF` | HOT | The bone of the bar itself, the broad lit top faces; bone should be the brightest thing on this model |
| `#C0A8FF` | BRIGHT | Worn edges along both arms and the peg tops where a hand has held it |
| `#9C8CFF` | BASE (registered skill colour, MagicContent line 125) | The rune inlay running the length of both top faces |
| `#8064E3` | DIM | Shaded underside of the bar and the inside of the lashing |
| `#060073` | INK | The five painted peg holes, the lashing seam, the contact shadow where each peg meets the bar |
| `#9AB8FF` | ACCENT, `SchoolMaterial.ARCANE` variant 1 | The cord of the lashing, so the wrap is a different material from the bone |

**Wiring** - Replaces `Silhouette.body(Form.CROSSED_BLADES, FxKinds.Body.BONE_IVORY, 2, 0.45F, 0.9F)` at PuppetSigilSkill.java:172. The behavior already parks the entity at `eye + look*0.9` every tick, so no placement work is needed. The five THREAD_KNOTS LINK filaments stay as they are and the model alone is the deliverable; moving their origins from the one entity origin to the five peg bones' world positions is a separate follow-up that needs the poser to expose baked bone transforms to `FilamentPainter`, and **the asset must not be blocked on it**. Shares the loader widening and the `SpellEffectEntity` model+poser hook described under **Lodestone needle**.

---

### Glass hourglass echo (framed, two-bulb sand readout)
`src/main/resources/assets/magical/models/entity/arcane/glass_hourglass.geo.json`
**Priority** P1 | **Kind** prop | **Skill** Echoes of Passage (`echoes_of_passage`, tier 4)

The javadoc says glass hourglass, the cast circle's emblem is HOURGLASS, and `EchoesOfPassageSkill.profile()` line 195 draws `Silhouette.body(PRISM, Body.GLASS, 4, 0.35F, 1.6F)` - a square fence post 0.7 across and 1.6 tall. Ten of them get planted along the player's own path and then stood among for seconds while the player decides when to fire the chain, so they are looked at squarely, from close, in numbers, standing still on terrain. A second bug doubles the ugliness: **neither silhouette carries `forModes`**, so the DASH_TRAIN ring and the post are both drawn on the controller AND on every child echo - the controller rides on the caster, so the player wears a glass post through their own torso for the whole recording, and every echo wears a halo it was never meant to have. And the mechanic is invisible: each echo knows its own index (`echo.setExtra(index)`, line 112) and its own age and shows neither, so the player cannot see which end of the fuse they are standing on.

An hourglass is the most literal kind of object in the triage - a noun you pick up - and this one is stationary, duplicated ten times, and deliberately walked among. It is also the rare case where the model earns its keep mechanically rather than cosmetically: sand height is a free, glanceable readout of an echo's age, which is precisely the information the skill withholds today. The recording halo, the detonation and the cracked-glass impact all stay shader; only the object becomes matter.

A blown-glass hourglass in a dark frame, stacked axis-aligned boxes because the loader accepts nothing else. From the ground up: an 11x2x11 base cap; a lower bulb as 9x3x9, 7x3x7, 5x2x5, 3x2x3; a 4x2x4 waist collar at inflate 0.15 so the pinch has a proud rim; an upper bulb as the same four boxes mirrored; a 9x2x9 top cap. The base cap is wider than the top so the thing looks like it can stand, which it always is. Four staves, each a 1x22x1 box, run the full height at the four corners of the square stack - four corner staves rather than three radial ones, because three at 120 degrees would need rotated cubes and four axis-aligned posts read more cleanly against Minecraft's own grid. The sand is two separate 3xNx3 boxes standing inside the two bulbs, not a painted layer on the glass, because their heights have to change independently.

| | |
|---|---|
| Silhouette | The outline alone must be an hourglass: two stepped cones nose to nose with capped ends and a two-pixel pinch. Nothing else in the mod has that outline, which is exactly why it is worth building. Seen from standing eye height at 3-12 blocks, most often when the player turns round to look back down their own path and count how many they have laid. |
| Size | 11 x 26 x 11 px = 0.6875 x 1.625 x 0.6875 blocks, within a pixel of the 0.7 x 1.6 the painter claims today. Rest pose standing upright, pivot at the centre of the base cap, +Z facing the direction the caster was looking when it was stamped. |
| Bones | `root` > `frame` > (`bulb_upper` > `sand_upper`, `bulb_lower` > `sand_lower`) |
| Animation | `root` rises 0.05 blocks and settles over 4 ticks on the stamp tick, so each echo announces itself as it is laid. `sand_upper` and `sand_lower` are the readout and must be two bones, not one: `sand_upper` scales down on Y from 1 to 0 across the recording window while `sand_lower` scales up from 0 to 1, so a glance down the path says which echo is oldest and therefore which end of the chain fires first - the index is already in `echo.setExtra(index)` and the age is `tickCount`, so no new sync is needed. `frame` turns 0.5 deg/tick about +Y, enough to be alive and not enough to look like it is flying. On the echo's own detonation tick `frame` drops 0.10 blocks and both bulb bones scale to zero over 3 ticks, so the glass is gone before the SHOCK_RING peaks rather than after. |
| Texture | 64x64, Box UV only; fourteen small cubes pack comfortably. It must read as blown glass in a dark frame and not as a purple crystal: a specular band down each bulb step, a thin dark contour at every silhouette edge, no facet noise. The model is drawn with `color = white \| alpha`, so the PNG carries all of it. `glass_hourglass_glow.png` carries ONLY the two sand columns and the waist pinch; the frame and the glass do not emit, which is what keeps it an object at midnight instead of a lamp. |

**Palette**

| Hex | Role | Where |
|---|---|---|
| `#C9A6FF` | BASE (registered skill colour, MagicContent line 126) | The glass body's tint, carried low across both bulbs |
| `#EDC2FF` | BRIGHT | Rim highlight down the leading edge of each bulb step and along the four staves |
| `#FFE8FF` | HOT | The two sand columns and the pixels at the waist pinch - the brightest thing on the model |
| `#AD7EE3` | DIM | The two end caps and the shaded rear faces of the staves |
| `#330673` | INK | Cap interiors, stave seams, the ring line at the waist collar; this is what gives the model a silhouette at noon, when the glass itself washes out |
| `#9AB8FF` | ACCENT, `SchoolMaterial.ARCANE` variant 1 | The dark frame metal, so the staves and caps are visibly not the same material as the glass |

**Wiring** - Replaces `Silhouette.body(Form.PRISM, FxKinds.Body.GLASS, 4, 0.35F, 1.6F)` at EchoesOfPassageSkill.java:195. While that line is being edited, fix the missing mode gates that are half of this skill's ugliness: the model belongs on `MODE_CHILD` only and the DASH_TRAIN ring on the controller only - today both silhouettes lack `forModes` and are drawn on both. Each echo already carries its index via `echo.setExtra(index)` at line 112, so the sand readout needs no new network work. The SLAM release and the whole detonation chain stay untouched. Shares the loader widening and the `SpellEffectEntity` model+poser hook described under **Lodestone needle**.

---

## Left as shader, deliberately

**Arcane Snap** (`arcane_snap`, tier 0) - Nothing here is matter. The skill is a hitscan compulsion - a bearing frozen on someone else's head - and what communicates it is the CLOCK_SPOKES mark pinned to the victim's facing, which is exactly what a shader is for: flat, oriented, resolution-independent, re-tinted for free. A modelled object would have to be a prop stuck to a hostile mob, and props stuck to hostile mobs read as loot, not as a status. There is still a real bug: `ArcaneSnapSkill.profile()` line 115 asks for `CROSSED_BLADES` and `BodyPainter` (BodyPainter.java:36-40) emits ONE `FxMesh.tube()` at radius 0.048 and length 2.0, so the form name is a lie in the source and a 2-block glass rod 5cm thick spins where the compulsion landed. The fix is a code change, not an asset: delete the body silhouette so the skill stops pretending to have a solid part, and extend the CLOCK_SPOKES life so the lock is legible for its whole duration.

**Retrograde** (`retrograde`, tier 1) - A rewind is time, and time has no surface. The whole skill is an inscription on the ground and a promise that pays out 60 ticks later; the only two things that need to be visible are the glyph and the RIPPLES mark at the 6-block record radius, and both are already the correct medium. Nothing here could be picked up, and a modelled object standing in the circle would give the spell a body it does not have. The one improvement worth making is also not an asset: the snapshot positions are recorded and never shown, so a faint ghost mark at each recorded spot during the 60-tick wait would make the payout legible - and a mark is a shader.

**Arcane Exile** (`arcane_exile`, tier 2) - The textbook case for keeping the shader: a wound in the air. A rift is defined by what is missing from it, and the one thing polygons cannot do is be absent - a modelled portal is a ring of geometry with a texture in the hole, which is why every modelled portal in every game looks like a mirror on a stick. `Rift.GLITCH_CUT` over `RiftInterior.VOID_BLACK` already does the only correct thing, which is to cut the image rather than add to it. If it needs work it needs shader work, not art.

**Circle Arsenal** (`circle_arsenal`, tier 4) - A magic circle is light on a plane by definition, and a hundred of them are a hundred lights. There is no object here to model: the lang line promises inward-facing circles that fire reduced-power copies of owned offensive skills, and `MagicBarrageFieldEntity` and its renderer agree - nothing mentions a blade, a hilt or a rack, so modelling a floating armoury would be inventing a different skill. The real fault is the render type, not the geometry: `MagicBarrageFieldRenderer` fetches its buffers from `RenderType.lightning()` at lines 47 and 68 - the only two buffer fetches in the file - which writes depth and adds, the exact pair of faults the subspace dome was rebuilt to escape. From inside, a hundred additive circles plus a 10-band shell wash the sky and water and glass vanish behind them; in daylight the field clips toward white and loses its purple. The fix is the subspace boundary's fix done again: a premultiplied, colour-write-only pass that darkens rather than adds, with culling deciding near wall from far. Shader work with no art in it. **The same ruling covers the cast-circle system generally**: `GlyphCirclePainter` plus `rendertype_glyph_ink.fsh` resolve band and planar kinds analytically against an emblem SDF atlas, which is what lets 118 skills each get a distinct sigil from one `CircleScript` line, keeps the runes sharp from half a block to forty, and re-tints the whole circle from the derived `Palette` for free. Baking those as meshes would mean 118 flat models, aliasing on every rune at distance, and a re-export per palette change. Circles are the one place where the shader is not approximating matter - it is the correct medium, and the asset backlog must not touch it.

**Iron Charge** (`iron_charge`, tier 0) - Downgraded from the previous pass's WANTS_MODEL, and the clearest false positive in the group. A ram-wedge is conjured force at the chest, not a noun anyone could pick up, and it exists for 6 ticks - about three frames at the speed the camera is moving - which is precisely the window in which a model cannot be read and a bright directional smear can. Authoring a four-bone plate with a fold animation for three frames on a Tier 0 skill is exactly the backlog inflation to avoid. The complaint is real but its cause is one wrong enum: the profile asks for `CROSSED_BLADES` on a FILAMENT and `FilamentPainter` (lines 38-44) treats that identically to TUBE, so the javadoc's wedge is drawn as a cylinder the caster looks straight down the axis of. Fix in code - either give `FilamentPainter` a genuine wedge mesh behind the `CROSSED_BLADES` case, or swap the silhouette to a Field `CONE_SPOT` whose apex points down the travel axis and whose lit leading edge is a shader term. Either way the SPARK_STREAK trail and the SHOCK_RING remain what actually sells the dash.

**Sunder Grip** (`sunder_grip`, tier 1) - The only matter in this skill is the victim's own weapon, and that is already real geometry: `WrenchedItemRenderer` line 43 calls `getItemRenderer().renderStatic(stack, ItemDisplayContext.GROUND, ...)`, which is the best possible asset because it is whatever the victim was actually holding and no authored model could cover that set. Everything else is force: a bore of coiled energy is a helix, and a helix is the case a shader handles best because the strand count is a parameter rather than a mesh. Modelling a clamp would put a tool in the caster's hand that the skill does not have - the coil is the clamp.

**Arcane Grasp** (`arcane_grasp`, tier 1) - No asset should be authored here, and this is still one of the two worst-looking entries in the group; the two are not in tension. The grip itself is force bending light, and `Lens.REFRACTION_BUBBLE` is the correct medium for that; a modelled spectral hand would turn a telekinetic grip into a summoned limb, which is a different skill. The lifted rock IS matter, but its asset already exists and ships with the game: the BlockState that was torn out. Today `ClassPainters.arcaneGrasp` (line 282) emits ONE `FxMesh.slab()` at 0.45 x 0.90 x 0.45 in flat DIM grey when `ctx.data` carries the `"Rock"` flag - the player watched a specific block with a specific texture leave the world and got a grey box back, which does not look like a bad model, it looks like a bug. The fix is a few lines of `BlockRenderDispatcher`: sync the lifted BlockState (the Rock flag proves there is a data slot to widen) and render that block's own model inside the bubble exactly as a falling block does. Authoring a Blockbench rock here would be doing worse work than vanilla does for free.

**Mana Bloom** (`mana_bloom`, tier 2) - The name says flower and the design says otherwise, and the design is right: the javadoc calls it a bud of raw mana, not a plant. What is depicted is gathering pressure that pays out - a `CHARGE_SPHERE` swelling while everything nearby is dragged into it. That is force with a radius, which a shader renders better than geometry: the sphere grows continuously, the drag shows as a gradient, the payout is a flash. Modelling petals would fix the silhouette of a thing that is not supposed to have one, and would nail the visual to a fixed size when the whole point is that radius and timing both move with sneak and with tuning. The 14-mote PETAL swarm on the 1.6-block ring is already doing the flower's work without committing to a mesh.
