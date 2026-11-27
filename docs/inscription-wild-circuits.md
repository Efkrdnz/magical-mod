# Wild circuits: ideas for every inscribable thing

A brainstorm, not a list of shipped examples. Every idea is built only from parts the engine has now: Source,
End, Exhaust, Contact (any trigger, normally open or cut closed), Resistor (waits N half-seconds of steady
charge), Inductor (keeps a line alive N² half-seconds after it is fed), Capacitor (slots I-V), Junction (spills
to its other way once its own way stops draining), Gap (passes only while its control line is live), Link
(joins cells of one number across the plate), Caster (a line of verses or one skill, from Plate / Eyes / Feet,
at Look / Struck / Striker / Self / Nearest / Up / Travel), Dwarfish letters, and forge runes (per-form
elements, event runes, stacked fuses). Limits: netherite 4 casters, 10 slots, level V; shell 2 / 3 / III;
slab 3 / 6 / IV; charm 2 / 6 / III; core 3 / 8 / IV; a plain shield 1 / 3 / I.

Three patterns recur below, so they are named once:

- **Edge detector**: `contact X -> inductor 2 -> contact X cut closed -> ...` lets charge through only in the
  two seconds *after* X stops being true. "Was falling, isn't now" is a landing; "was struck, isn't now" is the
  moment after a hit.
- **Taps**: one line split into resistors of different lengths, each to its own caster. Holding the line
  open plays the casters in order, like a melody.
- **Momentum**: `contact -> inductor -> resistor N`. Every refresh of the contact keeps the inductor alive,
  so the resistor counts *continuous* time-in-the-act; stop for a moment and it starts over.

---

## Swords (blade, 26 x 5)

**Metronome Duel.** A clock (a loop through a resistor) drives the control of a gap; the signal through the
gap is a SWING contact; behind it a slot-III caster of `keen_edge true_aim shard`. Swings only bite if they
land on the beat: a sword you play like a rhythm game. Put a second, cantrip-only caster on the off-beat
branch (a cut-closed contact on the clock line) so a mistimed swing just throws a sad needle.

**Crescendo.** Momentum on STRIKE: `strike -> inductor 2 -> taps`: resistor 1 to `needle`, resistor 3 to
`trident shard`, resistor 6 to a slot-V `detonation`. Keep hitting at least every two seconds and the
blade escalates. Pause once and you are back to needles. The best sword for a long fight and the worst for
a quick one.

**Parry Window.** Edge detector on STRUCK, ANDed through a gap with SWING: `struck -> inductor 1` drives
the gap's control and `swing` is its signal, then a caster at **Striker** with `mirror ricochet shard`. You
only answer if you swing back within half a second of being hit. A real parry, timed by the wielder.

**Last Words.** LOW AND STRIKE through a resistor 4: you must have been nearly dead for two whole seconds,
then the next strike spends all ten slots of a netherite battery in one `octave` of `puncture shard` at
Struck. Big, expensive, once a fight.

## Forged weapons (runes on the plate)

**Drum Roll** (uses stacked fuses). Three event branches off the last form: `slash -> fuse -> caster(needle)`,
`slash -> fuse fuse -> caster(needle)`, `slash -> fuse fuse fuse -> caster(needle)`. They burn at 8, 4 and 2
ticks, so every slash is followed by a three-beat roll: tak-tak-tak, closest first.

**Elemental Rotary** (uses per-form elements). `Slash (fire) > Thrust (frost) > Spin (storm)`, with the
Spin's own storm core behind a NIGHT contact. By day the Spin burns with the blade's fire; at night the
third step turns to lightning. The combo changes element as you go *and* with the hour.

**Countdown Blade.** `thrust -> trigger -> fuse fuse fuse fuse -> caster(detonation at Struck)`. A trigger
and a stacked fuse in series: the detonation needs both, so it lands only on a thrust that *hits* and then
goes off one tick later. A shaped charge on the tip of the sword.

**Sneak Tempo.** `slash -> fuse fuse -> caster` beside `slash -> fuse -> contact(sneak) -> fuse -> caster`.
Standing, one bonus shot at 4 ticks. Sneaking closes the contact and adds a second shot at 8, because the
contact between its fuses keeps them two fuses instead of one stack.

## Axes (head, 15 x 9)

**Gravedigger** (stacked fuses). `slam -> fuse fuse fuse -> caster(touch_stone at Struck)`. Two ticks after
the slam, stone closes over whatever it hit. With a single fuse it would come too late; stacked, it buries
them before they step out.

**Pendulum.** AIRBORNE AND SWING to `uplift_ring from Feet` (you pop up), then a resistor 2 off the same line
to a `storm_ring from Feet` that comes as you fall back. One swing, a rise and a slam.

**Woodsman's Chain.** STRIKE to a caster of `relay arc_bolt` at Struck, with a junction whose overflow goes
to a second caster at **Nearest**. If the first bolt has nothing to land on (the struck body died), the
junction spills and the bolt goes to whoever is next. It never wastes a hit. (Assumes a mute caster stops
its line draining, which needs checking in the engine.)

## Staffs, bows, crossbows, tridents (shaft, 24 x 5)

**Shift-Register Gatling.** The long shaft fits a long tap line: BUTTON held to resistors 1, 2, 3, 4, 6, 8
into four casters (needle, orb, shard, detonation), with Links to fold the line back on itself. Holding the
key plays a written volley that escalates the longer you hold; let go and it resets. A spell that is a
melody.

**Echo Staff.** `button -> inductor 3 -> resistor 8 -> caster`, beside a direct `button -> caster`. The
inductor holds 4.5 s and the resistor needs 4 s of it, so everything you cast comes back once, four seconds
later, on its own. Fight your own ghost.

**Storm Caller Trident.** WET AND NIGHT AND ENEMY in series, into a clock, into an `arc_bolt` caster at
Nearest. In the rain at night with something near, the trident becomes an autonomous lightning rod. Dry it
off (or wait for dawn) and it sleeps.

**Seeker Bow.** SWITCH latches a cantrip `seeker whisper` caster at Nearest that tags targets. A second
caster behind HELD AND SWING spends slots of `true_aim puncture shard` at Look. Mark, then shoot.

## Shields (boss, 13 x 13, a plain shield: one caster of I, three slots)

**Grudge.** Edge detector on STRUCK drives the control of a gap whose signal is SNEAK (raising the shield).
The one caster, at Striker, holds `mirror ricochet shard`. Block while sneaking within two seconds of having
been hit and the shield answers, three times.

**Turtle Clock.** A resistor clock gated by SNEAK feeds the one caster `balm_ring from Feet` every three
seconds while you hide behind the shield. Slow, steady and free while the cantrip lasts.

## Helmets (13 x 7)

**Sonar.** NIGHT AND ENEMY AND (SNEAK cut closed) into a three-second clock into `whisper` at Nearest. At
night it pings the nearest enemy like a sonar; sneak to silence it.

**Ejector Seat.** LOW AND STRUCK to a slot-III `blink_dart` at **Up**, and an edge detector on FALLING to
`uplift_ring from Feet`. Nearly dead and hit, you are thrown into the sky, and the ring catches you as the
fall ends.

## Chestplates (17 x 11, the biggest wearable)

**Reactor Heart.** BURNING into a clock into taps (resistors 2, 4, 6, 8) on four casters: `flame_wreath`,
`fire_wake`, `ember trident`, then a slot-V `detonation from Plate at Self`. Catch fire and you become a bomb
counting down. A WET contact cut closed in front of all of it is the off switch: jump in water to disarm
yourself.

**Second Wind.** Momentum on STRUCK into a resistor 9: four and a half seconds of being hit without a break,
then one big `balm_ring uplift_ring`. The armour that only saves you if you are already losing.

## Leggings (11 x 13)

**Gearbox.** A SWITCH and a cut-closed SWITCH contact drive the controls of two gaps; SNEAK feeds both. Gear
one trails `frost_wake` needles, gear two `fire_wake`. Tap N to shift gears while you run.

**Afterburner.** Momentum on SNEAK into taps: after 1 s `haste needle`, after 3 s a `fire_wake` trail, after 5 s a `storm_ring` at your feet. The
longer you creep, the hotter your wake.

## Boots (13 x 7)

**Meteor Landing.** The edge detector made physical: `falling -> inductor 2 -> falling cut closed -> battery
of three slots of III -> storm_ring from Feet`. Nothing happens while you fall; it fires the moment you
*stop* falling. A landing detector built from logic, three landings to a charge.

**Moon Steps.** NIGHT AND AIRBORNE AND PIN to `uplift_ring from Feet at Self`: a double jump that only works
under the moon.

## Shells (thrown; 11 x 9, two casters, three slots of III)

**Airburst then Impact.** THROWN into an inductor (it stays alive in flight) and a resistor 2, to a `hexad
shard` at Nearest in mid-air; LANDED to a `detonation` where it comes down. Shrapnel on the way, a blast on
arrival.

**Patient Mine.** LANDED AND ENEMY into a resistor 3: an enemy must stand near it for a second and a half
*continuously*, so a mob that wanders past is ignored and one that lingers is not. Then `detonation`, twice.

**Hot Potato.** PIN arms an inductor 3 the moment you pull it (4.5 s), with a resistor 8 behind it to the
detonation. Pull the pin and you have four seconds to throw it, and it goes off whether it was thrown or
not. Hold it too long and it is your problem.

## Slabs (set down; 15 x 15, three casters, six slots of IV)

**Red Light, Green Light.** A three-phase clock (one resistor loop with three taps) lights three phases in
turn. STEPPED during the red phase sends a slot to `detonation`; during the green phase a cantrip
`balm_ring`. A floor game.

**Combination Lock.** Two edge detectors on STEPPED in series: step on, step off, step on again within two
seconds, and only then a caster of `uplift_ring` launches whoever knew the rhythm. Anyone who just walks
over it gets nothing. A secret door that is a dance.

**Lever Turret.** POWERED (a lever beside it) gates ENEMY into a `seeker true_aim shard` caster at Nearest
with a one-second resistor clock. Switch your floor turret on and off with redstone.

## Charms (carried; 9 x 9, two casters, six slots of III)

**Gambler's Die.** STRUCK to a caster of `wild_verse blind_draw` at Striker: every blow you take is answered
by something random. Carry it into a fight and find out.

**Phoenix Feather.** LOW into a resistor 4 (two seconds of nearly dead) into a slot-III `balm_ring
uplift_ring from Feet`. Not the moment you drop low: only if you stay there.

## Machine cores (turret and relay; 13 x 13, three casters, eight slots of IV)

**Flak Battery** (turret). SIGHTED into a clock to a cantrip `needle` caster (free), and SIGHTED AND FED into a
slot-IV `detonation` caster. It always peppers its target for free, and only spends real mana on the big shot
while its network can afford it.

**Morse Beacon** (relay). POWERED into taps of resistors and inductors ending on Ends: the relay's front is on
while any End is lit, so one pulse in plays a written on/off pattern out. A redstone sequencer on one block.
Spell your name in lamps.

**Tripwire Handshake** (relay and turret). A relay core of Watcher feeds redstone into a turret whose core is
`powered AND sighted`. The turret only fires when the relay ahead of it also sees the enemy: a crossfire that
waits until the target is between them.

---

**Not buildable yet** (each would need something new): a throwable teleport (a `blink_dart` cast by a loose
shell carrying its *owner* to where the shell lies; not checked), plates talking to each other (Links reach
only across one plate), and anything that counts presses rather than time (there is no counter part; a
junction overflow ladder comes close but is not a counter).
