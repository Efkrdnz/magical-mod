# Belief Paths — Authorities earned through the class tree

**Status:** design, not built.
**Date:** 2026-09-30
**Amends:** `2026-09-15-nine-authorities-design.md` §1 ("the whole kit arrives at once"), §5.1
(exclusivity) and §5.2 (acquisition).

---

## 1. The idea in one paragraph

A player chooses a **belief** near the start of a run, the way a Civilization player chooses a
pantheon: a small early leaning, not yet a god. The belief is the root of a hidden class tree. Each
rung above it widens what the belief can do, and at every rung the player **chooses** some of what
opens, so two believers of the same concept grow apart. The last rung is the **Awakening**: the
belief is revealed to have been an Authority all along, the Authority *chooses its wielder*, and the
kit reaches the tier 4–5 power the Authorities are written at today. After the Awakening the
Authority keeps growing by use and never simply stops at a cap.

It exists because players asked for the Authority of Mana's incantations as a base system. Letting
a player *believe* in Mana from the start gives them that on day one, while keeping the thing the
design doc protects: the Authority itself stays the bottom of the iceberg.

---

## 2. Rules

1. **One belief per player, for good.** Taken once, at onboarding or later from the codex, and never
   changed except by an admin command. A belief is a choice with weight, like a pantheon.
2. **A belief is a secret root in the class tree.** Seven new trees of four nodes: tier 0 Belief,
   tier 1 and 2 rungs, tier 3 Awakening. Rungs are bought with class XP from the belief's own pool,
   exactly as `PlayerMagicState.evolveClass` spends it today. The tree stays four rings deep, so
   `ClassTreeLayout` and the class tree screen need no new ring.
3. **The anchor and the grammar arrive at the Belief. Progress widens them and never withholds
   them.** This is how §1 of the nine-Authorities spec survives: a Space believer can raise a domain
   and write a law on day one, but only two laws exist for them. A stage is a **wider vocabulary or
   a higher cap**. It is never a flat multiplier on damage, because the nine-Authorities spec
   already bans flat percentage buffs.
4. **Each tree grows by using its own mechanic.** The belief's XP pool is fed only by that
   Authority's own verbs (§6), never by generic XP. Seven Authorities fed by one XP bar would be one
   system in seven skins (the "Authorities need different shapes" rule).
5. **Choices are made at evolution and are permanent.** A rung may offer one or more "choose *k* of
   these" groups. What a player did not pick is not lost for good: after the Awakening it can still
   be earned, slowly, by deeds (§5).
6. **Only the Awakening is exclusive.** Any number of players may hold the same belief. Only one may
   awaken each Authority (nine-Authorities rule 2), and a server can turn that off (§7.4).
7. **The power curve follows the skill tiers.** Belief plays like tier 1–2 skills, rung 1 like tier
   3, rung 2 like tier 3–4, the Awakening like tier 4–5. Until rung 2 the belief must be weaker than
   a good Tier 2 elemental kit, or Tiers 1–2 become side content.

---

## 3. The player's path

1. **Onboarding.** After race and starting class, a third screen offers the seven beliefs under
   their mortal names (§8), with **Undecided** as a real option. It must be skippable: the class
   chooser already reopens every 20 ticks until it is satisfied, and a belief step that did the same
   would trap every player who wants to wait.
2. **Later.** An undecided player can take a belief once from the codex Classes tab.
3. **Rungs 1–2.** Evolved from the class tree like any node. An Authority rung opens a frameless
   pick overlay listing the choice groups; confirming sends the picks with the evolve request.
4. **Awakening.** Needs the XP **and** the Authority's trial (§4), which is each concept's own test,
   as nine-Authorities §5.2 asked for. On success the belief's Authority name is revealed and the
   exclusivity ledger records the holder.
5. **After.** Deeds keep unlocking what was not picked, one at a time (§5).

---

## 4. The seven ladders

Each table lists what every rung grants, what the player picks, and the trial that opens the
Awakening. The numbers are first guesses and are pinned by one pure table (`AuthorityCaps`, §7.3),
so tuning them is a one-line change with a test.

### 4.1 Space — belief: *the Measure*

Kit today: `create_subspace`, `manipulate_space` (twelve law categories × operations × five target
groups), `pocket_dimension`, `spatial_arsenal`.

| Stage | Grants | Picks |
|---|---|---|
| Belief | Create Subspace, radius 6. Manipulate Space with **GRAVITY, VELOCITY**. Targets `everything_except_user`, `living_entities`. 2 laws in force at once. | — |
| Rung 1 | Radius 10, 4 laws at once, target `projectiles` | 2 of ACCELERATION, FRICTION, MASS, AIR_RESISTANCE |
| Rung 2 | Radius 14, 6 laws at once | 2 of {the two left over from rung 1, PRESSURE, COLLISION, VECTOR_FIELD}; 1 of Pocket Dimension, Spatial Arsenal |
| Awakening | Full radius, 12 laws at once, targets `players` and `everything`, **BOUNDARY, ENTROPY, TIME_FLOW**, the other of Pocket/Arsenal | — |

**Trial:** fall from build height and land unhurt inside your own domain.
**After:** a law is learned by *living it*: air resistance by distance glided on elytra, pressure
by time spent deep underwater, friction by distance travelled on ice, and so on for each category.

The Manipulate Space selector already handles lists of different lengths (`SpaceManipulationLayout`:
a list gets as many rows as it has). A category column only two entries long must be added to
`SpaceManipulationLayoutTest`.

### 4.2 Mana — belief: *the Well*

Kit today: Grimoire and Incantation I–IV. Twenty verse slots per incantation, breath 1–8, eight
`VerseType`s.

This is the one players asked for, and its whole point is Noita's: **you work with what you found.**
So verses are no longer learned by a command. They are found (§4.2.1).

| Stage | Grants | Picks |
|---|---|---|
| Belief | Grimoire, **Incantation I**, 6 slots, breath ≤ 2, types PROJECTILE and MODIFIER, a starter hand of five verses | — |
| Rung 1 | **Incantation II**, 10 slots, breath ≤ 4 | 1 of MULTICAST, STATIC |
| Rung 2 | **Incantation III**, 14 slots, breath ≤ 6 | 2 of {the other of MULTICAST/STATIC, MATERIAL, UTILITY, CONTROL} |
| Awakening | **Incantation IV**, 20 slots, breath 8, PASSIVE verses, and **payloads** (Latch, Fuse, Epitaph) | — |

Payloads come last on purpose. A spell that carries spells inside it is where Noita's power
explodes, so nesting is what makes the Awakening feel like an Authority rather than a bigger version
of the belief. Before the Awakening, verses with a `PayloadKind` can be found and kept but not
written.

**Trial:** find 40 verse pages.
**After:** types not picked open by deeds, one per 15 pages found.

#### 4.2.1 Finding verses

- A **verse page** item (a data component naming the verse) teaches its verse when used.
- Pages come from structure chests through a global loot modifier, and rarely from hostiles killed
  by an incantation.
- **Copies count.** Knowing a verse ×3 lets you write it three times across all four slots. Today
  knowing a verse means infinite copies (`trident needle needle needle` needs one known needle),
  which removes the scarcity the whole belief is about. This turns the Grimoire's knowledge from a
  set into a count per verse, and `IncantationValidator` checks the counts.
- `/magical incantation know` stays as a debug command.

### 4.3 Mind — belief: *the Dreaming*

Kit today: Daydream, Unveil, Insist, Lull. Lexicon budget `16 + 2 × impressions`, capped at 128.
Three reverie slots, two live scenes, three senses.

The Mind was built in three stages (illusion, manifestation, dream), and the ladder follows them.
Per the design discussion, its main growth is **how much it can learn**.

| Stage | Grants | Picks |
|---|---|---|
| Belief | Daydream, Unveil. Up to 8 impressions, budget ≤ 32. 1 reverie slot, 1 live scene. Sense: Sound. Block impressions only. | — |
| Rung 1 | Up to 20 impressions, budget ≤ 64, 2 reverie slots | 1 of creature impressions (figments), a second live scene; 1 of Shadow, Scent |
| Rung 2 | **Insist** (manifestation), up to 48 impressions, budget ≤ 96, 3 reverie slots | 1 of figment scripts (Guard, Chase, Follow), phantom harm |
| Awakening | **Lull** and the Dreamscape, unlimited impressions, budget 128, whatever of rungs 1–2 was not picked | — |

**Trial:** a lie made real by consensus (a manifestation that holds for a full minute).
**After:** nothing further to open. The Awakening already restores all of it, so the Mind keeps
growing only through its Lexicon.

### 4.4 Chaos — belief: *the Grain*

Kit today: Burden, The Fracture (five positions, seven faults), The Last Grain, Criticality.

| Stage | Grants | Picks |
|---|---|---|
| Belief | Burden, The Last Grain, The Fracture with **2** positions, faults SLUMP and BLOOM | — |
| Rung 1 | 3 positions | 2 of HEAP, HUNT, RECOIL |
| Rung 2 | 4 positions | 1 of SHED, ROOT; the rung-1 fault not picked |
| Awakening | 5 positions, the other of SHED/ROOT, **Criticality** | — |

A shorter Fracture needs no new rule: generations past its end already keep the last fault.

**Trial:** one cascade that gives way at 64 sites.

### 4.5 Causality — belief: *the Ledger*

Kit today: Causal Board, Causal Anchor, Decree, Recompense, Suspend. A board holds 24 pins and 32
wires, over 13 causes, 15 conditions, 15 effects and 5 scopes.

The belief can **only move numbers, never break conservation**. Its effects are exactly the ones
Paradox charges nothing for, which makes the Authority's own economy the ladder.

| Stage | Grants | Picks |
|---|---|---|
| Belief | Board + Decree. 6 pins, 8 wires. Causes HURT, STRIKE, INVOKE, DECREE, BRIM. Conditions IS_MELEE, IS_PROJECTILE, IS_MAGIC, IS_FIRE, CROUCHED, ONCE_PER, LEDGER_OVER. Effects STORE, SPEND, MEND, WARD, KINDLE, SIGH. Scopes SELF, OTHER, NEAREST. | — |
| Rung 1 | **Recompense**, 12 pins, 16 wires, causes SLAY, MENDED, BREAK, TOLL, NEAR, conditions ABOVE, BELOW, HURT_UNDER, HALE_OVER, WITHIN, SETTLED | 1 family: redirect (RETURN, PASS) **or** motion (STEP, HAUL, BIND) |
| Rung 2 | **Causal Anchor**, 18 pins, 24 wires, the three MARKED causes, FROM_MARKED, MARKED_LIVES, scope MARKED, effect BRAND | 1 of ECHO, the family not taken at rung 1 |
| Awakening | **Suspend**, 24 pins, 32 wires, **ERASE, SEVER**, scope **FIELD** | — |

The belief's vocabulary must hold everything `WeavePresets` uses for the `counter` preset (bank a
hit, spend it at 20), so the worked example works on day one; pin that in a test. `WeaveReview`
gains a kind for a pin that uses a word the wielder does not have yet (a preset or an old save), so
the board says why the pin is asleep instead of failing silently.

**Trial:** a chain fires that was written at least one in-game day earlier and not edited since.
Being right in advance is what this Authority is about.

### 4.6 Soul — belief: *the Vow*

Kit today: Soul Vow only (bind, swap, call, sever, step; eight bonds). The Lattice grammar is
designed in nine-Authorities §4.2 but not built, and rule 3 says the grammar must arrive at the
Belief. So the ladder is written against the Lattice, and until it ships only the bond half applies.

| Stage | Grants | Picks |
|---|---|---|
| Belief | Soul Vow: bind, call. 2 bonds. *(Lattice: flows LIFE, HARM; directions OUT, IN.)* | — |
| Rung 1 | 4 bonds | 1 of swap, step. *(Lattice: 2 of MANA, SENSE, PLACE, WILL.)* |
| Rung 2 | 6 bonds, sever, the other of swap/step | *(Lattice: direction BOTH or CHAIN; 1 more flow.)* |
| Awakening | 8 bonds. *(Lattice: **DEATH**, SKILL, share SEALED.)* | — |

**Trial:** carry four bonds through your own death.

### 4.7 Sound — belief: *the Chord*

Kit today, **uncommitted and still being written in the working tree**: Score (a 64-step loop over
three tracks), Song (a performance judged on the beat), Riff (up to 8 notes, 16 instruments in five
families, amplitude 1–5). Check this ladder against the code once it lands.

| Stage | Grants | Picks |
|---|---|---|
| Belief | Riff with 4 notes, amplitude ≤ 2, family DRUMS. Song with the kit track only. | — |
| Rung 1 | 6 notes, amplitude ≤ 3, bass track | 2 of LOW, KEYS, BELLS, STRINGS |
| Rung 2 | 8 notes, amplitude ≤ 4, melody track | 1 of the two families left |
| Awakening | Amplitude 5, the last family, and **the dance** (a run of eight makes everything in earshot dance) | — |

**Trial:** a streak of 32 on-beat actions in one performance.

---

## 5. After the Awakening: deeds

Every choice a player passed over becomes a **deed-locked unlock**: it opens when that Authority's
own milestone is reached (Space by living a law, Mana by pages found, Chaos by cascade size,
Causality by chains fired, Sound by streaks, Soul by bond-time). Deeds come one at a time and
spaced out, so build diversity lives in the order things come and in the early and mid game, while
a long-running Authority still ends up whole. The Mind needs none (§4.3).

---

## 6. What feeds each belief's XP pool

| Authority | XP comes from |
|---|---|
| Space | laws written; body-ticks spent under your laws |
| Mana | pages found; presses recited |
| Mind | gazes counted; viewers convinced |
| Chaos | sites that give way |
| Causality | chains fired, weighted by pin count; ledger moved |
| Soul | bond-time held; operations performed |
| Sound | on-beat actions |

Each service calls `addClassXp` on its belief root. Rung costs follow the Sword chain (0 / 40 / 110
/ 220) until something is playable. A per-day cap is likely needed and is a tuning question.

---

## 7. Implementation

### 7.1 Class tree

- **Seven belief roots with three rungs each, registered last**, after the Sword chain. A class
  button id is its registration index, so a class inserted anywhere else renumbers every button after
  it and nothing catches it (see the comment above `SWORD_SUMMONER` in `MagicalClasses`).
- Belief roots are `secret` roots that are not starting roots, the Sword Summoner's shape: absent
  from the starting-class chooser, no re-sectoring, drawn only once owned (`displayRoots`), and
  `evolveClass` refuses a base, so a forged packet cannot take one.
- **One belief:** `unlockClass` refuses a belief root when another is owned. The debug
  `class unlock` goes through the same check.
- `MagicalClassDefinition` gains `choices: List<ChoiceGroup>`, where
  `ChoiceGroup(int pick, List<ResourceLocation> options)`. It is empty for every existing class, so
  their evolve path is unchanged.

### 7.2 Unlocks

- `AuthorityUnlocks`: a registry of unlock ids (`magical:space/law/pressure`,
  `magical:chaos/fault/heap`, `magical:causality/effect/erase`, `magical:mana/type/material`,
  `magical:mana/payloads`, ...). Each names its Authority, its kind and its prerequisites.
- A rung's fixed grants are unlocks too, not only skills, so one path answers "may I?".
- `PlayerMagicState` saves a set of granted unlock ids. The **stage** is not stored: it is the
  highest tier owned in the belief tree.
- `AuthorityGate.allows(state, unlockId)` is the one question every service asks: the Space rule
  applier, `Fracture`/`ApplyFracturePayload`, `Weave.connect` and the board palette,
  `IncantationValidator`, the Lexicon, the Riff and Score editors.
- Each Authority's editor **leaves out** words the wielder does not have rather than dimming them,
  which keeps the later stages a secret.

### 7.3 Caps

`AuthorityCaps.of(authority, stage)` is a pure table holding every number in §4 (radius, laws at
once, slots, breath, incantation count, Fracture length, pins and wires, bonds, impressions and
budget, riff notes and amplitude). `AuthorityCapsTest` pins it and checks that caps never go down
from one stage to the next.

### 7.4 Awakening and exclusivity

- The `authorityId` is set at the **Belief**, so every existing `hasAuthority(...)` check (Soul Vow
  input, the Mind's services, ...) keeps working unchanged. The Awakening is simply owning tier 3.
- `AuthorityLedger extends SavedData` (the nine-Authorities §5.1 design) records **awakened**
  holders only. An evolve to tier 3 is refused while another player holds that Authority, and the
  refusal says so. An offline holder still holds. Config `exclusiveAwakening` defaults to true.
- The trial is checked on the server at evolve time. Each Authority owns a small `AwakeningTrial`
  that its service marks complete.
- `AuthorityContent` keeps listing each Authority's full kit. Granting moves from `setAuthority` to
  rung rewards. `/magical unlockall` still grants none of it.

### 7.5 Network and screens

- `EvolveClassPayload` gains the picked option ids. The server re-checks count, membership,
  prerequisites and duplicates.
- **Belief screen** (onboarding step and codex entry) and **pick overlay**: frameless in the house
  style (scrim, drop-shadowed text, no panels), each with its geometry in a `*Layout` class pinned by
  an overlap test.
- The codex Authority row (`AUTHORITY_TIER`, -6) shows only the skills granted so far.

### 7.6 Existing captures and commands

`/magical authority set <id>` becomes "own the whole tree with every unlock". Every capture command
in `CLAUDE.md` depends on the full kit, and this keeps them all valid. It gains an optional
`[stage]` argument for photographing an early stage. New debug commands: `magical belief choose
<id>`, `magical belief unlock <unlock>`, `magical belief trial <id>`.

### 7.7 Tests

- The one-belief rule, including through the command and a forged packet.
- A forged pick packet (too many picks, an option from another rung, an unmet prerequisite) is
  refused and nothing is granted.
- Every Belief stage holds its Authority's anchor and grammar (rule 3).
- Caps never go down (`AuthorityCapsTest`).
- The `counter` preset loads and fires at the Causality Belief.
- An awakening blocked by the ledger, then released.
- `authority set` still grants the full kit, so the existing gametests stay green.

---

## 8. Mortal names

The belief names are placeholders and the mod author's call: *the Measure* (Space), *the Well*
(Mana), *the Dreaming* (Mind), *the Grain* (Chaos), *the Ledger* (Causality), *the Vow* (Soul), *the
Chord* (Sound). The rule behind them: a belief is named for what a mortal sees, and the Authority's
name is revealed only at the Awakening.

In code, avoid a bare `AWAKENING` constant: the Unwaking boss already has a phase by that name.

---

## 9. Build order

1. **Framework:** belief roots, one-belief rule, choice groups, unlock registry, caps, gate, the
   ledger at the Awakening, the onboarding step, command compatibility. Ship it with Space alone.
2. **Space, Chaos, Causality:** their gates sit on enums that already exist (law categories, faults,
   the vocabularies), so they are cheap.
3. **Mind:** caps on the Lexicon, reverie slots and scenes.
4. **Mana:** pages, loot, verse copies. The largest single item, and the one players asked for.
5. **Sound:** once its kit is committed.
6. **Soul:** the bond half now, the Lattice half when the Lattice exists.

## 10. Out of scope

- Rebuilding Tier 1 Arcane on the incantation core. Shelved: the Mana belief gives players the
  incantations on day one, and two versions of the same spell language would compete.
- Taking an Authority from another player.
- The counter ring. It applies from the Belief, since the constructs are the same machinery.

## 11. Open questions

1. **Verse copies (§4.2.1):** the design depends on them, but they change what the Grimoire is.
   Confirm before building Mana.
2. **Respec:** none is planned. Is one paid respec per belief worth offering?
3. **Exclusivity default** on servers with more players than Authorities.
4. **Per-day XP caps**, and the rung costs.
