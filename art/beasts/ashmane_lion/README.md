# Ashmane Lion: model, textures and animations

A floor beast for the NeoForge mod **"The Iceberg of Magic"**:
- Minecraft **1.21.4**
- NeoForge **21.4.157**
- Java 21
- mod id `magical`

Everything here is vanilla rendering. There is no GeckoLib and no other library: `EntityModel` + `LayerDefinition` + keyframe `AnimationDefinition`s.

The three Java files compile against NeoForge 21.4.157 as they are. They were also run outside the game: the model bakes, and `setupAnim` ran with every animation at every rank and mane level without an error. Nothing in this zip has been run in game yet.

## Files

| Path in this zip | What it is | Where it goes in the mod |
|---|---|---|
| `src/main/java/com/efkrdnz/magical/client/model/beast/AshmaneLionModel.java` | The model: 31 bones, 79 cubes, Box UV, 256x128 texture. `createBodyLayer()`, `setupAnim` with rank and mane gating, and the texture locations | same path |
| `src/main/java/.../beast/AshmaneLionAnimations.java` | 16 `AnimationDefinition`s (public static fields, named as in the table below) | same path |
| `src/main/java/.../beast/AshmaneLionRenderState.java` | Render state: `rank`, `mane`, and one `AnimationState` per animation the entity triggers | same path |
| `src/main/resources/assets/magical/textures/entity/beast/ashmane_lion.png` | Base texture, 256x128. Some pixels are transparent (the ragged mane fringe, the flame shapes), so it needs a cutout render type. The model's default, `entityCutoutNoCull`, is right. | same path |
| `src/main/resources/assets/magical/textures/entity/beast/ashmane_lion_glow.png` | Glow texture, same UV layout; transparent wherever nothing glows | same path |
| `src/main/resources/assets/magical/textures/entity/beast/ashmane_lion_apex.png` | Base texture for rank 5: the white mane | same path |
| `src/main/resources/assets/magical/textures/entity/beast/ashmane_lion_apex_glow.png` | Glow texture for rank 5 | same path |
| `blockbench/ashmane_lion.bbmodel` | Blockbench 5.2 source (format: Modded Entity), with the animations | stays out of the mod; open it to edit |
| `previews/ranks_preview.png` | All five ranks | reference only |
| `previews/head_preview.png` | Head close-up | reference only |
| `previews/animations_preview.png` | Four frames of each animation, seen side-on | reference only |

## What the creature is (design summary)

From the floor beast brief:
- **Role:** Hunter.
- **Rule:** the mane IS its fire. It grows as it burns things and is spent by roaring.
- **Element:** COMBUSTION, HEAT. **Weak to:** LIQUID, which douses the mane.
- **Opening:** right after a roar, or when doused.

The lion is lean and low, with sandy fur, a dark ember-flecked mane and pale bone claws. Its eyes and its flames glow.

One model serves all five ranks. Body size per rank comes from the vanilla `scale` attribute, not from the model. The brief sets no heights for the lion. The model stands about 22 px (1.4 blocks) at the shoulder, so choose the `scale` per rank from that.

### Ranks

| Rank | Parts shown (cumulative) | What the brief gives it |
|---|---|---|
| 1 Feral | body, mane core, everything ungated | smoking mane; a burning swipe; spits an ember |
| 2 Dire | `tail_flame_2`: a flame on the tail tuft | roar: a cone that sets bodies alight |
| 3 Elder | `claws_front_left_3`, `claws_front_right_3`, `claws_hind_left_3`, `claws_hind_right_3` | leaps, leaving fire where it left and where it lands; takes mane from burning ground |
| 4 Ancient | `crest_4`: three flames rising from the brow | **answers fire:** a fire spell that hits it lengthens the mane, and it roars back |
| 5 Apex | `halo_5`: a ring of 14 flames behind the mane. The model also switches to the white-mane textures. | heat field, immune to fire. **Signature, Sun Roar:** a closing ring of fire with one gap, where the mane is thinnest |

**The rule:** a group whose name ends in a rank number shows from that rank up. `AshmaneLionModel.showRank` does all of the toggling.

### The mane gauge

The mane is the gauge, and it has four levels in `state.mane`:

| `mane` | What shows |
|---|---|
| 0 | the core ruff only (`mane_core` on the head, `mane_chest` on the body): a spent mane |
| 1 | plus `mane_short` |
| 2 | plus `mane_mid` |
| 3 | plus `mane_long` and the `mane_drape` that hangs from it over the shoulders: a full mane |

`AshmaneLionModel.showMane` does the toggling, and `AshmaneLionModel.MANE_MAX` is 3.

The entity has to work out the level. One way: keep a mane value as synced data (burning things raises it, a roar spends it, water halves it) and send `round(value)` clamped to 0..3. The Sun Roar's gap is "where the mane is thinnest", so the gameplay side can read the same value.

## Textures and glow

`AshmaneLionModel.texture(rank)` returns the base texture (the white mane at rank 5), and `AshmaneLionModel.glow(rank)` returns the glow texture to match.

The glow texture holds:
- the eyes
- every flame: tail, crest and halo
- the ember tips along the mane fringe
- a faint glow on the gums

It is transparent everywhere else.

Draw it as a second pass over the body, full bright, with `RenderType.eyes(AshmaneLionModel.glow(state.rank))`. That is the same thing vanilla's spider and enderman eyes do, and what this mod's eldritch creatures do. A plain `EyesLayer` can't switch textures by rank, so write a small `RenderLayer` that calls `getParentModel().renderToBuffer` with that render type and `LightTexture.FULL_BRIGHT`.

**The flames are flat.** Every flame is a zero-thickness plane, either crossed in pairs or set in a ring. `entityCutoutNoCull` draws both sides, so they read from every angle. Seen exactly side-on the halo is a thin line, which is expected.

## Animations

The 16 animations are vanilla keyframe animations:
- rotations and positions add to the rest pose;
- **scale** keyframes multiply it. The mane swells, flares and shrinks, and the flames flicker, through the scale channel.

The **Event at** column is the moment the gameplay effect should fire, so the visual lines up with the motion.

| Field | Length | Loop | What it does | Event at |
|---|---|---|---|---|
| `flames` | 6.0 s | loop | Flickers the tail and crest flames and turns the halo slowly. **It is not an entity state:** `setupAnim` plays it on `ageInTicks` every frame, under everything else. | none |
| `idle` | 4.0 s | loop | breathing (the mane swells a little), a look to one side, a yawn, a tail-tip flick | none |
| `walk` | 1.3 s | loop | cat walk: each hind paw lands just before the front paw on the same side; the tail sways. Driven by `animateWalk` from limb swing, and only while neither `stalk` nor `run` is started. | none |
| `stalk` | 1.8 s | loop | low crouch, head level, slow steps, tail tip twitching; for creeping up on a target | none |
| `run` | 0.55 s | loop | gallop, tail up for balance | none |
| `swipe_left` / `swipe_right` | 0.7 s | once | rears slightly, raises one forepaw out to the side, rakes it across | claw lands at **0.35 s** |
| `spit_ember` | 0.7 s | once | head pulls back, snaps forward with the jaw open | ember leaves at **0.35 s** |
| `roar` | 1.6 s | once | rank 2 cone: head low and forward, jaw wide, the mane puffs up and shudders | cone from **0.5 s to 1.35 s** |
| `leap_windup` | 0.5 s | **holds last frame** | deep crouch with a rump wiggle | none; stop it when the leap starts |
| `leap` | 1.0 s | once | rank 3 pounce: hind legs push off, forepaws reach with claws forward, lands crouched | leaves the ground at **0.12 s**, lands at **0.65 s** |
| `answer_fire` | 1.0 s | once | rank 4: flinches as fire hits, then the mane and crest flare up | fire absorbed at **0.3 s**; play `roar` straight after it to roar back |
| `doused` | 1.4 s | once | hit by water: crouches, wet-cat head shake, the mane shrinks | none |
| `sun_roar` | 2.6 s | once | rank 5 signature: rears onto its hind legs and roars at the sky; the mane and halo grow; drops back down | ring of fire at **1.3 s**; front paws land at **2.2 s** |
| `hurt` | 0.35 s | once | a flinch | none |
| `death` | 2.0 s | **holds last frame** | staggers, falls onto its side, the mane flattens and all its flames shrink away | none |

**Holding the last frame.** Vanilla has no "hold" flag. A non-looping `AnimationDefinition` keeps its last keyframe for as long as its `AnimationState` keeps running.

**The leap moves only the pose.** `leap` animates the body, not the entity. The jump's height and distance have to come from the entity's own motion, timed to the event column.

The ears are part of the head bone: they move with it but cannot flick on their own.

## Wiring it up (what still has to be written)

1. **Layer.** Register `AshmaneLionModel.LAYER_LOCATION` with `AshmaneLionModel::createBodyLayer` in `EntityRenderersEvent.RegisterLayerDefinitions`.
2. **Renderer.** Write `AshmaneLionRenderer extends MobRenderer<AshmaneLion, AshmaneLionRenderState, AshmaneLionModel>`:
   - `createRenderState()` returns a new `AshmaneLionRenderState`.
   - `extractRenderState` copies the rank, the mane level and every `AnimationState` from the entity (`state.roar.copyFrom(entity.roarState)`, and so on).
   - `getTextureLocation` returns `AshmaneLionModel.texture(state.rank)`.
   - Add the glow layer described under "Textures and glow".
   - Bind it in `EntityRenderersEvent.RegisterRenderers`.
3. **Entity.** The entity owns one `AnimationState` per field in the render state and starts them on the client:
   - Either the server sends `level.broadcastEntityEvent(this, id)` and the entity handles it in `handleEntityEvent`, or it uses synced data, as vanilla's Warden and Breeze do.
   - Call `idle.startIfStopped(tickCount)` on the client each tick, and stop the one-shot states when they finish.
   - `stalk` and `run` are gaits: keep one of them started while the lion is stalking or sprinting, and stop it otherwise. While neither is started, the walk plays from limb swing.
4. **Death.** `death` does its own fall over. Override `getFlipDegrees()` in the renderer to return `0`, or vanilla's 90-degree dead-body tilt is added on top of it.
   - Vanilla also removes a dead mob after 20 ticks, but the death animation is 40 ticks. Override `tickDeath` to wait about 45 ticks.
5. **Head look.** `setupAnim` already turns the neck and head toward `state.yRot` / `state.xRot` before the animations are applied.
6. **Rank and mane.** Set `state.rank` (1-5) and `state.mane` (0-3) from the entity. Both should be synced data.

## Conventions, if you edit the model or animations

- **Units and axes:** Blockbench 16 px = 1 block. The lion faces -Z (north), and its left is +X.
- **Rotations:** Blockbench animation rotations are in degrees. The Java export already converts them to vanilla's axes.
  - A positive X lifts a bone's front end. For a hanging leg, a positive X swings the paw forward.
  - On the jaw, a negative X opens the mouth.
  - For a foreleg swung forward, its Y rotation moves the paw sideways.
- **Rank names:** only gated groups may end in a digit. That is why the halo flames and the claws are lettered (`halo_flame_a`, `claw_front_left_a`).
- **Texture changes:** if you change the texture size or UVs, re-export from the `.bbmodel` (File > Export > Java Entity, and Animation > Export Modded Animations). After re-exporting, port the header again as these files do:
  - `EntityModel<AshmaneLionRenderState>`
  - `super(root)`
  - the root bone kept in the field `rootPart`, because `Model` already has a field named `root`
  - `ResourceLocation.fromNamespaceAndPath`
  - no `renderToBuffer` override
  - the `setupAnim`, `showRank` and `showMane` methods carried over
