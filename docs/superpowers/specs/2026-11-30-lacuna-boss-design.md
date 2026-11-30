# The Lacuna

A cosmic boss, the Unwaking's counterpart: the Unwaking takes you to another dimension, the
Lacuna takes you into a globe a few dozen blocks across that stands in the real world, and it is
enormous on the inside.

## The trick: everything inside is scaled by one factor

Inside the globe every body is shrunk by a factor `s` (1/8 by default). Vanilla's `scale`
attribute (minimum 0.0625) shrinks the hitbox, the model, the eye height and the third-person
camera distance. It does not touch movement, but 1.21 gives each of those its own attribute, so
one set of temporary modifiers scales all of them by `s`:

| attribute | multiplier | why |
|---|---|---|
| `scale` | s | the body |
| `movement_speed` | s | a step covers s of the ground |
| `jump_strength` | s | with gravity at s, a jump is s as high and takes the same time |
| `gravity` | s | falls look the same speed to the shrunk eye |
| `step_height` | s | a step up is s of a block |
| `block_interaction_range` | s | reach is s of what it was |
| `entity_interaction_range` | s | |
| `safe_fall_distance` | s | a fall is judged in shrunk blocks |
| `fall_damage_multiplier` | 1/s | so a real fall of d hurts like a fall of d/s does |

With speed, jump and gravity all at `s` the physics is self-similar: a jump has the same
airtime and reaches `s` of the height, so from inside it feels exactly normal. A globe of real
radius 12 feels like 96 blocks across. The client obeys these attributes itself, so the server
never has to push a player (the rule the Space laws and the Keel already live by).

**Blocks do not shrink.** A one-block step is an eight-block cliff to a shrunk player, so the
inside of the globe holds no real terrain: the arena is hollowed through `ApexTerrain`'s
borrowed mode and given back afterwards, with one perfectly flat floor. Anything standing in the
arena is the boss's own construct, an entity drawn small with its own collision.

## Phases

1. **Diminution** (this pass). The pure `Diminution` (the table above, and the jump and fall
   arithmetic pinned by a test), `DiminutionService` applying it as transient modifiers to any
   living body, and `/magical-debug diminish <factor> | clear` to stand in a shrunk body and
   judge whether the illusion holds before anything is built on it.
2. **The globe** (built 2026-11-30; as below, with one change: the room is sealed by an invisible
   unbreakable shell rather than by teleporting bodies back, so nothing walks in or out while it
   stands, and the floor wears a 128-pixel texture so a shrunk eye sees normal texels). `LacunaGlobeEntity`: a sphere of real radius R hung where the fight starts,
   its inside hollowed to a flat floor (borrowed, given back), its wall drawn as sky at infinity
   (screen-locked like the Nebula Veil) so the eye reads a horizon and not a wall 12 blocks
   off; from outside, a snow globe with the tiny fight visible through refracting glass.
   Entering shrinks, leaving grows; while the fight runs the wall holds. A recovery attachment
   (like the Dream's `DreamReturn`) puts a logged-out or crashed player back at full size
   somewhere they fit, and a body is always set down safely before it grows.
3. **The Lacuna** (built 2026-11-30, as below; the breath goes through the globe's factor, the
   un-scaling casts the player's last spell back through `MagicMobCastingService` rather than catching
   it in flight, and a spell's size follows its caster's factor through
   `MagicSinService.adjustStatsBeforeCast`). The boss stands at `s = 1/2` inside, four times a shrunk player's height.
   - **Breath**: it changes `s` mid-fight. Breathing in shrinks everyone to 1/16 (the arena
     doubles and its attacks become mountains), breathing out grows them to 1/4 (the horizon
     rushes in). How fast `s` is moving is the telegraph.
   - **Intrusions**: it reaches through the wall and drops real-sized things in: a real block
     lands as an 8-block monolith, a real arrow is a ballista bolt, an unshrunk zombie is a kaiju.
   - **Un-scaling**: spells inside are scaled with their caster, until it un-scales one and a
     player's own fireball arrives eight times the size.
   - **The end**: the globe cracks and everyone grows back over 40 ticks, set down first.
4. **The encounter.** How it is found and started, its loot, and its place among the bosses.

## Risks known now

- Growing back inside a wall suffocates, so a body is set down before it grows and the terrain
  is given back last.
- The mod's own radii are in blocks, so an area skill would be 8x too big inside; scaling size
  and range in the resolved stats covers most, and terrain skills and catastrophes are refused
  inside (`ApexService.admit` already supports refusals).
- The camera's near plane clips at 1/16, which is why 1/8 is the floor for players and only the
  breath goes lower, briefly.
- Transient modifiers are not saved: a logout inside must be recovered by the attachment, not by
  the modifiers.

## Revision, 2026-11-30: no shrinking, a mage, the encounter

After phase 3 the user asked for the shrinking to be dropped and the arena made a normal space,
larger; for the boss to be a person, a mage, not a ball; and for the arena to be the spell it casts
when it locks onto someone, a cloud closing round them that becomes the sphere. So:

- Every part of the shrinking is gone (`Diminution`, `DiminutionService`, spell size scaling). The
  arena is radius 32, floor 55 across, carved faster under a cloud that hides the making.
- The Lacuna is a robed humanoid mage (a void face, a halo, three small holes in the world round it)
  that drifts until it locks onto a player, casts for 50 ticks, raises the arena round them and steps
  in. It casts from a book of Spatial, Arcane and Soul skills between its moves, and blinks when pressed.
- The breaths are now a pull and a push; the kaiju is a golem pulled through a rift; the un-scaling is
  an echo, the player's own last spell thrown back; the monolith is a 3x3x7 pillar.
- Phase 4: the Hollow Star (echo shards, crying obsidian, a nether star) calls it under open sky; it
  drops a Lacuna Heart (+25 max mana), echo shards and amethyst, and gives every player in the arena a
  skill they lacked. It sits after the Wither and below the Unwaking.
