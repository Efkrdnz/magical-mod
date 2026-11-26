# Asset pipeline - Blockbench to the game

Everything in the other sheets in this folder lands through one road, and the road already exists: the
eldritch school loads real Bedrock geometry exported from Blockbench. Three classes do the whole job.
`GeoModelParser` reads the JSON into a record in the file's own space and converts nothing.
`GeoModelBaker` converts once, into vanilla `ModelPart`s, and is the only place in the mod where a
coordinate changes meaning. `EldritchModels` is a resource reload listener that finds every export in
one folder, bakes it, pairs it with its two textures and hands it out by name. There is no animation
format: a `.geo.json` in this repo is a **static rest pose**, and the motion is Java that writes into
the bones by name every frame (`EldritchPose`, `EldritchConstructRenderer.posture`). That is the single
most important fact for a modeller here. A model that does not name the bones the code will drive
cannot be animated, and a model that renames one silently stops moving.

Read this file once before authoring anything. The constraints below are quoted out of the source, not
out of general Blockbench advice, and several of them are narrower than what Blockbench will happily
export.

---

## 1. What the parser accepts, and what it refuses

`src/main/java/com/efkrdnz/magical/client/model/geo/GeoModelParser.java` reads the Bedrock entity
geometry format as Blockbench writes it for **format version 1.12.0**. It is a deliberately small
subset. Everything it does not name below is ignored without comment.

Accepted keys, and nothing else is read:

| Path | Type | Default | Notes |
|---|---|---|---|
| `minecraft:geometry[0]` | object | required | **Only index 0 is read.** A file with several geometries silently loses all but the first. |
| `.description.identifier` | string | `""` | Stored, never used for lookup. The lookup key is the filename. |
| `.description.texture_width` | int | `64` | Passed to `LayerDefinition.create`. Must match the actual PNG or the UVs slide. |
| `.description.texture_height` | int | `64` | Same. |
| `.bones[]` | array | empty | Order is irrelevant; a child may appear before its parent (`GeoModelBaker.define` recurses). |
| `bone.name` | string | **required** | A bone with no name throws `a bone without a name`. |
| `bone.parent` | string | none | Must name a bone in the same file. |
| `bone.pivot` | 3 floats | `[0,0,0]` | |
| `bone.rotation` | 3 floats | `[0,0,0]` | Degrees, signs kept. |
| `bone.mirror` | bool | `false` | Inherited by its cubes unless a cube sets its own. |
| `bone.cubes[]` | array | empty | |
| `cube.origin` | 3 floats | **required** | |
| `cube.size` | 3 floats | **required** | |
| `cube.uv` | **2 floats** | `[0,0]` | Box UV corner. See the refusal below. |
| `cube.inflate` | float | `0.0` | Becomes a `CubeDeformation`. |
| `cube.mirror` | bool | the bone's | |
| `cube.rotation` | 3 floats | none | Makes this cube its own part. See section 2. |
| `cube.pivot` | 3 floats | the cube's centre | Only meaningful with `rotation`. Bedrock rotates a pivot-less cube about its own centre and the parser fills that in: `origin + size/2`. |

Silently ignored: `format_version` (never read - a 1.8.0 export with a `geometry.name` top-level object
has no `minecraft:geometry` array and is refused, but a 1.16/1.19 export parses fine), `visible_bounds_*`
(culling is the entity renderer's job, not the model's), `binding`, `locators`, `poly_mesh`,
`texture_meshes`, `render_group_id`, `reset`, `neverRender`, and any animation block.

Six things are refused, each with the fix in the message. All six throw `GeoFormatException`, which
`EldritchModels.prepare` catches and logs as:

```
[magical] Eldritch model magical:models/entity/eldritch/<name>.geo.json skipped: <reason>
```

The model is then simply absent. Nothing crashes. `EldritchModels.get` logs the absence once:

```
[magical] No eldritch model named <name>: expected assets/magical/models/entity/eldritch/<name>.geo.json
```

and the construct draws its FX and no creature. **If a new model does not appear in game, the answer is
in the log, on one of those two lines. Check it before touching anything.**

The six refusals:

1. **Per-face UV.** `bone <name> has a cube with per-face UV; export with Box UV`. This is the one you
   will hit. In Blockbench, `File > Project` (or the project settings gear) has a **UV Mode** toggle -
   it must be **Box UV**, not Per-face UV. Per-face UV writes `"uv": {"north": {...}, ...}` as an object;
   the parser checks `isJsonArray()` and refuses by bone name, because the fix is in Blockbench and not
   in Java. `GeoModelParserTest.perFaceUvIsRefusedByBoneName` pins both the bone name and the words
   "Box UV" being in the message.
2. **No geometry.** `no minecraft:geometry entry - export a Bedrock entity geometry`. You exported a
   Java block/item model, or an OBJ, or a 1.8.0 geometry.
3. **A nameless bone.** `a bone without a name`.
4. **A wrong-length array.** `<key> needs <n> numbers, has <m>` - a `pivot` with two entries, a `uv`
   with four.
5. **A cube with no `origin` or no `size`.** `bone <name> has a cube without an origin or a size`.
   Blockbench does not write this, but a hand-edited or script-generated file will - `scripts/eldritch-placeholders.py`
   is one keystroke away from it.
6. **Not JSON, or not an object.** `not a geometry file: <parser message>` - the whole file failed to parse
   or the root was an array. Usually a `.bbmodel` saved instead of exported.

One more, thrown later, at bake time rather than parse time:
`bone <child> names a parent that is not there: <parent>`.

Two things the parser will accept that will still ruin the model, because nothing checks them:

- **Duplicate bone names.** `GeoModelBaker` keys its `definitions`, `parents` and `parts` maps by bare
  name and calls `addOrReplaceChild`. Two bones called `arm` means one bone called `arm`. Bone names
  must be unique across the whole file, not just within a parent.
- **A `texture_width`/`texture_height` that disagrees with the PNG.** The UVs are divided by the numbers
  in the description, not by the image. If they differ, every face is wrong and nothing is logged.

---

## 2. The coordinate convention

Bedrock is y **up**. Vanilla model space is y **down** (the entity renderer's `pose.scale(-scale, -scale, scale)`
in `EldritchConstructRenderer.creature` flips it back at draw time). `GeoModelBaker` is the only place
that conversion happens, and the whole of it is:

- **x** as written.
- **y** negated, and a box starts at the **top** of the Bedrock box rather than the bottom.
- **z** as written.
- **Rotation degrees keep their sign** on all three axes. They are converted to radians and nothing else.
- A **cube with its own `rotation` becomes its own part**, because a vanilla cube cannot be rotated
  alone. The baker emits it as a child part named `<bone>$cube<n>`, where `n` counts only the rotated
  cubes on that bone.

The two lines that do it, from `GeoModelBaker`:

```java
// the bone's part, placed relative to its parent's pivot
PartPose.offsetAndRotation(
    p[0] - parentPivot[0], -(p[1] - parentPivot[1]), p[2] - parentPivot[2],
    rad(bone.rotation()[0]), rad(bone.rotation()[1]), rad(bone.rotation()[2]))

// one box, relative to the pivot it hangs from
cubes.texOffs(round(uv[0]), round(uv[1])).mirror(cube.mirror())
     .addBox(o[0] - pivot[0], -(o[1] + s[1]) + pivot[1], o[2] - pivot[2], s[0], s[1], s[2],
             new CubeDeformation(cube.inflate()));
```

### Worked example: `seg1` out of the real `tentacle.geo.json`

The file says:

```json
{ "name": "seg1", "parent": "seg0", "pivot": [0, 4, 0],
  "cubes": [ { "origin": [-1.75, 4, -1.75], "size": [3.5, 4, 3.5], "uv": [0, 8] } ] }
```

and `seg0` has `"pivot": [0, 0, 0]`.

The part pose. Parent pivot is `[0,0,0]`, this bone's pivot is `[0,4,0]`:

- x: `0 - 0` = **0**
- y: `-(4 - 0)` = **-4**
- z: `0 - 0` = **0**
- rotation: the bone has none, so `(0, 0, 0)`

`PartPose.offsetAndRotation(0F, -4F, 0F, 0F, 0F, 0F)`. Negative y is *up* in vanilla model space, so
`seg1` sits four sixteenths above `seg0`, which is what a segmented tentacle wants.

The box. `origin = [-1.75, 4, -1.75]`, `size = [3.5, 4, 3.5]`, pivot `[0, 4, 0]`:

- x: `-1.75 - 0` = **-1.75**
- y: `-(4 + 4) + 4` = **-4** (note the `+ size.y`: the *top* of the Bedrock box becomes the *start* of the vanilla one)
- z: `-1.75 - 0` = **-1.75**

So the whole bone bakes to:

```java
root.addOrReplaceChild("seg1",
    CubeListBuilder.create().texOffs(0, 8).mirror(false)
        .addBox(-1.75F, -4.0F, -1.75F, 3.5F, 4.0F, 3.5F, new CubeDeformation(0.0F)),
    PartPose.offsetAndRotation(0.0F, -4.0F, 0.0F, 0.0F, 0.0F, 0.0F));
```

The box spans model y from -4 to 0 out of a part origin already at -4, i.e. 4 to 8 sixteenths above the
model's ground. Correct.

### Worked example: a rotated cube

From `GeoModelParserTest`, a cube on that same `seg1` (pivot `[0,4,0]`):

```json
{ "origin": [-1, 8, -1], "size": [2, 2, 2], "uv": [16, 8], "rotation": [0, 45, 0], "pivot": [0, 9, 0] }
```

It does not join `seg1`'s `CubeListBuilder`. It becomes a child part `seg1$cube0`, offset by its own
pivot minus the bone's - `(0 - 0, -(9 - 4), 0 - 0)` = `(0, -5, 0)` - rotated `(0, rad(45), 0)`, holding
one box at `addBox(-1F, -1F, -1F, 2, 2, 2)` (y: `-(8 + 2) + 9 = -1`) with `texOffs(16, 8)`.

**Consequence you must design around:** `$cube` parts are not in the `parts` map. `Baked.part(name)`
only answers bone names. A rotated cube is dead weight to the animation code - it moves because its
bone moves and in no other way. If a piece has to be driven from Java, it is a **bone**, not a rotated
cube on a bone.

### Consequences for how you build

- The model's **ground is the entity's feet**. `EldritchConstructRenderer` applies no vertical offset.
  Build standing on y = 0 in Blockbench and it stands on the floor in game.
- The **front is -Z**. `EldritchPose`'s chain space bends "toward `forward`, which is the model's front
  (the -Z face of the geometry)". The renderer turns the whole construct with
  `Axis.YP.rotationDegrees(180 - yaw)`, so what you see facing you in the Blockbench front view is what
  faces the target in game.
- **Up in world is a smaller y in model space.** Every pose test in the repo is written in that frame -
  `EldritchPostureTest` asserts `upper.y < upperRest.y - 4.0F` for a jaw that *rises*. If you author a
  hinge and the animation opens the wrong way, the sign convention is the first suspect.
- Units are **sixteenths of a block**. 16 = one block. The tentacle is 24 tall = 1.5 blocks, before the
  entity's `scale`.

---

## 3. Bones

Bones are the API between the model and the Java that animates it. `EldritchConstructRenderer` never
touches an index or a position; it does `baked.part("jaw_upper")`, `baked.part("pupil")`,
`baked.part("seg0")`. `GeoModel.bone(name)` returns null rather than throwing, and the renderer skips a
null part, on purpose: "extras the code does not know are fine, and so are absences."

That is generous in one direction and merciless in the other:

- **Add** a bone the code has never heard of (`frill`, `crest`, `tooth_left`) and it renders at its rest
  pose and follows its parent. Free detail.
- **Rename** a bone the code drives and it renders at its rest pose forever, with no log line, no
  exception, and no visible error except that the thing has stopped moving. The eye stops blinking. The
  maw never opens. Nothing tells you.

So the bone names in each asset sheet's **Bones** row are a contract, not a suggestion. The three that
exist today:

| Model | Bones | Driven by |
|---|---|---|
| `tentacle` | `root` > `seg0` > `seg1` > `seg2` > `seg3` > `seg4` > `seg5` | `EldritchConstructRenderer.tentacle` - CCD chain pitch into `xRot` on each, plus a uniform scale per segment for the growth-from-the-base |
| `eye` | `root` > `body` > (`pupil`, `lid_upper`, `lid_lower`) | `.eye` - `body.xRot` for gaze pitch, `pupil` x/y scale for dilation, the two lids scaled off their **rest** `xRot` by an open factor |
| `maw` | `root`, `jaw_upper`, `jaw_lower` (both children of `root`) | `.maw` - `xRot` off rest, upper minus gape, lower plus gape |

`GeoModelParserTest.theShippedPlaceholdersCarryTheBonesTheRendererNames` pins exactly those names for
those three files. **Add a row to that test for every new model**, naming the bones its renderer calls.
It is three lines and it is the only thing standing between a rename and a silent dead model.

Rules for authoring a hierarchy:

1. **Names are unique across the file.** Not per parent - the baker's maps are flat (section 1).
2. **Parents must exist in the same file.** A missing parent is the one bake-time refusal.
3. **A pivot is the joint.** A part rotates about its pivot, and its offset from its parent is
   `pivot - parentPivot`. A hinge at the wrong place is a wrong pivot, never a wrong origin. `maw`'s two
   jaws both pivot at `[0, 3, 6]` - the **back** of a 24-deep jaw that runs to z = -18 - so they open
   like a hinge rather than a scissor.
4. **Give a model a `root` at `[0,0,0]`.** All three have one. It costs nothing, it gives the renderer a
   single handle, and it keeps every other bone's offset readable as "relative to the model origin".
5. **A bone's `rotation` is its rest pose**, and the animation code reads it back via
   `part.getInitialPose()`. `eye`'s lids sit at `-100` and `+100` degrees - flung wide open - and the
   renderer multiplies that rest angle by an open factor from 0 to 1, so the lids close by *shrinking
   the rest rotation toward zero*. Bake the extreme into the file and let Java interpolate to rest. That
   is the pattern; follow it for any hinge you want opened and shut.
6. **Chains are parented tip-ward**, each segment's pivot at the previous segment's end, so one pitch per
   joint accumulates down the chain. `tentacle` is the reference: pivots at y = 0, 4, 8, 12, 16, 20 with
   4-tall boxes.

---

## 4. Textures

- **Two files per model, both PNG, both square in every shipped case** (they need not be square, but
  `texture_width`/`texture_height` in the description must equal the PNG's real dimensions):
  - `assets/magical/textures/entity/<folder>/<name>.png` - the body, drawn on
    `RenderType.entityTranslucent`, tinted by the construct's lifecycle alpha in the top byte of the
    colour. It respects world light.
  - `assets/magical/textures/entity/<folder>/<name>_glow.png` - **optional**. If the file is absent,
    `EldritchModels.apply` stores a null glow and the layer is skipped entirely. No warning; a model with
    no glow file is a legitimate model.
- Sizes in use: 64x64 for `tentacle` and `eye`, 128x128 for `maw`. Use the smallest that gives every box
  its own Box UV footprint without overlap. There is no atlas - each model owns its own image.
- **Box UV only.** Blockbench's `File > Export > Bedrock Geometry` with UV Mode set to Box UV writes a
  2-number `uv` corner per cube, and the layout is vanilla's: top and bottom strips of depth `d`, then
  the four side faces of height `h` in the order left, front, right, back. `scripts/eldritch-placeholders.py`'s
  `box_uv()` paints exactly that layout if you need to reason about where a face lands.

### The `_glow.png` contract

This is the one texture rule that is easy to get wrong and expensive when you do.

`EldritchConstructRenderer.creature` draws the body, then draws **the same baked model again** on
`RenderType.eyes(entry.glow())` at full brightness. In 1.21.4 `RenderType.eyes` is **not additive** - it
blends, ordinary source-alpha over destination. So:

> **Every pixel of a `_glow.png` that is not glowing must be fully transparent.**

An opaque dark pixel in the glow layer does not "add nothing". It *paints the body black* at that texel.
A glow file that is a darkened copy of the body texture will turn the creature into a silhouette.

`EldritchGlowTexturesTest` pins this against the shipped placeholders, and it is the test to extend:

- `glowLayersAreTransparentWhereTheyDoNotGlow` - walks every pixel; any pixel with `alpha > 0` whose
  R+G+B sums below `DARK = 96` fails with `<name>_glow.png has opaque dark pixels that would paint the
  body black`. It also requires at least one lit pixel, so an all-clear glow file fails as `glows nowhere` -
  if a model does not glow, **ship no glow file at all** rather than an empty one.
- `glowLayersShareTheirBodySize` - the glow PNG must be exactly the body PNG's width and height.

Both tests iterate a hardcoded `private static final String[] NAMES = {"tentacle", "eye", "maw"}`. **A new
model is not covered until its name is added to that array.** Add it in the same commit as the texture.

Practical authoring rule: start the glow layer as a fully transparent canvas, paint *only* the emissive
marks on it, and never flatten it against the body.

---

## 5. Where files go, and what a new folder costs

**The Java side first, because the four classes are split across two packages and the split is not the
one the names suggest.** `client/model/geo/` holds the pure pair (`GeoModelParser`, `GeoModelBaker`, plus
`GeoModel` and `GeoFormatException`); `client/model/eldritch/` holds only the loader, `EldritchModels`;
and the poser and the renderer are **not** under `client/model/` at all - `EldritchPose` and
`EldritchConstructRenderer` both live in `client/renderer/eldritch/`. A new school's poser therefore goes
beside its renderer under `client/renderer/<family>/`, not beside the loader.

Today, exactly one resource folder is wired:

```
src/main/resources/assets/magical/models/entity/eldritch/<name>.geo.json
src/main/resources/assets/magical/textures/entity/eldritch/<name>.png
src/main/resources/assets/magical/textures/entity/eldritch/<name>_glow.png
```

`EldritchModels` hardcodes it in three places:

```java
private static final String FOLDER = "models/entity/eldritch";
...
"textures/entity/eldritch/" + name + ".png"
"textures/entity/eldritch/" + name + "_glow.png"
```

and holds the results in a **static** `Map<String, Entry> ENTRIES` keyed by the bare name, reached by a
**static** `EldritchModels.get(name)`.

### The free option: nest inside the eldritch folder

`ResourceManager.listResources` is recursive, and `EldritchModels.prepare` derives the name as
`path.substring(FOLDER.length() + 1, path.length() - SUFFIX.length())` - so a subdirectory ends up
*inside the name*. A file at

```
models/entity/eldritch/beast/spirit_wolf.geo.json
```

loads today, with **zero Java changes**, under the name `beast/spirit_wolf`, and looks for its textures
at `textures/entity/eldritch/beast/spirit_wolf.png`. `EldritchModels.get("beast/spirit_wolf")` returns it.

That works, and it is wrong: a stone plate and a wolf do not live under `eldritch`. Use it only to
prototype before the loader is generalised.

### The real cost of generalising

Small, and it is worth paying before the first non-eldritch asset lands. The shape:

1. Rename the class to `GeoModels` (or keep `EldritchModels` as a thin constant). Make `FOLDER` and the
   texture prefix **constructor fields** instead of static finals, and derive both from one group name:
   `models/entity/<group>` and `textures/entity/<group>`.
2. `ENTRIES` and `MISSING_LOGGED` must stop being static-per-class and become either per-instance or
   keyed by `group + "/" + name`. **This is the one step that is not cosmetic**: two groups sharing a
   flat static map means a `core.geo.json` under `forge` and a `core.geo.json` under `space` are the same
   entry, and the second reload wins. Key by group.
3. `get` takes the group: `GeoModels.get("beast", "spirit_wolf")`. One call site today
   (`EldritchConstructRenderer:112`).
4. Register one listener per group in `MagicalClientEvents.addReloadListeners`
   (`AddClientReloadListenersEvent`), each with its own `ResourceLocation` key -
   `magical:eldritch_models`, `magical:beast_models`, and so on. The existing registration is two lines;
   each new group is two more.
5. The log lines in `prepare`, `apply` and `get` should name the group, or a missing-model warning will
   point at the wrong folder.

Budget it at one short session. Nothing else in the mod depends on `EldritchModels`, so it is a
self-contained change with `GeoModelParserTest` and `EldritchPostureTest` already guarding the parts that
matter.

A renderer outside the eldritch construct also needs, at minimum: a `ModelPart` root to call
`.render(pose, buffers.getBuffer(RenderType.entityTranslucent(texture)), light, OverlayTexture.NO_OVERLAY, colour)`
on, the `(int)(alpha * 255) << 24 | 0xFFFFFF` colour packing for a fade, and - if it is drawn inside the
FX profile system - `state.radius = 0.0F` in `extractRenderState`, the way `EldritchConstructRenderer`
does, so the surrounding silhouettes keep the sizes their profile wrote instead of inflating to the
entity's reach.

---

## 6. The iteration loop

### Live reload

`EldritchModels` is a `SimplePreparableReloadListener`, so **F3+T** re-reads, re-parses and re-bakes
every export in the folder without restarting the game. `apply` clears `ENTRIES` and `MISSING_LOGGED`
first, so a previously-missing model starts working and a newly-broken one starts warning again.

One wrinkle: a dev run reads `build/resources/main`, not `src/main/resources`. Editing the source file
and pressing F3+T changes nothing. The loop is:

```powershell
# in a second shell, with the game still running
.\gradlew processResources
# then, in the game
F3+T
```

Watch the log for the line `Eldritch models: 3 loaded ([tentacle, eye, maw])` - the count and the names
are printed on every reload, which is the fastest confirmation that a new file was picked up.

### Photographing it

An unattended capture needs `pauseOnLostFocus:false` in `run/options.txt` (already set in this worktree)
or every screenshot is the pause menu. `-PwindowSize=1280x720` matches `guiScale:2`.

First person, a golem grasped, watched, bitten and lashed - the standard eldritch model check:

```powershell
.\gradlew runClient -PquickPlay="New World" -PwindowSize=1280x720 -PautoCommands="gamerule sendCommandFeedback false;gamerule doMobLoot false;gamerule doMobSpawning false;kill @e[type=!player];magical reset;magical hud race human;magical class unlock mystic;magical unlock grasp_of_the_deep;magical unlock unblinking_eye;magical unlock hungering_maw;magical unlock tendril_lash;magical hud notice 60;time set day;tp @s ~ ~ ~ 0 0;summon iron_golem ~ ~ ~5 {NoAI:1b};120:magical-debug skill magical:grasp_of_the_deep;200:magical-debug skill magical:unblinking_eye;270:magical-debug skill magical:hungering_maw;340:magical-debug skill magical:tendril_lash" -PautoScreenshot=133,151,255,291,297,345,351 -PautoExit
```

Third person, for silhouette and for anything anchored to the player's body:

```powershell
... -PautoHold=cast_slot_2 -PautoScreenshot=157,171,245,261,275 -PautoCamera=third_back -PautoExit
```

The flags, all from `build.gradle`:

| Flag | Does |
|---|---|
| `-PquickPlay="New World"` | joins that world straight from launch |
| `-PautoCommands="a;120:b"` | runs `a` 40 ticks in, `b` at tick 120 |
| `-PautoScreenshot=133,151` | a capture at each listed tick |
| `-PautoHold=cast_slot_2` | holds that key for the last 60 ticks before the capture |
| `-PautoCamera=third_back` | `first`, `third_back` or `third_front` for the whole launch |
| `-PautoClick="122:hold;132:scroll-down"` | drives an open screen or a hold overlay |
| `-PautoExit` | closes the game 20 ticks after the last capture |

### Daylight versus midnight

The rule the whole mod shares, and it applies doubly to a model wrapped in FX:

- **Judge colour at midnight.** `time set midnight`. Every additive effect in this mod clips to white
  over daylight sand by construction - if you grade a palette at noon you are grading a white blob.
- **Judge shape in first person.** That is how the thing is actually played, and it is the angle every
  arc and every chain is most nearly edge-on at. A silhouette that survives first person survives
  everything.
- **Then check it at noon anyway**, because the whole point of a model is that it has a silhouette in
  daylight where a glow does not. If the new asset reads as fog at noon it has not solved the problem it
  was authored to solve.
- Clear the stage first - `gamerule doMobLoot false;gamerule doMobSpawning false;kill @e[type=!player]` -
  or a wandering mob ends up in the shot.
- The dev world persists between runs, so build any stage at absolute coordinates and `tp @s ~ ~ ~ 0 0`
  before the capture so the yaw is known.
- After `magical reset`, pick a race (`magical hud race human`) and a root class, or the onboarding
  chooser reopens every 20 ticks over the shot.

---

## 7. Definition of done, for one asset

Tick every line before calling a model finished.

- [ ] `<name>.geo.json` exports from Blockbench as **Bedrock Geometry**, UV Mode **Box UV**, and sits at
      `src/main/resources/assets/magical/models/entity/<group>/<name>.geo.json`.
- [ ] Every bone the renderer calls exists, spelled exactly as the asset sheet's **Bones** row spells it.
      Extra bones are fine; a missing one is silent death.
- [ ] Bone names are unique across the whole file.
- [ ] Every parent named exists in the same file.
- [ ] A `root` bone at `[0,0,0]` exists.
- [ ] Pivots sit on the joints, not on the box corners. Anything meant to hinge, hinges about its pivot.
- [ ] Anything Java must drive is a **bone**, not a rotated cube (`$cube` parts are unreachable by name).
- [ ] The model stands on y = 0 and faces -Z.
- [ ] `texture_width` / `texture_height` in the description equal the real PNG dimensions.
- [ ] `<name>.png` exists at `textures/entity/<group>/<name>.png`, no UV overlap between cubes.
- [ ] `<name>_glow.png` either does not exist, or is the same dimensions as the body and is **fully
      transparent everywhere the model does not glow**, with at least one lit pixel.
- [ ] `EldritchGlowTexturesTest.NAMES` includes the new name (if it has a glow file).
- [ ] `GeoModelParserTest.theShippedPlaceholdersCarryTheBonesTheRendererNames` has a row for it, listing
      the bones its renderer addresses.
- [ ] `.\gradlew test` is green.
- [ ] `.\gradlew processResources` then F3+T in a running client shows it, and the log line
      `... models: N loaded ([...])` includes the name - with no `skipped:` warning above it.
- [ ] Captured at **midnight** for colour and at **noon** for silhouette, in **first person** and in
      `third_back`, and the noon first-person shot does not read as fog.
- [ ] The palette in the shot matches the hexes in the asset sheet's **Palette** table.
