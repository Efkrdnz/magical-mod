# Ironclad Bear: model, textures and animations

A floor beast for the NeoForge mod **"The Iceberg of Magic"**:
- Minecraft **1.21.4**
- NeoForge **21.4.157**
- Java 21
- mod id `magical`

Everything here is vanilla rendering. There is no GeckoLib and no other library: `EntityModel` + `LayerDefinition` + keyframe `AnimationDefinition`s.

The three Java files compile against NeoForge 21.4.157 as they are. Nothing in this zip has been run in game yet.

## Files

| Path in this zip | What it is | Where it goes in the mod |
|---|---|---|
| `src/main/java/com/efkrdnz/magical/client/model/beast/IroncladBearModel.java` | The model: 53 bones, 120 cubes, Box UV, 256x128 texture. `createBodyLayer()` and `setupAnim` with rank gating. | same path |
| `src/main/java/.../beast/IroncladBearAnimations.java` | 15 `AnimationDefinition`s (public static fields, named as in the table below) | same path |
| `src/main/java/.../beast/IroncladBearRenderState.java` | Render state: `rank` plus one `AnimationState` per animation | same path |
| `src/main/resources/assets/magical/textures/entity/beast/ironclad_bear.png` | Base texture, 256x128. Some pixels are transparent (plate corners, the chest ruff's fringe), so it needs a cutout render type. The model's default, `entityCutoutNoCull`, is right. | same path |
| `src/main/resources/assets/magical/textures/entity/beast/ironclad_bear_glow.png` | Glow texture, same UV layout; transparent wherever nothing glows | same path |
| `blockbench/ironclad_bear.bbmodel` | Blockbench 5.2 source (format: Modded Entity), with the animations | stays out of the mod; open it to edit |
| `previews/ranks_preview.png` | All five ranks, plus rank 5 seen side-on | reference only |
| `previews/head_preview.png` | Head close-up at rank 3 | reference only |
| `previews/animations_preview.png` | Four frames of each animation, seen side-on | reference only |

## What the creature is (design summary)

The bear is a hunched brute with iron plates grown into its hide. Its parts:
- dark brown-black fur, a shoulder hump and a shaggy chest ruff
- small amber eyes under a heavy brow, and a jaw always open in a snarl
- thin, overlapping iron plates, each with one glowing crack (the gauge in the spec: "cracks glowing in the plates")

One model serves all five ranks. Body size per rank comes from the vanilla `scale` attribute, not from the model. The heights at the back are 1.3 / 1.8 / 2.6 / 3.8 / 5.5 blocks. The model itself stands about 31 px (1.9 blocks) at the back, so set the scale per rank to hit those heights.

| Rank | Parts shown (cumulative) |
|---|---|
| 1 Feral | `plate_back_1`: four overlapping bands from hump to rump (`plate_back_a` to `plate_back_d`) |
| 2 Dire | `plates_flank_2` (rib plates), `pauldron_left_2` / `pauldron_right_2` on the front legs, `hip_plate_left_2` / `hip_plate_right_2` on the hind legs |
| 3 Elder | `plate_head_3`: helm, nasal plate, cheek guards |
| 4 Ancient | `spikes_4`: iron fins along the back and shoulders, with a glowing front edge |
| 5 Apex | `crown_5` (chest plates, belly bands, three crown shards on the hump), and greaves on every lower leg (`greave_front_*_5`, `greave_hind_*_5`) |

**The rule:** a part whose name ends in a rank number shows from that rank up. `IroncladBearModel.showRank` does all of the toggling.

**Plates as separate bones.** Every plate is its own bone (`plate_back_a`, `pauldron_left_2`, `plate_rib_left`, `plate_helm`, and so on). That lets the game hide a plate that has been cracked off (rank 2: "three heavy blows crack a plate off") or thrown (rank 5: "throws its plates and calls them home"). To hide one, set that part's `visible` to false after `showRank` runs.

## Glow

`ironclad_bear_glow.png` holds the plate cracks, the eyes, the fins' front edges and a faint glow in the mouth. It is transparent everywhere else.

Draw it as a second pass over the body, full bright, with `RenderType.eyes(texture)`. That is the same thing vanilla's spider and enderman eyes do, and what this mod's eldritch creatures do. A plain `EyesLayer` subclass works.

At rank 4 the seams light while the bear holds stored magic. To show that, draw the glow pass a second time, or at a higher alpha, while magic is stored.

## Animations

The 15 animations are vanilla keyframe animations. Rotations and positions add to the rest pose.

The **Event at** column is the moment the gameplay effect should fire, so the visual lines up with the motion.

| Field | Length | Loop | What it does | Event at |
|---|---|---|---|---|
| `idle` | 4.0 s | loop | heavy breathing, a slow sniff, a lip twitch | none |
| `walk` | 1.2 s | loop | lumbering gait with a shoulder roll; driven by `animateWalk` from limb swing | none |
| `run` | 0.6 s | loop | gallop | none |
| `charge` | 0.5 s | loop | gallop with the head down (rank 2 charge) | none |
| `swipe_left` / `swipe_right` | 0.9 s | once | one paw raised high and out, then raked across with a body twist | claw lands at **0.45 s** |
| `rear_slam` | 1.8 s | once | rears onto its hind legs, front paws up, roars, crashes down. Rearing bares the belly. | slam lands at **1.25 s** |
| `rear_slam_quick` | 1.1 s | once | the same for rank 5, which rears for 1 second only | slam lands at **0.7 s** |
| `charge_windup` | 0.6 s | **holds last frame** | crouch, head down, paws the ground twice | none; stop it when the charge starts |
| `stagger` | 1.0 s | once | recoil and head shake, after a charge into a wall (which cracks the head plate at rank 3+) | none |
| `brace` | 0.4 s | **holds last frame** | drops low on all fours, legs spread, head tucked: "cannot be pushed or thrown" | none |
| `shake_off` | 1.3 s | once | a wet-dog shake with the back plates rattling (rank 5 throws its plates) | plates leave at about **0.5 s** |
| `ironfall` | 1.6 s | once | rank 5 signature: crouch, leap, front legs reaching, land jaws open | landing at **1.15 s** |
| `hurt` | 0.35 s | once | a flinch | none |
| `death` | 2.0 s | **holds last frame** | rears briefly, legs buckle, rolls onto its side | none |

Vanilla has no "hold" flag. For the holding animations, a non-looping `AnimationDefinition` keeps its last keyframe for as long as its `AnimationState` keeps running.

The ears are part of the head bone: they move with it but cannot flick on their own.

## Wiring it up (what still has to be written)

1. **Layer.** Register `IroncladBearModel.LAYER_LOCATION` with `IroncladBearModel::createBodyLayer` in `EntityRenderersEvent.RegisterLayerDefinitions`.
2. **Renderer.** Write `IroncladBearRenderer extends MobRenderer<IroncladBear, IroncladBearRenderState, IroncladBearModel>`:
   - `createRenderState()` returns a new `IroncladBearRenderState`.
   - `extractRenderState` copies the rank and every `AnimationState` from the entity (`state.swipeLeft.copyFrom(entity.swipeLeftState)`, and so on).
   - `getTextureLocation` returns `magical:textures/entity/beast/ironclad_bear.png`.
   - Add the glow `EyesLayer`.
   - Bind it in `EntityRenderersEvent.RegisterRenderers`.
3. **Entity.** The entity owns one `AnimationState` per animation and starts them on the client:
   - Either the server sends `level.broadcastEntityEvent(this, id)` and the entity handles it in `handleEntityEvent`, or it uses synced data, as vanilla's Warden and Breeze do.
   - Call `idle.startIfStopped(tickCount)` on the client each tick, and stop the one-shot states when they finish.
4. **Death.** `death` does its own fall over. Override `getFlipDegrees()` in the renderer to return `0`, or vanilla's 90-degree dead-body tilt is added on top of it.
   - Vanilla also removes a dead mob after 20 ticks, but the death animation is 40 ticks. Override `tickDeath` to wait about 45 ticks.
5. **Head look.** `setupAnim` already turns the neck and head toward `state.yRot` / `state.xRot` before the animations are applied.
6. **Rank.** Set `state.rank` (1-5) from the entity; it should be synced data.

## Conventions, if you edit the model or animations

- **Units and axes:** Blockbench 16 px = 1 block. The bear faces -Z (north), and its left is +X.
- **Rotations:** Blockbench animation rotations are in degrees. A positive X lifts a bone's front end; for a hanging leg, a positive X swings the paw forward. The Java export already converts to vanilla's axes.
- **Rank names:** only gated groups may end in a digit. That is why claws and plate pieces are lettered (`claw_front_left_a`, `plate_back_a`).
- **Texture changes:** if you change the texture size or UVs, re-export from the `.bbmodel` (File > Export > Java Entity, and Animation > Export Modded Animations). After re-exporting, port the header again as these files do:
  - `EntityModel<IroncladBearRenderState>`
  - `super(root)`
  - the root bone kept in the field `rootPart`, because `Model` already has a field named `root`
  - `ResourceLocation.fromNamespaceAndPath`
  - no `renderToBuffer` override
