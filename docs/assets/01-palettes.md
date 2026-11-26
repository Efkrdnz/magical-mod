# Palettes

This is the colour reference the other sheets in this folder point back at. Nothing in it was chosen
here. Every hex below is read out of `SchoolMaterial.java`, `MagicContent.java` or `HudPalette.java`,
and every derived value is the result of running `Palette.derive` on one of them, which is four integer
additions per channel and no taste at all.

Two facts decide almost everything a modeller needs from this file, and both of them are one line of
`VisualProfile.Builder.build()`:

```java
int baseColor = definition.color() != 0 ? definition.color() : material.variantColor(paletteVariant);
Palette pal = palette != null ? palette : Palette.derive(baseColor, material.variantColor(paletteVariant + 1));
```

**A skill's colour is the hex it was registered with, not its school's ramp.** All 118 skills in
`MagicContent` register a non-zero hex, so the `material.variantColor(paletteVariant)` branch never
fires in the shipped roster. The school ramp is a fallback nothing currently reaches.

**`.palette(n)` does not choose the base colour. It chooses the accent**, `variantColor(n + 1)`, and
it tags the profile so `VisualProfiles.validateAndReport` can tell two skills of the same school apart.
`spirit_wolf` calling `.palette(2)` does not make it `#31C7FF`; it stays `#8FE3E0` and gains
`#155F7A` as its accent. This is worth stating flatly because the call reads like it picks a swatch
and it does not.

---

## How a colour becomes six colours

`Palette` is a record of six ints. Five of them are fixed offsets from the base, applied per channel and
clamped to 0..255. `ACCENT` is the only one supplied from outside.

| Role | Rule | R | G | B | What it is for |
|---|---|---|---|---|---|
| `BASE` | the registered hex | — | — | — | the identity of the skill |
| `BRIGHT` | `shift(base, +36, +28, +68)` | +36 | +28 | +68 | one step up, biased blue |
| `HOT` | `shift(base, +78, +66, +98)` | +78 | +66 | +98 | the near-white heart |
| `DIM` | `shift(base, -28, -40, -28)` | -28 | -40 | -28 | one step down, biased warm |
| `INK` | `shift(base, -150, -160, -140)` | -150 | -160 | -140 | the darkest usable version of the hue |
| `ACCENT` | `material.variantColor(paletteVariant + 1)` | — | — | — | the school's second voice |

The offsets are duplicated in GLSL in `shaders/include/magic_common.glsl` as `brightOf`, `hotOf` and
`dimOf`, so the shader and the CPU agree without passing anything. There is no `inkOf` on the GPU side.

`Palette.luminance` is Rec.709 on the raw bytes: `(0.2126 R + 0.7152 G + 0.0722 B) / 255`. Every
luminance quoted in this file is that function, so an artist can reproduce the numbers exactly.

`variantColor` uses `Math.floorMod`, so the ramp wraps: index 4 is index 0, and a skill on
`.palette(3)` takes index 0 as its accent.

---

## 1. The twelve school ramps

Each table is a school's four-entry ramp from `SchoolMaterial`. `Lum` is `Palette.luminance`. The line
under each table is the rest of that school's row: default frame sides, band, stamp, core, spin, and
whether the school darkens the ground it is cast on.

**Two schools have no skills that use them.** `PRIMORDIAL` has zero registered skills — the ramp exists
and the codex reserves layer -4 for it, but nothing is cast in it. `SOUL` carries only `soul_vow` and
`soul_valley`, both on defaults. Do not author matter for either until skills exist.

**Two skills override their school's material.** `black_flames` and `abyssal_discharge` register as
`MagicSchool.DARK` but call `.material(SchoolMaterial.VOID)` in `MagicVisualContentKept`, so their
accents come off the VOID ramp while their sub-skills (`black_flames_cast`, `_imbue`, `_brand`) fall
through to the DARK default. That is a real inconsistency in the source, not a transcription error.

### ARCANE

| Index | Hex | Lum |
|---|---|---|
| 0 | `#72E4FF` | 0.81 |
| 1 | `#9AB8FF` | 0.72 |
| 2 | `#5FE0D0` | 0.77 |
| 3 | `#B4A0FF` | 0.67 |

Frame 6 · band `TICK_BAND` · stamp `HEX` · core `HEX_LENS` · spin `COUNTER_SLOW` · darkens ground **no**

### FIRE

| Index | Hex | Lum |
|---|---|---|
| 0 | `#FF7A45` | 0.57 |
| 1 | `#FFB15A` | 0.73 |
| 2 | `#FF4E21` | 0.44 |
| 3 | `#9A8A80` | 0.55 |

Frame 3 · band `TOOTH_BAND` · stamp `FLAME` · core `EMBER_PIT` · spin `SINGLE_FAST` · darkens ground **no**

Index 3 is the ash grey, not a fire colour. It is the school's only non-emissive swatch and it is the
one a fire *model* should be painted in — `ash_effigy` registers that exact value as its own base.

### WATER

| Index | Hex | Lum |
|---|---|---|
| 0 | `#5BC0FF` | 0.69 |
| 1 | `#8EEAFF` | 0.85 |
| 2 | `#31C7FF` | 0.67 |
| 3 | `#155F7A` | 0.32 |

Frame 8 · band `WAVE_BAND` · stamp `SNOWFLAKE` · core `RIPPLE` · spin `SLOW` · darkens ground **no**

Index 3 at 0.32 is the deep-water tone. It is the only water swatch dark enough to sit in a base
texture without blowing out; the other three belong in `_glow.png`.

### LIGHT

| Index | Hex | Lum |
|---|---|---|
| 0 | `#FFE17A` | 0.88 |
| 1 | `#FFF4B2` | 0.95 |
| 2 | `#FFD35F` | 0.83 |
| 3 | `#FFF1A8` | 0.94 |

Frame 12 · band `PETAL_BAND` · stamp `KITE` · core `IRIS` · spin `COUNTER_SLOW` · darkens ground **no**

The entire LIGHT ramp sits above 0.83. **No LIGHT swatch may be used in a base texture.** A model in
this school takes its body colour from `INK` (`#694100`, lum 0.27) or from a neutral metal, and the
ramp goes in the glow layer only. This is the school where the mistake is easiest to make.

### VOID

| Index | Hex | Lum |
|---|---|---|
| 0 | `#A57DFF` | 0.56 |
| 1 | `#9F7BFF` | 0.55 |
| 2 | `#6F45FF` | 0.36 |
| 3 | `#341052` | 0.11 |

Frame 5 · band `RUNE_BAND` · stamp `THORN` · core `VOID_PIT` · spin `COUNTER_FAST` · darkens ground **yes**

### SPATIAL

| Index | Hex | Lum |
|---|---|---|
| 0 | `#88DFFF` | 0.81 |
| 1 | `#B4F1FF` | 0.90 |
| 2 | `#82E8FF` | 0.83 |
| 3 | `#5DA8FF` | 0.62 |

Frame 4 · band `DASHED_RING` · stamp `NEEDLE` · core `CROSS` · spin `COUNTER_SLOW` · darkens ground **no**

Three of the four are pale cyan within 0.09 luminance of each other. SPATIAL has the weakest internal
contrast of any ramp, which is why the two SPATIAL skills that depict matter — `rigid_frame`
(`#D9C58E`, a timber/brass tone) and `tectonic_verdict` (`#B0532A`, rock) — both register hexes that
are nowhere near the ramp. Follow their lead: SPATIAL matter is not cyan.

### SOUL

| Index | Hex | Lum |
|---|---|---|
| 0 | `#D8F0FF` | 0.93 |
| 1 | `#EAF6FF` | 0.96 |
| 2 | `#B8E0FF` | 0.85 |
| 3 | `#7AA0C0` | 0.60 |

Frame 7 · band `CHAIN_BAND` · stamp `TEARDROP` · core `RIPPLE` · spin `SLOW` · darkens ground **no**

### BLOOD

| Index | Hex | Lum |
|---|---|---|
| 0 | `#C4122B` | 0.23 |
| 1 | `#E8425E` | 0.41 |
| 2 | `#8A0B1E` | 0.15 |
| 3 | `#4A0710` | 0.09 |

Frame 9 · band `BRAID_BAND` · stamp `DROP` · core `DISC_GLOW` · spin `SLOW` · darkens ground **no**

The best-behaved ramp in the mod for matter: 0.09 to 0.41 is a usable value range in a base texture
with nothing left over. Blood is the one school where the ramp can be painted directly.

### DARK

| Index | Hex | Lum |
|---|---|---|
| 0 | `#5B3A78` | 0.27 |
| 1 | `#7E52A6` | 0.38 |
| 2 | `#2E1B42` | 0.13 |
| 3 | `#120A1C` | 0.05 |

Frame 10 · band `SOLID_RING` · stamp `BONE` · core `VOID_PIT` · spin `COUNTER_SLOW` · darkens ground **yes**

Index 3 at 0.05 is effectively black. `Palette.derive` on it produces `INK = #000000` — the offsets
clamp out. Anything painted in DARK ink is a silhouette, not a surface.

### CHAOS

| Index | Hex | Lum |
|---|---|---|
| 0 | `#FF4FD8` | 0.50 |
| 1 | `#FF9BEC` | 0.71 |
| 2 | `#C81FA6` | 0.30 |
| 3 | `#5E0A4C` | 0.13 |

Frame 11 · band `FACET_BAND` · stamp `SPIRAL` · core `SUNBURST` · spin `ONE_WAY_FAST` · darkens ground **no**

### PRIMORDIAL

| Index | Hex | Lum |
|---|---|---|
| 0 | `#7A6A4A` | 0.42 |
| 1 | `#B09A6E` | 0.61 |
| 2 | `#4E4230` | 0.26 |
| 3 | `#241D14` | 0.12 |

Frame 3 · band `STAMP_BAND` · stamp `TRIANGLE` · core `DISC_GLOW` · spin `STATIC` · darkens ground **no**

Unused by any skill. It is also the only ramp in the mod that is entirely non-emissive earth tones, and
the only one that could be painted straight onto a model with no glow layer at all. When PRIMORDIAL
skills exist, this is the ramp that will need the least translation.

### ELDRITCH

| Index | Hex | Lum |
|---|---|---|
| 0 | `#2FBF9E` | 0.62 |
| 1 | `#5FEFD0` | 0.81 |
| 2 | `#1A7A66` | 0.39 |
| 3 | `#06322A` | 0.16 |

Frame 13 · band `FACET_BAND` · stamp `EYE` · core `IRIS` · spin `COUNTER_FAST` · darkens ground **no**

The only school that already loads real geometry, and its ramp shows why it works: index 3 (0.16) and
index 2 (0.39) are the body, index 1 (0.81) is the glow. The four swatches span 0.65 of luminance. Use
this ramp as the template for what a paintable school ramp looks like.

---

## 2. Every skill, its hex, its school, its variant

118 rows, one per `register(...)` call in `MagicContent`, in school then tier then id order. `Lum` is
`Palette.luminance` of the registered hex. `Mat` is filled in only where the profile's
`.material(...)` disagrees with the registered school. `Var` is the `paletteVariant`; a `*` marks a
skill with **no explicit profile**, which falls through `VisualProfile.defaultFor` to variant 0 — 31 of
the 118 are in that state, mostly sub-skills and Authority skills. `Accent` is
`variantColor(var + 1)`, the colour the variant actually selects.

| Skill | Hex | Lum | School | Tier | Mat | Var | Accent |
|---|---|---|---|---|---|---|---|
| `create_subspace` | `#88DFFF` | 0.81 | ARCANE | -6 |  | 0 * | `#9AB8FF` |
| `mana_form` | `#FFFFFF` | 1.00 | ARCANE | -6 |  | 0 * | `#9AB8FF` |
| `manipulate_space` | `#A9ECFF` | 0.88 | ARCANE | -6 |  | 0 * | `#9AB8FF` |
| `open_ledger` | `#F0F4FF` | 0.96 | ARCANE | -6 |  | 0 * | `#9AB8FF` |
| `writ` | `#E6ECFF` | 0.93 | ARCANE | -6 |  | 0 * | `#9AB8FF` |
| `arcane_snap` | `#9FB4FF` | 0.71 | ARCANE | 0 |  | 0 | `#9AB8FF` |
| `iron_charge` | `#7CE0FF` | 0.80 | ARCANE | 0 |  | 1 | `#5FE0D0` |
| `lodestone` | `#6E7CE6` | 0.50 | ARCANE | 0 |  | 0 | `#9AB8FF` |
| `arcane_grasp` | `#9AD8FF` | 0.81 | ARCANE | 1 |  | 0 | `#9AB8FF` |
| `retrograde` | `#9C8CFF` | 0.59 | ARCANE | 1 |  | 0 | `#9AB8FF` |
| `sunder_grip` | `#A9B9CF` | 0.72 | ARCANE | 1 |  | 2 | `#B4A0FF` |
| `arcane_exile` | `#A9B3FF` | 0.72 | ARCANE | 2 |  | 0 | `#9AB8FF` |
| `living_bulwark` | `#9AA7B8` | 0.65 | ARCANE | 2 |  | 3 | `#72E4FF` |
| `mana_bloom` | `#9CD4FF` | 0.80 | ARCANE | 2 |  | 3 | `#72E4FF` |
| `arcanum_hare` | `#B8E8FF` | 0.88 | ARCANE | 3 |  | 1 | `#5FE0D0` |
| `puppet_sigil` | `#9C8CFF` | 0.59 | ARCANE | 3 |  | 0 | `#9AB8FF` |
| `circle_arsenal` | `#8E7BFF` | 0.54 | ARCANE | 4 |  | 0 * | `#9AB8FF` |
| `echoes_of_passage` | `#C9A6FF` | 0.71 | ARCANE | 4 |  | 0 | `#9AB8FF` |
| `blood_manipulation` | `#B01732` | 0.23 | BLOOD | -1 |  | 0 | `#E8425E` |
| `blood_rite` | `#C4122B` | 0.23 | BLOOD | -1 |  | 0 | `#E8425E` |
| `blood_sacrifice` | `#6E0B18` | 0.13 | BLOOD | -1 |  | 0 | `#E8425E` |
| `coagulate` | `#8A0B1E` | 0.15 | BLOOD | -1 |  | 0 | `#E8425E` |
| `crimson_spear` | `#E8425E` | 0.41 | BLOOD | -1 |  | 0 | `#E8425E` |
| `open_vein` | `#A8142E` | 0.21 | BLOOD | -1 |  | 0 | `#E8425E` |
| `vein_walk` | `#D62839` | 0.31 | BLOOD | -1 |  | 0 | `#E8425E` |
| `burden` | `#FF4FD8` | 0.50 | CHAOS | -6 |  | 0 * | `#FF9BEC` |
| `criticality` | `#E05ACB` | 0.50 | CHAOS | -6 |  | 0 * | `#FF9BEC` |
| `fracture` | `#FF9BEC` | 0.71 | CHAOS | -6 |  | 0 * | `#FF9BEC` |
| `last_grain` | `#C81FA6` | 0.30 | CHAOS | -6 |  | 0 * | `#FF9BEC` |
| `abyssal_discharge` | `#341052` | 0.11 | DARK | -2 | VOID | 0 | `#9F7BFF` |
| `black_flames` | `#1A071F` | 0.05 | DARK | -2 | VOID | 0 | `#9F7BFF` |
| `black_flames_brand` | `#5A083A` | 0.11 | DARK | -2 |  | 0 * | `#7E52A6` |
| `black_flames_cast` | `#1A071F` | 0.05 | DARK | -2 |  | 0 * | `#7E52A6` |
| `black_flames_imbue` | `#2A061E` | 0.06 | DARK | -2 |  | 0 * | `#7E52A6` |
| `effigy` | `#4A2D63` | 0.22 | DARK | -2 |  | 0 | `#7E52A6` |
| `long_debt` | `#7A52A3` | 0.38 | DARK | -2 |  | 0 | `#7E52A6` |
| `sever_the_thread` | `#9B6FD4` | 0.50 | DARK | -2 |  | 0 | `#7E52A6` |
| `umbral_tenancy` | `#2E1B40` | 0.13 | DARK | -2 |  | 0 | `#7E52A6` |
| `call_of_the_deep` | `#8FF5E0` | 0.87 | ELDRITCH | -5 |  | 0 | `#5FEFD0` |
| `grasp_of_the_deep` | `#2FBF9E` | 0.62 | ELDRITCH | -5 |  | 0 | `#5FEFD0` |
| `hungering_maw` | `#1A7A66` | 0.39 | ELDRITCH | -5 |  | 0 | `#5FEFD0` |
| `skin_of_the_deep` | `#06322A` | 0.16 | ELDRITCH | -5 |  | 0 | `#5FEFD0` |
| `tendril_lash` | `#3FD9B4` | 0.71 | ELDRITCH | -5 |  | 0 | `#5FEFD0` |
| `unblinking_eye` | `#5FEFD0` | 0.81 | ELDRITCH | -5 |  | 0 | `#5FEFD0` |
| `heated_iron` | `#FF7A2E` | 0.57 | FIRE | 0 |  | 2 | `#9A8A80` |
| `slag_roller` | `#D8471A` | 0.39 | FIRE | 0 |  | 0 | `#FFB15A` |
| `smokestack` | `#4A2E24` | 0.20 | FIRE | 0 |  | 3 | `#FF7A45` |
| `flare_ring` | `#FFB15A` | 0.73 | FIRE | 1 |  | 0 * | `#FFB15A` |
| `wildfire` | `#FF6A1F` | 0.52 | FIRE | 1 |  | 0 | `#FFB15A` |
| `bloodshout` | `#D7301A` | 0.32 | FIRE | 2 |  | 1 | `#FF4E21` |
| `magma_vent` | `#FF5A1C` | 0.47 | FIRE | 2 |  | 0 | `#FFB15A` |
| `anvil_fall` | `#FF6A2A` | 0.52 | FIRE | 3 |  | 2 | `#9A8A80` |
| `ash_effigy` | `#9A8A80` | 0.55 | FIRE | 3 |  | 3 | `#FF7A45` |
| `cinder_chariot` | `#E0521C` | 0.42 | FIRE | 3 |  | 1 | `#FF4E21` |
| `crucible` | `#FF3C10` | 0.39 | FIRE | 4 |  | 0 | `#FFB15A` |
| `fallen_sun` | `#FFB330` | 0.73 | FIRE | 4 |  | 2 | `#9A8A80` |
| `glint` | `#FFF7C2` | 0.96 | LIGHT | 0 |  | 0 | `#FFF4B2` |
| `lantern_brand` | `#FFCF6E` | 0.82 | LIGHT | 0 |  | 0 | `#FFF4B2` |
| `revelation` | `#FFE2A0` | 0.89 | LIGHT | 1 |  | 0 | `#FFF4B2` |
| `cleansing_ray` | `#FFF1B8` | 0.94 | LIGHT | 2 |  | 0 | `#FFF4B2` |
| `dawnhammer` | `#FFD86A` | 0.85 | LIGHT | 2 |  | 0 | `#FFF4B2` |
| `dawnwell` | `#DDF6FF` | 0.95 | LIGHT | 2 |  | 3 | `#FFE17A` |
| `war_horn` | `#FFE3A0` | 0.89 | LIGHT | 2 |  | 2 | `#FFF1A8` |
| `divine_divider` | `#F8FCFF` | 0.99 | LIGHT | 3 |  | 0 * | `#FFF4B2` |
| `gilded_chain` | `#FFD27A` | 0.84 | LIGHT | 3 |  | 1 | `#FFD35F` |
| `prism_cascade` | `#FFD873` | 0.85 | LIGHT | 3 |  | 0 | `#FFF4B2` |
| `purification` | `#FFF6D8` | 0.96 | LIGHT | 3 |  | 1 | `#FFD35F` |
| `unstable_compound` | `#F0B843` | 0.74 | LIGHT | 3 |  | 2 | `#FFF1A8` |
| `aegis_perfect_seal` | `#FFE27A` | 0.88 | LIGHT | 4 |  | 0 * | `#FFF4B2` |
| `aegis_sanctuary` | `#AEEBFF` | 0.88 | LIGHT | 4 |  | 0 * | `#FFF4B2` |
| `aegis_ultimate_protection` | `#FFF8D6` | 0.97 | LIGHT | 4 |  | 0 * | `#FFF4B2` |
| `gabriel` | `#FFD700` | 0.82 | LIGHT | 4 |  | 0 | `#FFF4B2` |
| `gabriel_holy_field` | `#FFF1A8` | 0.94 | LIGHT | 4 |  | 0 * | `#FFF4B2` |
| `gabriel_judgement` | `#FFD700` | 0.82 | LIGHT | 4 |  | 0 * | `#FFF4B2` |
| `gabriel_perfect_seal` | `#FFE27A` | 0.88 | LIGHT | 4 |  | 0 * | `#FFF4B2` |
| `gabriel_ultimate_protection` | `#FFF8D6` | 0.97 | LIGHT | 4 |  | 0 * | `#FFF4B2` |
| `heavens_gaze` | `#FFE04A` | 0.86 | LIGHT | 4 |  | 0 | `#FFF4B2` |
| `judgement` | `#FFDC38` | 0.85 | LIGHT | 4 |  | 0 * | `#FFF4B2` |
| `sovereign_aegis` | `#FFF4B2` | 0.95 | LIGHT | 4 |  | 0 * | `#FFF4B2` |
| `soul_valley` | `#D8F0FF` | 0.93 | SOUL | -6 |  | 0 * | `#EAF6FF` |
| `soul_vow` | `#D8F0FF` | 0.93 | SOUL | -6 |  | 0 * | `#EAF6FF` |
| `dimensional_guillotine` | `#82E8FF` | 0.83 | SPATIAL | -6 |  | 0 * | `#B4F1FF` |
| `pocket_dimension` | `#5DA8FF` | 0.62 | SPATIAL | -6 |  | 0 * | `#B4F1FF` |
| `singularity` | `#050714` | 0.03 | SPATIAL | -6 |  | 0 * | `#B4F1FF` |
| `spatial_arsenal` | `#6ABEFF` | 0.69 | SPATIAL | -6 |  | 0 * | `#B4F1FF` |
| `shortreach` | `#B4D8E6` | 0.82 | SPATIAL | 0 |  | 0 | `#B4F1FF` |
| `transposition` | `#B4F1FF` | 0.90 | SPATIAL | 0 |  | 0 | `#B4F1FF` |
| `compression` | `#9AE6FF` | 0.85 | SPATIAL | 1 |  | 0 | `#B4F1FF` |
| `lead_shot` | `#E0F6FF` | 0.95 | SPATIAL | 2 |  | 1 | `#82E8FF` |
| `rigid_frame` | `#D9C58E` | 0.77 | SPATIAL | 2 |  | 0 | `#B4F1FF` |
| `sight_line` | `#DCF2FF` | 0.93 | SPATIAL | 2 |  | 3 | `#88DFFF` |
| `sigil_forge` | `#C9E8FF` | 0.89 | SPATIAL | 2 |  | 2 | `#5DA8FF` |
| `crease_fold` | `#8FE0FF` | 0.82 | SPATIAL | 3 |  | 0 | `#B4F1FF` |
| `space_walker` | `#88DFFF` | 0.81 | SPATIAL | 3 |  | 0 | `#B4F1FF` |
| `diaspora` | `#8ED9FF` | 0.80 | SPATIAL | 4 |  | 0 | `#B4F1FF` |
| `tectonic_verdict` | `#B0532A` | 0.39 | SPATIAL | 4 |  | 2 | `#5DA8FF` |
| `vault_of_avarice` | `#D7F75B` | 0.90 | VOID | -4 |  | 0 * | `#9F7BFF` |
| `hollow_maw` | `#5A1C6E` | 0.18 | VOID | 0 |  | 0 | `#9F7BFF` |
| `hushwing` | `#7B6AA8` | 0.45 | VOID | 0 |  | 0 | `#9F7BFF` |
| `gravemoons` | `#3B1F55` | 0.16 | VOID | 1 |  | 0 | `#9F7BFF` |
| `antithesis` | `#9C7BE6` | 0.54 | VOID | 2 |  | 0 | `#9F7BFF` |
| `contagion` | `#552B78` | 0.23 | VOID | 2 |  | 2 | `#341052` |
| `leech_cut` | `#9C2C5E` | 0.28 | VOID | 2 |  | 1 | `#6F45FF` |
| `black_orrery` | `#5B3A8C` | 0.28 | VOID | 3 |  | 3 | `#A57DFF` |
| `gullet_of_the_deep` | `#24102E` | 0.09 | VOID | 3 |  | 0 | `#9F7BFF` |
| `fallen_firmament` | `#2E1042` | 0.10 | VOID | 4 |  | 0 | `#9F7BFF` |
| `total_eclipse` | `#1A0B2E` | 0.07 | VOID | 4 |  | 2 | `#341052` |
| `rime_snap` | `#CFF4FF` | 0.93 | WATER | 0 |  | 0 | `#8EEAFF` |
| `rip_current` | `#3FB8E8` | 0.63 | WATER | 0 |  | 0 | `#8EEAFF` |
| `somnolent_draught` | `#B9A6E8` | 0.69 | WATER | 0 |  | 3 | `#5BC0FF` |
| `drowning_bell` | `#5FB8D8` | 0.66 | WATER | 1 |  | 0 | `#8EEAFF` |
| `hail_volley` | `#A9DDF5` | 0.83 | WATER | 1 |  | 1 | `#31C7FF` |
| `ice_rampart` | `#7FD0F0` | 0.76 | WATER | 2 |  | 0 | `#8EEAFF` |
| `scalding_geyser` | `#E8D7C0` | 0.85 | WATER | 2 |  | 3 | `#5BC0FF` |
| `spirit_wolf` | `#8FE3E0` | 0.82 | WATER | 2 |  | 2 | `#155F7A` |
| `vial_break` | `#8FD46F` | 0.75 | WATER | 2 |  | 3 | `#5BC0FF` |
| `deluge_jet` | `#2A8FD8` | 0.50 | WATER | 3 |  | 0 | `#8EEAFF` |
| `leviathan_coil` | `#155F7A` | 0.32 | WATER | 4 |  | 3 | `#5BC0FF` |

### What the luminance column is telling you

Sixty-eight of the 118 registered hexes are above 0.60 luminance. That is fine for a skill that is
light, and it is exactly the problem for a skill that is matter. `spirit_wolf` at `#8FE3E0` / 0.82 is
a *wolf* registered in the colour of a pool reflection; `tectonic_verdict` at `#B0532A` / 0.39 is the
only tier-4 fusion skill whose hex reads as a substance rather than a light, and it is still being
drawn with additive quads.

**A registered hex is a light colour. It is not a material colour, and the two asset sheets must not
confuse them.** For any skill getting a model, the registered hex belongs in `_glow.png`, and the base
texture is derived from it — see below.

---

## 3. Painting matter vs painting light

### Why the current output looks wrong

Every FX render type in `MagicalFxRenderTypes.base(...)` is built with

```java
.setLightmapState(RenderStateShard.NO_LIGHTMAP)
.setOverlayState(RenderStateShard.NO_OVERLAY)
.setWriteMaskState(RenderStateShard.COLOR_WRITE)
.setCullState(RenderStateShard.NO_CULL)
.setTransparencyState(additive ? ADDITIVE_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
```

Four separate reasons a glow cannot be matter, and all four are in that block:

- `NO_LIGHTMAP` — the surface never takes world light. It looks the same at noon and at midnight, which
  is correct for a flame and wrong for a rock.
- `COLOR_WRITE` — no depth is written, so nothing occludes anything and the object has no interior.
- `NO_CULL` — back faces draw, so the far side of a shape sums into the near side and every "solid"
  gets brighter toward its middle instead of darker.
- `ADDITIVE_TRANSPARENCY` (`ONE, ONE`) — the destination is only ever brightened. Over bright terrain
  the result saturates and the hue is gone.

A model on `RenderType.entityTranslucent` inverts all four: lit by `packedLight`, writes depth, culls
back faces, straight alpha. That is the whole reason a model is being asked for.

### The two-layer contract

The eldritch pipeline is the one already working, and it is two draws of the same baked model
(`EldritchConstructRenderer.creature`):

```java
baked.root().render(pose, buffers.getBuffer(RenderType.entityTranslucent(entry.texture())), packedLight, NO_OVERLAY, color);
if (entry.glow() != null) {
    baked.root().render(pose, buffers.getBuffer(RenderType.eyes(entry.glow())), packedLight, NO_OVERLAY, color);
}
```

- `<name>.png` — the **body**. Lit by the world. Carries the hue as a **dark, desaturated material**.
- `<name>_glow.png` — the **emissive accents only**. Drawn full bright over the body.

`EldritchGlowTexturesTest` pins the glow layer's one hard rule, and it is executable: the glow PNG must
contain **zero pixels whose alpha is greater than 0 and whose R + G + B is below 96** (an average of 32
per channel), and it must contain at least one lit pixel. The repo's own note on the test is that the
`eyes` render type blends rather than adds in 1.21.4, so an opaque dark pixel in the glow layer does not
vanish — it paints the body black. The test also requires the glow PNG to be exactly the same pixel
dimensions as the body PNG.

### Deriving a base texture from a registered hex

Do not eyeball this. Run `Palette.derive` on the skill's registered hex and use the results:

| Layer | Source | Example: `spirit_wolf` `#8FE3E0` | Example: `tectonic_verdict` `#B0532A` |
|---|---|---|---|
| Body, deepest shadow | `INK` = base −(150,160,140) | `#004354` (red clamped to 0) | `#1A0000` |
| Body, mid | `DIM` = base −(28,40,28) | `#73BBC4` (still too light) | `#942B0E` |
| Glow, body accent | `BASE` | `#8FE3E0` | `#B0532A` |
| Glow, hot spot | `HOT` = base +(78,66,98) | `#DDFFFF` | `#FE958C` |

The `spirit_wolf` column shows the failure mode directly: a base that pale has no usable `DIM`, and its
`INK` collapses to a hue the colour was never about. **When the registered hex has luminance above
~0.6, the body texture is not derived from it at all.** It is painted as the thing it is — bone, fur,
wet grey stone — and the registered hex appears only in `_glow.png`. This is why `ash_effigy`
(`#9A8A80`) and `smokestack` (`#4A2E24`) are the two fire skills whose hexes would survive a direct
translation, and neither is a skill anyone complained about.

### The ceilings, and what they mean for a texture's brightest pixel

The mod's additive shaders all roll off rather than clip, and the constants are in source:

| Constant | Value | File | What it is |
|---|---|---|---|
| `CEILING` | `0.30` | `rendertype_forge_edge.fsh:15` | one layer's maximum contribution; `glow = glow / (1.0 + glow) * CEILING` |
| `GLOW_CEILING` | `0.3` | `rendertype_subspace.fsh:47` | same idea, exponential: `GLOW_CEILING * (1.0 - exp(-glow * GLOW_KNEE))` |
| `GLOW_KNEE` | `3.0` | `rendertype_subspace.fsh:48` | how fast it reaches the ceiling |
| `A_FACE` | `0.070` | `SubspaceOptics.java:40` | alpha of a wall seen square on |
| `A_RIM` | `0.58` | `SubspaceOptics.java:42` | alpha of the same wall at the limb |

The comment on `CEILING = 0.30` states the arithmetic behind it: a strike is covered by two faces of a
solid plus four to six trail copies whose falloff sums to about 2.5, at opacity near 0.7 — roughly 3.5x
one layer — so 0.30 puts the hottest pixel near white and leaves everything below it holding its hue.

**A glow texture obeys the same budget without the shader's help, because a texture has no roll-off.**
Two rules follow:

1. The glow PNG's brightest pixel is the *only* place the hue is allowed to be lost. Keep it to a thin
   core. Everything else stays under roughly 0.70 luminance so the hue survives being summed with
   whatever else is on screen.
2. A glow layer covering more than about a third of the model's visible area is a lamp, not an accent.
   Reduce the covered area before reducing the brightness — dropping the brightness across a large area
   produces exactly the foggy look this whole exercise is trying to remove.

Also note what `additiveOut` does, since every profile-system effect ends there:

```glsl
vec4 additiveOut(vec3 col, float glow, float opacity) {
    float a = clamp(glow, 0.0, 1.0) * opacity;
    return vec4(col * glow * opacity, a);
}
```

The colour is premultiplied by `glow * opacity`. `rendertype_forge_edge.fsh` blends `ONE, ONE`, which
discards the alpha channel outright, so it folds the vertex alpha into rgb by hand for the same reason.
There is no path in the FX system where a colour is delivered unmultiplied — which is the deeper reason
a glow can never be a dark surface. **A glow has no black.**

### The one exception: `PREMULTIPLIED_TRANSPARENCY`

`MagicalFxRenderTypes` defines one shard vanilla does not have:

```java
RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA,
                               SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
```

with the note that a fragment at alpha 0 is pure additive glow and one above 0 paints over what is under
it. The subspace boundary uses it to *darken* rather than add, which is what makes it readable over
daylight sand. If a future asset needs to occlude without being a lit model, this is the shard to ask
for. It is not a substitute for a model: it still carries `NO_LIGHTMAP`, so it will not take world light.

---

## 4. Value structure: reading at midnight and at noon

Captures are judged at both `time set midnight` and `time set day` (`CLAUDE.md`, the forge and blood
capture recipes), so a texture has to survive two very different multipliers. The body layer is
multiplied by the lightmap and the glow layer is not, so the two halves fail at opposite ends: a body
that is too dark disappears at night, and a glow that is too bright clips at noon.

### Target ranges

Measure with `Palette.luminance` — `(0.2126 R + 0.7152 G + 0.0722 B) / 255` on the raw bytes.

| Layer | Range | Why |
|---|---|---|
| Body, darkest occupied value | **0.10 – 0.16** | Below 0.10 the form is a hole at night and reads as a missing texture. |
| Body, mid | **0.25 – 0.45** | The band that carries the material's identity. Most of the pixels live here. |
| Body, lightest | **0.55 – 0.70** | Specular and top-facing planes. Above 0.70 the body competes with its own glow at noon. |
| Body, total span | **at least 0.40** | A body with less spread than this has no form; it is a silhouette in one colour, which is what the current procedural solids already look like. |
| Glow, dimmest lit pixel | **0.45+** | Below this the accent is lost against a lit body at noon. |
| Glow, brightest | **up to 1.00**, thin | See the `CEILING` note above: one narrow core only. |
| Glow, unlit area | **alpha 0** | Hard requirement. `EldritchGlowTexturesTest` fails on any opaque pixel with R+G+B < 96. |

The ELDRITCH ramp is the worked example: index 3 `#06322A` (0.16) as the darkest body value, index 2
`#1A7A66` (0.39) as the mid, index 1 `#5FEFD0` (0.81) in the glow. Span 0.65, nothing in the body above
0.40, nothing in the glow below 0.80. Copy that structure into whatever school you are working in.

### Cross-checks already in the codebase

`HudPalette` holds two thresholds that were arrived at for the HUD and apply just as well to a texture
read at 16-64 pixels:

- `MIN_CARD_LUMINANCE = 0.28` — below this a tint "is unreadable at sixteen pixels". Use it as the floor
  for any detail that has to be identifiable at a glance.
- `MIN_TEXT_LUMINANCE = 0.5` — below this a colour on a dark plate is lifted toward white by
  `Palette.mix(rgb, 0xFFFFFF, 0.45F)`.

`HudPalette.cardTint` also shows the recovery order the HUD uses when a colour is too dark to read:
`palette().bright()`, then `palette().hot()`, then `material.variantColor(1)`, then a 0.5 lift toward
white. If a model's registered hex is too dark to read at all — `black_flames` at 0.05, `singularity` at
0.03, `total_eclipse` at 0.07 — this is the ladder that already resolves it elsewhere, and a glow layer
should climb the same rungs rather than inventing a fourth colour.

### Judging a capture

- **Midnight first, for colour.** Additive output over daylight sand clips to white by construction —
  every glowing effect in the mod shares that — so noon says nothing about hue.
- **Noon second, for silhouette.** The body layer is what has to survive here. If the model vanishes
  into the terrain at noon, the body's mid band is too light or its span is too narrow, not the glow's
  fault.
- **First person for shape.** It is how the game is played and the angle every arc is most nearly
  edge-on at.
