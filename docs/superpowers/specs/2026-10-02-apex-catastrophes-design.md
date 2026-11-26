> **Status update (2026-10-03): the three Tier 5 skills (Final Judgement, Event Horizon, Equinox) are IMPLEMENTED** (final form: Equinox became **Celestial Meridian**, id `equinox` and recipe kept, so every Equinox section below is superseded by `systems/apex-catastrophes.md`; Event Horizon's ground is a bowl crater with a patch/gouge strip), per `.multimine/sessions/smuq2x0i901ocrc/plans/planmur2xr07090l46.md` and `planmur35zk40kv9ma.md`, which supersede sections 2, 3.7 and 3.8 below for them (e.g. Equinox is Crucible + Leviathan Coil, Event Horizon is Fallen Firmament + Diaspora). Code map: `.multimine/context/systems/apex-catastrophes.md`. **The five Tier 4 catastrophes (Day of Ash, Absolute Winter, Lightless Hour, Severed Horizon, Coronation) remain ON HOLD** until the user says go.
>
> **Original status: ON HOLD (user, 2026-10-02) — not started; begins only after the tier shift lands and the user says go.**
>
> Final user decisions (2026-10-02) override anything below that disagrees: (1) terrain permanent by default, `apexTerrain = LASTING`, with BORROWED and COSMETIC config modes; (2) explicit high mana costs (120-260), no pool-share system; (3) T5s via Magic Originator fusion, T4s via the same routes as Judgement; (4) allies immune for EVERY skill in the mod (caster + tamed/owned entities; teammates optional config, default off); (5) rollout on hold, recommended first slice = Event Horizon gravity spike + foundations + Final Judgement, then playtest, then the rest. Copied from `.multimine/sessions/smuq2x0i901ocrc/plans/planmuqctkim2bxksm.md`.

# Tier 4 and Tier 5 attack catastrophes: design

Design only. Nothing here is implemented. Numbers are starting values for tuning, chosen against today's Judgement (500), Gabriel (640) and the Tier 3 ultimates (20 to 40 a hit).

## 0. What I read, and what I am assuming

Read: the context set (`index`, `visual-fx`, `cast-pipeline`, `forbidden-schools`, `authorities`), `multimine.md`, and in code `Apex`, `ApexCaster`, `SkillNameStyle`, `SkillNames`, `VisualProfiles.validate`, `MagicContent` (roster and Gabriel rows), `JudgementBeamEntity`, `JudgementBeamRenderer`, the Judgement cast path in `MagicCastingService`, `PrimordialService` (`carve`/`place`/`giveBack`), `ConjuredTerrainService` (API surface), `MassCodec`, `SkyfallSkill` (as the `SkillModule` pattern), `LeviathanCoilSkill` (how players are pulled today), `MagicalConfig`.

Facts the design leans on:

- The apex is `Apex.APEX_TIER = 3` (code). Anything at code tier 3 or 4 whose damage is attributed to its skill id pierces Ultimate Protection, and its counter prompt is only offered to a defender holding an apex skill off cooldown.
- Tier 5 (code 4) skills must declare a non-plain `SkillNameStyle`, unique in both style and signature colour; sub-skills are skipped by that check, so Gabriel's commands inherit Gabriel's gold.
- T4 Judgement today: entity lock only, 40 blocks, target frozen in place for an 80-tick charge, 500 to the target, 35% with falloff in about 4.6 blocks, counter window 8 ticks. Horizontal gold and red circles, gold beam, drawn as plain geometry on vanilla `RenderType.lightning()` with no custom shader.
- `maxMana` defaults to 100 (config 20 to 500). Gabriel's Judgement (116) and Holy Field (132) already cost more than the default pool.
- Terrain edits go through a ledger (`ConjuredTerrainService`), survive restarts, and `PrimordialService.carve` already refuses block entities, fluids, portals, sand overhead, pocket shells and dreamscapes.
- Players are pulled today by `setDeltaMovement` plus `hurtMarked = true` in pulses (Leviathan Coil); the Space laws use a client-side motion half instead.

## 1. Tier rules

| | Tier 4 (code 3) | Tier 5 (code 4) |
|---|---|---|
| Reach | 20 to 24 block radius | 36 to 48 block reach (a smaller lethal core) |
| Telegraph | 40 to 50 ticks | 60 to 80 ticks |
| Active time | 6 to 12 s | 10 to 16 s |
| Full-exposure damage to one body | 160 to 260 (Judgement stays the single-target peak at 500) | 420 to 1280 |
| Escape problem | one rule that defeats running | two or more stacked |
| Cost | 80% of the mana pool, then Spent 100 ticks | 100% of the pool, then Spent 300 ticks |
| Cooldown | 2400 to 3600 ticks | 6000 ticks |
| Terrain | surface transmuted, shallow cuts, at most 1500 edits | deep carving, at most 6000 edits |
| Scar before the land returns | 1200 ticks | 6000 ticks, then it heals over 200 |
| Name | plain | lettered, unique `SkillNameStyle` |
| Who may cast | players; Ascendants (open question 8) | players only |

**The apex rule.**

- Every catastrophe sits at code tier 3 or 4, so `Apex.is` is true with no new code, as long as damage goes through `MagicDamageService.hurt(..., skillId)` or `SkillTargets` so it is attributed.
- **The verdict pierces, the weather does not.** Each skill's primary zone is attributed to its skill id and pierces wards. One ambient component per skill (Judgement's heat, Winter's exposure, the Hour's slow) is dealt as an ordinary unattributed source. A raised Ultimate Protection then still buys something: you can stand in the weather, not in the verdict.
- **A counter acquits, it does not cancel.** An area catastrophe offers the counter once, at its commit moment, to every player it is about to hit. A successful apex answer exempts that player (and bodies within 3 blocks) for the rest of that cast. The cast carries on for everyone else. T4 Judgement keeps its existing cancel-on-counter because it has one target.
- Apex counters are rare (few apex skills, long cooldowns), so every design below has positional counterplay that needs no apex skill.

## 2. Gabriel's Judgement, reworked (Tier 5, Light)

Suggested display name: **Final Judgement** (open question 5). Id stays `gabriel_judgement`.

One-line fantasy: a white pillar comes down at a slant through a ladder of coloured circles and stays, eating the ground under it.

### Targeting

- Range 64 blocks (T4: 40).
- Crosshair on a living body: **entity lock**. The anchor is the body's feet and it tracks.
- Crosshair on a block: **ground placement**. The anchor is fixed.
- Sneak forces ground placement even with a body under the crosshair.
- Crosshair on sky, or an anchor nearer than 12 blocks: refused before any bill.
- The caster takes no damage from their own cast; the terrain under them still goes.

### Phases (300 ticks total)

| Phase | Ticks | What happens |
|---|---|---|
| Verdict (telegraph) | 0 to 60 | Flat ground mark shows the three zones. Nine circles assemble down the tilted axis, one every 6 ticks, top first. Bodies in the core are Arraigned (move speed x0.5). In lock mode the anchor follows the target at up to 0.3 blocks a tick until tick 40, then fixes. The caster channels at 30% speed. |
| Descent | 60 to 70 | The beam runs down the axis; each circle flashes white as it passes. Counter offered at ticks 50 to 62. Impact at tick 70. |
| Sentence (sustain) | 70 to 270 | The beam stands. Core pulses every 5 ticks, heat every 10, inflow gust every 10, blocks erode every tick. Core radius grows 6 to 8. |
| Silence (end) | 270 to 300 | Beam thins to a thread over 12 ticks. Circles break bottom-up into coloured motes. One dust ring. The bore is lined white. |

### Zones and damage (D = 640, the existing stat)

| Zone | Radius | Damage | Pierces wards |
|---|---|---|---|
| Core (the beam) | 6, growing to 8 | Impact 0.5 D = 320 at tick 70. Then 0.0375 D = 24 every 5 ticks (40 pulses, 960). Full exposure 2.0 D = 1280. | Yes |
| Heat ring | core + 8 (14, growing to 16) | 8 at the core edge falling to 2 at the rim, every 10 ticks, sets alight. Scorch: +15% per consecutive pulse, 8 stacks (x2.2), sheds one stack a second outside. About 300 for a body that never leaves. | No. Fire Resistance halves it. |
| Outer ring | core + 16 (22, growing to 24) | No damage. Inflow: an inward shove every 10 ticks, 0.25 at the heat edge fading to 0.08 at the rim. | n/a |

The core is a **slanted capsule** along the tilted axis, not a vertical cylinder: at height h it sits 0.27 h off the anchor. What is drawn and what hits are the same shape, pinned by a test.

### Block damage: what "progressively" means

Every block has **integrity** = `clamp(hardness x 8, 4, 80)` ticks of beam exposure. Only the exposed block of each column (the first one the axis meets) takes exposure: 1.0 a tick on the axis, falling to 0.5 at the core edge. So stone goes in 12 ticks, obsidian in 80, dirt in 4.

- The stage is shown with **vanilla's block-crack overlay** (`destroyBlockProgress`, stages 0 to 9) on the frontier blocks. No shader, no new asset, reads as Minecraft.
- At zero the block is carved through the ledger. The bore follows the slant, so the scar itself is a diagonal shaft: stone ends about 16 deep on the axis and 8 at the edge. Cap `BORE_DEPTH = 16`.
- **Cover is armour, and it is being eaten.** A body with two or more intact blocks between it and the beam along the axis is shielded from core pulses, and those blocks take triple exposure. One stone block buys a fifth of a second, one obsidian block 1.3 seconds. Heat ignores cover.
- Heat ring, surface only, spreading outward one block every 12 ticks: grass and dirt to coarse dirt, sand to glass, logs to their stripped form, leaves, plants and snow layers to air.
- Never touched: block entities, fluids, portals, unbreakables, pocket shells, dreamscapes (the existing `carve` refusals). Over water the beam makes steam and the heat tick still lands on swimmers.
- At the end the bore's exposed faces become calcite with diorite at the rim. Primordial craters are black basalt; this one is bleached white. Lining is matter and drops nothing.
- Expected edits: about 1350 carved at radius 6, up to 2400 with growth, plus about 600 transmuted. Ledger cap 3000 for this skill, about 12 a tick.

**Permanent or borrowed: borrowed, recommended.** After a 6000-tick scar the bore refills bottom-up over 200 ticks, lifting bodies out with `unbury`. A config value `apexTerrain` offers `BORROWED` (default), `LASTING` (edits are forgotten by the ledger and stay) and `COSMETIC` (cracks and particles only). Reasons: the ledger already handles restarts, orphans and built-over cells; going from borrowed to lasting is one call, the reverse is impossible; and the progressive part is identical in both modes.

### Why it is hard to escape

1. **Slow.** Arraigned halves speed in the core for the telegraph. From the centre, an instant reaction just clears a fixed core.
2. **Tracking.** In lock mode the anchor follows for 40 ticks, and during the sustain the pillar walks toward the locked target at 0.06 blocks a tick (12 blocks at most).
3. **Growing radius.** Core 6 to 8, heat and outer rings with it.
4. **Pull.** Inflow shoves everything in the outer and heat rings back toward the pillar.
5. **Compounding heat.** Scorch punishes hovering near the edge.
6. **Eroding cover.** Hiding works, for seconds.

No sealing here: that is Perfect Seal's job, and Seal then Judgement is the intended Gabriel combination.

### Counterplay

- A movement skill out of the core in the last 20 ticks of the telegraph, after the anchor has fixed.
- Break the lock: out of the caster's sight for 10 ticks fixes the anchor where the target was last seen.
- Cover, especially several layers or going deeper than 16 blocks.
- Stop the caster during the telegraph: death, a stun or silence, or a knock of 3 blocks breaks the stack. Cooldown is halved, nothing is refunded.
- An apex counter at ticks 50 to 62: personal acquittal.
- A ward for the heat ring; Fire Resistance.
- After the cast the caster has an empty pool and no regen for 300 ticks.

### Cost and cooldown

100% of the pool (see 4.5), Spent 300 ticks, cooldown 6000 (today 4200).

### The look

**The 15 degree stack.** The axis leans 15 degrees off vertical. The lean azimuth is the caster's yaw at cast plus 135 degrees, so the beam arrives from over the caster's right shoulder and is visibly diagonal on the caster's own screen. A lean straight toward or away from the viewer is foreshortened and reads as vertical, which is why it has a sideways component. The azimuth is fixed at cast and synced, so every client draws the same lean. Nine circles sit perpendicular to the axis at 6, 10, 15, 20, 26, 32, 38, 44 and 50 blocks along it, radii 16, 9, 20, 11, 17, 8, 13, 22, 6. The ground mark stays flat because it is on the ground.

**Multi-coloured circles (light; no new shader).** Each circle has three bands (outer ring 12 sectors, polygon and star band 8, glyph band 6). A sector's colour comes from a six-hue palette (gold `FFD76A`, rose `FF7A8A`, violet `B58CFF`, azure `6FC8FF`, mint `7DF0C8`, white). Colours travel round the band one sector every 8 ticks, outer band clockwise, middle counter-clockwise, inner clockwise at 5 ticks, blended across sector edges. Neighbouring circles are offset two palette steps, so during the telegraph colour visibly runs down the stack toward the ground. This is per-vertex colour on vanilla `RenderType.lightning()`, exactly how the T4 circles are drawn now.

**The beam (light; no new shader).** Pure white, RGB 255 on every layer: a 12-sided core prism at the hit radius and two fainter white shells. No gold, no red. The circles are the only colour in the picture. Additive white over a daylight sky clips to white, which is the intent here.

**Matter.**
- Vanilla: `END_ROD` and `WHITE_ASH` drawn inward by the inflow, `FLASH` at descent, `CLOUD` steam over water, block crumbs of whatever is being eaten, a `POOF` ring at the end.
- Generated: a white **feather** sprite set (three 8x8 frames from `scripts/particle-sprites.py`) drifting down through the heat ring; the existing tinted `MOTE` in sector colours when circles break.
- Real blocks: every few broken blocks rise up the beam as small `MassCodec` masses (12 blocks or fewer) and dissolve; the white crater.
- Ground mark: `magical:sigil` particles on three rings.

**Sound.** A bell (`BELL_BLOCK`) per circle as it forms, rising in pitch; `BEACON_ACTIVATE` low under them. Six ticks of quiet, then `WARDEN_SONIC_BOOM` at 0.5 with `LIGHTNING_BOLT_THUNDER`. Sustain: `BEACON_AMBIENT` at 0.6 over `FIRE_AMBIENT`, sparse stone-break sounds. End: `BEACON_DEACTIVATE` and `GLASS_BREAK` per circle. Optional generated choir chord from the synth scripts.

### T4 Judgement against T5

| | T4 Judgement | T5 Gabriel's Judgement |
|---|---|---|
| Target | one living body | a body or a place |
| Range | 40 | 64 |
| Hold | target frozen in place | slowed, tracked, pulled |
| Shape | vertical, about 4.6 radius | 15 degree slant, core 6 to 8, heat to 16, inflow to 24 |
| Duration | instant after 80 ticks | stands 200 ticks after 70 |
| Damage | 500 once, 35% splash | 320 on impact, up to 1280 held in it |
| Terrain | a puff of crumbs | bores a diagonal shaft, bleaches the land |
| Colour | gold and red | white beam, prism circles |
| Counter | cancels it | acquits the counterer |
| Role | execution | execution, or ten seconds of area denial |

T4 Judgement itself is left alone apart from one fix: it should attribute its damage to `judgement`, not `gabriel_judgement`.

## 3. The roster

Stat D is the damage a body takes on full exposure unless stated. All new FX are vanilla particles, generated sprites and real blocks; any light is geometry on a vanilla render type.

### 3.1 Day of Ash (Tier 4, Fire)

*A wall of fire runs out to the horizon, and then it comes home.*

**Mechanic.** Aimed ground point, range 40; sneak centres it on the caster. D = 160.

| Phase | Ticks | |
|---|---|---|
| Kindle | 0 to 40 | Ember ring at radius 3; faint embers mark the full reach at 24. |
| Outrun | 40 to 87 | A ring wall 3 thick and 6 tall expands 3 to 24 at 0.45 blocks a tick (9 a second; a sprint is 5.6), riding the terrain. |
| Hang | 87 to 107 | The wall stands at 24. |
| Homecoming | 107 to 155 | It contracts to the centre at 0.5 a tick. |
| Cinder | 155 | A burst within 4 of the centre: 0.5 D = 80. |

Wall contact is 9 a tick (pierces), and ignites. The burnt ground behind the wall is safe.

**Escape problem.** The wall is faster than you. Fleeing ahead of it keeps you inside its thickness about 18 ticks (about 160); turning and running through it takes about 4 ticks (about 36). Everyone inside is crossed twice, and the centre is where it ends. **The way out is through.**
Counterplay: cross head-on; blink through; be 3 blocks underground (it is a surface wall); standing water halves it; be beyond 24 before the Hang.

**Terrain.** First pass scorches the surface: grass to coarse dirt, logs to basalt on the same axis (a burnt forest of black trunks), leaves, plants and snow to air. No real fire blocks, so nothing spreads. Capped at 96 edits a tick, nearest the wall first. Scar 1200.

**Cost.** 80% pool, Spent 100, cooldown 2400.

**Visuals.** Light: none. Matter: `FLAME`, `LAVA`, `CAMPFIRE_SIGNAL_SMOKE` columns for the wall, emitted client-side from the synced radius; `ASH` and `WHITE_ASH` falling inside; `SMALL_FLAME` for the telegraph; steam over water; the scorched blocks.

**Sound.** `FIRECHARGE_USE` low and `BLAZE_AMBIENT` on Kindle; a loud `FIRE_AMBIENT` roar that passes over you; `FIRE_EXTINGUISH` over water; a rising `ELYTRA_FLYING` rush on the return; `GENERIC_EXPLODE` at 0.6 for the Cinder.

### 3.2 Absolute Winter (Tier 4, Water)

*The cold does not chase you. It waits for you to move.*

**Mechanic.** Aimed ground point, range 36; sneak centres. Hush (telegraph) 50 ticks, then 240 ticks of Deep Cold in a field growing from radius 12 to 20. D = 220.

- **Rime** (0 to 100 per body): +6 per block walked, +9 per block sprinted, jumped or blinked (displacement counts, so teleports pay too). It decays 4 a second and slows you by `rime / 150`.
- **Exposure** while standing still: 4 every 10 ticks, +15% per consecutive still pulse. Unattributed, so wardable.
- At Rime 100 you are **Frozen** for 80 ticks inside a coffin of real ice (about 10 blocks around the body, never in its cells).
- **Shatter** at the end: Frozen bodies take 1.0 D; everyone else inside takes 0.25 D plus up to 0.5 D by Rime.

**Escape problem.** Speed is the trigger. A straight walk from the centre just makes it out; sprint, jump or blink and you freeze three blocks short, while the field grows under you. Standing still bleeds you.
Counterplay: walk in bursts; heat (within 3 blocks of fire, lava, a campfire or magma, or while burning, Rime falls 10 a second); casting a Fire skill clears your own Rime; anyone can break a coffin (ice breaks fast, drops nothing); apex counter as the Hush ends.

**Terrain.** A rime front follows the radius: water surface to ice, snow layers on exposed tops, open fire put out. Lava is left alone and is a heat source. Coffins. Scar 1200, thawing rim-inward.

**Cost.** 80% pool, Spent 100, cooldown 2400.

**Visuals.** Light: none. Matter: `SNOWFLAKE` and `WHITE_ASH` storm, `CLOUD` breath at heads, the existing tinted `SHARD` on Shatter. **The Rime gauge is vanilla's own freezing overlay** (`setTicksFrozen`): the frost vignette, the shiver, the icy hearts. Real ice and snow.

**Sound.** Wind (`ELYTRA_FLYING` low), `POWDER_SNOW_STEP`, an `AMETHYST_BLOCK_CHIME` as Rime passes 50 and 75, `PLAYER_HURT_FREEZE` on freezing, pitched `GLASS_BREAK` for Shatter.

### 3.3 Lightless Hour (Tier 4, Void)

*The dark is the weapon. Whatever stands unlit is unmade.*

**Mechanic.** Aimed point, range 40, a dome of radius 22. Dusk (telegraph) 50 ticks, Night 200 ticks, Dawn 20. D = 200.

- Every 10 ticks, a body in the dome whose **block light** is under 8 takes Unmaking: 4, x1.2 for every consecutive unlit pulse, capped x4. Two lit pulses reset it. Full exposure is about 1.3 D. Sky light does not count: the Hour has no sky.
- **The Hour eats light.** Every 10 ticks it puts out the three light-emitting blocks nearest any victim (torches, lanterns, glowstone, fire to air; lamps and candles to their unlit state), through the ledger. Block entities are never touched, so a campfire survives: hearths are spared. Lava is a fluid and stays.
- Inside: movement x0.7, and vanilla Darkness on players. The slow is the wardable weather.
- Counts as lit: burning, or within 5 blocks of any Light-school spell entity (including the T5 beam).

**Escape problem.** The dome is 22 across each way, you cannot see its edge, you are slowed, and the damage compounds while you look for it: walking out from the centre costs about 0.8 D. Staying lit costs nothing, but the lights go out nearest-first.
Counterplay: torches (each buys seconds), fire, lava, campfires, Light magic, apex counter at Dusk.

**Terrain.** Only light sources, borrowed, back after 1200. The most grief-safe of the set.

**Cost.** 80% pool, Spent 100, cooldown 2400.

**Visuals.** Light: none; it is the absence of it. The dome's shell is a sphere on vanilla `RenderType.endGateway()` (vanilla's own starfield shader), so from outside it is a hole in the world. Matter: `SQUID_INK` and `LARGE_SMOKE` curtain at the boundary, a dark `WISP`, `SCULK_SOUL` rising from a victim on each pulse, a `SMOKE` puff and a streak toward the centre for each eaten light.

**Sound.** `SCULK_SHRIEKER_SHRIEK` at Dusk, `WARDEN_HEARTBEAT` on each pulse, `CANDLE_EXTINGUISH` per eaten light, `AMBIENT_CAVE` inside, `BEACON_DEACTIVATE` at Dawn.

### 3.4 Severed Horizon (Tier 4, Spatial)

*Cut a piece out of the world, stitch its edge to itself, and carve what is left smaller.*

**Mechanic.** Aimed ground point, range 40. A disc of radius 20, from 6 below the ground to 14 above. D = 200.

| Phase | Ticks | |
|---|---|---|
| Scribe | 0 to 50 | The rim is drawn. |
| Stitch | 50 | The rim wraps. Crossing it outward puts you at the opposite rim point, facing and speed kept, for 10 seam damage. Blinks wrap too. |
| Six cuts | 80, 110, 140, 170, 200, 230 | A chord is shown 24 ticks ahead, with its doomed side marked. On the cut, bodies in the doomed slice take 0.3 D and are mirrored across the chord into the keep. The keep shrinks (chords at 14, 11, 9, 7, 6, 5 from the centre, turned by the golden angle, seeded by the cast). |
| Final Cut | 260 | Everyone still in the keep takes 0.7 D. |

**Escape problem.** There is no rim to reach: space loops. The room gets smaller six times. A careful victim takes only the Final Cut (140); a careless one takes up to 2.5 D.
Counterplay: read the chords; leave vertically (above 14 or below 6 is out; the caps are not stitched); apex counter on the Final Cut.
For the caster it is also the best gather in the game: it herds a pack into a five-block keep.

**Terrain.** The rim and every chord leave a real kerf, 1 wide and 3 deep, and slice anything standing on the line up to 14 high (trees and walls get a one-block gap). At most 300 blocks a cut, spread over 10 ticks. The scar reads from above as a faceted gem. Scar 1200; kerfs zip shut from their ends.

**Cost.** 80% pool, Spent 100, cooldown 2700.

**Visuals.** Light: a thin white-cyan plane flashing along each chord for 4 ticks, a quad on vanilla `RenderType.lightning()`. Matter: `END_ROD` dotted lines for rim and chord telegraphs, `REVERSE_PORTAL` at each wrap and over the doomed slice, block crumbs along each kerf, a stitch-mark sigil along the rim.

**Sound.** `AMETHYST_BLOCK_RESONATE` on Scribe, a soft high `ENDERMAN_TELEPORT` per wrap, rising `NOTE_BLOCK_CHIME` during each chord telegraph, `TRIDENT_RIPTIDE` with a low `ANVIL_LAND` per cut, `WITHER_BREAK_BLOCK` for the Final Cut.

### 3.5 Coronation (Tier 4, Arcane)

*It does not strike a place. It crowns everyone in it, and the crowns toll.*

Replaces "Tempest Crown": a storm sits too close to Primordial Cyclone.

**Mechanic.** Aimed ground point (range 40) or self-centred, a great circle of radius 24. D = 180.

- **Inscription**, 50 ticks. Bodies inside are slowed 30%. At tick 50 everyone inside is **Crowned** (24 crowns at most, nearest the centre first).
- A crown lasts 240 ticks and **tolls** every 30 (8 tolls). Toll k hits its wearer for `0.06 D x 1.3^(k-1)`: 11, 14, 18, 24, 31, 40, 52, 68. Total about 1.43 D.
- Each toll **arcs** at 50% to every other living thing within 5 blocks of the wearer, the caster included.
- **Abdication.** A crown passes to whatever its wearer strikes in melee, keeping its toll count. The caster cannot be crowned.
- The eighth toll also bursts in radius 4.

**Escape problem.** After the stamp there is nothing to run from. Distance and cover mean nothing; the sentence is on your head.
Counterplay: leave the circle during the Inscription (the edge can, the middle cannot); apex counter at the stamp; spread out so tolls do not arc; run at the caster so they share every toll; hand the crown on with a punch.

**Terrain.** The circle is inscribed in **real blocks**: the ring and eight spokes become amethyst, the eight nodes crying obsidian (about 350 surface blocks, matter, borrowed). Each toll cracks the ground under its wearer (crack overlay); the last one craters radius 2. Scar 1200.

**Cost.** 80% pool, Spent 100, cooldown 2400.

**Visuals.** Light: a thin vertical lance from crown to body on each toll, a quad on vanilla `RenderType.lightning()`. Matter: the crown is `magical:sigil` particles in a halo (the existing library, as Long Debt's crown does it); vanilla `ENCHANT` letters stream into the crown between tolls; `END_ROD` dots trace each arc; the block circle.

**Sound.** `ENCHANTMENT_TABLE_USE` and `BEACON_POWER_SELECT` on Inscription. Each toll is a vanilla bell (`BELL_BLOCK`), lower every time, with `BELL_RESONATE` on the last. `AMETHYST_CLUSTER_BREAK` when a crown passes.

### 3.6 Gabriel's Judgement (Tier 5, Light)

Section 2. Name style: Gabriel's existing bold gold `SOLID` (sub-skills are exempt from the uniqueness check).

### 3.7 Equinox (Tier 5, Fire and Water)

*The longest day closes in from the horizon while the longest night rises at your feet. Where they meet, nothing is left.*

**Mechanic.** Aimed ground point, range 48, reach 40. D = 420. Telegraph 80 ticks, closing about 240, then the Meeting.

- **Day:** a fire ring wall, 4 thick and 12 tall, starts at radius 40 and closes at 0.1 blocks a tick. Contact pierces, 0.02 D a tick at the start rising to 0.05 D as it tightens.
- **Night:** a frost disc grows from the centre at 0.066 a tick, running Absolute Winter's rules at +7 Rime a block.
- **Twilight:** the band between them. Safe, and shrinking from 40 wide to nothing.
- **The Meeting**, near tick 241 at radius 16: thermal shock. Everything within 6 blocks of the meeting ring takes 1.0 D; every Frozen body in the Night takes 0.6 D.
- Sneak casts it inverted: fire from the centre, frost from the horizon.

**Escape problem.** Nothing is fast. The geometry is the trap: a closed ring 40 across with no gap, and a floor that freezes you for hurrying. Every exit has a price and the cheapest one is paid first: cross the fire early (about 0.3 D at the start, more every second), endure the Night, or ride the Twilight into the Meeting.
Counterplay: cross early; Fire Resistance and water halve the wall; the fire thaws Rime within 6 blocks, so the Twilight edge is warm; go over 12 high or 3 under; apex counter at the Meeting.

**Terrain.** Day of Ash's scorch follows the wall in; rime and snow follow the frost out; the Meeting blasts a real ring trench (3 wide, 2 deep, about 600 blocks) lined with tuff and cobblestone. From above: an orange ring closing on a white disc. Scar 6000.

**Cost.** 100% pool, Spent 300, cooldown 6000.

**Name style.** `GRADIENT` `FF8A3D` to `9EE7FF`, bold.

**Visuals.** Light: none. Matter: the fire wall and snowstorm as in 3.1 and 3.2, a `CLOUD` steam wall at the Meeting, the transmuted ground itself.

**Sound.** A fire roar from outside and wind from inside, each louder as you near it; `FIRE_EXTINGUISH`, `LIGHTNING_BOLT_THUNDER` and `GLASS_BREAK` at the Meeting.

### 3.8 Event Horizon (Tier 5, Void)

*Down is no longer down. Down is there.*

Moved up from the T4 shortlist and rebuilt so that it is not a spinning pull (that is Cyclone).

**Mechanic.** Aimed point, range 48, at least 16 from the caster. A field of radius 40 round a core of radius 3. Telegraph 70 ticks, Fall 160, then Implosion. D = 520. The caster is anchored.

- **Gravity points at the core** for every body, item, projectile and loose block: fully inside radius 20, blending with ordinary gravity out to 40.
- **Fall damage by distance fallen.** Hitting anything solid, or the core, deals `(blocks fallen toward the core - 3) x 0.012 D`: about 6 a block, so a 30-block fall is about 170. Pierces.
- Landing on the core pins you: 0.35 D, then 0.03 D every 10 ticks.
- **Implosion:** everything within 8 takes 0.6 D and is thrown out, scaled up to x1.5 by how much the core ate.
- **It eats.** Blocks of hardness 0.8 or less (dirt, sand, gravel, leaves, snow, glass) within 16 of the core are torn free nearest-first and fall in as `MassCodec` masses. Harder blocks within 10 crack, and within 6 they break.

**Escape problem.** You cannot run up a cliff. Being far away is worse, not better: the further you fall, the harder you land.
Counterplay: **walls are floors.** Put stone between you and the core and stand on it: a hill, a cave, a pit, a pillar placed in the telegraph. Soft cover gets eaten, stone holds unless it is close. Blink outward. Apex counter as the Fall begins anchors you for the cast.

**Terrain.** The soft land within 16 is stripped (ledger cap 6000). After a 6000-tick scar it **rains back**: masses fly out of the core to their homes over 100 ticks.

**Cost.** 100% pool, Spent 300, cooldown 6000.

**Name style.** `CORRUPTED` base `C9A6FF`, glitch `7A4DFF`, period 5, share 0.25.

**Visuals.** Light: the core is a black sphere on vanilla `RenderType.endGateway()` with one thin bright rim on `RenderType.lightning()`. No lensing shader. Matter: the real ground flying in (masses), block crumbs and `DUST_PLUME` streams, `REVERSE_PORTAL` falling inward, dropped items and arrows curving in.

**Sound.** `RESPAWN_ANCHOR_CHARGE` slowed over `WARDEN_HEARTBEAT` in the telegraph; a low `BEACON_AMBIENT` drone; eaten blocks play their break sounds pitched down; `WARDEN_SONIC_BOOM`, ten ticks of nothing, then `GENERIC_EXPLODE`.

### Roster at a glance

| Skill | Tier | School | Running fails because | Real counterplay |
|---|---|---|---|---|
| Day of Ash | 4 | Fire | the wall is faster and fleeing keeps you in it | cross it |
| Absolute Winter | 4 | Water | movement is what freezes you | walk, find heat |
| Lightless Hour | 4 | Void | blind, slowed, compounding | light |
| Severed Horizon | 4 | Spatial | the rim loops back | read the cuts, go vertical |
| Coronation | 4 | Arcane | it is on your head | spread out, hug the caster, pass it on |
| Gabriel's Judgement | 5 | Light | slow, tracking, pull, growth, cover eaten | blink late, deep cover, stop the caster |
| Equinox | 5 | Fire/Water | closed ring, priced floor | pay the fire early |
| Event Horizon | 5 | Void | down is toward it | stone to stand on |

## 4. Shared engineering notes

### 4.1 Reusable pieces

Follow the Primordial split: a pure core with tests, one level-side service, one `SkillModule` per skill. Suggested package `magic/apex/`.

- **`CatastropheTimeline`** (pure): named phases with start and end ticks, `phaseAt(tick)`, radius-over-time functions.
- **`ZoneMath`** (pure): ring wall, sector, chord side, slanted capsule, sphere shell. Each gets a "drawn shape equals hit shape" test.
- **`ErosionPlan`** (pure): integrity from hardness, exposure accumulation, crack stage, and which cells to advance this tick under a budget, nearest-first.
- **`ApexTerrain`** (level side): calls `PrimordialService.carve` / `place` / `giveBack` as they are, owns the budgets, the crack packets and the transmute tables (a plain Java table first; tags later if it grows).
- **`ApexScars`**: scar timers per tier and the progressive heal, using `ConjuredTerrainService.restorePositions` in slices of 32 a tick or fewer, with `unbury`.
- **`CircleStack`** (pure): axis from tilt and azimuth, `pointAt(height)`, `capsuleContains`. Shared by the Judgement entity, its hit test and its renderer.
- **`PrismCircle`** (pure palette plus a client mesh helper): `colourAt(band, sector, time)` with a test that neighbouring sectors never match. The ring, polygon, star and tick helpers are **copied** out of `JudgementBeamRenderer`, not moved, so the existing T4 visual is untouched.
- **Entities.** Prefer `SpellEffectEntity` with a `SpellBehavior`, as Primordial does. New entity types only where needed: one for the T5 Judgement (bespoke renderer), and Event Horizon if it takes the client-motion route.

### 4.2 Block budgets

| Limit | Value |
|---|---|
| Block state changes, per catastrophe, per tick | 64 (Day of Ash 96) |
| Block state changes, whole server, per tick | 160, a shared token bucket |
| Crack-overlay packets per catastrophe per tick | 48, frontier blocks only |
| Ledger cells per cast | T4 1500, T5 6000 (Judgement 3000) |
| `MassCodec` mass | 48 blocks (existing), one new mass every 2 ticks at most |
| Heal rate | 32 cells a tick |

Crack overlay notes: vanilla keeps one crack per breaker id and sends it only to players within 32 blocks, so use synthetic ids hashed from position in a reserved range, refresh inside 400 ticks, and clear with a stage outside 0 to 9.

### 4.3 Server cost

- One entity scan per catastrophe every 5 ticks, one box query, at most 64 victims.
- One live catastrophe per caster; three per dimension (config).
- The anchor entity stays at the cast point. Fault Line's lesson: an effect walked to its own tip froze in a chunk that no longer ticked.
- No chunk loading. Cells in unloaded chunks are skipped; `carve` already refuses them.
- Sustained matter (fire wall, snowstorm, inflow) is emitted **client-side** from the entity's synced state, honouring the particle setting and distance. The server sends one-shot cues only.
- **Moving players.** For shoves and gusts use the existing pulse (`SkillTargets.shove`, or `setDeltaMovement` with `hurtMarked`) at 10-tick intervals. For Event Horizon's continuous gravity use the Space laws' approach: a `DomainEntity`-style client motion half. A per-tick server velocity write will rubber-band. This is the main technical risk in the set and the Planner should confirm the route first.

### 4.4 Multiplayer and grief safety

- `apexTerrain` config: `BORROWED` (default), `LASTING`, `COSMETIC`. A second list forces `COSMETIC` in named dimensions; recommended for `dungeon_tower`, `tower_liminal`, `chronos_end`.
- Casting is refused in `magical:dream` and `pocket_space`.
- Never: block entities, fluids, portals, unbreakables, sacred ground. Spawn protection is honoured. In `LASTING` mode, additionally post NeoForge's block-break event per block so claim mods can veto.
- Everything placed is matter and drops nothing (the `PrimordialScars.onDrops` rule).
- Logout, crash, restart: the ledger's orphan sweep gives the land back.
- Caster immune to own damage; allies are not (open question 6). Mob casters respect `mobGriefing`.
- Tests: unit tests on the pure cores; one gametest batch per skill on its own stone floor, as `PrimordialGameTests` does. The three borrowed-ground rules (nothing drops, hanging blocks carried, nobody buried) should be re-asserted for the new scars.

### 4.5 The mana problem

Today a skill costing more than the pool is castable only through bonuses or the sin fallbacks, and Gabriel's Judgement (116) and Holy Field (132) are already past the default 100.

**Recommended: the Toll. Price the apex as a share of the pool, then still it.**

- An apex attack costs a **share of `maxMana()`**: T4 80%, T5 100%. It works the same at a pool of 20 or 500 and can never be "refused because the pool is too small".
- After a successful cast the caster is **Spent**: no mana regeneration for 100 ticks (T4) or 300 (T5). `PlayerMagicState` already has a `manaStilled` path to hang this on.
- Tuning still matters: `costScale` moves the share (clamped at 100%), and anything above 100% becomes extra Spent time.
- It goes through the existing `MagicSinService.spendManaForSkill`, so Greed's hoard and the barrier conversion keep working.
- It is its own counterplay: a caster who has just dropped a T5 is empty and cannot raise Ultimate Protection.
- Shape: a `poolShare()` on `SkillCastHandler` (default 0), read where the bill is computed in `castViaRegistry` and in the Gabriel sub-skill path. The Codex shows "80% of pool".

Alternatives considered:

| Option | Why not |
|---|---|
| Raise the pool | Inflates every cheaper skill; the next tier breaks it again. |
| Channel the cost over the telegraph | Regen is 3 a second, so a channel can never pay more than the pool plus a few points. |
| A separate catastrophe gauge | Works, but is a new resource, a new HUD reading and a new system to balance. Worth it only if catastrophes should be earned in a fight rather than timed. |
| Charge by holding | Fine as feel, but it does not solve cost above the pool by itself. |

## 5. Open questions, with recommendations

1. **Terrain permanence.** Borrowed with long scars, or really destroyed? *Recommend borrowed (T4 1200 ticks, T5 6000), with `apexTerrain = LASTING` as an opt-in.*
2. **Paying for it.** *Recommend the Toll: 80% / 100% of the pool plus Spent.* The alternative worth a second look is a separate gauge.
3. **How T4 and T5 are obtained.** *Recommend T5 by Magic Originator fusion, as Gabriel is: Equinox = Day of Ash + Absolute Winter; Event Horizon = Lightless Hour + Severed Horizon.* T4 acquisition should follow whatever Judgement uses now; I did not trace that.
4. **Which way the Judgement stack leans.** *Recommend over the caster's right shoulder (yaw + 135 degrees), so the slant is visible to the caster.* Alternatives: straight toward the caster, or a fixed world direction.
5. **Rename Gabriel's command to "Final Judgement"?** *Recommend yes*, so chat and the damage readout tell the two apart.
6. **Friendly fire.** *Recommend caster immune, allies not.*
7. **Counter outcome for area catastrophes.** *Recommend personal acquittal, never a cancel.* Also: should a T4 answer fully counter a T5? *Recommend yes for now; one apex rule.*
8. **Mobs.** *Recommend Ascendants may cast T4 only, under `mobGriefing`; nobody but players casts T5.*
9. **A fourth T5 for Arcane.** Concept in reserve: a lattice of ground cells that detonate in a readable spreading pattern, where the only safe ground is ground that has just fired. *Recommend holding it until the first eight are played.*
10. **T4 Judgement.** *Recommend no change except the attribution fix.*
11. **Shader budget.** *Recommend zero new shaders for this whole set.* The only candidates would be a soft-edged bloom on the white beam and lensing round Event Horizon; both are optional polish.

## 6. Context notes

- The context files do not yet describe the in-flight tier shift: `magic/Apex`, `ApexCaster`, `ApexGameTests`, `magic/visual/name/SkillNameStyle` and `SkillNames`, `client/text/SkillNameText`, `MagicContent.registerGraded` and the grade field, and the Tier 5 name-style check in `VisualProfiles.validate`.
- `JudgementBeamEntity` attributes T4 Judgement's damage and counter id to `gabriel_judgement`. Harmless to the apex rule (both are apex), wrong for readouts.
- Gabriel's commands are cast through `MagicCastingService.castAegisMode` -> `castJudgement`, which is entity-only with a 40-block search; ground placement needs a new path there.
