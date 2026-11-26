> **Status update (2026-10-03): the three Tier 5 skills (Final Judgement, Event Horizon, Equinox) are IMPLEMENTED** (final form: Equinox became **Celestial Meridian**, id `equinox` and recipe kept, so every Equinox section below is superseded by `systems/apex-catastrophes.md`; Event Horizon's ground is a bowl crater with a patch/gouge strip), per `.multimine/sessions/smuq2x0i901ocrc/plans/planmur2xr07090l46.md` and `planmur35zk40kv9ma.md`. Code map: `.multimine/context/systems/apex-catastrophes.md`. **The five Tier 4 catastrophes remain ON HOLD** until the user says go.
>
> **Original status: ON HOLD (user, 2026-10-02) — not started; begins only after the tier shift lands and the user says go.**
>
> Companion design: `docs/superpowers/specs/2026-10-02-apex-catastrophes-design.md` (the plan refers to it as "the design"). Copied from `.multimine/sessions/smuq2x0i901ocrc/plans/planmuqdeig92iijej.md`.

# Catastrophes (Tier 4 and Tier 5): implementation plan

Spec: the Designer's document `.multimine/sessions/smuq2x0i901ocrc/plans/planmuqctkim2bxksm.md` (called "the design" below). This plan says where each part lives, in what order it is built, and what proves it. Where the user overrode the design (terrain default, mana, allies), this plan wins.

Tiers are written as code tiers. Code 3 is shown as Tier 4, code 4 as Tier 5.

## 0. What this builds on, and the one contact point

The tier shift is in the working tree and is not touched:

- `magic/Apex.java` (`APEX_TIER = 3`, `reaches`, `is`, `piercesProtection`, `beginAttribution`), `magic/ApexCaster.java`, `CounterableSkillThreat.counterPower()`.
- `MagicSkillDefinition.grade`, `MagicContent.registerGraded(path, school, type, tier, grade, requiredLevel, damage, speed, size, mana, cooldown, duration, knockback, barrierRestore, color[, attribute])`.
- `magic/visual/name/SkillNameStyle` (`gradient`, `corrupted`, `bold`), `SkillNames.LETTERED_TIER = 4`, `client/text/SkillNameText`, `VisualProfile.Builder.nameStyle(...)`.
- `TierTables` (`REWARD_WEIGHTS = {128, 6, 4, 1, 1}`, `TOWER_FIRST_FLOOR = {0, 5, 7, 7, 7}`).

Contact point: `TierShiftTest` pins row sizes (T4 = 2, T5 = 1). Each skill phase below raises those counts. If the Implementer prefers, restate that test by skill id ("the shifted skills sit where the shift put them") before Phase 3 so later phases stop touching it.

Start only when the tier shift builds and tests green. Tag `before-catastrophes`.

## 1. Decisions

### 1.1 Event Horizon gravity: client-motion route confirmed, `DomainEntity` rejected

Confirmed: the pull on a player is applied on that player's own client, on `PlayerTickEvent.Pre`, and the server keeps only consequences. This is the mechanism `client/SpaceLawClient` and `client/SwordKeelClient` already use, and `SpaceLawGameTests` / `SwordKeelGameTests` already hold the rule that the server never writes a player's velocity. Mobs, items, projectiles and masses are moved on the server.

Rejected: subclassing `entity/domain/DomainEntity`. It discards itself when its owner leaves the radius, `MAX_CLIENT_REACH` is 17.35 against a 40-block field, it carries a flight-lending ledger, and its own javadoc says it has exactly one tenant.

Shape:

- `magic/apex/GravityWell` (pure): `acceleration(pos, core, tick)` with full pull inside 20, blend to nothing at 40, capped speed; one function, called by both sides.
- `entity/apex/EventHorizonEntity` (new type, `clientTrackingRange(SpellEntityVisibility.TRACKING_RANGE_CHUNKS)`, never saved): synced core position, start tick, phase, owner id, and an int list of exempt player ids (caster, spared allies, acquitted).
- `client/apex/EventHorizonClient` (`PlayerTickEvent.Pre`, `Dist.CLIENT`): finds the entity within 42 blocks, skips exempt ids and spectators, adds `GravityWell.acceleration` to the local player's velocity.
- Server: every body inside the field gets a transient `Attributes.GRAVITY` modifier (`ADD_MULTIPLIED_TOTAL`, minus the blend, quantised to quarters so it is re-synced at most four times on the way in). The attribute is synced, so the client's own physics drops vanilla gravity and the well supplies the fall. Removed on exit, end, death, logout (transient modifiers are not saved).
- Fall damage is the server's: `magic/apex/FallLedger` (pure) accumulates distance closed toward the core from observed positions and reports a landing when radial speed collapses or the core is reached. Vanilla `fallDistance` is zeroed each tick for bodies in the field so nobody is billed twice.

Risk that needs the spike (Phase 1): vanilla kicks a player who floats for 80 ticks on a dedicated server with `allow-flight=false`. I believe 1.21.4's `ServerGamePacketListenerImpl.getMaximumFlyingTicks` scales that limit by the gravity attribute (unlimited at zero gravity), which the modifier above satisfies; this was not verified in source and nothing in the mod handles it today.

Fallback if the spike fails: server pulses. Every 4 ticks the server sets a player's whole velocity (observed velocity from position deltas plus four ticks of `GravityWell`) with `hurtMarked`, as Leviathan Coil does, and a pinned body is held by `teleportTo` every 10 ticks. Rougher, but it uses only paths already in the game. The pure core and the entity are the same either way.

### 1.2 Terrain: LASTING writes straight to the level

`ConjuredTerrainService` is not used in LASTING mode. Reasons: its contract is "always comes back" (a crash mid-cast would revert half of a permanent edit at next load), every pending cell is written into SavedData, and `replace` is a linear `contains` plus a scan of every other edit. "Write then forget" keeps all three problems for the length of the cast.

One API, three modes, chosen once at cast time:

| Mode | Blocks | Undo |
|---|---|---|
| `LASTING` (default) | `level.setBlock` directly, budgeted | none |
| `BORROWED` | `PrimordialService.carve` / `place` into ledger edits of at most 512 cells each | `ApexScars` gives back 32 cells a tick after the scar time, bodies lifted out through `PrimordialService.unbury` |
| `COSMETIC` | none | crack overlay and particles only; damage unchanged |

Mode resolution (`magic/apex/ApexTerrainRules.resolve`, pure): config `apexTerrain`; forced `COSMETIC` in a dimension on `apexCosmeticDimensions`, when the caster may not build (`!player.mayBuild()`), or when the caster is a mob and `EventHooks.canEntityGrief(level, mob)` is false.

Every refusal is kept in every mode: block entities, fluids (in the cell or beside it), portals, unbreakables, `FEATURES_CANNOT_REPLACE`, door halves, sand over the cell, pocket shells, dreamscapes. Extract the neighbour check out of `PrimordialService.carve` (lines 159 to 181) into a shared `PrimordialService.hanging(level, pos)` that returns the hanging neighbours or null for "refused", so LASTING and BORROWED ask the same question.

LASTING adds, per cell, in this order (cheap first):

1. `level.mayInteract(player, pos)` (spawn protection and world border).
2. Not held by a pending conjured edit (new `ConjuredTerrainService.isHeld(level, pos)`, a scan; add a position index only if the performance check asks for it) and not `Manifestation.holds`.
3. `BlockEvent.BreakEvent` for a carve, `BlockEvent.EntityPlaceEvent` for a placement or transmute, posted on `NeoForge.EVENT_BUS` with the caster (a `FakePlayerFactory` player for a mob caster). Cancelled means the cell is skipped. `UnwakingEvents.blockBreak` is the only subscriber in the mod; it keeps its arena.
4. Hanging neighbours are removed first with no drops, then the cell is set.

Carved blocks drop nothing (they are set, not broken).

Placed matter drops nothing, permanently. `magic/apex/ApexMatter` is a per-level SavedData (`magical_apex_matter`): position to block, insertion-ordered, capped at 200 000 entries (oldest forgotten and become ordinary blocks). `ApexMatterGuard` follows `ManifestGuard`'s list: `BlockDropsEvent` cancelled and entry removed, explosions take no matter, pistons refuse to move it, a player placement at the cell removes the entry. In BORROWED mode the existing `PrimordialService.isMatter` / `PrimordialScars.onDrops` already covers it.

Cages are always borrowed whatever the mode: Absolute Winter's ice coffin is a ledger edit that comes back after 80 ticks.

Casting is refused (mana refunded) in `magical:dream` and `magical:pocket_space`.

### 1.3 Mana: explicit, standard billing

The catastrophes are ordinary handlers (not `selfManaged`), so `MagicCastingService.castViaRegistry` bills before the handler and refunds when it returns `FAILED`. Nothing crashes or goes negative when the cost exceeds the pool: `spendManaForSkill` fails and the action bar says so (verified at `MagicCastingService:385` and `:99`).

| Skill | Mana | Cooldown |
|---|---|---|
| Day of Ash | 120 | 2400 |
| Coronation | 120 | 2400 |
| Lightless Hour | 125 | 2400 |
| Absolute Winter | 130 | 2400 |
| Severed Horizon | 140 | 2700 |
| Final Judgement | 220 (was 116) | 6000 (was 4200) |
| Equinox | 240 | 6000 |
| Event Horizon | 260 | 6000 |

At the default pool of 100 none is castable without a fallback payer (Greed hoard, barrier conversion, vault tap, class shortfall), which is the user's stated intent. Add one helper, `MagicCastingService.refuseForMana(player, state, cost)`, used at both billing sites: when `cost > state.maxMana()` it shows `message.magical.apex.beyond_pool` ("This spell asks %s mana. Your pool holds %s."), otherwise the existing `not_enough_mana`.

Dev and test paths:

- `magical-debug skill` does not bypass mana today (it refills to max, so a cost above max fails). Add a scoped waiver: `MagicPrice.waiving(player, Runnable)` puts the UUID in a set for the call, `MagicPrice.waived` also answers true for it, and `MagicalCommands.debugCastSkill` casts inside it. Every cost site already asks `MagicPrice.waived`.
- `gabriel_judgement` is a sub-skill and prints the "equip Gabriel" hint under the debug command. In `debugCastSkill`, route an Aegis or Gabriel sub-skill through `castSovereignAegisMode(player, state, parentId, mode)` after unlocking the parent.
- Real cost path for play tests: `maxMana = 500` in `run/config/magical-common.toml` (line 4, range 20 to 500), or creative mode, which `MagicPrice` already waives.
- Game tests cast inside `MagicPrice.waiving`.

### 1.4 Obtaining

Judgement and Sovereign Aegis are in no classifier set, so they come from `MagicContent.randomProficiencyReward` (weight 1 for code tier 3), Dungeon Tower skill rewards from floor 7, and Envy. The five new T4s are registered the same way and get the same three routes with no extra code. The reward weight is per tier, so the chance of rolling a T4 is unchanged; the pool inside it goes from 2 to 7.

Equinox and Event Horizon join `CREATED_SKILLS` and get `consuming(...)` recipes under `MagicalClasses.MAGIC_ORIGINATOR` in `MagicFusionService.RECIPES`, like Gabriel. The inputs are destroyed and can be earned again.

### 1.5 Allies

`SkillTargets.isOwnedBy(caster, target)` (new, public): vanilla `OwnableEntity` whose owner UUID is the caster's (wolves, cats, parrots, horses); the mod's own through a small interface `magic/service/CasterOwned { UUID casterOwner(); }` on `SpiritWolfEntity`, `EffigyEntity`, a manifested `FigmentEntity` and the caster's own `SleeperEntity`; and anything in the caster's vehicle stack. `SkillTargets.isHostile` and `isAlly` use it in place of the `TamableAnimal` line, so every skill in the mod spares them (today a spirit wolf is only saved by its own `hurtServer`, and is still shoved).

`magic/apex/ApexVictims.scan(level, cast, box)` is the only way a catastrophe finds bodies: `Bodies` sweep, then drop the caster, `isOwnedBy`, the acquitted and anything within 3 blocks of an acquitted player, and scoreboard teammates only when `apexSparesTeammates` is on (default off). Damage, shoves, statuses, wraps, crowns, coffins and gravity all read that list. Coronation's tolls never arc to a spared body, which overrides the design's "caster included".

Terrain is not selective: a spared pet standing on a column that is carved still falls.

### 1.6 Counters: acquittal, not cancel

Found while reading: `SpellEffectEntity.onCountered` and `onGluttonyCountered` discard the entity. One counter or one Gluttony devour would cancel a whole catastrophe.

- `SpellBehavior` gets two default hooks, `onCountered(fx, defender, counterSkill, clash)` and `onGluttonyCountered(fx, defender, clash)`, returning false. `SpellEffectEntity` asks them first and skips the discard when one returns true.
- `magic/apex/ApexCounter.offer(threat, players, window)` offers `MagicCounterService.offerCounter` once, at the commit window, to each player in the primary zone who is not spared, and expires the prompts when the window closes. Catastrophe handlers return `counterWindowTicks() = 0` so the generic windup offer stays off. The effect stays in `PHASE_WINDUP` until the window closes, because `canBeCounteredBy` requires it.
- A successful answer adds the defender to the cast's `Acquittal` set and plays `MagicCounterService.spawnClash`. The apex rule in `isValidCounter` already demands an apex answer for these.
- T4 Judgement keeps cancel-on-counter.

### 1.7 Who casts

- `MagicContent.CATASTROPHES` (the five T4s, the two T5s, `gabriel_judgement`) and `isCatastrophe(id)`.
- `MagicMobCastingService.canMobUse`: a skill at code tier 4, or a sub-skill of one, is never castable by a mob. A catastrophe is castable only by an Ascendant (`AscendantTier.isAscendant(difficulty)`). Without this gate a player clone, which copies the player's book, would cast them.
- Ascendant terrain follows `mobGriefing` through `EventHooks.canEntityGrief` (the mod never asks that rule today).

### 1.8 Kept from the design without change

Final Judgement keeps the id `gabriel_judgement`; the axis leans 15 degrees toward caster yaw + 135; no new shaders (vanilla `RenderType.lightning()` and `endGateway()` only); "the verdict pierces, the weather does not" (primary zone through `MagicDamageService.hurt(..., skillId)`, one ambient component per skill unattributed); interrupt during the telegraph halves the cooldown and refunds nothing; one live catastrophe per caster and three per dimension.

## 2. Shared foundations (package `magic/apex/`)

Pure, each with a JUnit test on exact values:

| Class | Holds | Test pins |
|---|---|---|
| `CatastropheTimeline` | named phases, `phaseAt(tick)`, `into(tick)`, `total()` | each skill's phase boundaries |
| `ZoneMath` | ring wall, sector, chord side, slanted capsule, sphere shell | drawn shape equals hit shape, per zone |
| `ErosionPlan` | integrity `clamp(hardness * 8, 4, 80)`, exposure, crack stage 0 to 9, nearest-first budgeted advance | exact stages; budget never exceeded |
| `CircleStack` | axis from tilt and azimuth, `pointAt(height)`, `capsuleContains` | offset 0.27 h at 15 degrees; nine heights and radii |
| `PrismCircle` | `colourAt(band, sector, time)` over the six-hue palette | neighbours two palette steps apart; travel one sector per 8 ticks |
| `ApexBudget` | token bucket: per cast and global | refill, starvation order, deferral not loss |
| `ApexTerrainMode`, `ApexTerrainRules` | the enum and `resolve(...)` | every override in 1.2 |
| `Acquittal` | acquitted ids, the 3-block companion rule | membership |
| `GravityWell`, `FallLedger` | 1.1 | blend at 20 and 40; landing detection |

Level side:

| Class | Role |
|---|---|
| `ApexService` | live casts by entity UUID (never saved), one per caster and `apexCastsPerDimension` per dimension, the global bucket on `ServerTickEvent.Post`, interrupt checks, cleanup on server stop, discard of an entity that loads with no cast |
| `ApexCast` | one cast: caster, skill, timeline, terrain session, acquittal, victims cache (rescanned every 5 ticks, at most 64) |
| `ApexTerrain` | the session API: `carve`, `place`, `transmute`, `crack`, `finish`; three implementations per 1.2; transmute tables |
| `ApexCracks` | `ServerLevel.destroyBlockProgress` with synthetic breaker ids hashed from position in a reserved negative range, frontier only, 48 a cast a tick, refreshed inside 400 ticks, cleared with stage -1 |
| `ApexMatter`, `ApexMatterGuard`, `ApexScars` | 1.2 |
| `ApexVictims`, `ApexCounter` | 1.5, 1.6 |

Client: `client/renderer/apex/PrismCircleMesh` (ring, polygon and star helpers copied from `JudgementBeamRenderer`, not moved, so the existing beam is untouched), `client/fx/apex/ApexFx` (sustained matter emitted on the client from synced state, as `PrimordialFx` does, honouring the particle setting and the lens rules).

Config (`MagicalConfig`, first enum and list in the file): `apexTerrain` (`defineEnum`, default `LASTING`), `apexCosmeticDimensions` (`defineListAllowEmpty`, default `magical:dungeon_tower`, `magical:tower_liminal`, `magical:chronos_end`), `apexSparesTeammates` (false), `apexBlocksPerTick` (160, range 16 to 1024), `apexCastsPerDimension` (3), `apexMobCasting` (true).

Commands (`MagicalCommands`): `/magical apex terrain <mode>` (session override for captures), `/magical apex show` (live casts, budget use, matter entries), `/magical apex clear` (end every cast).

## 3. Build order

Build and `.\gradlew build test runGameTestServer` green after every phase. One commit per phase.

### Phase 1: Event Horizon gravity spike (first, before anything else)

Build only `GravityWell` + test, a throwaway `EventHorizonEntity` with no damage, `EventHorizonClient`, the gravity modifier, and `/magical apex well` to raise one.

Go when all hold: a survival player is drawn to the core smoothly in `runClient`; a second player sees it; on `runServer` with `allow-flight=false` a player held at the core for 200 ticks is not kicked and no "moved too quickly" appears in the log; a game test shows the server never writes the fake player's velocity while a husk is pulled.

No-go: switch to the fallback in 1.1 and note it in the phase commit. Nothing else in the plan changes.

### Phase 2: foundations

Everything in section 2 and decisions 1.2 to 1.7 that is not a skill:

- Pure cores and their tests.
- `PrimordialService.hanging` extraction (behaviour unchanged; `PrimordialGameTests` must stay green).
- `ConjuredTerrainService.isHeld`.
- `SkillTargets.isOwnedBy`, `CasterOwned` on the four entities (`EffigyEntity` needs a getter).
- `SpellBehavior` counter hooks.
- `MagicPrice.waiving`, `debugCastSkill` changes, `refuseForMana`.
- `MagicContent.CATASTROPHES` (empty for now) and the `canMobUse` gate.
- Config keys, commands, lang for messages: `message.magical.apex.beyond_pool`, `.no_ground`, `.too_close`, `.one_at_a_time`, `.dimension_full`, `.not_here`, `.interrupted`, `.acquitted`.

Game tests (`magic/apex/ApexFoundationGameTests`, own stone floor in the template):

- LASTING carve is permanent, drops nothing, skips a chest and the block beside it, skips a cell beside water, takes a torch with it and drops no torch.
- A cancelled `BreakEvent` leaves the cell (subscribe a test listener).
- Placed matter broken by hand, by TNT and by a piston yields nothing.
- BORROWED comes back and lifts a husk out; COSMETIC changes no block.
- The caster's tamed wolf and spirit wolf are not in `ApexVictims.scan`; a husk is.
- A counter and a Gluttony devour on a test behaviour acquit and do not discard.
- A clone at difficulty 3 cannot use a catastrophe id; an Ascendant can.
- The global bucket caps total changes in a tick across two sessions.

### Phase 3: Final Judgement (`gabriel_judgement`, T5 Light)

Design section: Final Judgement. D = 640.

- `MagicContent:33`: `registerGraded("gabriel_judgement", LIGHT, BURST, 4, 4, 5, 640.0F, 0.0F, 3.4F, 220, 6000, 300, 0.0F, 0, 0xFFD700, DIVINE)`. Stays in `SUB_SKILLS`.
- `magic/skill/apex/FinalJudgementSkill` (constants, `cast(player, stats, sneak)`): range 64; entity lock through `AimResolver`, else the ground point, sneak forces ground; refused on open sky or an anchor nearer than 12.
- `MagicCastingService.castSovereignAegisMode:105`: the `GABRIEL_JUDGEMENT` branch calls `FinalJudgementSkill.cast` instead of `castJudgement`. Refund on false is already there.
- `entity/apex/FinalJudgementEntity` (new type in `MagicalEntities`, never saved, implements `CounterableSkillThreat` with acquittal) and `client/renderer/apex/FinalJudgementRenderer` (bound in `MagicalClientEvents.registerRenderers`): nine `PrismCircle`s on `CircleStack`, the white prism beam, masses through `MassCodec`.
- Zones and numbers from the design: core capsule impact 320 then 24 every 5 ticks, attributed; heat ring unattributed with Scorch; outer inflow through `SkillTargets.shove` every 10 ticks; erosion through `ErosionPlan` and `ApexTerrain`, cap 3000, bore depth 16, calcite lining with a diorite rim; cover rule (2 intact blocks along the axis).
- Statuses: Arraigned, Scorch (where the mod's statuses live; follow `MagicStatus.ASLEEP`).
- Attribution fix for T4 Judgement: `JudgementBeamEntity` stores a skill id (NBT, default `judgement`), `create` takes it from `stats.definition().id()`, and the three hard-coded `GABRIEL_JUDGEMENT.id()` uses (impact, splash, `counterSkillId`) read it. Nothing else about T4 Judgement changes.
- Feather sprite: three 8x8 frames added to `scripts/particle-sprites.py`, registered like the existing tinted sprites.
- Lang: `skill.magical.gabriel_judgement` = "Final Judgement", new `.desc`; `message.magical.final_judgement.no_anchor`; status names. Add `gabriel_judgement` to `CATASTROPHES`.
- Tests: `FinalJudgementTest` (timeline 60/70/270/300, core radius 6 to 8, damage table, full exposure 1280), `CircleStackTest`, `PrismCircleTest`; `FinalJudgementGameTests`: a husk in the core dies and one behind two blocks of cover on the axis does not take core pulses; a husk in the heat ring behind Ultimate Protection takes no heat but core damage pierces; the bore is carved and capped; a T4 Judgement kill is attributed to `judgement`.
- Capture: stage A (section 6) with `251:magical-debug skill magical:gabriel_judgement` and `-PautoScreenshot=281,313,323,401,511,561`; repeat at `time set midnight`.

### Phase 4: Day of Ash (T4 Fire)

- `registerGraded("day_of_ash", FIRE, BURST, 3, 4, 5, 160.0F, 0.0F, 1.0F, 120, 2400, 155, 0.6F, 0, 0xFF8A3D)`. Grade 4 so it wears the same cast-circle grade as its row-mates Judgement and Aegis.
- `magic/skill/apex/DayOfAshSkill` (`SkillModule` on `SpellEffectEntity`, template `magic/skill/primordial/SkyfallSkill`), registered in `MagicCastContentFire`; pure `magic/apex/AshRing` (radius over time: 3 to 24 at 0.45, hang 20, back at 0.5).
- Wall contact 9 a tick attributed; 3 blocks underground safe; water halves; Cinder burst within 4 for 80. Scorch transmutes at 96 edits a tick, no fire blocks.
- Matter on the client from the synced radius: `FLAME`, `LAVA`, `CAMPFIRE_SIGNAL_SMOKE`, `ASH`, `WHITE_ASH`, `SMALL_FLAME`.
- Tests: `AshRingTest` (ticks 40, 87, 107, 155; wall equals hit band); game test: a husk on the ring's path burns, one in a 3-deep pit does not, grass becomes coarse dirt.
- Capture: stage A, `251:magical-debug skill magical:day_of_ash`, `-PautoScreenshot=271,300,345,380,410`.

### Phase 5: Absolute Winter (T4 Water)

- `registerGraded("absolute_winter", WATER, BURST, 3, 4, 5, 220.0F, 0.0F, 1.0F, 130, 2400, 290, 0.0F, 0, 0x9EE7FF)`; `MagicCastContentWater`; `Accent.FROST`.
- `AbsoluteWinterSkill`; pure `magic/apex/RimeGauge` (gain 6 a block, 9 for sprint, jump, blink; decay 4 a second; Frozen at 100 for 80 ticks; Exposure 4 every 10 ticks +15% per consecutive, unattributed; Shatter 1.0 D frozen, 0.25 D + up to 0.5 D by Rime).
- Rime shows as vanilla `setTicksFrozen`. Coffin through the ledger always. Water to ice, snow layers, fire out through `ApexTerrain`.
- Tests: `RimeGaugeTest`; game test: a walking husk freezes and is shattered, a still one takes Exposure, the coffin comes back, a campfire lowers Rime.
- Capture: stage A plus `94:fill 96 118 96 104 118 104 water`, cast at 251, `-PautoScreenshot=290,360,480,545`.

### Phase 6: Lightless Hour (T4 Void)

- `registerGraded("lightless_hour", VOID, BURST, 3, 4, 5, 200.0F, 0.0F, 1.0F, 125, 2400, 270, 0.0F, 0, 0x7A4DFF)`; `MagicCastContentVoid`.
- `LightlessHourSkill`; pure `magic/apex/Unmaking` (4 x 1.2 per consecutive unlit pulse, cap x4, two lit pulses reset). Light eating: the three emitters nearest any victim every 10 ticks, never a block entity, lava stays. Slow and vanilla Darkness are the wardable weather.
- Shell on `RenderType.endGateway()` through a custom painter.
- Tests: `UnmakingTest`; game test: a husk in the dark dies, one beside a lantern lives until the lantern is eaten, a burning husk counts as lit.
- Capture: stage A plus torches (`94:setblock 98 119 100 torch;94:setblock 103 119 99 lantern`), cast at 251, midnight, `-PautoScreenshot=280,330,450,525`.

### Phase 7: Severed Horizon (T4 Spatial)

- `registerGraded("severed_horizon", SPATIAL, BURST, 3, 4, 5, 200.0F, 0.0F, 1.0F, 140, 2700, 260, 0.0F, 0, 0x88DFFF)`; `MagicCastContentSpatial`.
- `SeveredHorizonSkill`; pure `magic/apex/HorizonCuts` (six chords at 14, 11, 9, 7, 6, 5 turned by the golden angle from the cast seed; cut ticks 80 to 230 every 30; warning 24 ticks; mirror into the keep; wrap at the rim).
- Wraps and mirrors are teleports (`teleportTo`), never velocities. Seam 10; doomed slice 0.3 D; Final Cut 0.7 D. Kerf through `ApexTerrain`, at most 300 a cut over 10 ticks.
- Tests: `HorizonCutsTest` (chords, keep never empty, mirror lands in the keep); game test: a husk in a doomed slice is hurt and moved into the keep, one walking out wraps to the far rim.
- Capture: stage A, cast at 251, `-PautoScreenshot=290,305,335,425,515`, add a top view (`300:tp @s 100.5 150 100.5 0 90`).

### Phase 8: Coronation (T4 Arcane)

- `registerGraded("coronation", ARCANE, BURST, 3, 4, 5, 180.0F, 0.0F, 1.0F, 120, 2400, 290, 0.0F, 0, 0xB58CFF)`; `MagicCastContentArcane`.
- `CoronationSkill`; pure `magic/apex/CrownTolls` (`0.06 D x 1.3^(k-1)`: 11, 14, 18, 24, 31, 40, 52, 68; arc 50% within 5; pass on melee; at most 24 crowns nearest first).
- Arcs go only to bodies in `ApexVictims`. Crown is a `magical:sigil` halo through `Sigils` (Long Debt is the precedent). Amethyst ring and spokes, crying obsidian nodes, crater radius 2 on the last toll.
- Tests: `CrownTollsTest`; game test: a crowned husk takes eight tolls, a neighbour takes arcs, the caster and a tamed wolf beside it take none, the crown moves on a melee hit.
- Capture: stage A plus two more husks, cast at 251, `-PautoScreenshot=290,305,335,455,545`.

### Phase 9: Equinox (T5 fusion, Fire and Water)

- `register("equinox", FIRE, BURST, 4, 5, 420.0F, 0.0F, 1.0F, 240, 6000, 320, 0.0F, 0, 0xFF8A3D)`; add to `CREATED_SKILLS` and `CATASTROPHES`; handler in `MagicCastContentFusion`.
- `MagicFusionService.RECIPES`: `consuming("equinox", MagicContent.EQUINOX, MagicalClasses.MAGIC_ORIGINATOR, MagicContent.DAY_OF_ASH, MagicContent.ABSOLUTE_WINTER)`.
- Profile: `.nameStyle(SkillNameStyle.gradient(0xFF8A3D, 0x9EE7FF).bold())` (required by `VisualProfiles.validate` for a code-4 skill, and must be unique).
- `EquinoxSkill`; pure `magic/apex/EquinoxFronts` (fire wall from 40 closing 0.1 a tick, frost disc growing 0.066 a tick, twilight band, meeting near tick 241 at radius 16; sneak inverts). Reuses `AshRing` wall rules and `RimeGauge` at +7.
- Lang: skill, desc, `screen.magical.fusion.equinox.requirement`, `.loss`.
- Tests: `EquinoxFrontsTest` (fronts meet once, band width never negative, inverted is the mirror); game test: a husk in the band lives until the Meeting, the fusion consumes both inputs and grants Equinox; grep tests that count recipes or formulas and raise them.
- Capture: stage B, cast at 251, `-PautoScreenshot=300,340,420,495,510`.

### Phase 10: Event Horizon (T5 fusion, Void)

- `register("event_horizon", VOID, BURST, 4, 5, 520.0F, 0.0F, 1.0F, 260, 6000, 230, 0.0F, 0, 0xC9A6FF)`; `CREATED_SKILLS`, `CATASTROPHES`.
- Recipe: `consuming("event_horizon", MagicContent.EVENT_HORIZON, MagicalClasses.MAGIC_ORIGINATOR, MagicContent.LIGHTLESS_HOUR, MagicContent.SEVERED_HORIZON)`.
- Profile: `.nameStyle(SkillNameStyle.corrupted(0xC9A6FF, 0x7A4DFF, 5, 0.25F))`.
- `EventHorizonSkill` on the entity and client half proven in Phase 1 (or the fallback). Range 48, at least 16 from the caster, caster exempt.
- Damage: fall `(blocks − 3) x 0.012 D` attributed; pin 0.35 D then 0.03 D every 10 ticks; Implosion 0.6 D within 8, scaled up to 1.5 by what was eaten.
- Eating: hardness at most 0.8 within 16 nearest first as `MassCodec` masses (48 blocks, one new mass every 2 ticks); harder blocks crack within 10 and break within 6; cap 6000.
- Core: black sphere on `endGateway()`, rim on `lightning()`.
- Tests: `GravityWellTest`, `FallLedgerTest`; game test: a husk falls to the core and is hurt, the server never writes the fake player's velocity, gravity modifiers are gone after the cast and after the victim leaves, the fusion works.
- Capture: stage B, cast at 251, `-PautoScreenshot=300,325,400,485,500`; plus a first-person run without `-PautoCamera`, with `magical apex well`-style placement so the player is the one falling.

### Phase 11: Ascendants (optional, can be cut)

`MagicOpponentEntity.grantRoster` tier 10 gains `day_of_ash` and `lightless_hour`; both handlers get a `MobCastProfile` (self-centred, the sneak form). `MagicMobCastingService` scoring treats a catastrophe as an opener, at most one per fight phase. Game test: an Authority-tier Ascendant casts it with `mobGriefing false` and no block changes.

### Phase 12: verification, docs, context

Full run of section 7, then the documentation in section 8.

Per skill, files that every new skill touches (use `git show --stat 1e048ab`, the Primordial commit, as the checklist): `MagicContent`, the `MagicCastContent<School>` list, the module, an `EmblemId` and its art, a distinct `.impact(...)` triple for `VisualProfiles.validate`, `en_us.json`, and whichever asset tests enumerate skills (`HudLegibilityTest`, `PyramidLayersTest`, `TierShiftTest`).

## 4. Server and grief safety

- Budgets: 64 block changes a cast a tick (Day of Ash 96), 160 for the whole server through the shared bucket (config), 48 crack packets a cast a tick, 32 cells a tick when a BORROWED scar closes, edit caps 1500 (T4), 3000 (Final Judgement), 6000 (T5). Work over budget waits in the frontier; it is never dropped and never delays damage.
- Live casts: one per caster, three per dimension; a refused cast refunds.
- Scans: one victim scan per cast every 5 ticks, at most 64 bodies.
- No chunk loading: an unloaded cell is skipped; the anchor entity stays at the cast point (the Fault Line lesson).
- Protection: section 1.2 (refusals, spawn protection, break and place events, adventure mode, `mobGriefing`, dimension list, dream and pocket refusal).
- Dupes: carved blocks and hanging blocks drop nothing; placed matter drops nothing in any mode; cages are borrowed.
- Restart: casts are never saved. LASTING leaves what was already cut. BORROWED comes back through the ledger's orphan sweep.
- Players: the server writes no player velocity except the existing 10-tick shove; gravity modifiers are transient.

Performance check (Phase 12, and after Phases 3 and 10): on a superflat and on real terrain, in LASTING, run Final Judgement and Event Horizon with `/tick` profiling (or spark if present). Pass: mean tick cost added under 15 ms, no tick over 50 ms, with three casts live in one dimension. The lighting engine is the expected cost (a bore opens columns to the sky); the knob is `apexBlocksPerTick`. If `ConjuredTerrainService.isHeld` shows in the profile, add a position index to its ledger.

## 5. Risks

| Risk | Mitigation |
|---|---|
| Fly-kick or movement checks under client gravity | Phase 1 spike on `runServer`; fallback in 1.1 |
| Lighting cost of mass edits | budgets, the performance check, config knob |
| A claim mod that listens to something other than break and place events | `apexTerrain = COSMETIC` or the dimension list; say so in the config comment |
| `ApexMatter` growth | cap with oldest-first eviction, shown by `/magical apex show` |
| `BreakEvent` side effects in other mods (stats, XP) | events carry the real caster; nothing is "harvested"; verify the 1.21.4 event has no XP field |
| Row-count tests from the tier shift | section 0 |
| Endermen lifting placed matter | known gap, same as `ManifestGuard` |

## 6. Capture stages

In PowerShell, single-quote every `-P` argument that holds a comma. The dev world persists and LASTING scars it; the stage is rebuilt by `fill` on every run.

Stage A (T4 and Final Judgement, caster 30 blocks south of a husk, camera behind):

```
.\gradlew runClient '-PquickPlay=New World' '-PwindowSize=1280x720' '-PautoExit' '-PautoCamera=third_back' '-PautoScreenshot=<ticks>' '-PautoCommands=gamerule sendCommandFeedback false;gamerule doDaylightCycle false;gamerule doMobSpawning false;gamerule doMobLoot false;gamerule commandModificationBlockLimit 1000000;kill @e[type=!player];magical reset;magical hud race human;magical class unlock mystic;magical unlockall;time set noon;weather clear;forceload add 36 36 164 164;tp @s 100 200 100 0 0;76:fill 60 112 60 140 117 140 stone;78:fill 60 118 60 140 118 140 grass_block;80:fill 60 119 60 140 150 140 air;90:tp @s 100.5 119 70.5 0 5;92:summon husk 100.5 119 100.5 {NoAI:1b};<extras>;251:magical-debug skill magical:<id>'
```

Stage B (T5 fusions, reach 40): the same with the three fills widened to `44 .. 156` on x and z and the caster at `100.5 119 56.5`.

Screenshot ticks in section 3 are cast tick 251 plus the design's phase boundaries; adjust them to the final timeline constants. Keep them off multiples of ten after `magical reset`.

## 7. Verification

1. `.\gradlew build test` after each phase.
2. `.\gradlew runGameTestServer` after each phase.
3. The capture for the phase, at noon and at midnight, read against the design's look section.
4. Phase 1 and Phase 10: `.\gradlew runServer` with `allow-flight=false`, one client held at the core.
5. Phase 12: all three terrain modes by `/magical apex terrain`, the performance check, a real-cost cast with `maxMana = 500`, a cast at the default pool to see the `beyond_pool` message, both fusions through the Spell Creator screen, the codex T4 and T5 rows and the two name styles.

## 8. Docs and context, afterwards

- `CLAUDE.md`: a "Catastrophes" section (the shared machine, the three terrain modes and why LASTING skips the ledger, the acquittal rule, ally rule, mana and the debug waiver, the Event Horizon split and its game test, the capture stages); fix the Gabriel wording (Final Judgement, ground placement); note that `magical-debug skill` now waives the price.
- `SKILL_CREATION_NOTES.md`: a catastrophe checklist (timeline, zone test, terrain through `ApexTerrain`, victims through `ApexVictims`, counter through `ApexCounter`, client-side sustained matter).
- `.multimine/context/`: new `systems/apex.md`; registries for the two entity types, the config keys, the commands, the feather particle, `CATASTROPHES`, the two recipes; note the `SkillTargets` ownership change and the `SpellBehavior` hooks; add the tier-shift classes if still missing.

## 9. Open questions (recommendation first)

1. Teammates. Ordinary skills already spare scoreboard teammates through `isAlliedTo`; with the default off, catastrophes will hurt them. Recommended: keep the default off as decided, and say so in the config comment.
2. Widening `SkillTargets` so every skill spares owned horses, spirit wolves and effigies. Recommended: yes; it is the same rule the user asked for, and one predicate.
3. Mana and cooldown numbers in 1.3, including Final Judgement going from 116 and 4200 to 220 and 6000. Recommended: as tabled.
4. Cages (the ice coffin) always come back even in LASTING. Recommended: yes.
5. `ApexMatter` cap of 200 000 entries a level. Recommended: yes.
6. New T4s wear grade 4 like Judgement and Aegis. Recommended: yes.
7. Ascendant roster: Day of Ash and Lightless Hour at Authority tier only, as an optional last phase. Recommended: yes, cut it if time is short.
8. Flight inside Event Horizon (Mana Flight weakens the pull). Recommended: leave it for now and judge it in the Phase 10 play test.