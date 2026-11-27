# Thunderhorn Wolf: model, textures and animations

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
| `src/main/java/com/efkrdnz/magical/client/model/beast/ThunderhornWolfModel.java` | The model: 89 bones, 150 cubes, Box UV, 256x64 texture. `createBodyLayer()` and `setupAnim` with rank gating. | same path |
| `src/main/java/.../beast/ThunderhornWolfAnimations.java` | 13 `AnimationDefinition`s (public static fields, named as in the table below) | same path |
| `src/main/java/.../beast/ThunderhornWolfRenderState.java` | Render state: `rank` plus one `AnimationState` per animation | same path |
| `src/main/resources/assets/magical/textures/entity/beast/thunderhorn_wolf.png` | Base texture, 256x64 | same path |
| `src/main/resources/assets/magical/textures/entity/beast/thunderhorn_wolf_glow.png` | Glow texture, same UV layout; transparent wherever nothing glows | same path |
| `blockbench/thunderhorn_wolf.bbmodel` | Blockbench 5.2 source (format: Modded Entity), with the animations | stays out of the mod; open it to edit |
| `previews/ranks_preview.png` | All five ranks, plus rank 5 seen side-on | reference only |
| `previews/animations_preview.png` | Four frames of each animation, seen side-on | reference only |

## What the creature is (design summary)

The wolf is a dark, hunched pack hunter of lightning. Its parts:
- a heavy chest and hump
- a low head with its jaw always half open
- glowing cyan cracks in the hide
- obsidian horns with electric tips

One model serves all five ranks. Body size per rank comes from the vanilla `scale` attribute, not from the model. The shoulder heights are 0.8 / 1.1 / 1.6 / 2.3 / 3.2 blocks. The model itself stands about 24 px (1.5 blocks) at the shoulder, so set the scale per rank to hit those heights.

| Rank | Horns shown | Extras shown |
|---|---|---|
| 1 Feral | `horns_1`: one stub centre horn | none |
| 2 Dire | `horns_2`: a swept-back pair | none |
| 3 Elder | `horns_3`: a longer pair with a tine | `crystals_3`: crystal shards in the back spikes |
| 4 Ancient | `horns_4`: 5 segments, 2 tines | plus `spurs_4`: elbow, thigh and tail spikes |
| 5 Apex | `horns_5`: 6 segments, 3 tines, plus a centre horn | plus `crown_5`: jaw tusks, shoulder and hump crystals |

`ThunderhornWolfModel.showRank` does all of the toggling.
- **Horn sets** are exclusive: exactly one `horns_N` group is visible.
- **The other ornaments** are cumulative from their rank.
- **Child parts:** a few gated cubes hang off legs, tail and jaw as `*_r1` children: `elbow_spur_*_r1`, `thigh_spur_*_r1`, `tail_spike_*_r1` and `tusk_*_r1`. They are toggled by name.

**Horns as a gauge.** In the spec, "lit segments on the horns" show how many dashes or dodges the wolf has left. Every horn segment is therefore its own bone:
- segments are named `horn_<rank>_<left|right|c>_<k>`, with k = 1 at the root
- a tine is named `..._tine`

To show the gauge, draw the glow pass with only the lit segments' parts visible. Do this per segment, not per whole horn. The rest of the glow (eyes, cracks, crystals) always shows.

## Glow

`thunderhorn_wolf_glow.png` holds the eyes, cracks, crystals, horn tips and spike tips, and a faint glow inside the mouth. It is transparent everywhere else.

Draw it as a second pass over the body, full bright, with `RenderType.eyes(texture)`. That is the same thing vanilla's spider and enderman eyes do, and what this mod's eldritch creatures do. A plain `EyesLayer` subclass works.

## Animations

The 13 animations are vanilla keyframe animations. Rotations and positions add to the rest pose.

The **Event at** column is the moment the gameplay effect should fire, so the visual lines up with the motion.

| Field | Length | Loop | What it does | Event at |
|---|---|---|---|---|
| `idle` | 4.0 s | loop | breathing, head sway, jaw snarl, ear flicks, slow tail | none |
| `walk` | 1.0 s | loop | diagonal gait with a heavy bob; driven by `animateWalk` from limb swing | none |
| `run` | 0.5 s | loop | gallop, head low, ears pinned. Start it while sprinting or chasing. | none |
| `bite` | 0.6 s | once | rear back, lunge and snap | hit lands at **0.32 s** |
| `spit_bolt` | 0.9 s | once | rear, gape, thrust | bolt leaves at **0.45 s** |
| `call_strike` | 1.6 s | once | head thrown to the sky, howling | strike lands at about **1.2 s** |
| `dash_windup` | 0.5 s | **holds last frame** | crouch and coil, trembling | none; stop it when the dash starts |
| `dash` | 0.45 s | once | springs out of the crouch into a full stretch | movement starts at 0 s |
| `dodge_left` / `dodge_right` | 0.35 s | once | a twisting sidestep that keeps the head on the target | none |
| `overcharge` | 2.2 s | once | rank 5 signature: rears, claws the air, roars, slams down | trails detonate at **1.6 s** |
| `hurt` | 0.3 s | once | a flinch | none |
| `death` | 1.6 s | **holds last frame** | legs buckle, it rolls onto its side | none |

Vanilla has no "hold" flag. For the two holding animations, a non-looping `AnimationDefinition` keeps its last keyframe for as long as its `AnimationState` keeps running.

## Wiring it up (what still has to be written)

1. **Layer.** Register `ThunderhornWolfModel.LAYER_LOCATION` with `ThunderhornWolfModel::createBodyLayer` in `EntityRenderersEvent.RegisterLayerDefinitions`.
2. **Renderer.** Write `ThunderhornWolfRenderer extends MobRenderer<ThunderhornWolf, ThunderhornWolfRenderState, ThunderhornWolfModel>`:
   - `createRenderState()` returns a new `ThunderhornWolfRenderState`.
   - `extractRenderState` copies the rank and every `AnimationState` from the entity (`state.bite.copyFrom(entity.biteState)`, and so on).
   - `getTextureLocation` returns `magical:textures/entity/beast/thunderhorn_wolf.png`.
   - Add the glow `EyesLayer`.
   - Bind it in `EntityRenderersEvent.RegisterRenderers`.
3. **Entity.** The entity owns one `AnimationState` per animation and starts them on the client:
   - Either the server sends `level.broadcastEntityEvent(this, id)` and the entity handles it in `handleEntityEvent`, or it uses synced data, as vanilla's Warden and Breeze do.
   - Call `idle.startIfStopped(tickCount)` on the client each tick, and stop the one-shot states when they finish.
4. **Death.** `death` does its own fall over. Override `getFlipDegrees()` in the renderer to return `0`, or vanilla's 90-degree dead-body tilt is added on top of it.
   - Vanilla also removes a dead mob after 20 ticks, but the death animation is 32 ticks. Override `tickDeath` to wait about 40 ticks.
5. **Head look.** `setupAnim` already turns the neck and head toward `state.yRot` / `state.xRot` before the animations are applied.
6. **Rank.** Set `state.rank` (1-5) from the entity; it should be synced data.

## Conventions, if you edit the model or animations

- **Units and axes:** Blockbench 16 px = 1 block. The wolf faces -Z (north), and its left is +X.
- **Rotations:** Blockbench animation rotations are in degrees. A positive X lifts a bone's front end; for a hanging leg, a positive X swings the paw forward. The Java export already converts to vanilla's axes.
- **Texture changes:** if you change the texture size or UVs, re-export from the `.bbmodel` (File > Export > Java Entity, and Animation > Export Modded Animations). After re-exporting, port the header again as these files do:
  - `EntityModel<RenderState>`
  - `super(root)`
  - the root bone kept in the field `rootPart`, because `Model` already has a field named `root`
  - `ResourceLocation.fromNamespaceAndPath`
  - no `renderToBuffer` override
