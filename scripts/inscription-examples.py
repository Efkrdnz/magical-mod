"""Writes the shipped inscription examples to data/magical/inscription_designs/.

Each example is drawn as rows in the share text's characters; the parts are listed in reading order
(left to right, top to bottom), one entry for every part symbol in the rows, so no cell is counted by
hand. The eleven presets are read straight out of Preset.java so the two never drift apart, and
ExampleCatalogueTest holds every file to what it says.

Arcane Engineering is by Gorilla of Destiny (@gorillaofdestiny_dnd); every design here is ours.

    python scripts/inscription-examples.py
"""
import json
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "data", "magical", "inscription_designs")
PRESETS = os.path.join(ROOT, "src", "main", "java", "com", "efkrdnz", "magical", "inscription", "core", "Preset.java")
LANG = os.path.join(ROOT, "src", "main", "resources", "assets", "magical", "lang", "en_us.json")
CATALOGUE = os.path.join(ROOT, "docs", "inscription-examples.md")
ITEMS = {"blade": "netherite sword", "head": "netherite axe", "shaft": "netherite staff", "boss": "shield",
         "helm": "netherite helmet", "chest": "netherite chestplate", "legs": "netherite leggings", "boots": "netherite boots",
         "shell": "inscribed shell", "slab": "inscribed slab", "charm": "inscribed charm", "core": "machine core"}
TRIGGER_WORDS = {"button": "key held", "switch": "key tapped (switch)", "pin": "pin", "swing": "swing", "strike": "strike",
                 "struck": "struck", "held": "held", "sneak": "sneaking", "airborne": "in the air", "falling": "falling",
                 "low": "low health", "burning": "burning", "wet": "wet", "night": "night", "enemy": "enemy near",
                 "thrown": "thrown", "landed": "landed", "stepped": "stepped on",
                 "powered": "redstone signal", "sighted": "target in sight", "fed": "network has mana"}
PART_SYMBOLS = "cri><+@*|/#"

EXAMPLES = []


def v(level):
    return {"value": level}


def t(trigger, closed=False):
    out = {"trigger": trigger}
    if closed:
        out["closed"] = True
    return out


def cast(verses, at="look", origin="plate", level=0):
    out = {"spell": {"verses": ["magical:" + verse for verse in verses], "from": origin, "at": at}}
    if level:
        out["value"] = level
    return out


def rn(rune, facing=None):
    """A forge rune, named as the Runeforge names it (written # in a row)."""
    out = {"rune": rune}
    if facing:
        out["facing"] = facing
    return out


def example(key, name, about, tags, plate, rows, parts, check):
    EXAMPLES.append((key, name, about, tags, plate, rows, parts, check))


def caps(level, count):
    return [v(level)] * count


class Canvas:
    """A plate drawn cell by cell: each line names its parts in order, and the rows and the reading-order
    part list come out of it, so a long circuit is never counted by hand."""

    def __init__(self):
        self.cells = {}

    def line(self, x, y, text, *parts):
        parts = list(parts)
        for i, ch in enumerate(text):
            if ch == " ":
                continue
            part = None
            if ch in PART_SYMBOLS:
                if not parts:
                    raise SystemExit(f"no part left for {ch!r} at {x + i},{y} in {text!r}")
                part = parts.pop(0)
            self.cells[(x + i, y)] = (ch, part)
        if parts:
            raise SystemExit(f"{len(parts)} parts left over in {text!r}")
        return self

    def put(self, x, y, ch, part=None):
        self.cells[(x, y)] = (ch, part)
        return self

    def build(self):
        height = max(y for _, y in self.cells) + 1
        rows = []
        parts = []
        for y in range(height):
            xs = [x for x, yy in self.cells if yy == y]
            row = ""
            for x in range(max(xs) + 1 if xs else 0):
                ch, part = self.cells.get((x, y), (" ", None))
                row += ch
                if ch in PART_SYMBOLS:
                    parts.append(part or {})
            rows.append(row)
        return rows, parts


def wild(key, name, about, tags, plate, canvas, check):
    rows, parts = canvas.build()
    example(key, name, about, ["wild"] + tags, plate, rows, parts, check)


def faced(part, facing):
    out = dict(part)
    out["facing"] = facing
    return out


def taps(trigger, gap, every):
    return " ".join([f"tap:{trigger} run:{every}"] * gap)



def placed(rows, parts):
    """Gives each part entry the cell of its symbol, in reading order."""
    cells = [(x, y) for y, row in enumerate(rows) for x, ch in enumerate(row) if ch in PART_SYMBOLS]
    if len(cells) != len(parts):
        raise SystemExit(f"{len(cells)} part symbols but {len(parts)} parts in {rows}")
    out = []
    for (x, y), part in zip(cells, parts):
        if part:
            entry = {"at": [x, y]}
            entry.update(part)
            out.append(entry)
    return out


def write(key, document):
    lines = ["{"]
    fields = list(document.items())
    for i, (field, value) in enumerate(fields):
        comma = "," if i < len(fields) - 1 else ""
        if field in ("rows", "parts") and value:
            inner = ",\n".join("    " + json.dumps(item, ensure_ascii=False) for item in value)
            lines.append(f'  "{field}": [\n{inner}\n  ]{comma}')
        else:
            lines.append(f'  "{field}": {json.dumps(value, ensure_ascii=False)}{comma}')
    lines.append("}")
    with open(os.path.join(OUT, key + ".json"), "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")


# ---------------------------------------------------------------- wild circuits: shown first, one or more for every plate

# Swords
wild("wild_metronome_duel", "Metronome Duel", "A clock beats in the blade: only a swing that lands on the beat throws a keen shard",
     ["sword", "rhythm"], "blade",
     Canvas().line(1, 0, "┌r┬───┐", v(2))
             .line(0, 1, ">+─|<  │", {}, v(1), {}, {})
             .line(0, 2, "occcc/─|*o", *caps(3, 4), t("swing"), {}, cast(["ballast", "keen_edge", "true_aim", "shard"], level=3)),
     "run:40 cast:0 " + taps("swing", 16, 3) + " cast>=2")
wild("wild_crescendo", "Crescendo", "Keep striking: a bolt after half a second, shards after one and a half, a blast after three",
     ["sword", "combo"], "blade",
     Canvas().line(0, 0, ">/ir┬r─┬r─┐", {}, t("strike"), v(2), v(1), v(2), v(3))
             .line(0, 1, "occc|*o│  │", *caps(2, 3), {}, cast(["arc_bolt"], at="struck", level=2))
             .line(0, 2, "occ────|*o│", *caps(3, 2), {}, cast(["trident", "shard", "shard", "shard"], at="struck", level=3))
             .line(0, 3, "oc────────|*o", v(5), {}, cast(["weight", "volatile", "detonation"], at="struck", level=5)),
     "run:30 cast:0 " + taps("strike", 8, 7) + " cast>=4")
wild("wild_parry_window", "Parry Window", "Swing back within a second of being hit and the blow is mirrored back at whoever struck",
     ["sword", "defence"], "blade",
     Canvas().line(2, 1, ">/i┐", {}, t("struck"), v(1))
             .line(0, 2, "occc/|*o", *caps(3, 3), t("swing"), {}, cast(["mirror", "ricochet", "keen_edge", "shard"], at="striker", level=3)),
     "tap:swing run:20 cast:0 tap:struck run:2 tap:swing run:10 cast:1 tap:struck run:40 tap:swing run:10 new:0")
wild("wild_last_words", "Last Words", "Nearly dead for two whole seconds, and your next strike spends a slot of V on eight shards",
     ["sword"], "blade",
     Canvas().line(1, 1, ">/r┐", {}, t("low"), v(4))
             .line(0, 2, "occ/|*o", *caps(5, 2), t("strike"), {}, cast(["octave", "puncture", "keen_edge", "shard"], at="struck", level=5)),
     "tap:strike run:20 cast:0 close:low run:10 tap:strike run:10 cast:0 run:20 tap:strike run:10 cast:1")

# Forged weapons: their runes rewired
wild("wild_drum_roll", "Drum Roll", "Every slash rolls three needles after it: one on the hit, then at four ticks, then at eight",
     ["forge-runes", "sword", "rhythm"], "blade",
     Canvas().line(3, 1, "┌#─*o", rn("trigger"), cast(["needle"]))
             .line(0, 2, "###┼#*o", rn("divine"), rn("fire"), rn("slash"), rn("fuse"), cast(["true_aim", "needle"]))
             .line(3, 3, "└##*o", rn("fuse"), rn("fuse"), cast(["keen_edge", "needle"])),
     "run:20 cast:0")
wild("wild_elemental_rotary", "Elemental Rotary", "Slash in fire, Thrust in frost, and a Spin that burns with lightning only at night",
     ["forge-runes", "sword"], "blade",
     Canvas().line(0, 2, "######/#o", rn("master"), rn("fire"), rn("slash"), rn("thrust"), rn("frost"), rn("spin"),
                   t("night"), rn("storm")),
     "run:10 cast:0")
wild("wild_countdown_blade", "Countdown Blade", "A thrust that lands arms a slot of V; two ticks later it goes off in whatever was struck",
     ["forge-runes", "sword"], "blade",
     Canvas().line(0, 2, "###┬####*o", rn("divine"), rn("fire"), rn("thrust"), rn("trigger"), rn("fuse"), rn("fuse"), rn("fuse"),
                   cast(["weight", "volatile", "detonation"], at="struck", level=5))
             .line(0, 3, "occ┘", *caps(5, 2)),
     "run:20 cast:0")
wild("wild_sneak_tempo", "Sneak Tempo", "A needle four ticks after every slash; sneak, and a second follows at eight",
     ["forge-runes", "sword", "rhythm"], "blade",
     Canvas().line(0, 2, "###┬##*o", rn("divine"), rn("fire"), rn("slash"), rn("fuse"), rn("fuse"), cast(["needle"]))
             .line(3, 3, "└#/#*o", rn("fuse"), t("sneak"), rn("fuse"), cast(["haste", "needle"])),
     "run:10 cast:0")

# Axes
wild("wild_gravedigger", "Gravedigger", "Two ticks after a slam, stone closes over whatever it hit",
     ["forge-runes", "axe", "earth"], "head",
     Canvas().line(0, 4, "###┬###*o", rn("divine"), rn("terra"), rn("slam"), rn("fuse"), rn("fuse"), rn("fuse"),
                   cast(["touch_stone"], at="struck", level=1))
             .line(0, 5, "occ┘", *caps(1, 2)),
     "run:20 cast:0")
wild("wild_pendulum", "Pendulum", "Swing in the air: a ring throws you up, and as it fires it sends a storm ring after you",
     ["axe", "storm", "travel"], "head",
     Canvas().line(0, 4, "occc//*o", *caps(1, 3), t("airborne"), t("swing"), cast(["uplift_ring"], at="self", origin="feet", level=1))
             .line(0, 5, "occc───|r*o", *caps(1, 3), {}, v(2), cast(["storm_ring"], at="self", origin="feet", level=1)),
     "tap:swing run:30 cast:0 close:airborne tap:swing run:30 cast:2")
wild("wild_woodsmans_chain", "Woodsman's Chain", "A strike's bolt fires a second one off its back, which leaps to whoever is nearest",
     ["axe", "storm"], "head",
     Canvas().line(0, 4, "occc/*o", *caps(2, 3), t("strike"), cast(["arc_bolt"], at="struck", level=2))
             .line(0, 5, "occc──|*o", *caps(2, 3), {}, cast(["relay", "arc_bolt"], at="nearest", level=2)),
     "tap:strike run:30 cast:2 tap:strike run:30 cast:4")

# Staffs
wild("wild_gatling", "Gatling", "Hold the key and voices join one by one: needles, then orbs, then wild bolts, then aimed needles",
     ["staff", "combo"], "shaft",
     Canvas().line(0, 1, ">/┬r┬r┬r┐", {}, t("button"), v(2), v(2), v(2))
             .line(2, 2, "* * * *", faced(cast(["needle"]), "south"), faced(cast(["orb"]), "south"),
                   faced(cast(["wild_bolt"]), "south"), faced(cast(["haste", "true_aim", "needle"]), "south"))
             .line(2, 3, "o o o o"),
     "run:10 cast:0 close:button run:60 cast>=12 open:button run:3 cast>=12 run:20 new:0")
wild("wild_echo_staff", "Echo Staff", "Every orb you cast comes back once on its own, four and a half seconds later",
     ["staff", "frost"], "shaft",
     Canvas().line(0, 1, ">/ir┐", {}, t("button"), v(3), v(9))
             .line(0, 2, "occ─|*o", *caps(1, 2), {}, cast(["orb_fuse", "rime_ring"], level=1))
             .line(0, 3, "occ/*o", *caps(1, 2), t("button"), cast(["orb_fuse", "rime_ring"], level=1)),
     "close:button run:3 open:button run:10 cast:1 run:50 cast:2")
wild("wild_storm_caller", "Storm Caller", "Wet, at night, with an enemy near: the trident calls a leaping bolt on them every second or so",
     ["staff", "storm"], "shaft",
     Canvas().line(1, 0, "┌r┬─────┐", v(2))
             .line(0, 1, ">+─|<    │", {}, v(1), {}, {})
             .line(0, 2, "occccc///|*o", *caps(2, 5), t("wet"), t("night"), t("enemy"), {},
                   cast(["relay", "arc_bolt"], at="nearest", level=2)),
     "run:60 cast:0 close:wet close:night run:60 cast:0 close:enemy run:120 cast>=2")
wild("wild_seeker_bow", "Seeker Bow", "Flip the switch to mark the nearest enemy; while it is marked, the key looses seeking shards",
     ["staff", "bow"], "shaft",
     Canvas().line(0, 1, ">/───┬─*o", {}, t("switch"), cast(["lantern", "whisper"], at="nearest"))
             .line(0, 2, "occc/|*o", *caps(3, 3), t("button"), {}, cast(["true_aim", "seeker", "puncture", "shard"], at="nearest", level=3)),
     "close:button run:20 cast:0 close:switch run:40 cast>=3")

# Shields
wild("wild_grudge", "Grudge", "For two seconds after a blow, raising the shield mirrors shards back at whoever struck",
     ["shield", "defence"], "boss",
     Canvas().line(2, 5, ">/i┐", {}, t("struck"), v(2))
             .line(0, 6, "occc/|*o", *caps(1, 3), t("sneak"), {}, cast(["mirror", "ricochet", "shard"], at="striker", level=1)),
     "close:sneak run:20 cast:0 open:sneak tap:struck run:2 close:sneak run:5 cast>=1")
wild("wild_turtle_clock", "Turtle Clock", "Hide behind the shield and a clock opens a healing ring at your feet every few seconds",
     ["shield", "healing"], "boss",
     Canvas().line(1, 4, "┌r┬──┐", v(6))
             .line(0, 5, ">+─|<", {}, v(1), {}, {}).put(6, 5, "│")
             .line(0, 6, "occc/─|*o", *caps(1, 3), t("sneak"), {}, cast(["balm_ring"], at="self", origin="feet", level=1)),
     "run:80 cast:0 close:sneak run:120 cast>=2")

# Helmets
wild("wild_sonar", "Sonar", "At night with an enemy near, a clock pings the nearest one with a lit whisper; sneak to hush it",
     ["helmet", "utility"], "helm",
     Canvas().line(4, 4, "┌r┬─┐", v(6))
             .line(0, 5, ">///+─|<*", {}, t("night"), t("enemy"), t("sneak", closed=True), v(1), {}, {},
                   faced(cast(["lantern", "whisper"], at="nearest"), "south"))
             .put(8, 6, "o"),
     "close:night close:enemy run:120 cast>=2 close:sneak run:3 cast>=2 run:80 new:0")
wild("wild_ejector_seat", "Ejector Seat", "Hit while nearly dead: a dart throws you skyward, and a ring catches you as you land",
     ["helmet", "travel"], "helm",
     Canvas().line(0, 4, "occ//*o", *caps(1, 2), t("low"), t("struck"), cast(["blink_dart"], at="up", origin="eyes", level=1))
             .line(2, 5, ">/i┐", {}, t("falling"), v(1))
             .line(0, 6, "occ/─|r*o", *caps(1, 2), t("falling", closed=True), {}, v(1), cast(["uplift_ring"], at="self", origin="feet", level=1)),
     "close:low tap:struck run:20 cast:1 close:falling run:20 cast:1 open:falling run:20 cast:2")

# Chestplates
wild("wild_reactor_heart", "Reactor Heart", "Catch fire and count down: embers, a fire wake, three embers, then a blast. Water stops it",
     ["chestplate", "fire"], "chest",
     Canvas().line(0, 2, ">//r┬r─┬r─┬r─┐", {}, t("wet", closed=True), t("burning"), v(2), v(2), v(2), v(2))
             .line(0, 3, "occ─|*o│  │  │", *caps(1, 2), {}, cast(["ember"], level=1))
             .line(0, 4, "oc─────|*o│  │", v(1), {}, cast(["fire_wake", "shard"], level=1))
             .line(0, 5, "oc────────|*o│", v(2), {}, cast(["trident", "ember", "ember", "ember"], level=2))
             .line(0, 6, "oc───────────|*o", v(2), {}, cast(["volatile", "detonation"], at="self", origin="feet", level=2)),
     "close:wet close:burning run:60 cast:0 open:wet run:100 cast>=4")
wild("wild_second_wind", "Second Wind", "Be hit again and again for four and a half seconds and a ring heals you and lifts the crowd off",
     ["chestplate", "healing"], "chest",
     Canvas().line(2, 2, ">/ir┐", {}, t("struck"), v(2), v(9))
             .line(0, 3, "occ───|*o", *caps(2, 2), {}, cast(["balm_ring", "uplift_ring"], at="self", origin="feet", level=2)),
     "tap:struck run:30 cast:0 " + taps("struck", 7, 10) + " cast>=1")

# Leggings
wild("wild_gearbox", "Gearbox", "Sneak to run needles ahead; the switch is a gear stick between a frost wake and a fire wake",
     ["leggings", "frost", "fire"], "legs",
     Canvas().line(0, 0, ">/─┐", {}, t("switch"))
             .line(0, 1, ">/┬|*o", {}, t("sneak"), {}, cast(["frost_wake", "needle"], origin="feet"))
             .line(2, 2, "└|*o", v(1), cast(["fire_wake", "needle"], origin="feet"))
             .line(0, 3, ">/─┘", {}, t("switch", closed=True)),
     "run:20 cast:0 close:sneak run:20 cast>=2 close:switch run:20 cast>=4")
wild("wild_afterburner", "Afterburner", "The longer you creep, the hotter your wake: needles, then fire, then a storm ring at your feet",
     ["leggings", "fire", "storm"], "legs",
     Canvas().line(0, 0, ">/r┬r┬r┐", {}, t("sneak"), v(2), v(4), v(4))
             .line(3, 1, "* *", faced(cast(["haste", "needle"], origin="feet"), "south"), faced(cast(["fire_wake", "needle"], origin="feet"), "south"))
             .put(7, 1, "│").line(3, 2, "o o").put(7, 2, "│")
             .line(0, 3, "occc───|*o", *caps(1, 3), {}, cast(["storm_ring"], at="self", origin="feet", level=1)),
     "close:sneak run:20 cast>=1 run:100 cast>=6")

# Boots
wild("wild_meteor_landing", "Meteor Landing", "Nothing while you fall; the moment you land, a storm ring breaks out under you, three landings",
     ["boots", "storm"], "boots",
     Canvas().line(2, 4, ">/i┐", {}, t("falling"), v(1))
             .line(0, 5, "occc/|r*o", *caps(3, 3), t("falling", closed=True), {}, v(1), cast(["storm_ring"], at="self", origin="feet", level=3)),
     "close:falling run:30 cast:0 open:falling run:20 cast:1 close:falling run:30 open:falling run:20 cast:2")
wild("wild_moon_steps", "Moon Steps", "A double jump that only works under the moon: pull the pin in mid-air at night",
     ["boots", "travel"], "boots",
     Canvas().line(0, 4, "occc///*o", *caps(1, 3), t("night"), t("airborne"), t("pin"), cast(["uplift_ring"], at="self", origin="feet", level=1)),
     "close:airborne tap:pin run:20 cast:0 close:night tap:pin run:20 cast:1")

# Shells
wild("wild_airburst", "Airburst", "A second into its flight it sprays six shards at the nearest enemy, then blasts where it lands",
     ["shell", "grenade"], "shell",
     Canvas().line(2, 3, ">/ir┐", {}, t("thrown"), v(2), v(2))
             .line(0, 4, "oc────|*o", v(2), {}, cast(["hexad", "shard"], at="nearest", level=2))
             .line(0, 5, "oc/*o", v(2), t("landed"), cast(["detonation"], at="self", level=2)),
     "tap:thrown run:40 cast:1 close:landed run:40 cast:2")
wild("wild_patient_mine", "Patient Mine", "It waits for an enemy to linger beside it for a second and a half, and ignores those passing by",
     ["shell", "trap"], "shell",
     Canvas().line(1, 3, ">//r┐", {}, t("landed"), t("enemy"), v(3))
             .line(0, 4, "occ──|*o", *caps(2, 2), {}, cast(["volatile", "detonation"], at="nearest", level=2)),
     "close:landed close:enemy run:10 open:enemy run:5 close:enemy run:10 cast:0 run:15 cast>=1")
wild("wild_hot_potato", "Hot Potato", "Pull the pin and you have four seconds: thrown or not, it goes off",
     ["shell", "grenade"], "shell",
     Canvas().line(1, 3, ">/r┐", {}, t("pin", closed=True), v(8))
             .line(0, 4, "oc──|*o", v(2), {}, cast(["weight", "volatile", "detonation"], at="self", level=2)),
     "close:pin run:100 cast:0 open:pin run:30 cast:0 run:20 cast:1")

# Slabs
wild("wild_red_light_green_light", "Red Light, Green Light", "A clock flips the slab red and green: step on it on red and it blows; on green, it heals",
     ["slab", "trap", "logic-game"], "slab",
     Canvas().line(1, 1, "┌r┬i┐", v(6), v(2))
             .line(0, 2, ">+─|<│", {}, v(1), {}, {})
             .line(5, 3, "├────┐")
             .line(2, 4, ">+─|<", {}, {}, {}, {}).put(10, 4, "│").put(3, 5, "│").put(10, 5, "│")
             .put(3, 6, "│").line(6, 6, "occ/|*o", *caps(1, 2), t("stepped"), {}, cast(["detonation"], at="self", level=1))
             .line(3, 7, "└──┐")
             .line(0, 8, "occc/─|*o", *caps(1, 3), t("stepped"), {}, cast(["balm_ring"], at="self", level=1)),
     "run:40 cast:0 close:stepped run:200 cast>=4")
wild("wild_combination_lock", "Combination Lock", "Step on, off and on again within two seconds and it lifts you; walking over does nothing",
     ["slab", "secret"], "slab",
     Canvas().line(0, 6, ">/i/i┐", {}, t("stepped"), v(2), t("stepped", closed=True), v(1))
             .line(0, 7, "occc/|r*o", *caps(1, 3), t("stepped"), {}, v(1), cast(["uplift_ring"], at="self", level=1)),
     "close:stepped run:40 cast:0 open:stepped run:10 cast:0 close:stepped run:40 cast:1 open:stepped run:100 close:stepped run:20 new:0")
wild("wild_lever_turret", "Lever Turret", "A floor turret on a lever: while it is powered, a seeking shard a second at the nearest enemy",
     ["slab", "turret"], "slab",
     Canvas().line(1, 0, "┌r┬──────┐", v(2))
             .line(0, 1, ">+─|<", {}, v(1), {}, {}).put(10, 1, "│")
             .line(0, 2, "occcc//───|*o", *caps(2, 4), t("powered"), t("enemy"), {},
                   cast(["seeker", "true_aim", "puncture", "shard"], at="nearest", level=2)),
     "close:enemy run:40 cast:0 close:powered run:80 cast>=2")

# Charms
wild("wild_gamblers_die", "Gambler's Die", "Every blow you take is answered at the striker by something at random",
     ["charm", "chaos"], "charm",
     Canvas().line(0, 4, "occcc/*o", *caps(1, 4), t("struck"), cast(["wild_verse", "blind_draw", "wild_bolt"], at="striker", level=1)),
     "tap:struck run:20 cast:1 tap:struck run:20 cast:2")
wild("wild_phoenix_feather", "Phoenix Feather", "Stay nearly dead for two whole seconds and a ring heals you and lifts what is round you",
     ["charm", "healing"], "charm",
     Canvas().line(1, 3, ">/r┐", {}, t("low"), v(4))
             .line(0, 4, "occ─|*o", *caps(2, 2), {}, cast(["balm_ring", "uplift_ring"], at="self", origin="feet", level=2)),
     "close:low run:10 open:low run:10 close:low run:15 cast:0 run:10 cast>=1")

# Machine cores
wild("wild_flak_battery", "Flak Battery", "In a turret: free needles at its target, and blasts only while its network can pay for them",
     ["core", "turret"], "core",
     Canvas().line(0, 5, ">/*o", {}, t("sighted"), cast(["needle"], at="nearest"))
             .line(0, 6, "occcc//*o", *caps(2, 4), t("fed"), t("sighted"), cast(["volatile", "detonation"], at="nearest", level=2)),
     "close:sighted run:20 cast>=2 close:fed run:30 cast>=5")
wild("wild_morse_beacon", "Morse Beacon", "In a relay: one pulse in plays a dot, a dot and a dash out of its front",
     ["core", "relay"], "core",
     Canvas().line(2, 5, "┌iro", v(2), v(3))
             .line(0, 6, ">/┼io", {}, t("powered"), v(1))
             .line(2, 7, "└iro", v(3), v(6)),
     "tap:powered run:60 cast:0")
wild("wild_tripwire_handshake", "Tripwire Handshake", "In a turret beside a Watcher relay: it fires only when the relay ahead of it sees the target too",
     ["core", "turret"], "core",
     Canvas().line(0, 6, "occcc//*o", *caps(2, 4), t("powered"), t("sighted"), cast(["relay", "arc_bolt"], at="nearest", level=2)),
     "close:sighted run:20 cast:0 close:powered run:20 cast>=1")

# ---------------------------------------------------------------- start here: one idea each

ROW = ["", ""]  # a blade's middle row is its widest
example("start_01_first_light", "First Light", "Charge runs from a source to an end and lights the word between them",
        ["start-here", "sword"], "blade", ROW + [">───LIGHT───o"], [{}], "run:10 cast:0")
example("start_02_a_contact", "A Contact", "Hold the inscription key (N) and the word lights: a contact closes the line",
        ["start-here", "sword"], "blade", ROW + [">─/─LIT─o"], [{}, t("button")], "run:10 cast:0")
example("start_03_first_spell", "First Spell", "Hold the key and a level 0 caster fires needles for as long as charge reaches it",
        ["start-here", "sword"], "blade", ROW + [">─/─*─o"], [{}, t("button"), cast(["needle"])],
        "run:10 cast:0 close:button run:20 cast>=2")
example("start_04_one_slot", "One Slot", "A capacitor holds one slot of I: a press sends it to the caster, and then it is spent",
        ["start-here", "sword"], "blade", ROW + ["o─c─/─*─o"], [v(1), t("button"), cast(["shard"], level=1)],
        "run:10 cast:0 close:button run:4 open:button run:40 cast:1 close:button run:4 open:button run:40 cast:1")
example("start_05_a_battery", "A Battery", "Capacitors side by side are a battery: three slots of II, a bolt a press",
        ["start-here", "sword"], "blade", ROW + ["o─ccc─/─*─o"], caps(2, 3) + [t("button"), cast(["arc_bolt"], level=2)],
        "close:button run:4 open:button run:40 new:1 close:button run:4 open:button run:40 new:1 "
        "close:button run:4 open:button run:40 new:1 close:button run:4 open:button run:40 new:0")
example("start_06_a_delay", "A Delay", "A resistor waits: hold the key a second before the needles start",
        ["start-here", "sword"], "blade", ROW + [">─/─r─*─o"], [{}, t("button"), v(2), cast(["needle"])],
        "close:button run:8 cast:0 run:30 cast>=1")
example("start_07_holding_on", "Holding On", "An inductor keeps charge going after the contact opens: one swing, two seconds of needles",
        ["start-here", "sword"], "blade", ROW + [">─/─i─*─o"], [{}, t("swing"), v(2), cast(["needle"])],
        "run:10 cast:0 tap:swing run:30 cast>=2")
example("start_08_a_gate", "A Gate", "A gap passes slots only while its other line is live: sneak, and both slots go",
        ["start-here", "sword"], "blade", ["", "  >─/─┐", "o─cc──|─*─o"],
        [{}, t("sneak")] + caps(1, 2) + [{}, cast(["shard"], level=1)],
        "run:20 cast:0 close:sneak run:40 cast:2")

# ---------------------------------------------------------------- logic

example("logic_and", "Both At Once", "Two contacts in a row are AND: swings fire only while you sneak",
        ["logic", "sword"], "blade", ROW + [">─/─/─*─o"], [{}, t("sneak"), t("swing"), cast(["haste", "true_aim", "needle"])],
        "tap:swing run:10 cast:0 close:sneak tap:swing run:10 cast>=1")
example("logic_or", "Either Will Do", "Two lines into one are OR: a swing or a blow taken, and a needle flies",
        ["logic", "sword"], "blade", ["", ">─/─┐", "    ├─*─o", ">─/─┘"],
        [{}, t("swing"), cast(["needle"]), {}, t("struck")],
        "run:10 cast:0 tap:swing run:10 cast>=1 tap:struck run:10 new>=1")
example("logic_not", "Unless", "A contact cut closed opens when its reason is true: swings fire, unless you sneak",
        ["logic", "sword"], "blade", ROW + [">─/─/─*─o"], [{}, t("swing"), t("sneak", closed=True), cast(["needle"])],
        "tap:swing run:10 cast>=1 close:sneak tap:swing run:10 new:0")
example("logic_clock", "Ticker", "A loop through a delay is a clock: rime every few seconds with nobody near",
        ["logic", "slab", "frost"], "slab",
        ["", "", "   ┌─r─┬──┐", "   │   │  │", ">──+───|< │", "          │", "          │", "o─cccccc──|─*─o"],
        [v(6), {}, v(1), {}, {}] + caps(1, 6) + [{}, cast(["rime_ring"], at="up", level=1)],
        "run:200 cast>=3")

# ---------------------------------------------------------------- weapons

example("ember_slash", "Ember Slash", "Every swing throws a spray of embers, three swings to a charge",
        ["weapon", "sword", "fire"], "blade", ROW + ["o─ccc─/─EMBER─*─o"], caps(1, 3) + [t("swing"), cast(["ember"], level=1)],
        "tap:swing run:40 cast:1 tap:swing run:40 cast:2")
example("thunder_edge", "Thunder Edge", "Whatever the blade strikes is struck again by a keen bolt",
        ["weapon", "sword", "storm"], "blade", ROW + ["o─ccc─/HIT─*─o"], caps(2, 3) + [t("strike"), cast(["keen_edge", "arc_bolt"], at="struck", level=2)],
        "run:10 cast:0 tap:strike run:40 cast:1")
example("riposte", "Riposte", "Take a blow and a shard answers whoever gave it, four times",
        ["weapon", "sword", "defence"], "blade", ROW + ["o─cccc─/─*─o"], caps(1, 4) + [t("struck"), cast(["shard"], at="striker", level=1)],
        "tap:struck run:40 cast:1 tap:struck run:40 cast:2")
example("executioner", "Executioner", "When you are nearly done, every strike throws a heavy, keen shard",
        ["weapon", "sword"], "blade", ROW + ["o─cc─/─/─*─o"], caps(2, 2) + [t("low"), t("strike"), cast(["ballast", "keen_edge", "shard"], at="struck", level=2)],
        "tap:strike run:40 cast:0 close:low tap:strike run:40 cast:1")
HEAD = ["", "", "", ""]
example("splitting_maul", "Splitting Maul", "Each blow sends a fan of three needles into what it hit",
        ["weapon", "axe"], "head", HEAD + ["o─ccc─/─*─o"], caps(1, 3) + [t("strike"), cast(["trident", "needle", "needle", "needle"], at="struck", level=1)],
        "tap:strike run:40 cast:1")
example("shockwave", "Shockwave", "Swing while in the air and a storm ring breaks out at your feet",
        ["weapon", "axe", "storm"], "head", HEAD + ["o─cc─/─/─*─o"], caps(1, 2) + [t("airborne"), t("swing"), cast(["storm_ring"], at="self", origin="feet", level=1)],
        "tap:swing run:30 cast:0 close:airborne tap:swing run:30 cast:1")
example("blink_staff", "Blink Staff", "Press the key and a dart carries you to wherever it lands, three times",
        ["weapon", "staff", "travel"], "shaft", ROW + ["o─ccc─/─BLINK─*─o"], caps(1, 3) + [t("button"), cast(["blink_dart"], origin="eyes", level=1)],
        "close:button run:4 open:button run:40 cast:1")
example("rime_staff", "Rime Staff", "An orb that bursts into a ring of rime partway along its flight",
        ["weapon", "staff", "frost"], "shaft", ROW + ["o─ccc─/─RIME─*─o"], caps(1, 3) + [t("button"), cast(["orb_fuse", "rime_ring"], level=1)],
        "close:button run:4 open:button run:40 cast:1")
example("void_staff", "Void Staff", "Two presses, two pits that drag everything near them in",
        ["weapon", "staff", "void"], "shaft", ROW + ["o─cc─/─VOID─*─o"], caps(2, 2) + [t("button"), cast(["void_pit"], level=2)],
        "close:button run:4 open:button run:40 cast:1 close:button run:4 open:button run:40 cast:2")
example("mending_staff", "Mending Staff", "Press the key for a ring at your feet that heals everyone standing in it",
        ["weapon", "staff", "healing"], "shaft", ROW + ["o─ccc─/─MEND─*─o"], caps(1, 3) + [t("button"), cast(["balm_ring"], at="self", origin="feet", level=1)],
        "close:button run:4 open:button run:40 cast:1")

# ---------------------------------------------------------------- shields: a shield carries one caster of I

BOSS = ["", "", "", "", "", ""]
example("frost_rim", "Frost Rim", "A blow on the shield sets a ring of rime round you, three times",
        ["shield", "frost", "defence"], "boss", BOSS + ["o─ccc─/─*─o"], caps(1, 3) + [t("struck"), cast(["rime_ring"], at="self", level=1)],
        "tap:struck run:40 cast:1")
example("thorn_boss", "Thorn Boss", "Every blow taken is answered by a keen needle, for as long as you hold it",
        ["shield", "defence"], "boss", BOSS + [">─/─*─o"], [{}, t("struck"), cast(["keen_edge", "needle"], at="striker")],
        "run:10 cast:0 tap:struck run:20 cast>=1")
example("last_stand", "Last Stand", "Struck while nearly done, and a healing ring opens at your feet",
        ["shield", "healing"], "boss", BOSS + ["o─ccc─/─/─*─o"], caps(1, 3) + [t("low"), t("struck"), cast(["balm_ring"], at="self", origin="feet", level=1)],
        "tap:struck run:40 cast:0 close:low tap:struck run:40 cast:1")
example("heave", "Heave", "Take a blow while sneaking and everything round you is lifted off the ground",
        ["shield", "defence"], "boss", BOSS + ["o─cc─/─/─*─o"], caps(1, 2) + [t("sneak"), t("struck"), cast(["uplift_ring"], at="self", origin="feet", level=1)],
        "tap:struck run:40 cast:0 close:sneak tap:struck run:40 cast:1")

# ---------------------------------------------------------------- armour: helmet

HELM = ["", "", "", ""]
example("night_lamp", "Night Lamp", "After dark, hold the key and glowing orbs light up wherever you look",
        ["armour", "helmet", "utility"], "helm", HELM + [">─/─/─*─o"], [{}, t("night"), t("button"), cast(["lantern", "orb"], origin="eyes")],
        "close:button run:20 cast:0 close:night run:20 cast>=1")
example("warning_flare", "Warning Flare", "When an enemy comes near, two glowing flares go up over your head",
        ["armour", "helmet", "utility"], "helm", HELM + ["o─cc─/─*─o"], caps(1, 2) + [t("enemy"), cast(["lantern", "endurance", "orb"], at="up", origin="eyes", level=1)],
        "run:20 cast:0 close:enemy run:60 cast:2")
example("seeing_eye", "Seeing Eye", "Hold the key and glowing needles find the nearest enemy and light it up",
        ["armour", "helmet"], "helm", HELM + [">─/─*─o"], [{}, t("button"), cast(["lantern", "needle"], at="nearest", origin="eyes")],
        "run:10 cast:0 close:button run:20 cast>=2")
example("crown_of_frost", "Crown of Frost", "Sneak and three rings of rime freeze whatever is round you",
        ["armour", "helmet", "frost"], "helm", HELM + ["o─ccc─/─*─o"], caps(1, 3) + [t("sneak"), cast(["rime_ring"], at="self", origin="feet", level=1)],
        "run:20 cast:0 close:sneak run:80 cast:3")

# ---------------------------------------------------------------- armour: chest

CHEST = ["", "", "", "", ""]
example("frost_shell", "Frost Shell", "Every blow you take sets a ring of rime round you, four times",
        ["armour", "chestplate", "frost", "defence"], "chest", CHEST + ["o─cccc─/─*─o"], caps(1, 4) + [t("struck"), cast(["rime_ring"], at="self", origin="feet", level=1)],
        "tap:struck run:40 cast:1 tap:struck run:40 cast:2")
example("storm_skin", "Storm Skin", "Every blow you take shocks everything round you, three times",
        ["armour", "chestplate", "storm", "defence"], "chest", CHEST + ["o─ccc─/─*─o"], caps(2, 3) + [t("struck"), cast(["storm_ring"], at="self", origin="feet", level=2)],
        "tap:struck run:40 cast:1")
example("douse", "Douse", "Catch fire and a pool of water spills round you to put it out",
        ["armour", "chestplate", "water", "utility"], "chest", CHEST + ["o─cc─/─*─o"], caps(1, 2) + [t("burning"), cast(["sea_water"], at="self", origin="feet", level=1)],
        "run:20 cast:0 close:burning run:4 open:burning run:40 cast:1")
example("escape_hatch", "Escape Hatch", "Struck while nearly done, and a dart carries you away where you look",
        ["armour", "chestplate", "travel"], "chest", CHEST + ["o─cc─/─/─*─o"], caps(1, 2) + [t("low"), t("struck"), cast(["blink_dart"], origin="eyes", level=1)],
        "tap:struck run:40 cast:0 close:low tap:struck run:40 cast:1")

# ---------------------------------------------------------------- armour: legs (row 2 is a whole row)

LEGS = ["", ""]
example("dash", "Dash", "Press the key and a fast dart carries you where you look, three times",
        ["armour", "leggings", "travel"], "legs", LEGS + ["o─ccc─/─*─o"], caps(1, 3) + [t("button"), cast(["haste", "blink_dart"], origin="eyes", level=1)],
        "close:button run:4 open:button run:40 cast:1")
example("frost_trail", "Frost Trail", "While you sneak, needles run ahead of you leaving frost that slows",
        ["armour", "leggings", "frost"], "legs", LEGS + [">─/─*─o"], [{}, t("sneak"), cast(["frost_wake", "needle"], origin="feet")],
        "run:10 cast:0 close:sneak run:20 cast>=2")
example("updraft", "Updraft", "Sneak in mid-air and a ring lifts everything round you, you included",
        ["armour", "leggings", "travel"], "legs", LEGS + ["o─cc/─/─*─o"], caps(1, 2) + [t("airborne"), t("sneak"), cast(["uplift_ring"], at="self", origin="feet", level=1)],
        "close:sneak run:20 cast:0 close:airborne run:40 cast>=1")
example("ember_wake", "Ember Wake", "Flip the switch and needles run out ahead of you, setting alight what they pass",
        ["armour", "leggings", "fire"], "legs", LEGS + [">─/─*─o"], [{}, t("switch"), cast(["fire_wake", "needle"], origin="feet")],
        "run:10 cast:0 close:switch run:20 cast>=2")

# ---------------------------------------------------------------- armour: boots (rows 4 to 6 are whole)

BOOTS = ["", "", "", "", ""]
example("soft_landing", "Soft Landing", "Falling, and a ring at your feet holds you up off the ground",
        ["armour", "boots", "travel"], "boots", BOOTS + ["o─cc─/─*─o"], caps(1, 2) + [t("falling"), cast(["uplift_ring"], at="self", origin="feet", level=1)],
        "run:20 cast:0 close:falling run:40 cast>=1")
example("frost_walk", "Frost Walk", "Get wet and everything round you turns to ice, water included",
        ["armour", "boots", "frost", "utility"], "boots", BOOTS + ["o─ccc─/─*─o"], caps(1, 3) + [t("wet"), cast(["touch_ice"], at="self", origin="feet", level=1)],
        "run:20 cast:0 close:wet run:4 open:wet run:40 cast:1")
example("second_step", "Second Step", "In mid-air, press the key and a dart carries you up, three times",
        ["armour", "boots", "travel"], "boots", BOOTS + ["o─ccc/─/─*─o"], caps(1, 3) + [t("airborne"), t("button"), cast(["blink_dart"], at="up", origin="eyes", level=1)],
        "close:button run:4 open:button run:40 cast:0 close:airborne close:button run:4 open:button run:40 cast:1")
example("stomp", "Stomp", "Sneak as you fall and a storm ring breaks out where you come down",
        ["armour", "boots", "storm"], "boots", BOOTS + ["o─cc─/─/─*─o"], caps(2, 2) + [t("falling"), t("sneak"), cast(["storm_ring"], at="self", origin="feet", level=2)],
        "close:falling run:20 cast:0 close:sneak run:4 open:sneak run:40 cast:1")

# ---------------------------------------------------------------- shells, slabs and charms

SHELL = ["", "", "", ""]
example("shard_bomb", "Shard Bomb", "Throw it, and where it lands it fires three shards at whoever is nearest",
        ["shell", "grenade"], "shell", SHELL + ["o─c─/─*─o"], [v(2), t("landed"), cast(["trident", "shard", "shard", "shard"], at="nearest", level=2)],
        "run:20 cast:0 close:landed run:40 cast:1")
example("frost_bomb", "Frost Bomb", "Throw it, and where it lands two rings of rime freeze the ground",
        ["shell", "grenade", "frost"], "shell", SHELL + ["o─cc─/─*─o"], caps(1, 2) + [t("landed"), cast(["rime_ring"], at="self", level=1)],
        "run:20 cast:0 close:landed run:60 cast:2")
example("menders_flask", "Mender's Flask", "Throw it to your friends: where it lands a ring heals whoever stands in it",
        ["shell", "healing"], "shell", SHELL + ["o─cc─/─*─o"], caps(1, 2) + [t("landed"), cast(["balm_ring"], at="self", level=1)],
        "run:20 cast:0 close:landed run:60 cast:2")
SLAB = ["", "", "", "", "", "", ""]
example("pressure_mine", "Pressure Mine", "Set it down; whatever steps on it sets off an explosion, twice",
        ["slab", "trap"], "slab", SLAB + ["o─cc─/─*─o"], caps(1, 2) + [t("stepped"), cast(["detonation"], at="self", level=1)],
        "run:20 cast:0 close:stepped run:4 open:stepped run:40 cast:1")
example("healing_pad", "Healing Pad", "Stand on it and a ring of healing opens round it, three times",
        ["slab", "healing"], "slab", SLAB + ["o─ccc─/─*─o"], caps(1, 3) + [t("stepped"), cast(["balm_ring"], at="self", level=1)],
        "run:20 cast:0 close:stepped run:4 open:stepped run:40 cast:1")
example("sentry", "Sentry", "Set it down and it fires needles at the nearest enemy while one is near",
        ["slab", "turret"], "slab", SLAB + [">─/─*─o"], [{}, t("enemy"), cast(["needle"], at="nearest")],
        "run:10 cast:0 close:enemy run:20 cast>=2")
CHARM = ["", "", "", ""]
example("pocket_ward", "Pocket Ward", "Carry it; a blow taken sets a ring of rime round you, three times",
        ["charm", "frost", "defence"], "charm", CHARM + ["o─ccc/─*o"], caps(1, 3) + [t("struck"), cast(["rime_ring"], at="self", origin="feet", level=1)],
        "tap:struck run:40 cast:1")
example("lucky_coin", "Lucky Coin", "Carry it; when you are nearly done, two healing rings open at your feet",
        ["charm", "healing"], "charm", CHARM + ["o─cc/─*─o"], caps(2, 2) + [t("low"), cast(["balm_ring"], at="self", origin="feet", level=2)],
        "run:20 cast:0 close:low run:60 cast:2")

# ---------------------------------------------------------------- machine cores: put into an Arcane Turret or an Arcane Relay

CORE = ["", "", "", "", "", ""]
example("turret_sentry", "Sentry Core", "In a turret: free needles at whatever it has in its sights, and no mana spent",
        ["core", "turret"], "core", CORE + [">─/─*─o"], [{}, t("sighted"), cast(["needle"], at="nearest")],
        "run:10 cast:0 close:sighted run:20 cast>=2")
example("turret_volley", "Volley Core", "In a turret: three shards at a time at its target, fed from the cells it is joined to",
        ["core", "turret"], "core", CORE + ["o─ccc─/─*─o"], caps(2, 3) + [t("sighted"), cast(["trident", "shard", "shard", "shard"], at="nearest", level=2)],
        "run:20 cast:0 close:sighted run:60 cast>=1")
example("turret_night_watch", "Night Watch", "In a turret: rings of rime round what it sees, but only at night",
        ["core", "turret", "frost"], "core", CORE + ["o─cc─/─/─*─o"], caps(1, 2) + [t("night"), t("sighted"), cast(["rime_ring"], at="nearest", level=1)],
        "close:sighted run:20 cast:0 close:night run:40 cast>=1")
example("turret_thrifty", "Thrifty Volley", "In a turret: bolts at its target only while its network still holds a slot of mana",
        ["core", "turret", "storm"], "core", CORE + ["o─cc─/─/─*─o"], caps(2, 2) + [t("fed"), t("sighted"), cast(["arc_bolt"], at="nearest", level=2)],
        "close:sighted run:20 cast:0 close:fed run:40 cast>=1")
example("relay_repeater", "Repeater", "In a relay: a signal at its back comes out of its front",
        ["core", "logic", "relay"], "core", CORE + [">─/─o"], [{}, t("powered")],
        "run:10 cast:0 close:powered run:10 cast:0")
example("relay_inverter", "Inverter", "In a relay: a signal out of its front only while none comes in",
        ["core", "logic", "relay"], "core", CORE + [">─/─o"], [{}, t("powered", closed=True)],
        "run:10 cast:0 close:powered run:10 cast:0")
example("relay_pulse_stretcher", "Pulse Stretcher", "In a relay: a moment's signal in holds its front on for several seconds",
        ["core", "logic", "relay"], "core", CORE + [">─/─i─o"], [{}, t("powered"), v(3)],
        "tap:powered run:40 cast:0")
example("relay_watcher", "Watcher", "In a relay: a signal out of its front while an enemy is in sight of it",
        ["core", "logic", "relay"], "core", CORE + [">─/─o"], [{}, t("sighted")],
        "run:10 cast:0 close:sighted run:10 cast:0")

# ---------------------------------------------------------------- forge runes: a forged weapon's own runes, rewired
# These fit only a forged weapon: laid on one, their runes are matched to the runes it was forged with, and
# handed over as their own item, the weapon is forged from the plate. The hilt (the grade) starts the line.

FORGED = ["forge-runes", "sword"]
example("runes_01_sneak_reach", "Sneak Reach", "A second Reach behind a sneak contact: the slash reaches further while you sneak",
        FORGED, "blade", ROW + ["####/#o"],
        [rn("high"), rn("fire"), rn("slash"), rn("reach"), t("sneak"), rn("reach")], "run:10 cast:0")
example("runes_02_night_fire", "Night Fire", "The element sits behind a night contact: by day the forged swing does not come",
        FORGED, "blade", ROW + ["#/##o"], [rn("high"), t("night"), rn("fire"), rn("slash")], "run:10 cast:0")
example("runes_03_grounded_thrust", "Grounded Thrust", "A Thrust follows the Slash as a second step only while your feet are on the ground",
        FORGED, "blade", ROW + ["###/#o"],
        [rn("high"), rn("fire"), rn("slash"), t("airborne", closed=True), rn("thrust")], "run:10 cast:0")
example("runes_04_needle_on_landing", "Needle on Landing", "A trigger after the last form: each slash that lands fires the caster behind it",
        FORGED, "blade", ROW + ["####*o"],
        [rn("high"), rn("fire"), rn("slash"), rn("trigger"), cast(["needle"])], "run:10 cast:0")
example("runes_05_heavy_in_the_air", "Heavy in the Air", "On an axe: the Heavy temper is reached only while you are in the air",
        ["forge-runes", "axe"], "head", ["", "", "", ""] + ["###/#o"],
        [rn("high"), rn("terra"), rn("cleave"), t("airborne"), rn("heavy")], "run:10 cast:0")

# ---------------------------------------------------------------- the presets, read out of Preset.java

PRESET_TAGS = {
    "spark_edge": ["weapon", "sword"], "banked_edge": ["weapon", "sword", "storm"], "fellers_echo": ["weapon", "axe", "storm"],
    "seeking_staff": ["weapon", "staff"], "last_door": ["armour", "chestplate", "healing"], "ring_of_answer": ["shield", "defence"],
    "slow_fruit": ["shell", "grenade"], "metronome": ["slab", "frost"], "cold_step": ["armour", "boots", "frost"],
    "stepping_stone": ["charm", "travel"], "kept_glint": ["weapon", "staff", "skill"],
}
PRESET_CHECKS = {
    "spark_edge": "run:20 cast:0 tap:swing run:20 cast:1",
    "banked_edge": "run:20 cast:0 close:switch run:60 cast:3",
    "fellers_echo": "tap:strike run:40 cast:1 tap:strike run:40 cast:2 tap:strike run:40 cast:2",
    "seeking_staff": "run:20 cast:0 close:button run:60 cast>=8",
    "last_door": "close:low run:100 open:low run:20 close:low run:100 cast:1",
    "ring_of_answer": "tap:struck run:40 cast:1 tap:struck run:40 cast:2 tap:struck run:40 cast:3 tap:struck run:40 cast:3",
    "slow_fruit": "close:pin run:60 cast:0 close:button open:pin run:60 cast:0 open:button run:100 cast:1",
    "metronome": "run:100 cast:0 close:stepped run:200 cast>=3",
    "cold_step": "close:sneak run:60 cast:0 close:enemy run:120 cast:2",
    "stepping_stone": "run:20 close:button run:4 open:button run:40 cast:1 close:button run:4 open:button run:40 cast:2",
    "kept_glint": "run:20 cast:0 close:button run:200 cast:4",
}


def catalogue(documents):
    """A page a person can read: every example, what it is cut into, what sets it off and what it does."""
    groups = {}
    for key, document in documents:
        tags = document["tags"]
        group = ("Wild circuits" if "wild" in tags else "Start here" if "start-here" in tags else "Logic" if "logic" in tags
                 else "Forge runes" if "forge-runes" in tags else document["plate"])
        groups.setdefault(group, []).append((key, document))
    order = ["Wild circuits", "Start here", "Logic"] + (["Forge runes"] if "Forge runes" in groups else []) + [plate for plate in ITEMS if plate in groups]
    titles = {"blade": "Swords", "head": "Axes", "shaft": "Staffs", "boss": "Shields", "helm": "Helmets",
              "chest": "Chestplates", "legs": "Leggings", "boots": "Boots", "shell": "Shells (thrown)",
              "slab": "Slabs (set down)", "charm": "Charms (carried)",
              "core": "Machine cores (turrets and relays)",
              "Forge runes": "Forge runes (forged weapons only: matched to the weapon's own runes)"}
    lines = ["# Inscription examples", "",
             "Every design the mod ships, written by `scripts/inscription-examples.py`. Open the Inscription Table,",
             "press **Designs**, and pick one to lay it on the table; or `/magical inscription example <key>` (operators),",
             "or take it ready-cut from the **Inscription Examples** creative tab. The inscription key is **N**.", "",
             "Arcane Engineering is by Gorilla of Destiny (@gorillaofdestiny_dnd); every design here is ours.", ""]
    for group in order:
        lines += [f"## {titles.get(group, group)}", "", "| Example | Key | On | When | What it does |", "|---|---|---|---|---|"]
        for key, document in sorted(groups[group], key=lambda kd: kd[0]):
            triggers = sorted({TRIGGER_WORDS[part["trigger"]] for part in document.get("parts", []) if "trigger" in part})
            when = " + ".join(triggers) if triggers else "always"
            lines.append(f"| {document['name']} | `{key}` | {ITEMS[document['plate']]} | {when} | {document['about']} |")
        lines.append("")
    with open(CATALOGUE, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")


def presets():
    source = open(PRESETS, encoding="utf-8").read()
    lang = json.load(open(LANG, encoding="utf-8"))
    for name, text in re.findall(r'\n    ([A-Z_]+)\("""(.*?)"""\)', source, re.S):
        key = name.lower()
        document = json.loads(text)
        out = {"magical_inscription": document.pop("magical_inscription"), "name": document.pop("name"),
               "about": lang["inscription.magical.preset." + key], "tags": PRESET_TAGS[key], "check": PRESET_CHECKS[key]}
        out.update(document)
        write(key, out)
        yield key, out


def main():
    os.makedirs(OUT, exist_ok=True)
    for name in os.listdir(OUT):
        if name.endswith(".json"):
            os.remove(os.path.join(OUT, name))
    documents = []
    for key, name, about, tags, plate, rows, parts, check in EXAMPLES:
        if len(about) > 96:
            raise SystemExit(f"{key}: about is {len(about)} characters")
        document = {"magical_inscription": 1, "name": name, "about": about, "tags": tags, "check": check,
                    "plate": plate, "rows": rows, "parts": placed(rows, parts)}
        write(key, document)
        documents.append((key, document))
    shipped = list(presets())
    catalogue(documents + shipped)
    print(f"{len(EXAMPLES)} examples and {len(shipped)} presets written to {OUT}, and {CATALOGUE}")


if __name__ == "__main__":
    main()
