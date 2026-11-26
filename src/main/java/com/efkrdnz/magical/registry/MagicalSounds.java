package com.efkrdnz.magical.registry;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.SpaceRuleChange;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's own sound events: the boss theme and the rule flash's cues. Everything else in the
 * mod plays vanilla {@code SoundEvents}. {@code MagicalSoundsAssetsTest} checks each holder has
 * its sounds.json entry and its file.
 */
public final class MagicalSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, MagicalMod.MODID);

    /** The rule flash's stamp: every accepted rule opens with it, before the kind's own cue. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RULE_STAMP = rule("stamp");
    public static final DeferredHolder<SoundEvent, SoundEvent> RULE_RAISE = rule("raise");
    public static final DeferredHolder<SoundEvent, SoundEvent> RULE_LOWER = rule("lower");
    public static final DeferredHolder<SoundEvent, SoundEvent> RULE_ZERO = rule("zero");
    public static final DeferredHolder<SoundEvent, SoundEvent> RULE_FLIP = rule("flip");
    public static final DeferredHolder<SoundEvent, SoundEvent> RULE_LOCK = rule("lock");
    public static final DeferredHolder<SoundEvent, SoundEvent> RULE_SURGE = rule("surge");
    public static final DeferredHolder<SoundEvent, SoundEvent> RULE_AIM = rule("aim");
    public static final DeferredHolder<SoundEvent, SoundEvent> RULE_RESTORE = rule("restore");

    /** The reveal on the creator screen when a fusion lands; on the UI channel like the rule cues. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CREATION =
            SOUNDS.register("creator.creation", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "creator.creation")));

    /**
     * The Supreme Deity's theme, played for the domain half of the encounter.
     *
     * <p>Variable range rather than fixed: music is played non-positionally through the music
     * manager, so an attenuation distance is never consulted, and a variable-range event is what
     * every vanilla music track uses.
     */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_SUPREME_DEITY =
            SOUNDS.register("music.supreme_deity", () -> SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "music.supreme_deity")));

    /**
     * The Riff's sixteen voices, synthesized by {@code scripts/synth-instruments.py} and named as the
     * note block names its instruments. Each is one note at its centre pitch, shifted by the game.
     */
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_HARP = note("harp");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_BASEDRUM = note("basedrum");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_SNARE = note("snare");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_HAT = note("hat");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_BASS = note("bass");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_FLUTE = note("flute");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_BELL = note("bell");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_GUITAR = note("guitar");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_CHIME = note("chime");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_XYLOPHONE = note("xylophone");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_IRON_XYLOPHONE = note("iron_xylophone");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_COW_BELL = note("cow_bell");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_DIDGERIDOO = note("didgeridoo");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_BIT = note("bit");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_BANJO = note("banjo");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOTE_PLING = note("pling");

    /** The Song's kit: three drums, a bass and a lead, on the record channel like a jukebox. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SONG_KICK = song("kick");
    public static final DeferredHolder<SoundEvent, SoundEvent> SONG_SNARE = song("snare");
    public static final DeferredHolder<SoundEvent, SoundEvent> SONG_HAT = song("hat");
    public static final DeferredHolder<SoundEvent, SoundEvent> SONG_BASS = song("bass");
    public static final DeferredHolder<SoundEvent, SoundEvent> SONG_LEAD = song("lead");

    /** The Inscription Table and what is cut at it, synthesized by {@code scripts/synth-inscription.py}. */
    public static final DeferredHolder<SoundEvent, SoundEvent> INSCRIPTION_CUT = inscription("cut");
    public static final DeferredHolder<SoundEvent, SoundEvent> INSCRIPTION_SCRAPE = inscription("scrape");
    public static final DeferredHolder<SoundEvent, SoundEvent> INSCRIPTION_ENGRAVED = inscription("engraved");
    public static final DeferredHolder<SoundEvent, SoundEvent> INSCRIPTION_SLOT = inscription("slot");
    public static final DeferredHolder<SoundEvent, SoundEvent> INSCRIPTION_CAST = inscription("cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> INSCRIPTION_WORD = inscription("word");
    public static final DeferredHolder<SoundEvent, SoundEvent> INSCRIPTION_POUR = inscription("pour");
    public static final DeferredHolder<SoundEvent, SoundEvent> INSCRIPTION_FULL = inscription("full");
    public static final DeferredHolder<SoundEvent, SoundEvent> INSCRIPTION_SWITCH = inscription("switch");
    public static final DeferredHolder<SoundEvent, SoundEvent> INSCRIPTION_FIZZLE = inscription("fizzle");
    public static final DeferredHolder<SoundEvent, SoundEvent> INSCRIPTION_BURST = inscription("burst");

    /** The Telekinesis hand, synthesized by {@code scripts/synth-kinesis.py}. */
    public static final DeferredHolder<SoundEvent, SoundEvent> KINESIS_GRAB = kinesis("grab");
    public static final DeferredHolder<SoundEvent, SoundEvent> KINESIS_THROW = kinesis("throw");
    public static final DeferredHolder<SoundEvent, SoundEvent> KINESIS_CLENCH = kinesis("clench");
    public static final DeferredHolder<SoundEvent, SoundEvent> KINESIS_CLAP = kinesis("clap");
    public static final DeferredHolder<SoundEvent, SoundEvent> KINESIS_IMPACT = kinesis("impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> KINESIS_CRUNCH = kinesis("crunch");
    public static final DeferredHolder<SoundEvent, SoundEvent> KINESIS_RIP = kinesis("rip");
    public static final DeferredHolder<SoundEvent, SoundEvent> KINESIS_SNAP = kinesis("snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> KINESIS_FLICK = kinesis("flick");
    public static final DeferredHolder<SoundEvent, SoundEvent> KINESIS_SQUISH = kinesis("squish");
    public static final DeferredHolder<SoundEvent, SoundEvent> KINESIS_CLICK = kinesis("click");
    /** The hands of Space. */
    public static final DeferredHolder<SoundEvent, SoundEvent> REND_CRACK = kinesis("rend_crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> REND_SHATTER = kinesis("rend_shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> REND_TEAR = kinesis("rend_tear");
    public static final DeferredHolder<SoundEvent, SoundEvent> REND_STRAIN = kinesis("rend_strain");
    public static final DeferredHolder<SoundEvent, SoundEvent> REND_OPEN = kinesis("rend_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> REND_PASS = kinesis("rend_pass");
    public static final DeferredHolder<SoundEvent, SoundEvent> REND_SHUT = kinesis("rend_shut");
    public static final DeferredHolder<SoundEvent, SoundEvent> REAP_REACH = kinesis("reap_reach");
    public static final DeferredHolder<SoundEvent, SoundEvent> REAP_PULL = kinesis("reap_pull");
    public static final DeferredHolder<SoundEvent, SoundEvent> REAP_STRAIN = kinesis("reap_strain");
    public static final DeferredHolder<SoundEvent, SoundEvent> REAP_SNAP = kinesis("reap_snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> REAP_HOME = kinesis("reap_home");
    public static final DeferredHolder<SoundEvent, SoundEvent> REAP_LEAVE = kinesis("reap_leave");
    public static final DeferredHolder<SoundEvent, SoundEvent> REAP_ANIMATE = kinesis("reap_animate");
    public static final DeferredHolder<SoundEvent, SoundEvent> REAP_EXCHANGE = kinesis("reap_exchange");
    public static final DeferredHolder<SoundEvent, SoundEvent> REAP_SPARE = kinesis("reap_spare");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOUND_SNAP = kinesis("resound_snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOUND_BURST = kinesis("resound_burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOUND_CLAP = kinesis("resound_clap");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOUND_THUNDER = kinesis("resound_thunder");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOUND_BOUNCE = kinesis("resound_bounce");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOUND_BREAK = kinesis("resound_break");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOUND_PARRY = kinesis("resound_parry");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOUND_FORK = kinesis("resound_fork");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOUND_RING = kinesis("resound_ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOUND_BEAT = kinesis("resound_beat");
    public static final DeferredHolder<SoundEvent, SoundEvent> RESOUND_SHATTER = kinesis("resound_shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_DRAW = kinesis("swordhand_draw");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_LIGHT = kinesis("swordhand_light");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_HEAVY = kinesis("swordhand_heavy");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_THRUST = kinesis("swordhand_thrust");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_PART = kinesis("swordhand_part");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_STRING = kinesis("swordhand_string");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_LOOSE = kinesis("swordhand_loose");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_CATCH = kinesis("swordhand_catch");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_HOST = kinesis("swordhand_host");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_UNISON = kinesis("swordhand_unison");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_GROW = kinesis("swordhand_grow");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_FALL = kinesis("swordhand_fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_SUNDER = kinesis("swordhand_sunder");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_SHUT = kinesis("swordhand_shut");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_PULL = kinesis("swordhand_pull");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_MAKE = kinesis("swordhand_make");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_PIN = kinesis("swordhand_pin");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_UNPIN = kinesis("swordhand_unpin");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_SHEATHE = kinesis("swordhand_sheathe");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_TWIST = kinesis("swordhand_twist");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORDHAND_HOME = kinesis("swordhand_home");
    public static final DeferredHolder<SoundEvent, SoundEvent> PAIR_FOUND = kinesis("pair_found");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUPPET_FLICK = kinesis("puppet_flick");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUPPET_HOOK = kinesis("puppet_hook");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUPPET_REEL = kinesis("puppet_reel");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUPPET_STRAIN = kinesis("puppet_strain");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUPPET_WIRE = kinesis("puppet_wire");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUPPET_SNAP = kinesis("puppet_snap");

    private MagicalSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> inscription(String name) {
        return SOUNDS.register("inscription." + name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "inscription." + name)));
    }

    private static DeferredHolder<SoundEvent, SoundEvent> kinesis(String name) {
        return SOUNDS.register("kinesis." + name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "kinesis." + name)));
    }

    private static DeferredHolder<SoundEvent, SoundEvent> note(String name) {
        return SOUNDS.register("note." + name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "note." + name)));
    }

    private static DeferredHolder<SoundEvent, SoundEvent> song(String name) {
        return SOUNDS.register("song." + name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "song." + name)));
    }

    /** The voice of one Riff instrument. */
    public static DeferredHolder<SoundEvent, SoundEvent> note(com.efkrdnz.magical.magic.sound.Instrument instrument) {
        return switch (instrument) {
            case HARP -> NOTE_HARP;
            case BASEDRUM -> NOTE_BASEDRUM;
            case SNARE -> NOTE_SNARE;
            case HAT -> NOTE_HAT;
            case BASS -> NOTE_BASS;
            case FLUTE -> NOTE_FLUTE;
            case BELL -> NOTE_BELL;
            case GUITAR -> NOTE_GUITAR;
            case CHIME -> NOTE_CHIME;
            case XYLOPHONE -> NOTE_XYLOPHONE;
            case IRON_XYLOPHONE -> NOTE_IRON_XYLOPHONE;
            case COW_BELL -> NOTE_COW_BELL;
            case DIDGERIDOO -> NOTE_DIDGERIDOO;
            case BIT -> NOTE_BIT;
            case BANJO -> NOTE_BANJO;
            case PLING -> NOTE_PLING;
        };
    }

    /** A cue under {@code rule.}; variable range like the music, since it plays on the UI channel. */
    private static DeferredHolder<SoundEvent, SoundEvent> rule(String name) {
        return SOUNDS.register("rule." + name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "rule." + name)));
    }

    /** The cue for a kind of rule change. */
    public static DeferredHolder<SoundEvent, SoundEvent> cue(SpaceRuleChange change) {
        return switch (change) {
            case RAISE -> RULE_RAISE;
            case LOWER -> RULE_LOWER;
            case ZERO -> RULE_ZERO;
            case FLIP -> RULE_FLIP;
            case LOCK -> RULE_LOCK;
            case SURGE -> RULE_SURGE;
            case AIM -> RULE_AIM;
            case RESTORE -> RULE_RESTORE;
        };
    }

    public static void register(IEventBus modEventBus) {
        SOUNDS.register(modEventBus);
    }
}
