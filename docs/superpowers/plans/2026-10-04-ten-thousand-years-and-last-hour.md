# Ten Thousand Years and The Last Hour Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Two new Tier 5 catastrophes - Ten Thousand Years (Void, decay waves) and The Last Hour (Arcane, a twelve-sector clock dial) - granted only by `/magical unlock` and `/magical unlockall`.

**Architecture:** Each skill is a pure arithmetic core in `magic/apex/` (pinned by JUnit), an unsaved controller entity extending `entity/apex/CatastropheEntity` that spends the shared apex budgets through `ApexTerrain`, a `SkillModule` in `magic/skill/apex/`, and an entity renderer on the fogless `ApexSkyRenderType`. A `COMMAND_ONLY_SKILLS` set in `MagicContent` keeps both off every random route.

**Tech Stack:** NeoForge 21.4.157 (Minecraft 1.21.4), Java 21, JUnit 5, NeoForge game tests, Python 3 + Pillow for generated textures.

**Spec:** `docs/superpowers/specs/2026-10-04-ten-thousand-years-and-last-hour-design.md`

## Global Constraints

- Code tier 4 (shown "Tier 5"), grade 4, required level 5; registered with `MagicContent.register(...)` appended after `CYCLONE` so no existing skill index moves.
- Not fusions: no `MagicFusionService` recipe, not in `CREATED_SKILLS`.
- Only `/magical unlock` and `unlockall` grant them; no level-up reward, tower offer or Envy.
- Terrain edits only through `ApexTerrain`; ground never becomes air (vegetation may wither to air).
- No new shaders; visuals are generated sprites on `ApexSkyRenderType` plus vanilla/tinted particles.
- A static field never reads a registry holder (`StaticRegistryReadTest`).
- Ten Thousand Years: mana 250, cooldown 6000, damage 480, colour `0xB8A07E`, name `gradient(0xB7C9A6, 0xD8B994)`.
- The Last Hour: mana 230, cooldown 6000, damage 400, colour `0xDDB84A`, name `sweep(0xDDB84A, 0xFFF1C2, 60, 2.0F).bold()`.
- Commits: none during this work - the working tree already holds the user's uncommitted changes.

## File structure

| File | Responsibility |
|---|---|
| `magic/apex/ApexDecay.java` | Pure aging table: `Kind`, `Outcome`, one step per wave, settle over a hollow |
| `magic/apex/AgeLedger.java` | Pure per-column aging state of one cast (steps, ENDED, INERT) |
| `magic/apex/TenThousandYears.java` | Pure timing, density, catch window and damage of Ten Thousand Years |
| `magic/apex/LastHour.java` | Pure dial geometry, hand angles and eruption schedule of The Last Hour |
| `magic/apex/ApexAging.java` | Transient max-health slices, strongest of overlapping casts wins |
| `magic/apex/ApexAim.java` | Shared ground aim (range, min distance, refusal messages) and facing angle |
| `magic/apex/ApexSurface.java` (modify) | `decayKind`, `decayColumn` - the level side of `ApexDecay` |
| `entity/apex/TenThousandYearsEntity.java` | The cast: waves, bodies, terrain |
| `entity/apex/LastHourEntity.java` | The cast: dial stamp, eruptions, tolling, stroke |
| `magic/skill/apex/TenThousandYearsSkill.java`, `LastHourSkill.java` | Aim, refusal, cast entry, tuning view, visual profile |
| `client/renderer/apex/TenThousandYearsRenderer.java`, `LastHourRenderer.java` | Wave rings; dial, numerals, hands |
| `client/renderer/apex/PrismCircleMesh.java` (modify) | Textured line, cell and wall helpers |
| `scripts/ages-art.py`, `scripts/last-hour-art.py` | Generated pale textures under `textures/entity/apex/` |
| `magic/MagicContent.java`, `tower/DungeonTowerService.java`, `magic/PlayerMagicState.java` (modify) | Registrations, command-only routes, Envy fix |

Particles are sent from the server (`ServerLevel.sendParticles`, as `FinalJudgementEntity` does); no client FX classes.

---

### Task 1: Register both skills and keep them command-only (with the Envy fix)

**Files:**
- Modify: `src/main/java/com/efkrdnz/magical/magic/MagicContent.java` (after `CYCLONE`, the reward filters, new set)
- Modify: `src/main/java/com/efkrdnz/magical/tower/DungeonTowerService.java:286-296`
- Modify: `src/main/java/com/efkrdnz/magical/magic/PlayerMagicState.java:1994`
- Test: `src/test/java/com/efkrdnz/magical/magic/CommandOnlySkillsTest.java`; update `TierShiftTest`

**Interfaces:**
- Produces: `MagicContent.TEN_THOUSAND_YEARS`, `MagicContent.LAST_HOUR`, `MagicContent.COMMAND_ONLY_SKILLS`, `MagicContent.isCommandOnly(ResourceLocation)`, `MagicContent.envyMayAwaken(MagicSkillDefinition)`, `DungeonTowerService.offersGeneralSkill(MagicSkillDefinition, int maxTier, Set<ResourceLocation> classRewards, PlayerMagicState)`.

- [ ] Step 1: Write `CommandOnlySkillsTest`: both ids are in `ALL_SKILLS` and `commandIds()`, not created, not sub-skills; `randomProficiencyReward(every other id, random)` returns null; `offersGeneralSkill(skill, 4, Set.of(), freshState)` is false for both; `envyMayAwaken` is false for both, `EVENT_HORIZON`, `GABRIEL`, `GABRIEL_JUDGEMENT`, and true for `ARCANE_SNAP` and `JUDGEMENT`; no `MagicFusionService` recipe outputs either id.
- [ ] Step 2: Run `.\gradlew test --tests "com.efkrdnz.magical.magic.CommandOnlySkillsTest"`, expect compile failure.
- [ ] Step 3: Add the registrations:
  ```java
  public static final MagicSkillDefinition TEN_THOUSAND_YEARS = register("ten_thousand_years", MagicSchool.VOID, MagicSkillType.BURST, 4, 5, 480.0F, 0.0F, 1.0F, 250, 6000, 880, 0.0F, 0, 0xB8A07E, MagicAttribute.DARK);
  public static final MagicSkillDefinition LAST_HOUR = register("last_hour", MagicSchool.ARCANE, MagicSkillType.BURST, 4, 5, 400.0F, 0.0F, 1.0F, 230, 6000, 620, 0.0F, 0, 0xDDB84A);
  public static final Set<ResourceLocation> COMMAND_ONLY_SKILLS = Set.of(TEN_THOUSAND_YEARS.id(), LAST_HOUR.id());
  public static boolean isCommandOnly(ResourceLocation id) { return COMMAND_ONLY_SKILLS.contains(id); }
  public static boolean envyMayAwaken(MagicSkillDefinition d) {
      return !isCreatedSkill(d.id()) && !isSubSkill(d.id()) && !isCommandOnly(d.id()) && d.tier() < SkillNames.LETTERED_TIER;
  }
  ```
  Fold the two reward lambdas into `private static boolean rewardCandidate(MagicSkillDefinition skill, Set<ResourceLocation> unlocked)` with `&& !isCommandOnly(skill.id())`; add the same check to `isStarterBonusCandidate`. Extract the tower filter into `offersGeneralSkill` with `|| MagicContent.isCommandOnly(skill.id())`. Replace the Envy guard `definition.tier() >= 5` with `!MagicContent.envyMayAwaken(definition)`.
- [ ] Step 4: Add both ids to `TierShiftTest`'s `shift(4, 4, ...)` list and its Tier 5 set.
- [ ] Step 5: Run the two test classes, expect PASS.

### Task 2: The aging table and ledger (pure)

**Files:** Create `magic/apex/ApexDecay.java`, `magic/apex/AgeLedger.java`; Test `src/test/java/com/efkrdnz/magical/magic/apex/ApexDecayTest.java`, `AgeLedgerTest.java`.

**Interfaces (produces):**
- `enum ApexDecay.Kind { STONE, POLISHED, MASONRY, CRACKED_MASONRY, COBBLE, GRAVEL, SANDSTONE, GRASS, DIRT, COARSE, SAND, LOG, STRIPPED_LOG, LEAVES, PLANT, CROP, DEAD, COPPER, ANVIL, SNOW_LAYER, FLUID, OTHER }`
- `enum ApexDecay.Outcome { NONE, BASE_STONE, CRACKED, COBBLE, GRAVEL, SAND, DIRT, COARSE_DIRT, STRIPPED, NEXT_COPPER, NEXT_ANVIL, WITHER }`
- `static Outcome age(Kind)`, `static Kind after(Outcome, Kind)` (the kind a cell becomes, for chain tests), `static boolean vegetation(Kind)`, `static boolean chainEnd(Kind)`, `static Outcome settle(Outcome, boolean belowFree)`.
- `enum ApexDecay.Ground { UNLOADED, STILL, AGED, ENDED, AT_END }`, `static int pack(int edits, Ground)`, `static int edits(int)`, `static Ground ground(int)`.
- `AgeLedger(int radius)`: `inside(dx,dz)`, `steps(dx,dz)`, `record(dx,dz,Ground)`, `ended(dx,dz)`, `inert(dx,dz)`, `skip(dx,dz)`, `spares(dx,dz)`.

Chains (one `age` step each): STONE->COBBLE->GRAVEL->SAND; POLISHED->BASE_STONE (then STONE); MASONRY->CRACKED->COBBLE->GRAVEL->SAND (CRACKED_MASONRY->COBBLE); SANDSTONE->SAND; GRASS->DIRT->COARSE_DIRT->SAND (DIRT->COARSE_DIRT, COARSE->SAND); LOG->STRIPPED; COPPER->NEXT_COPPER; ANVIL->NEXT_ANVIL; LEAVES/PLANT/CROP/SNOW_LAYER->WITHER; SAND, STRIPPED_LOG, DEAD, FLUID, OTHER->NONE. `settle(GRAVEL|SAND, true)` = COARSE_DIRT.

- [ ] Step 1: Tests: every chain step above; WITHER only for vegetation kinds; every ground kind reaches a chain end within 4 steps by iterating `after(age(k), k)`; `settle` over a free cell; pack/unpack round-trip. Ledger: `record(AT_END)` on a first read sets INERT and `spares` false; reaching ENDED sets `spares` true; out-of-grid `spares` false; steps count up to 7.
- [ ] Step 2: Run, expect compile failure. Step 3: implement. Step 4: run, expect PASS.

### Task 3: Ten Thousand Years arithmetic (pure)

**Files:** Create `magic/apex/TenThousandYears.java`; Test `magic/apex/TenThousandYearsTest.java`.

**Interfaces (produces):** constants `GATHER 40, WAVES 4, WAVE_GAP 100, WAVE_SPEED 0.2, SETTLE 40, RADIUS_BASE 100, RANGE 64, MIN_DISTANCE 12, EDIT_CAP 20000, COLUMN_VISITS 480, STEP_CAP 2400, COUNTER_FROM 28, COUNTER_UNTIL 40, CORE 0.95, HEART 0.12, FALL 3.0, RIM 0.04, SLICE 0.15, MAX_SLICES 4, WAVE_SHARE 0.04, HIT_RIM 0.4, CATCH 2.0, BAND_BELOW 32, BAND_ABOVE 48`; `static double testRadius, testDensity`; `record Times(double tempo, double radius, int gap, double speed, int travel, int agesEnd, int total)` with `launch(int k)`, `front(int k, double tick)` (-1 before launch, else `min(radius, (tick - launch) * speed)`), `timeline()`; `static Times times(double tempo, double radius)`; `static double density(double s)`; `static boolean ages(int dx, int dz, int wave, double radius, long seed)`; `static boolean caught(double front, double distance)`; `static double waveHit(double damage, double s)`; `static double castRadius(double sizeFactor)`; `static int editCap(double radius)`.

- [ ] Step 1: Tests: launches 40/140/240/340 and total 880 at tempo 1, R 100; gap 63 and speed 0.32 at tempo 1.6; `front(0, 540) == 100`; density monotone non-increasing over s in [0,1], >= 0.9 for s <= 0.12, == RIM at s = 1; `sum over DiscRings.of(100) of density(r/100) * 4 <= 18600`; `caught(10.5, 10) && !caught(13, 10) && !caught(9, 10)`; `waveHit(480, 0) == 19.2`, `waveHit(480, 1) == 7.68`; `MAX_SLICES * SLICE == 0.6`; `testDensity` above zero forces `ages` true everywhere.
- [ ] Step 2-4: fail, implement, pass.

### Task 4: The Last Hour arithmetic (pure)

**Files:** Create `magic/apex/LastHour.java`; Test `magic/apex/LastHourTest.java`.

**Interfaces (produces):** constants `SECTORS 12, TURNS 3, SECTOR = 2pi/12, TURN_BASE {240,160,100}, TURN_MIN 24, WINDING 40, TOLLING 30, STROKE_HOLD 20, SILENCE 30, COUNTER_FROM 28, COUNTER_UNTIL 40, RADIUS_BASE 100, HUB_PER_HUNDRED 8, HUB_MIN 5, RANGE 64, MIN_DISTANCE 12, BAND_BELOW 16, BAND_ABOVE 32, ERUPTION_SHARE 0.03, STROKE_SHARE 0.25, TURN_HEAT {0.10,0.14,0.18}, STROKE_HEAT 0.25, LINE_HEAT 0.6, LINE_CERTAINTY 0.97, SPOKE_HALF 1.0, RIM_HALF 1.0, EDIT_CAP 18000, COLUMN_VISITS 420, STAMP_CHECKS 1200, QUAKE_ERUPTION 0.25, QUAKE_STROKE 0.9`; `static double testRadius`; `record Times(double tempo, int[] turnStart, int[] turnTicks, int tollFrom, int stroke, int total)` with `timeline()`; `static Times times(double tempo)`; `static double hub(double radius)`; `static int sectorOf(double dx, double dz, double theta0)`; `static boolean inRing(double r, double hub, double radius)`; `static boolean onDialLine(int dx, int dz, double radius, double hub, double theta0)`; `static double progress(Times, double tick)` (0..3); `static double minuteAngle(double theta0, Times, double tick)`; `static double hourAngle(double theta0, Times, double tick)`; `static int eruptionTick(Times, int turn, int sector)`; `static int eruptionAt(Times, int tick)` (sector or -1); `static int turnAt(Times, int tick)`; `static int lastStruck(Times, int tick)`; `static int armedSector(Times, int tick)`; `static int strokeSafe()` (=3); `static boolean strokeStrikes(int sector, boolean inHub)`; `static double eruption(double damage)`; `static double stroke(double damage)`; `static double castRadius(double sizeFactor)`; `static int editCap(double radius)`.

Bearing is `atan2(dz, dx)` (from +x toward +z: clockwise from above). Sector k is centred on `theta0 + k * SECTOR`. `minuteAngle = theta0 - SECTOR/2 + 2pi*progress`; `hourAngle = theta0 + SECTOR*progress`; `eruptionTick(n, j) = turnStart[n] + floor((j + 0.5) * turnTicks[n] / 12)`.

- [ ] Step 1: Tests: `sectorOf` returns k at `theta0 + k*SECTOR` for every k and theta0 in {0, 1.3, -2}; increasing bearing advances the sector; turn ticks 240/160/100, tolling 540, stroke 570, total 620 at tempo 1; tolling is 30 at tempo 0.6 and 1.6; the 36 eruption ticks are strictly increasing and each sector appears once per turn; at each eruption tick the minute hand is within half a sector of the sector's centre (wrapping); `hourAngle` at the end of turn n points into sector n+1 (n = 0,1,2); `strokeStrikes` false only for sector 3 outside the hub; `eruptionAt` never returns a sector for ticks before `turnStart[0]` or at or after `tollFrom`; `lastStruck` after the first eruption equals 0; `eruption(400) == 12`, `stroke(400) == 100`; `hub(100) == 8`, `hub(50) == 5`.
- [ ] Step 2-4: fail, implement, pass.

### Task 5: Max-health slices and the shared aim

**Files:** Create `magic/apex/ApexAging.java`, `magic/apex/ApexAim.java`; modify `magic/skill/fusion/EquinoxSkill.java` (`theta0For` delegates to `ApexAim.facing`).

**Interfaces (produces):**
- `ApexAging.MODIFIER` (`magical:apex_aging`), `take(UUID cast, LivingEntity body, int slices)`, `releaseAll(UUID cast)`, `slicesOn(LivingEntity)`; `@EventBusSubscriber` releasing everything on `ServerStoppingEvent` and a body's holds on `PlayerEvent.PlayerChangedDimensionEvent`. Strongest wins: worn amount `-TenThousandYears.SLICE * max(slices)` as `ADD_MULTIPLIED_TOTAL`, written only on a change, health clamped to the new max.
- `ApexAim.groundPoint(ServerPlayer, double range, double minDistance)` returns `Vec3` (hit x, block y + 1, hit z) or null after telling the player `message.magical.apex.no_ground` / `message.magical.apex.too_close`; `ApexAim.facing(ServerPlayer)`.

- [ ] Steps: implement; covered by the game tests in Tasks 7 and 8 (aging removed at cast end; open sky refused).

### Task 6: The level side of aging

**Files:** Modify `magic/apex/ApexSurface.java` (append `decayKind`, `decayColumn`; `classify` and `burnColumn` untouched).

**Interfaces (produces):** `static ApexDecay.Kind decayKind(BlockState)`; `static int decayColumn(ApexTerrain terrain, ServerLevel level, int x, int z, Consumer<BlockPos> withered)` returning `ApexDecay.pack(edits, ground)`.

Walk from `WORLD_SURFACE` down at most `COLUMN_DEPTH`; unloaded chunk -> `pack(0, UNLOADED)`; vegetation steps (wither via `carve`, others via `transmute`) and the walk continues; the first ground cell is aged once through `settle(outcome, FallingBlock.isFree(level.getBlockState(pos.below())))` and the walk stops, returning AGED, ENDED (the new kind is a chain end or settled) or AT_END (it was already a chain end) or STILL (NONE/FLUID/OTHER). Target states: base stone keeps family (deepslate -> cobbled deepslate, red sandstone -> red sand, polished X -> X, smooth stone -> stone); stripping `AxeItem.getAxeStrippingState`; copper `WeatheringCopper.getNext(block).map(b -> b.withPropertiesOf(state))`; anvil `AnvilBlock.damage(state)` (null stays); a plant withers to `Blocks.DEAD_BUSH` when `canSurvive` there and it is a single block, otherwise to air.

- [ ] Steps: implement; covered by `TenThousandYearsGameTests` (stone ages to sand, gravel over a hollow settles).

### Task 7: Ten Thousand Years - entity, module, wiring, game tests

**Files:** Create `entity/apex/TenThousandYearsEntity.java`, `magic/skill/apex/TenThousandYearsSkill.java`, `magic/apex/TenThousandYearsGameTests.java`; modify `registry/MagicalEntities.java` (`TEN_THOUSAND_YEARS`), `magic/cast/MagicCastContentVoid.java`, `magic/visual/EmblemId.java` (`TEN_THOUSAND_YEARS`), `client/renderer/fx/FxTextures.java`, `magic/TuningReadout.java`, `assets/magical/lang/en_us.json`, `MagicSkillTuningViewTest`, `TuningReadoutTest`, `ApexManaFloorTest`.

**Interfaces:** Consumes Tasks 2, 3, 5, 6. Produces `TenThousandYearsEntity.create(ServerPlayer, MagicSkillResolvedStats, Vec3 centre, int startTick)`, `radius()`, `tempo()`, `times()`, `columnsRead()`, `slicesTaken(UUID)`.

Tick: owner/cast checks; end at `total`; counter offered over [28, 40) to players inside R; at each launch a quake (0.3, 1.2R, 20) and a bell; bodies from `cast.victims(zone)` - per wave k, a body whose horizontal distance d < R is `caught(front_k, d)` and not yet struck by k is marked, spared if `ledger.spares` its column, else `ApexAging.take` (slices + 1, capped), attributed `strike(waveHit)`, and a baby `AgeableMob` grows up; terrain (not in COSMETIC): `perTick(liveCount <= 1 ? APEX_BLOCKS_PER_TICK : 96)`, oldest wave first, advance `waveIndex[k]` to `rings.indexAt(front_k)` while visits < `COLUMN_VISITS`, steps < `STEP_CAP` and `canSpend()`, skipping `r >= R`, `ledger.skip`, and `!ages`; record into the ledger; crack up to 6 aged cells a tick, 1500 in all; server particles (dust plume and ash) along each front, at most 40 a tick. `remove()` releases `ApexAging`.

Module: `refuses` = `!ApexService.admit || ApexAim.groundPoint(...) == null`; `aimRange` 64, `aimTolerance` 0, `counterWindowTicks` 0; `TuningView(true,true,true,false,true,"screen.magical.tuning.ages_toll","screen.magical.tuning.wave_speed","screen.magical.tuning.ages_reach",null,"screen.magical.tuning.mana_mercy")`; profile Void material, emblem `TEN_THOUSAND_YEARS`, one HOT layer, `nameStyle(gradient(0xB7C9A6, 0xD8B994))`.

Game tests (batch each its own, template `unwaking_empty`, `ApexService.clear` before and after, `TenThousandYears.testRadius`/`testDensity` reset): `stoneAgesToSandAndNeverToAir`, `gravelOverAHollowSettlesAsCoarseDirt`, `aBodyOnGroundThisCastFinishedIsSpared`, `aBodyOnDesertSandIsStillAged`, `theMaxHealthSliceComesOffWhenTheCastEnds`, `aBabyCrossedByAWaveGrowsUp`, `cosmeticTouchesNoTerrainButStillAges`, `anAimAtOpenSkyIsRefusedAndCostsNothing`.

- [ ] Steps: write the game tests; implement; `.\gradlew build`; `.\gradlew test`; `.\gradlew runGameTestServer`.

### Task 8: The Last Hour - entity, module, wiring, game tests

**Files:** Create `entity/apex/LastHourEntity.java`, `magic/skill/apex/LastHourSkill.java`, `magic/apex/LastHourGameTests.java`; modify `MagicalEntities` (`LAST_HOUR`), `MagicCastContentArcane`, `EmblemId` (`LAST_HOUR`), `FxTextures`, `TuningReadout`, lang, and the three tuning tests.

**Interfaces:** Consumes Tasks 4, 5. Produces `LastHourEntity.create(ServerPlayer, MagicSkillResolvedStats, Vec3 centre, double theta0, int startTick)`, `radius()`, `tempo()`, `theta0()`, `times()`, `columnsRead()`, `hitsOn(UUID)`.

Tick: counter over [28, 40); stamp the dial lines in ring order (`STAMP_CHECKS` a tick) with `burnColumn(LINE_HEAT, LINE_CERTAINTY)`; on `eruptionAt(t) = s`, strike every victim in sector s outside the hub within the band for `eruption(D)` (attributed; mobs pushed up 0.35), queue the sector's columns (`Meridian.Bearings.unitsAt` between the sector's edges) at `TURN_HEAT[turn]`, runes/shards/dust over the sector and a quake; tolls at `tollFrom`, +10, +20 with sigils over the safe sector; at `stroke`, a fresh scan striking `stroke(D)` on every body where `strokeStrikes(sector, inHub)`, the eleven sectors and the hub queued at `STROKE_HEAT`, flash and quake; the queue burns up to `COLUMN_VISITS` columns a tick (`burnColumn`, certainty 0, never digging).

Module: as Task 7 with `LastHour.RANGE`, facing from `ApexAim.facing`, `TuningView(..., "screen.magical.tuning.stroke", "screen.magical.tuning.clockwork", "screen.magical.tuning.dial_radius", null, "screen.magical.tuning.mana_mercy")`; profile Arcane material, emblem `LAST_HOUR`, `nameStyle(sweep(0xDDB84A, 0xFFF1C2, 60, 2.0F).bold())`.

Game tests: `theStrokeSparesTheHourSectorAndStrikesTheRest`, `aBodyInOneSectorIsStruckOncePerTurn`, `theHubIsQuietUntilTheStroke`, `eruptionsNeverDig`, `cosmeticTouchesNoTerrain`.

- [ ] Steps: write the game tests; implement; build; test; game tests.

### Task 9: Art and renderers

**Files:** Create `scripts/ages-art.py`, `scripts/last-hour-art.py`, the textures `ten_thousand_years_wave.png`, `last_hour_band.png`, `last_hour_numerals.png`, `last_hour_hand.png`, `last_hour_fill.png`; `client/renderer/apex/TenThousandYearsRenderer.java`, `LastHourRenderer.java`; modify `PrismCircleMesh.java`, `client/MagicalClientEvents.java`; Test `magic/apex/AgesArtTest.java`, `LastHourArtTest.java`.

- [ ] Steps: art tests (sizes, coverage, pale, distinct numerals) fail; write and run the scripts; tests pass; renderers drawn from the synced start, radius, tempo and theta0 (no per-tick sync); renderer binds.

### Task 10: Budgets, docs, verification

**Files:** Modify `magic/apex/ApexPerfGameTests.java` (new batch `apex_perf_4` with both casts), `CLAUDE.md`, `SKILL_CREATION_NOTES.md`.

- [ ] Steps: perf test; `.\gradlew build`, `.\gradlew test`, `.\gradlew runGameTestServer`; one capture of each in a fresh world (spec section 7) and read the screenshots; docs.
