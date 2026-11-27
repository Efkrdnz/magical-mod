# Wild circuits

Thirty-six elaborate designs, at least one for every inscribable thing, shipped as examples with the tag `wild`
(keys `wild_*`). They come first in the table's **Designs** list (under **Wild circuits**) and first in the
**Inscription Examples** creative tab. Each is written by `scripts/inscription-examples.py`, and
`ExampleCatalogueTest` holds every one to fitting its default item, reviewing clean and doing what its `check`
says in the engine. `docs/inscription-examples.md` lists what each does in one line.

Arcane Engineering is by Gorilla of Destiny (@gorillaofdestiny_dnd); every design here is ours.

## Tricks that recur

- **Edge detector**: `contact X -> inductor -> gap control`, with `X` cut closed on the slot line. It fires only
  just after X stops being true: the moment after a landing, or after a hit.
- **Taps**: one line of resistors in series, each joint feeding its own caster or gap. Holding the line open
  plays them in order.
- **Momentum**: `contact -> inductor -> resistor`. Each refresh of the contact keeps the inductor alive, so the
  resistor counts unbroken time spent doing the thing.
- **Clock**: a junction whose own way runs through a gap to an exhaust, and whose other way runs through a
  resistor back to that gap's control. It beats once every `2 + 5R` steps.
- **Inverter**: a junction whose own way runs through a gap to an exhaust. Its other way lights only while that
  gap is shut, so it is the NOT of the gap's control (Red Light, Green Light).
- **Chain**: a caster lights its out for five steps after it fires, so its End can open the gap of a second
  battery (Pendulum, Woodsman's Chain).
- **Once per window**: a resistor of one in a slot's path keeps its caster busy past a short window, so the
  window spends one slot instead of several (Meteor Landing, Ejector Seat, Combination Lock).

## The designs

| Plate | Designs |
|---|---|
| Sword | Metronome Duel, Crescendo, Parry Window, Last Words |
| Forged weapon (runes) | Drum Roll, Elemental Rotary, Countdown Blade, Sneak Tempo, Gravedigger (axe) |
| Axe | Pendulum, Woodsman's Chain |
| Staff, bow, trident | Gatling, Echo Staff, Storm Caller, Seeker Bow |
| Shield | Grudge, Turtle Clock |
| Helmet | Sonar, Ejector Seat |
| Chestplate | Reactor Heart, Second Wind |
| Leggings | Gearbox, Afterburner |
| Boots | Meteor Landing, Moon Steps |
| Shell | Airburst, Patient Mine, Hot Potato |
| Slab | Red Light, Green Light; Combination Lock; Lever Turret |
| Charm | Gambler's Die, Phoenix Feather |
| Machine core | Flak Battery, Morse Beacon (relay), Tripwire Handshake |

## Where a build differs from the first idea

- **Drum Roll**: a hit, then four ticks, then eight: a trigger, a stacked pair of fuses and a single fuse. That is
  four operators, which a Divine weapon can hold. **Countdown Blade** is a trigger and three stacked fuses (two
  ticks) in front of a slot of V. **Sneak Tempo** has a contact between two fuses, so they are not a stack.
- **Pendulum** and **Woodsman's Chain** use the chain trick. The first idea for the Woodsman's Chain relied on a
  junction spilling over when a caster had no target, but the engine has no such notion.
- **Seeker Bow**: the switch marks the target and the key looses the shards. A bow does not swing.
- **Meteor Landing**, **Ejector Seat** and **Combination Lock** have a resistor of one before their caster, so
  each fires once per landing or per code.
- **Combination Lock**: you must step back on within about two and a half seconds.
- **Sonar** pings about every three and a half seconds. **Storm Caller** and **Lever Turret** fire about every
  one and a half seconds. **Echo Staff** echoes about four and a half seconds later.
- **Crescendo** taps at half a second, one and a half and three. A single strike empties the first two batteries
  without reaching the blast. Only sustained striking reaches it.

## Not buildable yet

- **A throwable teleport.** It needs a dart cast from a thrown shell to carry its owner, which is not checked.
- **Plates talking to each other.** Links join cells on one plate only.
- **Counting presses rather than time.** There is no counter part.
