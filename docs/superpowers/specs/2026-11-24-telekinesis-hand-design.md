# Telekinesis: the hand

2026-11-24. Replaces the mode wheel (backup: `E:\minecraft mods backup\telekinesis-wheel-before`).
Inspired by the Hand of God mod, whose license forbids ports and derivative works: no code, art, sound
or number is taken from it, and the identity is our own.

## One held key

Hold the key: ghost hands in the world take what you aim at and keep it on your gaze by a damped
spring, with real collision. Aim carries it, scroll moves it nearer or farther, releasing with a
moving aim throws it, releasing with a still aim drops it. What is thrown pays for the speed it loses
in a wall, in the ground or in a body, and so does the body it meets: 0.4 a block/s above 7.

| Tier | Reach | Holds | Top throw (blocks/s) | New |
|---|---|---|---|---|
| 1 | 16 | one thing up to 2.5 blocks | 24 | carry, scroll, throw, drop |
| 2 | 24 | one thing of any size, or a block | 32 | Clench; taking an item sweeps up the loose ones |
| 3 | 32 | six things (sneak takes one more), or 27 blocks | 40 | Clap; Repulse |
| 4 | 48 | twelve, or 320 blocks | 50 | Uproot (the ground keeps coming past 27); Stillness |
| 5 | 64 | twenty-four, or 320 blocks | 60 | Ascension |

- **Clench** (left click, Tier 2): a one-second wind-up, then every body held is killed or hurt. A
  block crumbles; a Tier 4 mass packs dense and lands harder.
- **Clap** (right click, Tier 3): what is held is driven together and killed or hurt. One body alone
  is driven into the wall ahead or the ground; one mass bursts outward.
- **Sneak and hold** (Tier 3) holds the air: Clap is Repulse, Clench is Stillness (Tier 4), three
  notches up is Ascension (Tier 5). With an Ascension up, Clench drops it and Clap drives it together.
- **A held mass stops projectiles**; a held body takes them, being a body.

## Instant kill

Clench and Clap kill outright, through a real death (drops, XP, class progress). Never an ally, a
training dummy or anything invulnerable; the Unwaking refuses to be held at all.

- `telekinesisKillLevelCheck` (default **false**): when true, only an enemy whose level is lower than
  the wielder's codex level (0-5). `EnemyLevel.of` reads `Leveled` if the body implements it (the
  beasts' ranks will), else bosses and Ascendants are 5, else by max health: 10 / 24 / 50 / 100.
- `telekinesisKillPlayers` (default **false**): players are hurt, never killed outright.

## Parts

- Pure, unit tested: `HandMath` (spring, flick, throw, impact, slots, growth), `EnemyLevel.forHealth`,
  `InstantKill.allowed`.
- Server: `KinesisHand` (one per wielder), `HandMass` (torn ground), `Thrown` (a body in flight).
- Hidden sub-skills still carry prices and clocks: Clench, Clap, Repulse, Uproot, Stillness, Ascension.
- Removed: Push, Pull, Lift, Throw, Fetch, Slam, Grip, Crush, `KinesisModeColumn`. Saves refund tuning.
- Client: `KinesisGesturePayload` up, `KinesisHandPayload` down, `ClientKinesisHands`,
  `GhostHandRenderer`, model and texture from `scripts/kinesis-hand-art.py`, sounds from
  `scripts/synth-kinesis.py`.
