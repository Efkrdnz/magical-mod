# Flat checklist

Every asset in the backlog in one table, and every skill that was examined and deliberately left as a
shader in a second. Group sheets carry the descriptions, sizes, bone names, palettes and wiring; this
file is the index you work down. See [README.md](README.md) for the triage rule.

## Assets

57 rows, 54 distinct `.geo.json` files plus one texture-only row - the light-school lantern, the thrown
flask and the spatial gimbal each serve more than one skill. P0 first, then by group.

| Priority | Group | Skill | Asset | Kind | Target path |
|---|---|---|---|---|---|
| P0 | Light & Holy | Lantern Brand (`lantern_brand`) | Light-school lantern (one model, hung and planted variants) | prop | `src/main/resources/assets/magical/models/entity/light/lantern.geo.json` |
| P0 | Light & Holy | Heaven's Gaze (`heavens_gaze`) | Sky eye (colossal slit eye with lids) | creature | `src/main/resources/assets/magical/models/entity/light/sky_eye.geo.json` |
| P0 | Light & Holy | Dawnhammer (`dawnhammer`) | Dawnhammer (forge-light warhammer) | weapon | `src/main/resources/assets/magical/models/entity/light/dawnhammer.geo.json` |
| P0 | Light & Holy | Gilded Chain (`gilded_chain`) | Chain link (instanced along the leash, reused by the lantern hanger) | prop | `src/main/resources/assets/magical/models/entity/light/gilded_chain_link.geo.json` |
| P0 | Fire & Forge | Ash Effigy (`ash_effigy`) | Ash effigy (wicker-and-ash double of the caster) | creature | `src/main/resources/assets/magical/models/entity/fire/ash_effigy.geo.json` |
| P0 | Fire & Forge | Anvil Fall (`anvil_fall`) | Forge anvil (cart-sized, hung and dropped) | weapon | `src/main/resources/assets/magical/models/entity/fire/forge_anvil.geo.json` |
| P0 | Fire & Forge | Cinder Chariot (`cinder_chariot`) | Cinder wheel (ridden molten cartwheel) | construct | `src/main/resources/assets/magical/models/entity/fire/cinder_wheel.geo.json` |
| P0 | Water, Ice & Beasts | Ice Rampart (`ice_rampart`) | Ice rampart segment (one of five) | architecture | `src/main/resources/assets/magical/models/entity/water/ice_rampart_segment.geo.json` |
| P0 | Water, Ice & Beasts | Spirit Wolf (`spirit_wolf`) | Spirit wolf (rigged quadruped companion) | creature | `src/main/resources/assets/magical/models/entity/beast/spirit_wolf.geo.json` |
| P0 | Void & Decay | Hollow Maw (`hollow_maw`) | Iris bezel (the ring the fangs hinge on) | construct | `src/main/resources/assets/magical/models/entity/void/hollow_maw_bezel.geo.json` |
| P0 | Void & Decay | Gravemoons (`gravemoons`) | Void shard (obsidian splinter, shared with Black Orrery) | prop | `src/main/resources/assets/magical/models/entity/void/void_shard.geo.json` |
| P0 | Void & Decay | Gullet of the Deep (`gullet_of_the_deep`) | Void fang (one tusk, shared by Gullet and Hollow Maw) | creature | `src/main/resources/assets/magical/models/entity/void/void_fang.geo.json` |
| P0 | Void & Decay | Black Orrery (`black_orrery`) | Orrery armature (hub, gimbal rings and arm) | construct | `src/main/resources/assets/magical/models/entity/fusion/black_orrery_armature.geo.json` |
| P0 | Spatial & Tectonic | Tectonic Verdict (`tectonic_verdict`) | Tectonic plate (hinging rock slab, one side of the jaw) | terrain | `src/main/resources/assets/magical/models/entity/fusion/tectonic_plate.geo.json` |
| P0 | Arcane & Class Utility | Living Bulwark (`living_bulwark`) | Living Bulwark (masonry over-suit with crenellated collar) | construct | `src/main/resources/assets/magical/models/entity/arcane/living_bulwark.geo.json` |
| P0 | Arcane & Class Utility | Arcanum Hare (`arcanum_hare`) | Arcanum Hare (glazed porcelain figurine, six crack shards) - collides with Polymorph Shell below | creature | `src/main/resources/assets/magical/models/entity/arcane/arcanum_hare.geo.json` |
| P0 | Dark | Effigy (`effigy`) | Effigy doll (bound straw figure on a stake) | prop | `src/main/resources/assets/magical/models/entity/dark/effigy_doll.geo.json` |
| P0 | Eldritch | Grasp of the Deep (`grasp_of_the_deep`) | Tentacle (six-link grasping limb) - replaces a script placeholder | creature | `src/main/resources/assets/magical/models/entity/eldritch/tentacle.geo.json` |
| P0 | Eldritch | Unblinking Eye (`unblinking_eye`) | Lidless eye (hanging watcher) - replaces a script placeholder | creature | `src/main/resources/assets/magical/models/entity/eldritch/eye.geo.json` |
| P0 | Eldritch | Hungering Maw (`hungering_maw`) | Hungering maw (ground jaws) - replaces a script placeholder | creature | `src/main/resources/assets/magical/models/entity/eldritch/maw.geo.json` |
| P0 | Authorities, Dimensions & World Props | Burden (`burden`) | Stress grain (the countable unit of the Pile, one model, three textures) | prop | `src/main/resources/assets/magical/models/entity/chaos/stress_grain.geo.json` |
| P0 | Authorities, Dimensions & World Props | The Unwaking God (`prop:unwaking_god`) | The Unwaking God (hero creature, arena scale and 210x) | creature | `src/main/resources/assets/magical/models/entity/unwaking/unwaking_god.geo.json` |
| P0 | Authorities, Dimensions & World Props | Polymorph Shell (`prop:polymorph_shell`) | Porcelain hare (glazed shell, six crack states) - collides with Arcanum Hare above | creature | `src/main/resources/assets/magical/models/entity/arcane/porcelain_hare.geo.json` |
| P1 | Light & Holy | Alabaster Revelation (`revelation`) | Light-school lantern, planted variant - same file as Lantern Brand | prop | `src/main/resources/assets/magical/models/entity/light/lantern.geo.json` |
| P1 | Light & Holy | Gilded Chain (`gilded_chain`) | Chain cuff (the shackle that closes on a body) | prop | `src/main/resources/assets/magical/models/entity/light/gilded_chain_cuff.geo.json` |
| P1 | Fire & Forge | Slag Roller (`slag_roller`) | Slag boulder (crusted rolling rock) | prop | `src/main/resources/assets/magical/models/entity/fire/slag_boulder.geo.json` |
| P1 | Fire & Forge | Magma Vent (`magma_vent`) | Magma column (erupted basalt pillar) | terrain | `src/main/resources/assets/magical/models/entity/fire/magma_column.geo.json` |
| P1 | Water, Ice & Beasts | Leviathan Coil (`leviathan_coil`) | Leviathan back (breaching coil arc, instanced x3) | creature | `src/main/resources/assets/magical/models/entity/water/leviathan_back.geo.json` |
| P1 | Water, Ice & Beasts | Vial Break (`vial_break`) | Thrown flask (one bottle, two skills) - merged, replaces `draught_flask` and `venom_vial` | prop | `src/main/resources/assets/magical/models/entity/prop/thrown_flask.geo.json` |
| P1 | Water, Ice & Beasts | Scalding Geyser (`scalding_geyser`) | Geyser bore (cracked vent mouth, rigid) | terrain | `src/main/resources/assets/magical/models/entity/water/geyser_bore.geo.json` |
| P1 | Void & Decay | Hushwing (`hushwing`) | Ink moth (one of the flock) | creature | `src/main/resources/assets/magical/models/entity/void/hushwing_moth.geo.json` |
| P1 | Void & Decay | Antithesis (`antithesis`) | Mirror stile (the pane's frame) | construct | `src/main/resources/assets/magical/models/entity/void/antithesis_frame.geo.json` |
| P1 | Spatial & Tectonic | Rigid Frame (`rigid_frame`) | Spatial gimbal (three-ring armature with ratchet head) - shared with Compression | construct | `src/main/resources/assets/magical/models/entity/spatial/spatial_gimbal.geo.json` |
| P1 | Spatial & Tectonic | Lead Shot (`lead_shot`) | Lead shot collet (four-jaw glass chuck holding a slug) | weapon | `src/main/resources/assets/magical/models/entity/spatial/lead_shot_collet.geo.json` |
| P1 | Arcane & Class Utility | Lodestone (`lodestone`) | Lodestone needle (double-terminated magnetite spindle) | prop | `src/main/resources/assets/magical/models/entity/arcane/lodestone_needle.geo.json` |
| P1 | Arcane & Class Utility | Puppet Sigil (`puppet_sigil`) | Puppet control cross (five-peg bone yoke) | prop | `src/main/resources/assets/magical/models/entity/arcane/puppet_cross.geo.json` |
| P1 | Arcane & Class Utility | Echoes of Passage (`echoes_of_passage`) | Glass hourglass echo (framed, two-bulb sand readout) | prop | `src/main/resources/assets/magical/models/entity/arcane/glass_hourglass.geo.json` |
| P1 | Eldritch | Skin of the Deep (`skin_of_the_deep`) | Back ward (lamprey stub) | creature | `src/main/resources/assets/magical/models/entity/eldritch/ward.geo.json` |
| P1 | Authorities, Dimensions & World Props | Pocket Dimension (`pocket_dimension`) | Pocket exit door (freestanding lost-space doorway) | architecture | `src/main/resources/assets/magical/models/entity/space/pocket_exit_door.geo.json` |
| P1 | Authorities, Dimensions & World Props | Open the Ledger (`open_ledger`) | The Ledger (open book, shoulder-borne) | prop | `src/main/resources/assets/magical/models/entity/mana/mana_ledger.geo.json` |
| P1 | Authorities, Dimensions & World Props | Training Dummy (`prop:training_dummy`) | Training dummy (canvas-and-straw pell) | prop | `src/main/resources/assets/magical/models/entity/prop/training_dummy.geo.json` |
| P2 | Light & Holy | Gilded Chain (`gilded_chain`) | Chain stake (the ground anchor for a missing end) | prop | `src/main/resources/assets/magical/models/entity/light/gilded_chain_stake.geo.json` |
| P2 | Light & Holy | Unstable Compound (`unstable_compound`) | Reagent vial (clinging, with a visible fuse level) | prop | `src/main/resources/assets/magical/models/entity/light/reagent_vial.geo.json` |
| P2 | Fire & Forge | Crucible (`crucible`) | Crucible rib panel (slag upright with glass pane) | architecture | `src/main/resources/assets/magical/models/entity/fire/crucible_rib.geo.json` |
| P2 | Fire & Forge | Fallen Sun (`fallen_sun`) | Sun shell (broken crust of molten glass over the plasma core) | construct | `src/main/resources/assets/magical/models/entity/fire/sun_shell.geo.json` |
| P2 | Water, Ice & Beasts | Hail Volley (`hail_volley`) | Hail bolt (falling ice dart, rigid) | prop | `src/main/resources/assets/magical/models/entity/water/hail_bolt.geo.json` |
| P2 | Water, Ice & Beasts | Somnolent Draught (`somnolent_draught`) | Thrown flask, tinted per skill - same file as Vial Break | prop | `src/main/resources/assets/magical/models/entity/prop/thrown_flask.geo.json` |
| P2 | Void & Decay | Fallen Firmament (`fallen_firmament`) | Firmament rim (one arc of the lid's edge) | architecture | `src/main/resources/assets/magical/models/entity/void/firmament_rim.geo.json` |
| P2 | Spatial & Tectonic | Rigid Frame (`rigid_frame`) | Rigid frame clamp (split ring with turnbuckle) | construct | `src/main/resources/assets/magical/models/entity/spatial/rigid_frame_clamp.geo.json` |
| P2 | Spatial & Tectonic | Compression (`compression`) | Spatial gimbal, blue-steel skin (Compression's ratchet head) - texture only | construct | `src/main/resources/assets/magical/textures/entity/spatial/spatial_gimbal_steel.png` |
| P2 | Spatial & Tectonic | Space Walker (`space_walker`) | Space portal bezel (standing surveyed aperture) | architecture | `src/main/resources/assets/magical/models/entity/spatial/space_portal_frame.geo.json` |
| P2 | Blood | Crimson Spear (`crimson_spear`) | Crimson spear head (clotted leaf point) | weapon | `src/main/resources/assets/magical/models/entity/blood/crimson_spear_head.geo.json` |
| P2 | Eldritch | Tendril Lash (`tendril_lash`) | Tendril lash (barbed shoulder whip) | creature | `src/main/resources/assets/magical/models/entity/eldritch/lash.geo.json` |
| P2 | Eldritch | Call of the Deep (`call_of_the_deep`) | Great eye (the caller) - a variant of `eye.geo.json`, not a new creature | creature | `src/main/resources/assets/magical/models/entity/eldritch/great_eye.geo.json` |
| P2 | Authorities, Dimensions & World Props | Unwaking Shrine (`prop:unwaking_shrine`) | Unwaking shrine (altar block, non-cube, three states) | architecture | `src/main/resources/assets/magical/models/block/unwaking_shrine.json` |
| P2 | Authorities, Dimensions & World Props | Sacrificial Core (`prop:sacrificial_core`) | Sacrificial core (housing, spike crown and dense heart) | prop | `src/main/resources/assets/magical/models/entity/prop/sacrificial_core.geo.json` |
| P2 | Authorities, Dimensions & World Props | Astral Gate (`prop:astral_gate`) | Astral gate mouth (the ring the vortex is a hole in) | architecture | `src/main/resources/assets/magical/models/entity/space/astral_gate_frame.geo.json` |

Every `.geo.json` above also owes `textures/entity/<same path>/<name>.png`, and a `<name>_glow.png`
wherever the sheet asks for one. The glow layer draws on `RenderType.eyes()`, which blends rather than
adds, so it must be fully transparent everywhere the object does not glow - opaque black there is a
black stain, not a neutral. See [00-pipeline.md](00-pipeline.md).

## Left as shader, deliberately

72 skills examined and given no asset. This is the record of the decision, not an omission. The full
reasoning for each is in its group sheet.

| Skill | Group | Why no asset |
|---|---|---|
| Glint (`glint`) | Light & Holy | Under eight screen pixels for 0.7s on a throw arc; a modelled bead resolves to a dull dot, the lens streak does not |
| Cleansing Ray (`cleansing_ray`) | Light & Holy | Three hitscan rays; a ray has no matter in it, and modelling a beam produces a plastic rod with a silhouette it should not have |
| Prism Cascade (`prism_cascade`) | Light & Holy | The mechanic is a path through space; the "prism" is the wall, and Minecraft already models the wall |
| Purification (`purification`) | Light & Holy | A rite is a drawing, and a drawing on the ground is what a painted disc is for; the CHALICE is on the cast circle only |
| Divine Divider (`divine_divider`) | Light & Holy | A shockwave is force made visible - air, not steel - and the sword is the player's held item, already a model |
| Sovereign Aegis (`sovereign_aegis`) | Light & Holy | A mode selector whose entire visual budget is the hold overlay and the cast circle; a parent that draws nothing cannot draw it badly |
| Ultimate Protection (`aegis_ultimate_protection`) | Light & Holy | A reaction, not an object: it exists only in the frames where something hit it |
| Sanctuary (`aegis_sanctuary`) | Light & Holy | A dome is a shader problem and this repo proved it in writing in `SubspaceOptics` |
| Perfect Seal (`aegis_perfect_seal`) | Light & Holy | Same argument as Sanctuary; a lattice of hairlines is legible at exactly the distance a spectator watches from |
| Judgement (`judgement`) | Light & Holy | Seven stacked sigils and a column of sky light; the circles are drawings, not objects |
| Gabriel (`gabriel`) | Light & Holy | A selector with no geometry of its own; nothing in the code or the design document ever depicts an angel |
| Gabriel: Ultimate Protection (`gabriel_ultimate_protection`) | Light & Holy | Shares its entity and renderer with `aegis_ultimate_protection` and inherits that verdict |
| Gabriel: Judgement (`gabriel_judgement`) | Light & Holy | Same entity and renderer as `judgement`; modelling it would fork art between two skills that deliberately share one |
| Gabriel: Perfect Seal (`gabriel_perfect_seal`) | Light & Holy | Shares its entity and renderer with `aegis_perfect_seal` |
| Gabriel: Holy Field (`gabriel_holy_field`) | Light & Holy | A four-act inscription that draws itself on the ground over time, which a mesh cannot do |
| War Horn (`war_horn`) | Light & Holy | Downgraded from WANTS_MODEL: a shout is sound and the blast is force, and the deliverable is the `CONE_SPOT` cone |
| Dawnwell (`dawnwell`) | Light & Holy | Sixty hanging droplets is a particle problem; sixty static meshes could not merge, split or catch light |
| Smokestack (`smokestack`) | Fire & Forge | Smoke is a particulate volume whose required property is "I cannot see through this", which the darkening veil already delivers |
| Wildfire (`wildfire`) | Fire & Forge | Fire is light, and the read is a front propagating cell by cell across geometry |
| Flare Ring (`flare_ring`) | Fire & Forge | Eruptions, flame walls and glowing ground marks; a modelled wall of flame is the single most dated-looking asset there is |
| Heated Iron (`heated_iron`) | Fire & Forge | Heat living on someone else's armour, which may be a zombie, a golem, a spider or full netherite; a static mesh has one shape and would clip |
| Bloodshout (`bloodshout`) | Fire & Forge | Downgraded from WANTS_MODEL: a roar is sound, force and aggro, and the javadoc names no horn or standard |
| Rip Current (`rip_current`) | Water, Ice & Beasts | Moving water on a flat surface is a flow field with no fixed silhouette; the scroll direction is the whole message |
| Rime Snap (`rime_snap`) | Water, Ice & Beasts | Hoarfrost is matter, but the surface normal is only known at cast time, so the shape cannot be authored ahead of it |
| Drowning Bell (`drowning_bell`) | Water, Ice & Beasts | `EmblemId.BELL` is on the cast circle only; the javadoc says a globe of still water and there is no metal object in the skill |
| Deluge Jet (`deluge_jet`) | Water, Ice & Beasts | Water at velocity, bending continuously as the player steers; its identity is the axial scroll rate, not a shape |
| Leech Cut (`leech_cut`) | Void & Decay | A cut is the absence of tissue along a line for eight ticks, not an object |
| Contagion (`contagion`) | Void & Decay | It owns no matter: a marking laid onto other people's bodies, and every one of those bodies is already a model |
| Total Eclipse (`total_eclipse`) | Void & Decay | An occultation is the absence of light inside a ring of light - the one thing in this survey genuinely made of nothing |
| Vault of Avarice (`vault_of_avarice`) | Void & Decay | There is no shader here to be wrong: no `SkillModule`, no `profile()`, no entity and no painter |
| Transposition (`transposition`) | Spatial & Tectonic | What is depicted is a relation - two addresses trading contents - not an object |
| Shortreach (`shortreach`) | Spatial & Tectonic | "Tape" is a metaphor; what persists is a stat on the victim, and what is drawn is the moment of touch |
| Crease (`crease_fold`) | Spatial & Tectonic | The subject is space folding, and a modelled fold is a literal sheet of cardboard hinging over the ground |
| Diaspora (`diaspora`) | Spatial & Tectonic | The arm count is decided at cast time and synced as an int; a mesh has a fixed arm count by construction |
| Sigil Forge (`sigil_forge`) | Spatial & Tectonic | The verb is INSCRIBE; a rune is cut into a surface, so it is two-dimensional and must lie perfectly on it |
| Sight Line (`sight_line`) | Spatial & Tectonic | A hitscan lane 0.06 blocks wide and up to 40 long, its length decided at cast time - the archetypal shader case |
| Arcane Snap (`arcane_snap`) | Arcane & Class Utility | A hitscan compulsion - a bearing frozen on someone else's head. Nothing in it is matter |
| Retrograde (`retrograde`) | Arcane & Class Utility | A rewind is time, and time has no surface; the skill is an inscription and a promise that pays out 60 ticks later |
| Arcane Exile (`arcane_exile`) | Arcane & Class Utility | The textbook wound in the air: a rift is defined by what is missing, and polygons cannot be absent |
| Circle Arsenal (`circle_arsenal`) | Arcane & Class Utility | A magic circle is light on a plane by definition, and a hundred of them are a hundred lights |
| Iron Charge (`iron_charge`) | Arcane & Class Utility | Downgraded from WANTS_MODEL and the clearest false positive in the group: a ram-wedge is conjured force at the chest |
| Sunder Grip (`sunder_grip`) | Arcane & Class Utility | The only matter is the victim's own weapon, already drawn as real geometry through `renderStatic` |
| Arcane Grasp (`arcane_grasp`) | Arcane & Class Utility | The grip is force bending light; it looks bad for reasons geometry would not fix |
| Mana Bloom (`mana_bloom`) | Arcane & Class Utility | The name says flower and the javadoc says a bud of raw mana; what is depicted is gathering pressure that pays out |
| Blood Manipulation (`blood_manipulation`) | Blood | The silhouette is authored by the player at cast time in the stroke editor, so there is no fixed shape to export |
| Vein Walk (`vein_walk`) | Blood | A body coming apart into blood and running somewhere is a transition; there is no moment at which a modelled thing exists |
| Open Vein (`open_vein`) | Blood | A wound is a hole, and a hole has no geometry; the drops and the pool are already occluding voxels |
| Coagulate (`coagulate`) | Blood | A model would destroy the mechanic - `BloodVoxels` erodes the ring cube by cube above the integrity line |
| Blood Rite (`blood_rite`) | Blood | There is no noun in it: a held action, already split correctly between additive drops in flight and voxels once landed |
| Blood Sacrifice (`blood_sacrifice`) | Blood | A pact is an agreement and an agreement has no body; the skill is a screen |
| Black Flames (`black_flames`) | Dark | Combustion is the canonical additive case: no fixed silhouette, self-luminous, defined by motion rather than form |
| Black Flame: Cast (`black_flames_cast`) | Dark | An ember in flight is light, and the 13-copy trailing stack reads as motion blur, which no mesh reproduces |
| Black Flame: Imbue (`black_flames_imbue`) | Dark | The steel is the player's existing vanilla weapon; the skill contributes only fire clinging to it |
| Black Flame: Brand (`black_flames_brand`) | Dark | The empty renderer is deliberate - the flame is hidden, and a brand that announced itself would destroy the trap |
| Abyssal Discharge (`abyssal_discharge`) | Dark | Force leaving a point: a radius and a direction and no body |
| Umbral Tenancy (`umbral_tenancy`) | Dark | A shadow is an absence; a mesh would be a puddle that has to follow arbitrary ground, stairs and water |
| The Long Debt (`long_debt`) | Dark | "Chain" is the only physical word in it; the emblem, bands, stamps and filaments all say written debt |
| Sever the Thread (`sever_the_thread`) | Dark | The textbook wound in the air: what flies is an opening, not an object |
| Create Subspace (`create_subspace`) | Authorities, Dimensions & World Props | A boundary is a surface you see the world through from both sides, at radius 4 and at radius 32; a mesh has a fixed tessellation |
| Manipulate Space (`manipulate_space`) | Authorities, Dimensions & World Props | A selector, a notation and a mark on a wall; all three outputs are text or a coloured slot |
| Spatial Arsenal (`spatial_arsenal`) | Authorities, Dimensions & World Props | It is a menu: it emits no world geometry, and modelling the wheel would be modelling a HUD |
| Singularity (`singularity`) | Authorities, Dimensions & World Props | A black hole is what it does to light passing it - a screen-space operation with no surface |
| Dimensional Guillotine (`dimensional_guillotine`) | Authorities, Dimensions & World Props | Nothing swings; the name is a metaphor for what the rift does to coordinates |
| Writ (`writ`) | Authorities, Dimensions & World Props | A declaration with worldwide extent and nowhere to stand; the paper it is torn from is the Ledger, already specced |
| Mana Form (`mana_form`) | Authorities, Dimensions & World Props | The implementation is literally `MobEffects.INVISIBILITY`; the premise is the deletion of the body |
| The Fracture (`fracture`) | Authorities, Dimensions & World Props | It authors a data structure and nothing else; the five-gate overlay is deliberately not a third ring of dials |
| The Last Grain (`last_grain`) | Authorities, Dimensions & World Props | The grain it delivers is Burden's grain, already specced; a distinct "last" grain would lie about the mechanic |
| Criticality (`criticality`) | Authorities, Dimensions & World Props | It changes a threshold: no object, no projectile, no region, and its magnitude is borrowed from work the player already did |
| Soul Vow (`soul_vow`) | Authorities, Dimensions & World Props | Another selector: it draws a wheel and dispatches to a sub-vow, which owns whatever appears in the world |
| Soul Valley (`soul_valley`) | Authorities, Dimensions & World Props | A vow between two souls is a relation, and the mod's vocabulary for a relation is a drawn circle |
| Magic Opponent (`prop:magic_opponent`) | Authorities, Dimensions & World Props | It is drawn as a player because it IS one - the exact opposite of the Unwaking God's case, and not to be batched with it |
| Wrenched Item (`prop:wrenched_item`) | Authorities, Dimensions & World Props | The object drawn is whatever item was actually wrenched, already rendered through `ItemRenderer.renderStatic` |

The Eldritch school contributes no rows to this table: all six of its skills are NEEDS_MODEL and all
six already load real geometry. What its sheet records instead is which shader silhouettes stay
alongside the models - the ground stain, the shed halo, the ward shimmer, the ink wake, the ink cloud -
and the one that was deleted outright: Hungering Maw's `Silhouette.rift(DISC, IRIS_MOUTH, VOID_BLACK)`,
a fake shader mouth painted on the same spot as the real jaws.
