# Ten Thousand Years and The Last Hour: design

Two more Tier 5 catastrophes (code tier 4, grade 4, required level 5), built on the shared apex
machine (`magic/apex/`, `CatastropheEntity`). Status: **designed, not planned, not implemented.**

## 0. Decisions (from the user, final)

- Both are plain skills, **not fusions**: no `MagicFusionService` recipe, not in `CREATED_SKILLS`.
  The only ways to get them are `/magical unlock <id>` and `/magical unlockall`.
- **Ten Thousand Years** (Void): waves leave the centre every ~5 s and run out to the rim, one aging
  step per wave; blocks end in **dust that stays**; each wave takes a **slice of max health**; waves
  are **slower than a sprint**, and a body **standing on ground this cast has fully aged is spared**;
  edits are **dense at the heart, thin at the rim**.
- **The Last Hour** (Arcane): a 12-sector dial on the **aimed point**; a minute hand makes **three
  accelerating turns** (12 s, 8 s, 5 s), each sector **erupting** as the hand reaches it; eruptions
  **scorch and crack** and never dig; the **hub never erupts** during the turns; the **hour hand
  creeps one sector per turn**; the finale, **the stroke of the hour**, strikes all twelve sectors
  and the hub except the sector the hour hand points at.
- Lettering: Ten Thousand Years a green-grey to dust-brown gradient; The Last Hour brass with a pale
  sweep.

Existing rules carried over unchanged: LASTING terrain by default (BORROWED and COSMETIC as config
modes), radius 100 tuned by Size (square root) and Speed (tempo) through `ApexScale`, a counter
acquits that defender only, allies are spared, prices above the 100 pool, no new shaders.

## 1. Ten Thousand Years (`ten_thousand_years`, Void, attribute Dark)

*The land grows old in a minute.*

**Numbers.** Damage 480, mana 250 (150 after the 0.6 apex floor, still above the pool), cooldown
6000, duration 880 (shown, not used), colour `0xB8A07E`. Aim: the ground under the crosshair within
64 blocks; open sky is refused (`apex.no_ground`), nearer than 12 is refused (`apex.too_close`),
before any billing.

**Timeline** (tempo 1, R 100): gathering 40 ticks, then waves launch at ticks 40 / 140 / 240 / 340
(`gap = 100 / tempo`), each running out at `min(0.26, 0.2 * tempo)` blocks a tick (4 m/s, never over 5.2: always under a sprint), so a
wave takes 500 ticks to reach the rim and several rings are on the land at once; settle 40. Total
880 ticks (44 s); 654 ticks (33 s) at tempo 1.6.

**Aging table** (`ApexDecay`, pure, its own `Kind` enum so `ApexGround`/`ApexHeat` and therefore
Judgement and Meridian are untouched). One step per wave:

| Kind | Steps |
|---|---|
| Stone (and deepslate, andesite...) | stone -> cobble -> gravel -> sand (deepslate -> cobbled deepslate) |
| Polished / smooth stone | -> its base stone, then the stone chain |
| Masonry (bricks, stone bricks) | -> cracked -> cobble -> gravel -> sand |
| Sandstone (red too) | -> sand (red sand) |
| Grass | -> dirt -> coarse dirt -> sand |
| Logs | -> stripped (the end: bleached dead trunks) |
| Copper | next oxidation stage (`WeatheringCopper.getNext`); waxed copper holds |
| Anvil | -> chipped -> damaged |
| Plants, crops, leaves | wither: a plant becomes a dead bush where one can stand, otherwise air |
| Iron, planks, wool, glass, clay, snow, fluids | unchanged |

- **Never air for ground.** The one exception is vegetation (leaves, plants, crops): vanilla has no
  dead-leaves block and a dead bush cannot hang in the air. Withering moves no ground and starts no
  cascade.
- **No falling cascades.** Only the top ground cell of a column is edited. Gravel or sand that would
  sit over a free cell (vanilla `FallingBlock.isFree`) becomes coarse dirt instead, which counts as
  the end of the chain.
- Edits go through `ApexTerrain.transmute` (posts the place event, records no matter), withering
  through `carve`; a new `ApexSurface.decayColumn` walks one column from `WORLD_SURFACE`, steps
  vegetation and continues, steps the ground once and stops.

**Density** ("dense at the heart, thin at the rim"): `density(s)` is 0.95 inside `s <= 0.12`, then
falls as `0.95 * ((1 - s) / 0.88)^3` to a floor of 0.04 at the rim, patched by `ApexNoise.patchy`
(coherent across waves, a fresh roll per wave, so tongues and islands). About 19.3k ground steps at
most over four waves at R 100, under the 20k edit cap; a test pins the sum.

**Per-column state** (`AgeLedger`): a byte per column of the disc (~40 KB at R 100) holding steps
taken, ENDED (this cast aged it to the end of its chain) and INERT (it was already at the end when
first read: desert sand is not "aged ground").

**Bodies.** A wave catches a body when its front has just passed the body's horizontal distance
(within 2 blocks, so the 5-tick victim cache cannot let it skip). Each wave catches a body at most
once. A caught body:
- is **spared** if it stands on an ENDED column (nothing left to take);
- otherwise loses a **15% max-health slice** (at most four, 60%) and takes a hit of
  `D * 0.04 * (0.4 + 0.6 * (1 - s))` (19 at the heart, 8 at the rim, at D 480), skill-attributed
  through `MagicDamageService`;
- a baby `AgeableMob` grows up.

Max health is held by `ApexAging`, modelled on `ApexGravity`: a transient `magical:apex_aging`
modifier (ADD_MULTIPLIED_TOTAL), **the strongest of overlapping casts wins** (never summed), health
clamped right after; released when the cast ends, on server stop and on a change of dimension. It
is transient, so nothing reaches a save.

**Counter** offered in ticks 28-40 to players inside the radius; acquits that defender only.

**COSMETIC mode** ages no ground, so nothing is ever ENDED and nobody is spared by dust; bodies are
still aged. Pinned by a test.

**Look** (vanilla-leaning): each running wave is a pale dust ring (`texturedRing` on
`ApexSkyRenderType`, a generated grainy strip from `scripts/ages-art.py`), dust plumes, ash and
tinted wisps along the fronts (at most 40 particles a tick, within 64 blocks), crack overlays on
aged ground (6 a tick, capped at 1500), a bell and a quake at each launch.

## 2. The Last Hour (`last_hour`, Arcane)

*A clock face a hundred blocks wide, and the hand is moving.*

**Numbers.** Damage 400, mana 230 (138 after the floor), cooldown 6000, duration 620, colour
`0xDDB84A`. Same aim rules as above.

**Dial.** Radius R, hub `max(5, 8 * R / 100)`, 12 sectors. Bearing is `atan2(dz, dx)` from +x toward
+z, which is clockwise seen from above (the `Meridian.Bearings` convention). Sector 0, "XII", is
centred on the direction the caster faced; the numerals run clockwise.

**Timeline** (tempo 1): winding 40 ticks (the dial burns into the land outward from the hub), turns
of 240 / 160 / 100 ticks (tempo scales them, floor 24), tolling 30, stroke 20, silence 30. The
tolling is not tempo-scaled, for fairness. Total 620 ticks.

**Hands.** The minute hand starts on the boundary just before XII and sweeps clockwise; a sector
erupts when the hand reaches its numeral, half a sector after entering it (a 10-tick warning on turn
1, 4 on turn 3). Each sector erupts exactly once per turn: 36 eruptions, at most one a tick. The
sector just struck is safe until the hand comes round. The hour hand moves continuously and points at
sectors I, II, III at the ends of turns 1, 2, 3.

**Eruption** (one sector): every body in that sector, outside the hub, within the vertical band,
takes `D * 0.03` (12 at D 400), skill-attributed, and mobs are thrown up a little; the sector's
surface is scorched through `ApexSurface.burnColumn` at modest heat (0.10 / 0.14 / 0.18 by turn),
never digging. Runes and shards over the sector, crumbs of the ground, a quake at its centre.

**The stroke.** Three bell tolls, sector III marked gold and the rest red, then every body in the
hub or in any sector but III takes `D * 0.25` (100 at D 400). The eleven sectors and the hub are
scorched at heat 0.25. Flash, explosion, quake over 1.6R.

**Terrain budget.** The dial lines (spokes, rim, hub circle) are burned first at high heat so the
clock stays readable in the land; eruptions queue their sector's columns (FIFO, 420 a tick); edit
cap 18000, so if the cap bites only the tail of the stroke's scorch is trimmed.

**Counter** offered during the winding (ticks 28-40).

**Look.** The dial is drawn flat a little above the centre's height on `ApexSkyRenderType`
(depth-tested, so it never draws through hills or the caster): rim and hub rings, twelve sector fills
(idle brass, the armed sector hot, the just-struck sector pale and safe; during the tolling all red
but III, which is gold), spokes, Roman numerals I-XII, and the two hands, each a flat strip with a
two-block upright fin so it reads from eye level and over uneven ground. Textures from
`scripts/last-hour-art.py`. Hand angles come from the synced start tick and tempo, so nothing is sent
per tick. Where hills hide the overlay, the burned lines carry the read.

## 3. Only the commands hand them out

`MagicContent.COMMAND_ONLY_SKILLS` (both ids) and `isCommandOnly(id)`, so opening a route later is
removing an id. Checked by:
- the level-up reward roll (`randomProficiencyReward`, whose two duplicated filters fold into one
  `rewardCandidate`) and, defensively, the starter bonus;
- the tower's general skill offers (`DungeonTowerService`, extracted as `offersGeneralSkill`);
- Envy, through `MagicContent.envyMayAwaken(definition)`: not created, not command-only, and below
  code tier 4.

The Envy change fixes an existing bug: its guard was `tier() >= 5`, written before the tier shift,
so Envy could awaken Event Horizon, Meridian, Cyclone, Gabriel and `gabriel_judgement`. The line is
drawn at code tier 4 (the catastrophe row), not 3, so Envy still reaches Judgement and the Sovereign
Aegis as it does today. Mob casting already refuses tier 4.

## 4. Files

New:
- `magic/apex/`: `ApexDecay`, `AgeLedger`, `TenThousandYears`, `LastHour`, `ApexAging`, `ApexAim`
  (shared ground aim and facing; `EquinoxSkill.theta0For` delegates to it).
- `entity/apex/`: `TenThousandYearsEntity`, `LastHourEntity`.
- `magic/skill/apex/`: `TenThousandYearsSkill`, `LastHourSkill` (the `EquinoxSkill` pattern:
  refuses before billing, aim range 64, tolerance 0, the entity offers the counter itself, tuning
  view without Duration).
- `client/renderer/apex/`: `TenThousandYearsRenderer`, `LastHourRenderer`; `client/fx/apex/`:
  `TenThousandYearsFx`, `LastHourFx`.
- `scripts/ages-art.py`, `scripts/last-hour-art.py` and their textures under
  `textures/entity/apex/`.

Changed:
- `MagicContent`: both registrations appended after `CYCLONE` (no existing index moves),
  `COMMAND_ONLY_SKILLS`, the reward filter.
- `ApexSurface`: `decayKind`, `decayColumn` (no change to `classify` or `burnColumn`).
- `PrismCircleMesh`: a start-angle `texturedRing` overload, `texturedLine`, `cell`, `texturedWall`
  (UV'd, since the sky render type needs texture coordinates).
- `MagicCastContentVoid` / `MagicCastContentArcane`: register the two modules.
- `MagicalEntities` (both MISC, 1x1, tracking 12, interval 10, no save, no summon),
  `MagicalClientEvents` (renderers), `EmblemId` + `FxTextures` (two new emblems),
  `TuningReadout`, `DungeonTowerService`, `PlayerMagicState.recordEnvyExposure`, `en_us.json`.
- Docs: CLAUDE.md "Tier 5 catastrophes", `SKILL_CREATION_NOTES.md`.

Profiles (checked by `VisualProfiles.validate`): Ten Thousand Years on the Void material, emblem
`TEN_THOUSAND_YEARS`, `gradient(0xB7C9A6, 0xD8B994)`; The Last Hour on the Arcane material, emblem
`LAST_HOUR`, `sweep(0xDDB84A, 0xFFF1C2, 60, 2.0F).bold()`. The brass the brainstorm named
(`0xC9A227`) reads at about 3.9:1 on the codex ground, under the 4.5 the name tests require, so it is
lifted to `0xDDB84A` (about 4.9).

Lang: `skill.magical.ten_thousand_years` "Ten Thousand Years" and `.desc`, `skill.magical.last_hour`
"The Last Hour" and `.desc`; tuning labels Toll of Years / Wave Speed / Reach of Years and Stroke /
Clockwork / Dial Radius; existing apex messages reused.

## 5. Tests

Pure: `ApexDecayTest` (every chain, withering only for vegetation, every ground chain ends in sand
within four steps, settling over a hollow), `AgeLedgerTest` (inert versus ended), `TenThousandYearsTest`
(launch ticks, tempo, front, density curve and the pinned budget sum, catch window, hits, slice cap),
`LastHourTest` (sector of bearing, clockwise, turn times, every sector exactly once per turn, the
hand on the numeral at each eruption, hour sector per turn, the stroke spares only sector III, the
hub quiet until the stroke), the two art tests, and `CommandOnlySkillsTest` (in `unlockall`, in no
random route, no fusion outputs them, Envy refuses them and the created Tier 5s). Updated:
`TierShiftTest`, `MagicSkillTuningViewTest`, `TuningReadoutTest`, `ApexManaFloorTest`.

Game tests: `TenThousandYearsGameTests` (stone ages to sand and never air; gravel over a hollow
settles as coarse dirt; a body on ground the cast finished is spared; a body on desert sand is still
aged; the max-health slice comes off when the cast ends; a baby grows up; COSMETIC touches no
terrain but still ages; open sky is refused and free), `LastHourGameTests` (the stroke spares the
hour sector and strikes the rest; a body is struck once per turn; the hub is quiet until the stroke;
eruptions never dig; COSMETIC touches no terrain), and a new `ApexPerfGameTests` batch
`apex_perf_4` holding both inside their per-tick budgets (a fourth and fifth cast cannot join the
existing three-cast test, which is at the dimension limit).

## 6. Risks

- The vegetation exception to "never air" (above).
- COSMETIC removes the dust escape (documented, tested).
- Envy can no longer awaken the created Tier 5s (intended; it was a bug).
- The dial overlay is hidden behind hills; the burned lines carry it.
- Long casts at low tempo and large size (up to ~92 s); budgets hold because work per tick follows
  the rings, not the length.

## 7. Captures

Each locks the caster (survival, speed 0) in its own fresh world.

```
.\gradlew runClient -PfreshWorld=capture-20261004-ages -PwindowSize=1280x720 -PautoCommands="magical hud race human;gamerule sendCommandFeedback false;time set noon;weather clear;magical unlock ten_thousand_years;setblock ~ ~30 ~ glass;tp @s ~ ~31 ~ 0 35;gamemode survival;attribute @s minecraft:movement_speed base set 0;summon iron_golem ~ ~-31 ~40 {NoAI:1b};60:magical-debug skill magical:ten_thousand_years" -PautoScreenshot=110,240,420,640,900 -PautoExit
```

```
.\gradlew runClient -PfreshWorld=capture-20261004-hour -PwindowSize=1280x720 -PautoCommands="magical hud race human;gamerule sendCommandFeedback false;time set noon;weather clear;magical unlock last_hour;setblock ~ ~45 ~ glass;tp @s ~ ~46 ~ 0 55;gamemode survival;attribute @s minecraft:movement_speed base set 0;summon iron_golem ~30 ~-46 ~30 {NoAI:1b};summon iron_golem ~-30 ~-46 ~30 {NoAI:1b};60:magical-debug skill magical:last_hour" -PautoScreenshot=95,220,420,560,612,632 -PautoExit
```
