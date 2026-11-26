# Inscription examples

Every design the mod ships, written by `scripts/inscription-examples.py`. Open the Inscription Table,
press **Designs**, and pick one to lay it on the table; or `/magical inscription example <key>` (operators),
or take it ready-cut from the **Inscription Examples** creative tab. The inscription key is **N**.

Arcane Engineering is by Gorilla of Destiny (@gorillaofdestiny_dnd); every design here is ours.

## Start here

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| First Light | `start_01_first_light` | netherite sword | always | Charge runs from a source to an end and lights the word between them |
| A Contact | `start_02_a_contact` | netherite sword | key held | Hold the inscription key (N) and the word lights: a contact closes the line |
| First Spell | `start_03_first_spell` | netherite sword | key held | Hold the key and a level 0 caster fires needles for as long as charge reaches it |
| One Slot | `start_04_one_slot` | netherite sword | key held | A capacitor holds one slot of I: a press sends it to the caster, and then it is spent |
| A Battery | `start_05_a_battery` | netherite sword | key held | Capacitors side by side are a battery: three slots of II, a bolt a press |
| A Delay | `start_06_a_delay` | netherite sword | key held | A resistor waits: hold the key a second before the needles start |
| Holding On | `start_07_holding_on` | netherite sword | swing | An inductor keeps charge going after the contact opens: one swing, two seconds of needles |
| A Gate | `start_08_a_gate` | netherite sword | sneaking | A gap passes slots only while its other line is live: sneak, and both slots go |

## Logic

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Both At Once | `logic_and` | netherite sword | sneaking + swing | Two contacts in a row are AND: swings fire only while you sneak |
| Ticker | `logic_clock` | inscribed slab | always | A loop through a delay is a clock: rime every few seconds with nobody near |
| Unless | `logic_not` | netherite sword | sneaking + swing | A contact cut closed opens when its reason is true: swings fire, unless you sneak |
| Either Will Do | `logic_or` | netherite sword | struck + swing | Two lines into one are OR: a swing or a blow taken, and a needle flies |
| Inverter | `relay_inverter` | machine core | redstone signal | In a relay: a signal out of its front only while none comes in |
| Pulse Stretcher | `relay_pulse_stretcher` | machine core | redstone signal | In a relay: a moment's signal in holds its front on for several seconds |
| Repeater | `relay_repeater` | machine core | redstone signal | In a relay: a signal at its back comes out of its front |
| Watcher | `relay_watcher` | machine core | target in sight | In a relay: a signal out of its front while an enemy is in sight of it |

## Forge runes (forged weapons only: matched to the weapon's own runes)

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Sneak Reach | `runes_01_sneak_reach` | netherite sword | sneaking | A second Reach behind a sneak contact: the slash reaches further while you sneak |
| Night Fire | `runes_02_night_fire` | netherite sword | night | The element sits behind a night contact: by day the forged swing does not come |
| Grounded Thrust | `runes_03_grounded_thrust` | netherite sword | in the air | A Thrust follows the Slash as a second step only while your feet are on the ground |
| Needle on Landing | `runes_04_needle_on_landing` | netherite sword | always | A trigger after the last form: each slash that lands fires the caster behind it |
| Heavy in the Air | `runes_05_heavy_in_the_air` | netherite axe | in the air | On an axe: the Heavy temper is reached only while you are in the air |

## Swords

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Banked Edge | `banked_edge` | netherite sword | key tapped (switch) | Three slots of II on a switch, held on |
| Ember Slash | `ember_slash` | netherite sword | swing | Every swing throws a spray of embers, three swings to a charge |
| Executioner | `executioner` | netherite sword | low health + strike | When you are nearly done, every strike throws a heavy, keen shard |
| Riposte | `riposte` | netherite sword | struck | Take a blow and a shard answers whoever gave it, four times |
| Spark Edge | `spark_edge` | netherite sword | swing | Needles off every swing |
| Thunder Edge | `thunder_edge` | netherite sword | strike | Whatever the blade strikes is struck again by a keen bolt |

## Axes

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Feller's Echo | `fellers_echo` | netherite axe | strike | A bolt for whatever it hits, twice |
| Shockwave | `shockwave` | netherite axe | in the air + swing | Swing while in the air and a storm ring breaks out at your feet |
| Splitting Maul | `splitting_maul` | netherite axe | strike | Each blow sends a fan of three needles into what it hit |

## Staffs

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Blink Staff | `blink_staff` | netherite staff | key held | Press the key and a dart carries you to wherever it lands, three times |
| Kept Glint | `kept_glint` | netherite staff | key held | Four of a skill you know, for whoever holds it |
| Mending Staff | `mending_staff` | netherite staff | key held | Press the key for a ring at your feet that heals everyone standing in it |
| Rime Staff | `rime_staff` | netherite staff | key held | An orb that bursts into a ring of rime partway along its flight |
| Seeking Staff | `seeking_staff` | netherite staff | key held | Needles at the nearest enemy while the key is held |
| Void Staff | `void_staff` | netherite staff | key held | Two presses, two pits that drag everything near them in |

## Shields

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Frost Rim | `frost_rim` | shield | struck | A blow on the shield sets a ring of rime round you, three times |
| Heave | `heave` | shield | sneaking + struck | Take a blow while sneaking and everything round you is lifted off the ground |
| Last Stand | `last_stand` | shield | low health + struck | Struck while nearly done, and a healing ring opens at your feet |
| Ring of Answer | `ring_of_answer` | shield | struck | Answers whoever strikes you |
| Thorn Boss | `thorn_boss` | shield | struck | Every blow taken is answered by a keen needle, for as long as you hold it |

## Helmets

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Crown of Frost | `crown_of_frost` | netherite helmet | sneaking | Sneak and three rings of rime freeze whatever is round you |
| Night Lamp | `night_lamp` | netherite helmet | key held + night | After dark, hold the key and glowing orbs light up wherever you look |
| Seeing Eye | `seeing_eye` | netherite helmet | key held | Hold the key and glowing needles find the nearest enemy and light it up |
| Warning Flare | `warning_flare` | netherite helmet | enemy near | When an enemy comes near, two glowing flares go up over your head |

## Chestplates

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Douse | `douse` | netherite chestplate | burning | Catch fire and a pool of water spills round you to put it out |
| Escape Hatch | `escape_hatch` | netherite chestplate | low health + struck | Struck while nearly done, and a dart carries you away where you look |
| Frost Shell | `frost_shell` | netherite chestplate | struck | Every blow you take sets a ring of rime round you, four times |
| Last Door | `last_door` | netherite chestplate | low health | Mends you once, when you are nearly done |
| Storm Skin | `storm_skin` | netherite chestplate | struck | Every blow you take shocks everything round you, three times |

## Leggings

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Dash | `dash` | netherite leggings | key held | Press the key and a fast dart carries you where you look, three times |
| Ember Wake | `ember_wake` | netherite leggings | key tapped (switch) | Flip the switch and needles run out ahead of you, setting alight what they pass |
| Frost Trail | `frost_trail` | netherite leggings | sneaking | While you sneak, needles run ahead of you leaving frost that slows |
| Updraft | `updraft` | netherite leggings | in the air + sneaking | Sneak in mid-air and a ring lifts everything round you, you included |

## Boots

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Cold Step | `cold_step` | netherite boots | enemy near + sneaking | Rime at your feet, if you sneak with an enemy near |
| Frost Walk | `frost_walk` | netherite boots | wet | Get wet and everything round you turns to ice, water included |
| Second Step | `second_step` | netherite boots | in the air + key held | In mid-air, press the key and a dart carries you up, three times |
| Soft Landing | `soft_landing` | netherite boots | falling | Falling, and a ring at your feet holds you up off the ground |
| Stomp | `stomp` | netherite boots | falling + sneaking | Sneak as you fall and a storm ring breaks out where you come down |

## Shells (thrown)

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Frost Bomb | `frost_bomb` | inscribed shell | landed | Throw it, and where it lands two rings of rime freeze the ground |
| Mender's Flask | `menders_flask` | inscribed shell | landed | Throw it to your friends: where it lands a ring heals whoever stands in it |
| Shard Bomb | `shard_bomb` | inscribed shell | landed | Throw it, and where it lands it fires three shards at whoever is nearest |
| Slow Fruit | `slow_fruit` | inscribed shell | key held + pin | A grenade with a pin, a grip and a fuse |

## Slabs (set down)

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Healing Pad | `healing_pad` | inscribed slab | stepped on | Stand on it and a ring of healing opens round it, three times |
| Metronome | `metronome` | inscribed slab | stepped on | Rime on a beat while something stands on it |
| Pressure Mine | `pressure_mine` | inscribed slab | stepped on | Set it down; whatever steps on it sets off an explosion, twice |
| Sentry | `sentry` | inscribed slab | enemy near | Set it down and it fires needles at the nearest enemy while one is near |

## Charms (carried)

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Lucky Coin | `lucky_coin` | inscribed charm | low health | Carry it; when you are nearly done, two healing rings open at your feet |
| Pocket Ward | `pocket_ward` | inscribed charm | struck | Carry it; a blow taken sets a ring of rime round you, three times |
| Stepping Stone | `stepping_stone` | inscribed charm | key held | Carries you where you look, a press a step |

## Machine cores (turrets and relays)

| Example | Key | On | When | What it does |
|---|---|---|---|---|
| Night Watch | `turret_night_watch` | machine core | night + target in sight | In a turret: rings of rime round what it sees, but only at night |
| Sentry Core | `turret_sentry` | machine core | target in sight | In a turret: free needles at whatever it has in its sights, and no mana spent |
| Thrifty Volley | `turret_thrifty` | machine core | network has mana + target in sight | In a turret: bolts at its target only while its network still holds a slot of mana |
| Volley Core | `turret_volley` | machine core | target in sight | In a turret: three shards at a time at its target, fed from the cells it is joined to |

