# Primordial remake: Doom, Genesis, Dawn, Sunder, The Deep, Before

**Status:** design for approval, 2026-10-04. Nothing is implemented yet. This supersedes the visuals and terrain of the first build of these six skills. The 2026-09-30 primordial kit spec covers the six *old* catastrophes, which were deleted, and does not apply.

## 0. What is there now, and why it fails

There are six skills (`MagicContent.DOOM` .. `BEFORE`, layer -5, command-only) and a working perk system (`SkillPerk`, `SkillPerks`, `SetSkillPerkPayload`, the codex perk row). All six share one controller, `entity/primordial/PrimordialEntity` (380 lines), and one renderer, `client/renderer/primordial/PrimordialRenderer` (165 lines).

| Problem | Where | Effect in game |
|---|---|---|
| Terrain is a raster scan: a cursor walks a square from one corner to the other, one layer at a time, capped at 384 edits a tick | `PrimordialEntity.terrain` | Destruction crawls across the area from one side to the other, unrelated to what is drawn |
| Every visual is a flat-coloured ring, cone, globe or ribbon on `ApexSkyRenderType`, using the Last Hour's fill texture | `PrimordialRenderer` | Untextured, unlit plastic shapes. No light, no shading, no matter |
| No client effects beyond one `ApexQuake` shake at release | | No screen response at all |
| The caster is rooted by `teleportTo` every omen tick | `tick()` | Rubber-banding |
| Bodies are lifted by `teleportTo` every tick (Genesis, Sunder) | `genesis`, `sunder` | Players stutter. The server cannot move a player smoothly; the rule in CLAUDE.md is that the client moves its own player |
| One switch per kind for every rule, render path and terrain path | | Every skill is half-built, and none can be improved without touching the other five |
| The caster can fall into their own Doom hole, or drown in their own sea | | The caster is not actually safe |
| No way to see a skill cast at yourself | | You cannot test what a victim experiences |

**What is kept:**
- the six names, ids, perk ids and lang keys, so saves and the codex stay valid
- `PrimordialDamage` and its damage type
- `PrimordialUnnaming` (the query for Before)
- the perk system and its UI
- `ApexService` admission and counters

## 1. Rules shared by all six

### 1.1 A normal cooldown
- **No special currency.** Each skill has an ordinary skill cooldown, set once the cast is admitted and aimed.
- **Cooldowns:** Doom 3600 ticks, Before 3600, the other four 2400.
- **Mana:** the cost stays at most of the pool (`PrimordialRules.manaCost`).
- **Resetting:**
  - `/magical refill` clears every cooldown and refills mana and barrier.
  - `/magical apex clear` ends every live catastrophe, because `ApexService` allows one live cast per caster.
  - `magical-debug skill magical:<id>` casts with the cooldown and the price waived.

### 1.2 The caster is untouchable by their own cast
- **No damage or harm.** The caster is exempt from all damage, status, drowning, burning and unnaming (`exempts` already covers damage).
- **No terrain death.** If their own terrain edit removes the ground under them (a Doom hole, a Sunder chasm), they are held: slow fall, and fall damage from their own cast is cancelled. A Deep sea gives them no drowning and no drag.
- **No movement.** Their own Genesis or Sunder slab is not moved under them unless they stand on it. If they do, it carries them smoothly.
- **Screen:** they get the world visuals and a light rumble, and none of the screen corruption (section 3). The caster watches the law; the victims suffer it.
- **The root during the omen** uses two transient attribute modifiers (movement speed -100%, jump strength 0), removed when the omen ends, the cast ends, or the caster logs out. The per-tick `teleportTo` goes.
- **Allies** are spared through the existing `SkillTargets.isOwnedBy` and the acquittal rules.

### 1.3 A scenario: the cast aimed at you
`/magical-debug scenario primordial <skill> [perk] [distance]` (default distance 24) spawns the real controller as though somebody else cast it at you:
- **Aim:** the aim point is `distance` blocks ahead of you on the ground (Doom's star above you, Before's dome centred on you).
- **Not exempt:** you are not exempt. You take the damage, the movement, the drowning, the unnaming and the full screen effects.
- **Free:** no omen root, no mana, no cooldown, no admission limit.
- **Your stats:** default tuning, or your own tuning for that skill if you own it, so tuning can be judged from the receiving end.
- **Terrain:** the mode is the world default, so it can be watched destroying ground. `apex terrain cosmetic` first gives a harmless run.

`ApexCast` needs a `ServerPlayer` caster for terrain permission. The scenario passes you as the caster with a `scenario` flag that leaves you out of the exempt list and skips the root.

### 1.4 Terrain changes smoothly from the centre outward
This replaces the raster scan. It is the most important engineering change.

1. **Every edit has a due tick from the same pure function the renderer uses** to draw the front: a Doom sphere's radius at time t, Genesis's height of each column at t, the Deep's drain line at t. A cell is due when the visible front reaches it.
2. **The cell plan is built off the server thread at cast start** (`ApexService.prepare`, as Event Horizon does). It is geometric only: packed positions plus a due tick, sorted by due tick. Block states are read on the server thread when each cell is applied, and air is skipped.
3. **Each tick, cells are applied in due order against a time budget, not a block count.** The budget is `primordialMillisPerTick`, default 6 ms per cast, with the global apex token bucket still applied. Flags are `UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE | UPDATE_SUPPRESS_DROPS`: no neighbour updates, no drops, client packets batched per section by vanilla.
4. **Falling behind never reorders.** If the server is slow the wave grows more slowly, but always from the centre outward and never in a sweep.
5. **The renderer hides the gap.** Every skill draws an opaque or dense front at the true front position (the void shell, the dust curtain, the water surface, the clay flash), so blocks that are a few ticks late are behind something.
6. **Moved masses** (the Sunder slab, the Archipelago islands) are not rewritten every tick:
   - Each client bakes the mass into one vertex buffer from its own copy of the world while the cut is opening (20 ticks of lead).
   - The server records the blocks, removes them under the mesh, and the mesh is drawn moving.
   - When the mesh lands, the server writes the blocks at the new place.
   - It costs two waves of edits, both hidden by the mesh.
7. **The rest is unchanged:**
   - LASTING, BORROWED and COSMETIC behave as before.
   - Placed matter drops nothing (`ApexMatter`).
   - Held cells are never touched.
   - Protection mods still veto through `BreakEvent`.
   - The ledger cap rises to `TERRAIN_CAP`.

**Tests:**
- `PrimordialFrontTest` holds that, for every kind and perk, due ticks never decrease with distance from the front's origin (no sweep).
- An `apex_perf` game test holds the slowest tick of a Doom erasure under 15 ms.

### 1.5 Players are moved by their own client
The server cannot give a player a velocity (CLAUDE.md, Space laws, Event Horizon). A new `client/apex/PrimordialClient`:
- carries the local player on a rising Genesis slope or a lifted Sunder slab
- applies the Deep's current and buoyancy
- drives Still Water's refusal to rise

Mobs are moved by the server as they are now. `teleportTo` is not used on bodies.

### 1.6 Code layout
- `entity/primordial/PrimordialEntity` becomes a thin base. It owns:
  - the timeline (omen, law, aftermath) and admission
  - the caster hold and the root modifiers
  - scenario mode and exemption
  - the per-kind `Law`
- `magic/primordial/law/` holds one server class per skill: `DoomLaw`, `GenesisLaw`, `DawnLaw`, `SunderLaw`, `DeepLaw`, `BeforeLaw`. Each has rules for bodies, a cell planner and perk handling.
- `magic/primordial/shape/` holds pure geometry per skill (`Doom`, `Genesis`, `Dawn`, `Sunder`, `Deep`, `Before`), so the server, the renderer, the client mover and the screen effects all read one function of time.
- `client/renderer/primordial/` holds one renderer per skill behind a dispatcher. Shared pieces go in `PrimordialMesh` (rings, shells, ribbons and billboards turned to the eye, as in `ConfluenceRenderer.Painter`).
- `client/fx/primordial/` holds the screen effects and audio (section 3).
- Each file stays under 400 lines.

## 2. The six skills: rules and look

**Common language.** Each Primordial owns one optical instrument nothing else in the mod uses:
- a perfect black (Doom)
- the light of a star surface (Dawn)
- the earth itself moving (Genesis, Sunder)
- a sea surface you can stand under (The Deep)
- the absence of colour (Before)

Everything glowing is judged at midnight. Every shader writes through `DeferredWorldShaders.buffer` for Iris. Particle matter comes from vanilla particles and the mod's tinted sprites, as the accent layer does.

### 2.1 Doom: the first ending (Doom violet `#D8BFEE` on black)

**Law:**
1. **Omen (6 s).** A pinprick of black opens 160 blocks over the aim point.
2. **Descent (20 s).**
   - The star falls on an ease-in curve: slow, then terrible. Its shadow on the ground sharpens and darkens as it comes.
   - Bodies under the shadow are marked: an ink ring under the feet, visible to them.
3. **Impact.** The star touches the ground. Everything inside the erasure radius (40 at Size 0) takes `doomSlice` of max health as true damage, and no totem saves them.
4. **Erasure.** A sphere of nothing grows from the impact point to the radius in about 2.5 seconds. Every block inside becomes air down to the world floor beneath the core, leaving a clean spherical wound and a shaft at the heart.
5. **Aftermath.** For 20 seconds the wound's surfaces wear the void lining (below), which then fades to scorched deepslate and blackstone along the rim. Nothing burns; this is an ending.

**Look:**
- **The star:**
  - A true-black sphere that writes depth, so it occludes.
  - Around it, a thin photon ring in white-violet and two accretion arcs sheared by speed, with rotating dust lanes.
  - Its rim bends a screen-locked starfield, reusing the Nebula Veil's screen sampling: the space round the star looks pulled toward it.
  - As it nears the ground, ground dust and loose blocks rise toward it as client-side fragments: small block cubes in their own textures that spiral up and vanish into the black.
- **The shadow:**
  - A ground decal (`rendertype_doom_shadow`): a disc of ink with crawling fractal edges that gains opacity as the star nears.
  - Inside it, grass desaturates on the client (a colour multiply in the decal).
- **The impact:**
  - A one-frame white disc, then the screen inverts for 2 ticks (section 3).
  - A shockwave ring of dust (`POOF` and tinted `WISP`) runs out across the ground to twice the radius.
- **The erasure front:**
  - The growing sphere is drawn as an opaque void shell (`rendertype_doom_void`): the deep starfield from the Nebula Veil seen through a hole in the world, rimmed by a hot violet seam.
  - Because the shell is opaque and writes depth, blocks not yet removed behind it are hidden, which is section 1.4.5 in practice.
- **The wound:** the void lining is a shader on a mesh that follows the sphere's inside, fading over 20 seconds.

**Screen and audio (victims):**
- *Approach:* vignette closes in, the world desaturates toward the shadow, chromatic split grows, and a low heartbeat syncs to the descent curve.
- *Impact:* invert, a hard shake impulse, and a 1-second audio duck to near silence, then a long roar.
- *Inside the shadow at impact (if they survive):* 3 seconds of heavy corruption.

**Perks:**
- **Patient:** 60-second descent, radius x1.6, and the star is visible from the whole dimension (a sky-anchored draw).
- **Seed:**
  - The star hangs over one marked body and follows it until the last 3 seconds, radius x0.35.
  - If the body dies first, the star falls where it died.
  - The mark is a slowly turning violet sigil over their head, seen by everyone.
- **Starfall:** seven small stars (radius 10 each) fall one after another, 30 ticks apart, around the aim point, each with its own shadow, erasure and invert.

### 2.2 Genesis: the first land (moss and stone `#D5E8C7`)

**Law:**
1. **The ground cracks.** Over the 6-second omen, cracks run outward through the radius (crack overlays on the surface, `ApexCracks`). A low rumble rises.
2. **The rise (30 s).**
   - Every column grows at once, toward the height of a ridged, multi-peaked mountain from the pure `Genesis.height(x, z)` (base radius 40, main peak 90 at Size 0).
   - Growth eases: fast early, slow at the peak.
   - Because every column grows together, the mountain rises as one body, never side to side.
   - Rock is laid in strata by height: deepslate, then tuff and andesite, then stone, then calcite seams, with a snow cap above 75%.
   - The surface is regrown with grass and moss at the end of the rise.
3. **Bodies:**
   - A body on the rising surface is carried: smoothly, by its own client, or by the server for mobs.
   - A body the rock rises into (under an overhang, inside a cave) is entombed: true damage every second and pushed toward the nearest open cell.
4. **Aftermath.** A ring of light runs down the finished slopes. The mountain stays.

**Look:**
- **Dust:**
  - A rising dust curtain all round the foot of the mountain: dense, tinted to the ground's own colour, drawn as billboarded smoke sheets plus `DUST_PLUME` particles.
  - Scree: crumbs of the actual rising blocks (`BlockParticleOption`) falling down every steep face as it climbs.
- **Light:** on the peak, a slowly turning ribbon aurora in moss-gold, the first life. It lasts the rise and falls away.
- **Ahead of the rise:** the surface cracks glow faintly green and then split.

**Screen:**
- A continuous rumble shake scaled by distance, and a slow tilt for anyone standing on a slope.
- Dust grain on screen while inside the curtain.
- No colour corruption: Genesis is creation, not unmaking.

**Perks:**
- **Spire:**
  - One needle of deepslate and basalt with an obsidian tip, rising to the build limit, radius x0.2, in 8 seconds.
  - Whatever stands at its tip is impaled (held at the tip, taking damage) until the needle stops.
- **Archipelago:**
  - About a dozen discs of ground (radius 6 to 10) tear loose and rise 30 to 60 blocks.
  - Each is a baked mesh (1.4.6), hanging and slowly bobbing, with soil and roots raining off its underside.
  - When the law ends they are written as floating islands, leaving pits below.
- **Wildwood:**
  - No stone. Giant trees (3x3 trunks, branching, leaf crowns) grow from 20 hashed spots across the radius, all together.
  - Roots break the surface and bind (rooted: no movement and no jump for 1 second, renewed while standing on roots).
  - Falling leaves blind.

### 2.3 Dawn: the first light (sun gold `#FFF0C5`)

**Law:**
1. **The rise.** A second sun rises out of the aim point and climbs over 40 seconds, from the ground to 120 blocks up.
2. **Exposure.** Every body with a clear line to the sun's disc gains Exposure each tick. Exposure means ignition, then rising true damage.
3. **Shade.** Shade is the only shelter, and the light eats shade:
   - Every surface block in the radius that is lit is burned along a heat ramp (grass, then dirt, then coarse dirt, then magma, then basalt, then air for soft blocks; stone to blackstone to magma), through `ApexSurface.burnColumn`-style rules.
   - Blocks that cast shade on a sheltered body are eaten top-down, at most 4 blocks a second per shelter.
   - Shelters therefore shrink.
4. **Ordering.** The lit set is recomputed in rings around the sun's foot (so the burn follows the sunrise outward), not by a scan.

**Look:**
- **The sun** (`rendertype_dawn_sun`):
  - A disc with limb darkening, boiling granulation and rotating sunspots.
  - A corona of slow streamers (additive billboard fan, 24 streamers, noise-animated).
  - Light shafts down to the ground through the dust.
- **The land:**
  - Lit ground glows orange as it burns: an emissive ground decal over the burning cells, fading as they cool to basalt.
  - Rising heat haze over burning ground (the existing lens-warp `HEAT_HAZE` billboards).
  - Embers and `FLAME` particles drift upward.
  - The sky colour around shifts to dawn gold (client fog and sky tint).

**Screen:**
- *Looking toward the sun:* lens flare (screen-space ghosts along the sun-to-centre line) and whiteout bloom, scaled by how much of the sun is visible (a client raycast).
- *In the sun's line:* the screen edge burns orange and a heat shimmer distorts.
- *In shade:* nothing but an amber cast.

**Perks:**
- **Noon:** the sun stands overhead from the start, so shadows are short and only roofs help. Radius x0.7, 25 seconds.
- **Long Dusk:** the sun crosses low along the horizon, east to west, for 3x the duration. Long shadows. It eats walls side-on, burning tunnels through buildings in the sun's direction.
- **Black Sun:**
  - The inverse: a black disc with a white corona.
  - Shade burns and light is shelter: caves and interiors become death.
  - The screen inverts colour when in shade.

### 2.4 Sunder: the first parting (rock and seam white `#E4C9AE`)

**Law:**
1. **The cut.** Through the omen, the caster's gaze draws a line up to 200 blocks long. A white-hot line descends from the sky onto it, then cuts down.
2. **The chasm.**
   - Along the line, a chasm 6 wide opens down to deepslate, splitting apart from the line's centre toward both ends.
   - Edits are front-ordered from the centre, and molten rims are left on both walls for the aftermath.
3. **The lift.** The ground on the far side (a slab 100 long by 50 deep, surface to 14 below) tears loose and rises 40 blocks in 3 seconds, as a baked mesh (1.4.6). It hangs for 20 seconds with a slight tilt and sway.
   - Bodies on the slab are carried with it.
   - Bodies under it in the hole take nothing, but the hole is open air.
4. **The fall.** The slab drops back in 1 second.
   - Every body caught under it when it lands takes the crash damage.
   - The slab is written back one block lower, cracked (cracked variants, scattered rubble).
   - A ground shock runs outward.

**Look:**
- **The cut:** a thin vertical plane of white light (`rendertype_sunder_seam`), the brightest line in the game, with sparks streaming from where it bites the ground.
- **The chasm walls:** a molten seam that cools from white to orange to dark over 20 seconds.
- **The slab:**
  - Seen from below, its underside is raw rock (the mesh includes the bottom faces).
  - Dirt and stones pour off its edges as falling particles, and dust waterfalls stream from its rim the whole time it hangs.
- **The crash:** a dust ring out to 60 blocks, rubble chunks flung as client fragments, and cracks across the rim.

**Screen:**
- Near the cut, horizontal screen-tear slices: rows of the image offset sideways, the world split.
- A hard shake on the lift and on the crash.
- While on the slab, a slow camera sway with the slab.

**Perks:**
- **Ring:** the cut is a circle round the caster (radius 30). The inside, carrying the caster, is the slab, and it rises as their own island.
- **Cross:** two cuts at right angles. The four quarters lift one after another, 2 seconds apart, and fall in the same order.
- **Severance:** the far side sinks 32 blocks instead of rising, and never comes back: a lasting cliff with a molten face.

### 2.5 The Deep: the first sea (deep teal `#BCD8E8`, abyss `#0B2A35`)

**Law:**
1. **The rise.** Water wells up out of the ground across radius 120 and rises to 24 blocks above the aim point's surface over 8 seconds.
   - The sea is rendered and simulated, not placed: 120 x 120 x 24 is over a million source blocks.
   - A body below the sea surface inside the radius is in the sea.
2. **In the sea:**
   - Drag and buoyancy (the client for players, the server for mobs).
   - Air drains as underwater.
   - A current pulls toward the centre and down.
   - Fire is put out.
   - Water Breathing stops the drowning, but not the teeth.
3. **The teeth.** Every 2 seconds, one drowning or submerged victim in the deepest third is struck from below: a ring of pale spikes closes on them, for true damage.
4. **The drain.** Over the last 10 seconds the sea drains, from the rim inward. As the waterline passes, the loose surface (sand, gravel, dirt, plants) is scoured toward the centre: removed at the rim and deposited in a basin at the heart (front-ordered from the rim inward).

**Look:**
- **The sea surface** (`rendertype_deep_surface`):
  - A tessellated disc with Gerstner waves, a deep-to-shallow colour gradient by the ground depth under it, a foam rim at the edge, specular glints and screen-locked caustic shimmer.
  - From below it is a bright rippling ceiling (Snell's window approximated by a brighter disc above the viewer).
- **The sea's side wall:** a curtain of water at the rim, with spray particles.
- **Under the surface:**
  - Vertical light shafts, drifting particulate, and rising bubbles from the ground.
  - A colossal serpent silhouette circling slowly beneath the surface: a dark ribbon mesh, never fully seen.
- **The teeth:** a ring of white bone spikes punching up around the victim, with a dark bloom of water.

**Screen (camera inside the sea):**
- Teal fog and colour.
- Wobble distortion and caustic light patterns over the view.
- Muffled audio (a duck of the non-ambient categories) and the bubbles' tone.

**Perks:**
- **Brine Wall:**
  - No standing sea. One wave 40 tall with a curling crest runs out from the caster to radius 150 in 10 seconds.
  - It carries bodies with it (strongly), scours the ground as it passes (front-ordered), and leaves wet, flattened land.
  - The wave is a mesh with a foam crest and spray sheets.
- **Still Water:**
  - A flat mirror sea: no current and no waves.
  - The surface reflects the sky as a screen-locked mirror.
  - Anything under it cannot rise: upward speed is clamped to sinking.
- **Undertow:**
  - No sea above. The ground itself turns to water in spreading channels (a reaction-diffusion pattern from the pure core), and bodies drop through into a rendered abyss.
  - Real blocks are removed along the channels.

### 2.6 Before: the world before names (ash white `#E0DFDB`)

**Law:**
1. **The dome.** A pale dome of radius 100 for 60 seconds.
2. **First Clay.** A transmutation front runs from the centre to the rim in 4 seconds. Every block that is not a block entity becomes First Clay, a new block (below). Front-ordered, so the world turns grey in a widening circle.
3. **Unnaming.** Every body inside except the caster is unnamed (`PrimordialUnnaming`, kept):
   - effects are stripped, enchantments silent and passives off
   - no skill can be cast
   - mana and barrier do not regenerate
4. **Return.** When the law ends, LASTING keeps the clay and BORROWED gives the world back with the same front, rim inward.

**First Clay** (`magical:first_clay`):
- **Texture:** pale, faintly warm grey and smooth, with hairline seams where names used to be: a generated texture, `scripts/first-clay-art.py`.
- **Properties:** stone hardness, drops nothing (placed matter).
- **Name:** its item tooltip has no name.

**Look:**
- **The dome shell** (`rendertype_before_shell`): nearly invisible, a faint grey film whose surface slowly scrolls with half-erased glyphs (the `SigilSprites` vocabulary, unreadable), and an edge where colour visibly stops.
- **The transmutation front:**
  - Each block flashes white as it turns.
  - A thin ring of light sweeps outward along the ground.
  - Ash-grey motes rise from the clay.
- **Names on bodies:** inside the dome, name tags and the HUD's skill names are drawn scrambled (the existing CORRUPTED name style).

**Screen (victims inside):**
- The full corruption pass:
  - colour drained to monochrome with a faint warm tint
  - film grain
  - RGB split
  - occasional block-glitch tiles (screen squares displaced or frozen for a few frames)
  - scanline tearing on damage
- Sound: everything below a hum at 30% volume.
- **The caster:** sees the world grey (the blocks really are grey) with no corruption.

**Perks:**
- **Silence:** no blocks change, radius x2. Only the unnaming and the screen corruption.
- **First Clay:** while the law holds, the caster sneaks and looks to raise clay along their gaze, a pillar at a time (bounded by the cast's cap). The clay is theirs to shape.
- **Unmade:** radius x0.5. When the law ends, the clay crumbles to air from the rim inward, as a sand-like fall of grey particles.

## 3. Client screen effects

A new layer the mod does not have yet: one post-processing pass over the finished frame.

- **The pass:**
  - `assets/magical/post_effect/primordial.json` with one program, `shaders/post/primordial.fsh`.
  - Every effect is a uniform with a strength from 0 to 1: desaturate, tint, vignette, chromatic split, invert, whiteout bloom, flare ghosts, tear slices, block glitch, grain, wobble and caustics.
  - All at zero means the pass is skipped, so there is no cost when no Primordial is near.
- **The driver** (`client/fx/primordial/PrimordialScreen`):
  - Each frame it sums the contributions of every live Primordial controller the client can see, computed from synced state and the camera. Nothing extra is sent over the network.
  - For example: distance to Doom's shadow, whether the camera is under the Deep's surface, inside Before's dome, or how much of Dawn's sun is visible.
  - Contributions ease in and out over a few ticks so nothing pops.
  - The local player's own casts contribute only a rumble (1.2).
- **The camera** (`PrimordialCamera`, on `ViewportEvent.ComputeCameraAngles`):
  - A continuous noise rumble (Genesis rise, Sunder hang) plus decaying impulses (impact, lift, crash).
  - The existing `FirstPersonEffects` shake is kept for the server-sent impulses.
  - The FOV pulses at impacts (`ComputeFov`).
- **Fog and sky:** `ViewportEvent.ComputeFogColor` and `RenderFog` for the Deep's underwater fog, Doom's darkened sky under the shadow and Dawn's golden air.
- **Audio:**
  - New sounds synthesized by `scripts/synth-primordial.py`:
    - Doom: drone, heartbeat, impact
    - Genesis: rumble
    - Dawn: sun hum
    - Sunder: the cut's shriek and the crash
    - The Deep: the sea's roar
    - Before: a hum
  - A duck that lowers the master category on impact and inside Before, through a sound-engine volume scale restored every frame.
- **Iris:** with a shader pack active the post pass is not run (IrisCompat already detects packs). It falls back to full-screen overlay quads on the existing `fp_overlay` type for tint, vignette and flash, so the effects degrade rather than break.
- **Settings:** a client config toggle `primordialScreenEffects` (default on) and an intensity scale. `reducedMotion` turns shake into a light rumble and removes the glitch tiles and invert.

**Risk to verify first:** the 1.21.4 post-effect format (`post_effect` JSON, `ShaderManager.getPostChain`, `PostChain.process`) must be confirmed against the decompiled game before anything is built on it. If the API resists, the same effects can be done with a copy of the main target into a texture and a full-screen quad drawn after the level.

## 4. Order of work

Each phase ends in midnight captures from both sides (the caster's cast and the scenario at you) and is shown to you before the next begins.

1. **Foundation:**
   - Split the controller into base plus `Law`s.
   - The normal cooldowns.
   - Caster safety and the root modifiers.
   - The scenario command.
   - The front-ordered, time-budgeted edit queue with its test.
   - `PrimordialClient` for moving players.
   - The screen-effect pipeline (post pass, camera, fog, audio duck, Iris fallback).
2. **Doom**, the flagship: shader, star, shadow, void front, wound, perks, sounds, screen.
3. **Dawn.**
4. **Sunder**, with the baked moving mesh, which Archipelago reuses.
5. **Genesis.**
6. **The Deep.**
7. **Before**, with the First Clay block and the full corruption pass.
8. **Wrap-up:** CLAUDE.md section, the perf game tests, the full test suite.

## 5. Tests
- **Pure:**
  - `PrimordialFrontTest`: no sweep, every kind and perk.
  - One test per shape class: Doom's descent curve and erasure radius, Genesis's heights bounded and smooth, Dawn's sun path, Sunder's slab and chasm cells, the Deep's surface height and drain line, Before's front.
  - `EffectAnchorReachTest`-style reach checks between each renderer and its culling box.
- **Game tests** (`magic/primordial/`):
  - the caster takes no damage and does not fall (every kind)
  - a non-exempt husk does take damage
  - the scenario does not exempt its caller
  - COSMETIC changes no block
  - BORROWED gives the world back
  - placed matter drops nothing
- **Perf:** `ApexPerfGameTests` batches for Doom's erasure and Genesis's rise, slowest tick under 15 ms.
- **Captures:** per skill, a launch line in CLAUDE.md: midnight, caster's view, scenario view, third person.

## 6. Out of scope
- The Tier 5 perks already listed in `SkillPerks` (Event Horizon, Ten Thousand Years, The Last Hour).
- A way to earn Primordials outside commands.
- Mob casting (refused, as before).
