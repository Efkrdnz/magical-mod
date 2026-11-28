# Rimeplume Owl: model, textures and animations

A floor beast for the NeoForge mod **"The Iceberg of Magic"**:
- Minecraft **1.21.4**
- NeoForge **21.4.157**
- Java 21
- mod id `magical`

Everything here is vanilla rendering. There is no GeckoLib and no other library: `EntityModel` + `LayerDefinition` + keyframe `AnimationDefinition`s.

The three Java files compile against NeoForge 21.4.157 as they are. They were also run outside the game:
- the model bakes;
- `setupAnim` ran with every animation at every rank without an error;
- the rank gating and the head turn were checked on the baked parts.

Nothing in this zip has been run in game yet.

## Files

| Path in this zip | What it is | Where it goes in the mod |
|---|---|---|
| `src/main/java/com/efkrdnz/magical/client/model/beast/RimeplumeOwlModel.java` | The model: 23 bones, 113 cubes, Box UV, 256x128 texture. Contains `createBodyLayer()`, `setupAnim` with rank gating and the head turn, and the texture locations | same path |
| `src/main/java/.../beast/RimeplumeOwlAnimations.java` | 16 `AnimationDefinition`s (public static fields, named as in the table below) | same path |
| `src/main/java/.../beast/RimeplumeOwlRenderState.java` | Render state: `rank`, `gaze`, and one `AnimationState` per animation the entity triggers | same path |
| `src/main/resources/assets/magical/textures/entity/beast/rimeplume_owl.png` | Base texture, 256x128. Some pixels are transparent (the ragged edges of the shaggy feathers, the pointed feather tips), so it needs a cutout render type. The model's default, `entityCutoutNoCull`, is right. | same path |
| `src/main/resources/assets/magical/textures/entity/beast/rimeplume_owl_glow.png` | Glow texture, same UV layout; transparent wherever nothing glows | same path |
| `src/main/resources/assets/magical/textures/entity/beast/rimeplume_owl_apex.png` | Base texture for rank 5: the whiteout | same path |
| `src/main/resources/assets/magical/textures/entity/beast/rimeplume_owl_apex_glow.png` | Glow texture for rank 5 | same path |
| `blockbench/rimeplume_owl.bbmodel` | Blockbench 5.2 source (format: Modded Entity), with the animations | stays out of the mod; open it to edit |
| `previews/ranks_preview.png` | All five ranks, plus rank 4 from the front, side and back | reference only |
| `previews/face_preview.png` | Face close-up | reference only |
| `previews/animations_preview.png` | One frame of each animation | reference only |

## What the creature is (design summary)

From the floor beast brief:
- **Role:** Stalker.
- **The animal:** it flies in silence, and its eyes cannot move, so it turns its whole head.
- **Rule:** whatever it looks at freezes while it stands still. Moving thaws it.
- **Element:** COLD. **Weak to:** HEAT.
- **Gauge:** which way its head is turned.
- **Opening:** break its line of sight, and it must land to look again.

The owl is a hunched predator:
- it has dark slate feathers with frost-white tips, a black facial mask and two glowing ice-blue slit eyes under a scowling brow;
- it has a hooked horn beak, tall ear tufts and long black talons;
- it stands with its wings flared up and out in a threat display. **That display is the rest pose**: with no animation running, the wings are spread.

One model serves all five ranks. Body size per rank comes from the vanilla `scale` attribute, not from the model, and the brief sets no heights for the owl. At `scale` 1, rank 1, the model measures:
- top of the head about 31 px, tips of the raised wings 43 px;
- 88 px across the flared wings (98 px at rank 5, with the ice);
- 39 px from front to back.

Keep the hitbox on the body (about 14 px wide), not on the wings.

### Ranks

| Rank | Parts shown (cumulative) | What the brief gives it |
|---|---|---|
| 1 Feral | everything ungated | its gaze slows; a silent swoop |
| 2 Dire | `ice_quills_left_2`, `ice_quills_right_2` (ice past the wingtips), `ice_tail_2` (two ice shards in the tail) | feather shards that stick in the ground as ice |
| 3 Elder | `ice_spines_3` (ice crystals down the back), `ice_horns_3` (ice along the ear tufts) | rime spreads under its gaze; ground you stood on turns slick |
| 4 Ancient | `false_eye_left_4`, `false_eye_right_4`: a glowing slit eye on each wing | three gazes; **turns its head** the moment you cast behind it |
| 5 Apex | `crown_5`: a fan of seven ice shards behind the head. The model also switches to the whiteout textures. | whiteout, only its eyes show; immune to cold. **Signature, Dead Stillness:** everything that has not moved for 1.5 s is frozen solid |

**The rule:** a group whose name ends in a rank number shows from that rank up. `RimeplumeOwlModel.showRank` does all of the toggling.

### The gauge: where the head points

The owl's gauge is the way its head is turned, so the head turns on its own and the body stays put.

- `state.gaze` is the head's turn from the body, in degrees. It has the same sign as vanilla's head yaw: positive turns it to the owl's right.
- The model adds it to the head's Y rotation and clamps it to `RimeplumeOwlModel.MAX_GAZE` (135) either way. A real owl manages about that.
- For an ordinary head look, copy `state.yRot` into `state.gaze` in `extractRenderState`. To hold a gaze while the body turns, or to snap the head behind it (rank 4), send the entity's own gaze angle as synced data and copy that instead.
- The head's pitch follows `state.xRot` at 60%.
- No animation turns the head on its Y axis except `head_snap`, whose shake rides on top of the gaze. So the gauge always reads true, including during `idle`, which tilts the head (roll) instead of turning it.
- A mob's look control limits head yaw to `getMaxHeadYRot()` (75 by default). Override it on the entity to let the owl look past that.

## Textures and glow

`RimeplumeOwlModel.texture(rank)` returns the base texture (the whiteout at rank 5), and `RimeplumeOwlModel.glow(rank)` returns the glow texture to match.

The glow texture holds:
- the two slit eyes;
- the false eyes on the wings;
- every ice part: quills, tail shards, back spines, horns and crown. These glow half-transparent and are brightest at the tips.

At rank 5 there is also a faint frost along the feather tips. Everything else is transparent.

Draw it as a second pass over the body, full bright, with `RenderType.eyes(RimeplumeOwlModel.glow(state.rank))`. That is the same thing vanilla's spider and enderman eyes do, and what this mod's other beasts do. A plain `EyesLayer` can't switch textures by rank, so write a small `RenderLayer` that calls `getParentModel().renderToBuffer` with that render type and `LightTexture.FULL_BRIGHT`.

**The feathers are flat.** The tail feathers and the secondaries are thin plates, and `entityCutoutNoCull` draws both sides of them.

## Animations

The 16 animations are vanilla keyframe animations:
- rotations and positions add to the rest pose;
- **scale** keyframes multiply it. Blinks squash the eyelids open and shut, and the crown swells in Dead Stillness, through the scale channel.

The **Event at** column is the moment the gameplay effect should fire, so the visual lines up with the motion.

| Field (state field) | Length | Loop | What it does | Event at |
|---|---|---|---|---|
| `idle` (`idle`) | 4.0 s | loop | breathing in the threat display, a slow heave of the wings, head tilts to either side, two blinks | none |
| `walk` (none) | 1.0 s | loop | a heavy waddle with the wings folded against the body, the tail swaying. Driven by `animateWalk` from limb swing, and only while neither `fly` nor `glide` is started | none |
| `fly` (`fly`) | 0.7 s | loop | body level, legs tucked back, a full wingbeat | the downstroke is 0.22 s to 0.36 s |
| `glide` (`glide`) | 2.4 s | loop | wings held out flat, banking slowly side to side | none |
| `gaze` (`stare`) | 2.0 s | loop | the locked stare: head pushed forward, wings half raised and trembling, the body nearly still. Keep it started while the owl's look is freezing something. The field is `stare` because `gaze` is the head angle | none |
| `swoop` (`swoop`) | 1.2 s | once | from the air: dives with the wings swept back, brakes with them thrown forward, swings the talons forward with the beak open, and settles standing | strike at **0.8 s**; it ends standing on the ground |
| `quill_volley` (`quillVolley`) | 1.0 s | once | rank 2: wings draw back, then whip forward, beak open | shards leave at **0.5 s** |
| `head_snap` (`headSnap`) | 0.45 s | once | rank 4: a whip turn with overshoot and settle, plus a shudder. Set the new `gaze` when you start it | turn lands at **0.06 s** |
| `wing_eyes` (`wingEyes`) | 1.6 s | once | rank 4: rises and lifts both wings high and wide to show the false eyes, holds, lowers them | the false eyes open at **0.35 s** and stay until **1.3 s** |
| `screech` (`screech`) | 1.0 s | once | rears, then lunges with the beak wide open and shakes its head | the cry from **0.35 s to 0.75 s** |
| `rake` (`rake`) | 0.8 s | once | a hop with the talons thrown forward, wings flared for balance | talons land at **0.45 s** |
| `takeoff` (`takeoff`) | 0.8 s | once | crouch, spring, first downstroke; ends in the `fly` pose | leaves the ground at **0.3 s**. Start `fly` when it ends |
| `land` (`land`) | 0.8 s | once | from the `glide` pose: wings brake forward, talons reach down, settles with a crouch | touches down at **0.35 s** |
| `dead_stillness` (`deadStillness`) | 3.0 s | once | rank 5 signature: rises and spreads both wings straight up to the sky, the crown swells, the beak gapes, then everything snaps rigid | the freeze at **1.8 s** |
| `hurt` (`hurt`) | 0.35 s | once | a flinch and a blink | none |
| `death` (`death`) | 2.0 s | **holds last frame** | buckles, rolls onto its side; one wing folds over it, the other sprawls on the ground, the eyes close | none |

**Holding the last frame.** Vanilla has no "hold" flag. A non-looping `AnimationDefinition` keeps its last keyframe for as long as its `AnimationState` keeps running.

**Movement comes from the entity.** `takeoff`, `land`, `swoop` and `rake` move only the pose, and the body stays at ground height in all four. Any height or distance has to come from the entity's own motion, timed to the event column.

### Gaits and how the pieces fit

- **On the ground:** `idle`, with `walk` from limb swing.
- **In the air:** keep exactly one of `fly` or `glide` started. They replace the walk, and the walk does not play while either is on.
- **Leaving the ground:** play `takeoff`, then start `fly` when it ends.
- **Coming down:** from `glide`, play `land` and stop the air gait.
- **Swooping:** `swoop` starts from the glide pose and ends standing, so stop the air gait when it starts.

## Wiring it up (what still has to be written)

1. **Layer.** Register `RimeplumeOwlModel.LAYER_LOCATION` with `RimeplumeOwlModel::createBodyLayer` in `EntityRenderersEvent.RegisterLayerDefinitions`.
2. **Renderer.** Write `RimeplumeOwlRenderer extends MobRenderer<RimeplumeOwl, RimeplumeOwlRenderState, RimeplumeOwlModel>`:
   - `createRenderState()` returns a new `RimeplumeOwlRenderState`.
   - `extractRenderState` copies the rank, the gaze and every `AnimationState` from the entity (`state.swoop.copyFrom(entity.swoopState)`, and so on).
   - `getTextureLocation` returns `RimeplumeOwlModel.texture(state.rank)`.
   - Add the glow layer described under "Textures and glow".
   - Bind it in `EntityRenderersEvent.RegisterRenderers`.
3. **Entity.** The entity owns one `AnimationState` per field in the render state and starts them on the client:
   - Either the server sends `level.broadcastEntityEvent(this, id)` and the entity handles it in `handleEntityEvent`, or it uses synced data, as vanilla's Warden and Breeze do.
   - Call `idle.startIfStopped(tickCount)` on the client each tick, and stop the one-shot states when they finish.
   - `fly`, `glide` and `stare` are held states: keep each one started for as long as it applies.
4. **Death.** `death` does its own fall over. Override `getFlipDegrees()` in the renderer to return `0`, or vanilla's 90-degree dead-body tilt is added on top of it.
   - Vanilla also removes a dead mob after 20 ticks, but the death animation is 40 ticks. Override `tickDeath` to wait about 45 ticks.
5. **Rank and gaze.** Set `state.rank` (1-5) and `state.gaze` from the entity. The rank should be synced data, and so should the gaze whenever it is not the ordinary head look.

## Conventions, if you edit the model or animations

- **Units and axes:** Blockbench 16 px = 1 block. The owl faces -Z (north), and its left is +X.
- **Rotation order:** Blockbench rotates groups in Z, Y, X order (three.js `ZYX`).
- **Euler signs:** the Java export negates X and Y to match vanilla's axes, and does it the same way for the rest pose and the keyframes. Compare signs between the `.bbmodel` and the Java with that in mind.
- **The wings in flight:** a wing's rotation is `[-90, up - 150, 55 + sweep]` (degrees, Blockbench, added to its rest `[0, 60, 125]`).
  - `up` raises the wing above the level of the back, and `sweep` swings it forward.
  - Mirror the right wing as `[x, -y, -z]`.
  - Flight wings were solved this way because a general Euler solve hits gimbal lock at Y = +/-90.
- **The primaries:** each wing's outer group (`wing_left_outer`, `wing_right_outer`) folds the primaries within the plane of the wing. Negative X sweeps them back.
- **Rank names:** only gated groups may end in a digit.
- **Re-exporting:** if you change the model or UVs, re-export from the `.bbmodel` (File > Export > Java Entity, and Animation > Export Modded Animations). After re-exporting, port the header again as these files do:
  - `EntityModel<RimeplumeOwlRenderState>`
  - `super(root)`
  - the root bone kept in the field `rootPart`, because `Model` already has a field named `root`
  - `ResourceLocation.fromNamespaceAndPath`
  - no `renderToBuffer` override
  - the `setupAnim` and `showRank` methods carried over
