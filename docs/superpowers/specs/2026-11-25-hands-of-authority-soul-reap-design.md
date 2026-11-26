# Reap: the hands of Soul

2026-11-25. Second of `2026-11-25-hands-of-authority-roadmap.md`. The ideas were approved there; the numbers and
the rules below are first guesses. Built in a copy of the tree while Rend phase 3 was being written in this one.

## Who has it

A wielder of `telekinesis_5` who holds the Authority of Soul. `REAP` joins the Stance wheel and the Hold wheel.
Losing the rung or the Authority ends everything below and keeps the tuning. The hands in Reap are pale spectral
flesh with the bones showing through, for every viewer. The mouse is theirs only with the player's own hands empty.

| Where | Input | Does |
|---|---|---|
| Reap stance | hold left or right on a body | Pull out: that hand holds its soul until the button is up |
| Reap stance | the other button, aimed at a soul | that hand strikes the soul |
| Reap stance, a soul in hand | scroll | nearer, farther |
| Reap stance | hold both | Leave your body; both again as a spirit comes home |
| Reap Hold | left / right | Animate / Exchange |

## Pull out (`reap_pull`)

- Reach 14 (Size). The hand flies palm first into the chest, closes, and draws the soul out to the gaze.
- The body is **soulless** (a new `MagicStatus`): no mind, no action, no cast. A mob for up to 8 s, a player 3 s and
  then not again for 10. Bosses, what refuses control, allies and training dummies have none to take.
- The soul hangs on a **cord**. Past 5 blocks from its body the cord is strained and hurts (more with every block);
  at 16 it **snaps**: `InstantKill` under its switches, else 24 damage and the soul goes home.
- Letting go while the aim is turning throws the soul, so a flick may snap it; letting go still sends it home.
- A soul can be struck by anyone: what hits it lands on its body as `magical:soul_wound`, which armour, protection
  and shields do not touch. The other hand of the wielder strikes for the damage of the skill.

## Spare hands

A body killed by its soul, or by its wielder within 24 blocks while the hands stand in Reap, leaves its soul: another
ghost hand for 60 s, at most 8, standing in an arc behind the wielder. In Reap each claws by itself (soul wound 4, every
30 ticks) at what the wielder has struck, or what is hunting the wielder, within 10 blocks. They go with the hands.

## Leave your body (`reap_leave`)

Both hands go into the wielder's own chest; held 20 ticks, the wielder comes out (30 s, clock 20 s, 30 mana).

- The body lies where it was (`SleeperEntity`, as a dreamer's does). A blow on it brings the wielder home and lands
  on them. What was hunting the wielder goes for the body.
- A spirit flies and passes through walls, is not hurt and not hunted, and touches nothing with its own hands: no
  attack, no use, no pick up, no ride, no portal. Every cast but Telekinesis is refused. The ghost hands work.
- The cord is 48 blocks; past that it pulls. Death, logout, another world, the tower's walls or the time end it.
- Refused in a dream, in a pocket, on the tower, on a mount, and to whom `UnwakingCapabilities.refuseMovement` holds.

## The Reap Hold

- **Animate** (`reap_animate`, 45 mana): ground in the hand and a soul, which is a body held with it, else a spare hand.
  The ground becomes a golem of that many blocks (`GolemPlan`: a figure of whole blocks), loyal, 60 s. Its blocks
  fall where it ends if the lift was lasting; borrowed ones are gone and the ledger gives the ground back. A soul
  from a held body leaves that body soulless for as long.
- **Exchange** (`reap_exchange`, 40 mana): two bodies in the hand, no players. Each gets the soul of the other: their
  shares of health are swapped, and for 60 s each hunts the body it came out of. The one that was your companion
  stays yours in its new body; the one in the body of your companion hunts you.

## Soul Vow

With the Authority of Soul and a bond, hands standing in Guard answer a blow on the bound one as well, wherever it
is, by the rules and the price of Guard. Only blows as they land: nothing is watched for at that end.

## Looks

A soul is the body's own model in `rendertype_soul`: its texture turned to light, a rim, smoke at the feet, and drawn
out like glass toward the chest it came from. The cord is a ribbon of the same program. Same for a spirit as
others see it. Sounds `reap_*` from `scripts/synth-kinesis.py`.

## As built

Everything above, with these differences and choices:

- A golem is the best figure of a measured height for its blocks (`GolemPlan`, pure): limbs, trunk, head and a hump
  of what is left over. Ninety blocks stand nine tall, three hundred and twenty about fourteen.
- An iron golem, a villager or a cow has a soul like anything else; a second body for Exchange is taken into the hand
  as ever, by sneaking at it.
- While a spirit the screen is seen through `rendertype_spirit_sight` (a copy of the finished frame, so a shader pack
  does not matter), rock is seen through from inside as a spectator sees it, and the wielder's own arm is not drawn.
- Claws are only for what is fighting: what the wielder struck, or what hunts them.
- Vow hands answer through `GuardService.takesForVow`, at the bound one, with the wielder's own pair.
