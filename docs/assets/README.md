# Asset backlog - The Iceberg of Magic

A shader is a machine for making light. It is excellent at light and it is bad at matter, and the two
failures are not symmetric: light has no silhouette, so a shader that is asked to be light gets a free
pass on the one thing it cannot deliver, while a shader asked to be a rock, a wolf or an anvil has to
deliver a silhouette, self-shadowing and an occluding surface, and it delivers none of the three. An
additive quad over daylight sand clips to white; over a night sky it is a smear. It never occludes,
so you can see the ground through the boulder. It reads as fog, and fog reading as fog is fine right
up until the fog is supposed to be a thing you could trip over.

The mod currently asks shaders to be matter in places where it shows. Two skills provoked this audit
by name. **Tectonic Verdict** (`tectonic_verdict`, tier 4) is two slabs of ground hinging shut like a
jaw - the most literally physical event in the whole mod - and it is drawn as procedural glowing
plates. **Spirit Wolf** (`spirit_wolf`) is a companion animal that stands beside the player for its
entire lifetime, at conversational distance, with nothing else competing for attention, and it is a
cloud of quads. Both are matter. Neither has a model. That is the bug, and it is an art bug, not a
code bug: the shaders in this repo are good, and several of them (`SubspaceOptics`, `BloodVoxels`,
`rendertype_forge_edge.fsh`) are genuinely better than what a mesh would give. They are being asked
to do a job that is not theirs.

This folder is the survey and the fix list. Ten group sheets, 126 skills and world props examined one
at a time against the code that actually draws them, and 57 Blockbench assets specced to the point
where a modeller can open Blockbench with the repo beside them and build one without asking a
question.

## The triage rule

This is the standing policy. It applies to every skill in the sheets below and to every skill added
after them.

**NEEDS_MODEL** - the skill depicts matter: a creature, a tool, stone, ice, metal, bone, a machine, a
piece of architecture. The test that settles most cases in one second is whether the name is a **noun
you could pick up** or a **creature**. Additive glow cannot render matter. Author the model.

**WANTS_MODEL** - a hybrid. Mostly light, with one solid part that currently reads as mush: a core, a
hilt, a socket, an anchor stone, the head of a thrown thing. A small model plus the existing shader,
not a replacement of the shader. These are the cheapest wins in the list because the effect already
works and the asset is half a block of geometry.

**SHADER_IS_RIGHT** - the skill *is* light, heat, force, space, sound, rot, a field, a flash, or a
wound in the air. Adding geometry makes it worse. A modelled lightning bolt, a modelled explosion, a
modelled flame and a modelled beam are the four oldest-looking assets in any mod, and all four are
cases where a procedural effect beats a mesh outright. 72 of the 126 landed here, which is the
expected answer and not a failure to find work.

Each group sheet closes with a **Left as shader, deliberately** section naming every SHADER_IS_RIGHT
skill with its reasoning. That section is load-bearing. It exists so that the next person to look at
a glowing effect and think "that should be a model" finds out in ten seconds whether the question was
already asked and what the answer was. Several verdicts in it are downgrades from earlier passes -
War Horn, Bloodshout and Iron Charge were all WANTS_MODEL until someone read the code - and one is an
outright deletion: the Hungering Maw's fake shader mouth, which was competing with the real jaws
painted on the same spot.

## Counts

| Group | Sheet | Skills | NEEDS_MODEL | WANTS_MODEL | SHADER_IS_RIGHT | Assets |
|---|---|---|---|---|---|---|
| Light & Holy | [20-light.md](20-light.md) | 23 | 4 | 2 | 17 | 8 |
| Fire & Forge | [21-fire.md](21-fire.md) | 12 | 5 | 2 | 5 | 7 |
| Water, Ice & Beasts | [22-water.md](22-water.md) | 11 | 3 | 4 | 4 | 7 |
| Void & Decay | [23-void.md](23-void.md) | 11 | 5 | 2 | 4 | 7 |
| Spatial & Tectonic | [24-spatial.md](24-spatial.md) | 11 | 3 | 2 | 6 | 6 |
| Arcane & Class Utility | [25-arcane.md](25-arcane.md) | 13 | 5 | 0 | 8 | 5 |
| Blood | [26-blood.md](26-blood.md) | 7 | 0 | 1 | 6 | 1 |
| Dark | [27-dark.md](27-dark.md) | 9 | 1 | 0 | 8 | 1 |
| Eldritch | [28-eldritch.md](28-eldritch.md) | 6 | 6 | 0 | 0 | 6 |
| Authorities, Dimensions & World Props | [29-authority.md](29-authority.md) | 23 | 7 | 2 | 14 | 9 |
| **Total** | | **126** | **39** | **15** | **72** | **57** |

By priority: 23 P0, 18 P1, 16 P2.

Three of the 57 rows are second uses of a file that another row already builds: the light-school lantern
is hung by Lantern Brand and planted by Alabaster Revelation, one thrown flask serves both Vial Break and
Somnolent Draught (merged from the `draught_flask` and `venom_vial` of an earlier pass), and the spatial
gimbal is drawn whole by Rigid Frame and in part by Compression, whose row is a texture-only blue-steel
skin. So the list is **54 distinct `.geo.json` files** plus that one extra texture, or 53 once the hare
collision below is settled. Counted as sections in the group sheets rather than as rows here, the same
list is 56 headings - the Somnolent Draught flask has no section of its own, because it is the Vial Break
flask with a second palette.

Three sheets are worth reading for their verdicts rather than their assets. **Blood** produces one
asset from seven skills, because it already solved this problem before it was raised: its effects are
opaque, depth-writing voxels on `shardBody()`, not additive glow, and they occlude correctly in
daylight. **Dark** produces one from nine, because a school made of flame, shadow and absence is a
school made of light by definition. **Eldritch** produces six from six with no shader verdicts at all,
because it is the only school in the mod already wired to real Bedrock geometry - and of its six assets
only three exist on disk at all (`tentacle`, `eye`, `maw`), every one of them a throwaway generated by
`scripts/eldritch-placeholders.py`; the ward, the lash and the great eye have never been authored. That
school is not done. It is scaffolded.

## Known collision - settle before authoring

`arcanum_hare.geo.json` (25-arcane.md, P0) and `porcelain_hare.geo.json` (29-authority.md, P0) were
specced independently and are the same object: a glazed porcelain hare with six crack states, sharing
the registered `arcanum_hare` colour and deleting the same `ClassPainters.arcanumHare` painter. Pick
one path, fold the two specs together, and build it once. The arcane sheet describes the skill's cast
and the authority sheet describes the shell the polymorphed player wears; both descriptions apply to
one mesh.

**A second collision was raised and settled; do not re-open it.** 22-water.md once listed Unstable Compound
as a third consumer of `thrown_flask.geo.json`, on the strength of its drawing the same `Orb.LIQUID_DROP`
billboard. It is not a thrown flask: `UnstableCompoundSkill`'s handler is `AIM_TARGET_HITSCAN`, nothing
flies, and `AimResolver` places the egg directly onto a carrier it then rides. Its mode-0 drop is the
reagent in the caster's own hand during the ten windup ticks; the bottle that clings to the mob is the
mode-1 draw, and it is `reagent_vial.geo.json` in 20-light.md. Two separate files, correctly.

## Start here

In order. Each line says why it is where it is.

1. **Tectonic plate** - `entity/fusion/tectonic_plate.geo.json` (24-spatial.md). The skill that
   provoked the audit, and the purest statement of the problem: two slabs of ground, hinging.
2. **Spirit wolf** - `entity/beast/spirit_wolf.geo.json` (22-water.md). The other one named by hand.
   A companion stands next to you doing nothing for a long time; there is nowhere for a fake solid to
   hide.
3. **Tentacle** - `entity/eldritch/tentacle.geo.json` (28-eldritch.md). The pipeline already loads
   this file and `EldritchPose` already drives `seg0..seg5`; what ships is a python placeholder. Real
   art here costs zero code.
4. **Lidless eye** - `entity/eldritch/eye.geo.json` (28-eldritch.md). The school's signature object,
   currently a handful of cubes, already bone-named and already posed.
5. **Hungering maw** - `entity/eldritch/maw.geo.json` (28-eldritch.md). Completes the three that are
   wired, and its sheet also deletes the shader mouth that has been fighting it.
6. **The Unwaking God** - `entity/unwaking/unwaking_god.geo.json` (29-authority.md). The mod's boss is
   a re-skinned vanilla `PlayerModel` scaled 210x. Nothing else in the mod is seen for as long or from
   as far.
7. **Porcelain hare** - one of `arcanum_hare.geo.json` / `porcelain_hare.geo.json` (settle the
   collision first). One mesh covers a tier-3 skill and the polymorph shell every player wears.
8. **Ash effigy** - `entity/fire/ash_effigy.geo.json` (21-fire.md). A humanoid double of the caster is
   the worst possible subject for a glow: the eye knows exactly what that silhouette should be.
9. **Living Bulwark** - `entity/arcane/living_bulwark.geo.json` (25-arcane.md). Worn, long duration,
   visible in first and third person for the whole of it.
10. **Forge anvil** - `entity/fire/forge_anvil.geo.json` (21-fire.md). The most literal noun in the
    mod, and it currently falls out of the sky as a glow.
11. **Cinder wheel** - `entity/fire/cinder_wheel.geo.json` (21-fire.md). It is ridden, so the player
    looks at it continuously and from a fixed angle.
12. **Sky eye** - `entity/light/sky_eye.geo.json` (20-light.md). Colossal and lidded; scale is exactly
    what additive alpha handles worst.
13. **Dawnhammer** - `entity/light/dawnhammer.geo.json` (20-light.md). A warhammer is a hilt, a head
    and a mass distribution, none of which a glow has.
14. **Light-school lantern** - `entity/light/lantern.geo.json` (20-light.md). One file unlocks two
    skills, hung and planted.
15. **Chain link** - `entity/light/gilded_chain_link.geo.json` (20-light.md). Instanced along the
    leash and reused as the lantern's hanger, so it pays for itself twice.
16. **Ice rampart segment** - `entity/water/ice_rampart_segment.geo.json` (22-water.md). Cover the
    player stands behind; it has to look like it stops things.
17. **Void fang** - `entity/void/void_fang.geo.json` (23-void.md). Shared by Gullet of the Deep and
    Hollow Maw; build the tooth before either mouth.
18. **Iris bezel** - `entity/void/hollow_maw_bezel.geo.json` (23-void.md). The ring the fangs hinge
    on; useless without the fang, so it goes straight after it.
19. **Void shard** - `entity/void/void_shard.geo.json` (23-void.md). Shared with Black Orrery, and the
    orrery is the next line.
20. **Orrery armature** - `entity/fusion/black_orrery_armature.geo.json` (23-void.md). A machine with
    gimbals; machines are the least forgiving subject for procedural quads.
21. **Stress grain** - `entity/chaos/stress_grain.geo.json` (29-authority.md). The countable unit of
    the Pile. The entire Authority of Chaos is read off these, and they are currently witch particles.
22. **Effigy doll** - `entity/dark/effigy_doll.geo.json` (27-dark.md). The one asset the Dark school
    asks for, and the one object in it that is not made of flame.

That covers all 23 P0 rows (line 7 covers two; every other line covers one). P1 and P2 are in
[99-checklist.md](99-checklist.md).

## Files

| File | Contents |
|---|---|
| [00-pipeline.md](00-pipeline.md) | How a Blockbench export becomes a thing on screen: the accepted geo subset, the coordinate convention, box UV, glow textures, the loader, and how bones are driven from Java |
| [01-palettes.md](01-palettes.md) | The per-school colour ramps from `SchoolMaterial`, the `ColorRole` meanings, and how a base texture and a `_glow.png` split a palette between them |
| [20-light.md](20-light.md) | Light & Holy - the Aegis and Gabriel families, the lantern, the chain, the hammer, the sky eye |
| [21-fire.md](21-fire.md) | Fire & Forge - the anvil, the chariot, the effigy, slag and magma |
| [22-water.md](22-water.md) | Water, Ice & Beasts - the spirit wolf, the rampart, the leviathan, the shared thrown flask |
| [23-void.md](23-void.md) | Void & Decay - the fang, the bezel, the shard, the orrery, the firmament |
| [24-spatial.md](24-spatial.md) | Spatial & Tectonic - the tectonic plate, the gimbal, the collet, the portal bezel |
| [25-arcane.md](25-arcane.md) | Arcane & Class Utility - the bulwark, the hare, the needle, the cross, the hourglass |
| [26-blood.md](26-blood.md) | Blood - one spear head, and six reasons not to build anything else |
| [27-dark.md](27-dark.md) | Dark - one effigy doll, and eight reasons not to build anything else |
| [28-eldritch.md](28-eldritch.md) | Eldritch - the six placeholders that need replacing, and the silhouettes kept beside them |
| [29-authority.md](29-authority.md) | Authorities, Dimensions & World Props - the Unwaking God, the stress grain, the Ledger, the shrine, the dummy |
| [99-checklist.md](99-checklist.md) | Every asset in one flat table, and every SHADER_IS_RIGHT verdict in another |

## How to add a skill without creating new debt

Ask one question at design time, before any code is written and before `profile()` is filled in:

> **Is this light, or is this matter?**

If it is light - a beam, a field, a flash, a burst of force, a rift, a mark on the ground, a wave of
heat - then the existing vocabulary in `magic/visual/` is the whole answer. Pick a `Silhouette` family
and form, pick an `FxKind`, pick a palette variant off `SchoolMaterial`, and write no new art. That is
the cheap path and it is the correct path for a clear majority of skills.

If it is matter - if the name is a noun you could pick up, or a creature - then the skill is not done
until it has a `.geo.json`. Say so in the skill's javadoc in the same sentence that states the design
intent, add a row to [99-checklist.md](99-checklist.md) with a priority and a target path, and either
build it or ship the skill knowing the debt is written down. Do not reach for `Silhouette.custom(...)`
and a hand-written painter to fake a solid; that is exactly how `ClassPainters.arcanumHare`,
`tectonic_verdict` and the spirit wolf each ended up as 140 quads pretending to be an object.

If it is a hybrid - light with one solid part - keep the shader and spec only the solid part. The
Crimson Spear is the model case: the shaft stays as voxels because the payoff is that it shatters
per-cube into a blood pool, which no rigid mesh can do, and only the last half-block of head is
authored.

The answer goes in three places: the skill's javadoc, this backlog, and the group sheet for its
school. If a future survey has to re-derive the verdict from the rendering code, the note was not
written.
