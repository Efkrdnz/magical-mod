package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.MagicalConfig;
import com.efkrdnz.magical.classes.MagicalClassDefinition;
import com.efkrdnz.magical.classes.MagicalClassProgress;
import com.efkrdnz.magical.classes.MagicalClasses;
import com.efkrdnz.magical.magic.passive.RacePassives;
import com.efkrdnz.magical.magic.visual.name.SkillNames;
import com.efkrdnz.magical.network.MagicalNetwork;
import com.efkrdnz.magical.race.MagicalRace;
import com.efkrdnz.magical.race.MagicalRaces;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class PlayerMagicState {
    /** The sync-only key that carries {@link #hushed} to the client; never written by {@code save()}. */
    private static final String HUSHED_KEY = "hushed";
    /**
     * A capture's own world ({@code -PfreshWorld}, which sets this property in the client JVM the
     * integrated server shares) never puts the race or class chooser on screen: re-opened every
     * second, they landed in frames and swallowed held keys. Nothing else about onboarding changes -
     * a capture still picks its race and class by command when it wants the starter skills.
     */
    private static final boolean CAPTURE_WORLD = !System.getProperty("magical.freshWorld", "").isBlank();

    public static final long SIN_CURSE_DISPEL_WAIT_MILLIS = 5L * 60L * 1000L;
    public static final int MAX_SIN_GAUGE = 600;
    public static final int MAX_GREED_HOARD = 1200;

    private int mana = MagicalConfig.MAX_MANA.get();
    private int barrier = MagicalConfig.MAX_BARRIER.get();
    private int proficiencyXp;
    private int manaVault;
    private int maxManaBonus;
    private int maxBarrierBonus;
    private int manaBoostPurchases;
    private int barrierBoostPurchases;
    private ResourceLocation authorityId;
    /** Chosen once at first spawn and never again; null until then, which is what holds the awakening. */
    private ResourceLocation raceId;
    private int activeSubspaceEntityId = -1;
    // The wielder half of the Authority of Chaos. The Pile is out in the world and is deliberately
    // never saved; this is, because it is the only part of that Authority the player authored.
    private final com.efkrdnz.magical.magic.chaos.Fracture fracture = new com.efkrdnz.magical.magic.chaos.Fracture();
    // The wielder half of the Authority of Mana: what they know and the four incantations they
    // wrote. Saved with the state; the recite sessions that read it are held by IncantationService
    // and are never saved, so a body in flight across a save is just a body.
    private final com.efkrdnz.magical.magic.incantation.Grimoire grimoire = new com.efkrdnz.magical.magic.incantation.Grimoire();
    // The wielder half of the Authority of Causality. All four are saved: the board is the whole
    // of what that Authority owns, and the ledger is consequence the world is owed, which a logout
    // would otherwise cancel for free. The gate clocks ONCE_PER reads are not here and are not
    // saved, because they are per-session bookkeeping rather than anything the wielder authored.
    private final com.efkrdnz.magical.magic.causality.Weave weave = new com.efkrdnz.magical.magic.causality.Weave();
    private final com.efkrdnz.magical.magic.mind.MindState mind = new com.efkrdnz.magical.magic.mind.MindState();
    private final com.efkrdnz.magical.magic.causality.Ledger ledger = new com.efkrdnz.magical.magic.causality.Ledger();
    private final com.efkrdnz.magical.magic.causality.Paradox paradox = new com.efkrdnz.magical.magic.causality.Paradox();
    private final com.efkrdnz.magical.magic.causality.Anchor anchor = new com.efkrdnz.magical.magic.causality.Anchor();
    private final com.efkrdnz.magical.magic.sound.SoundState sound = new com.efkrdnz.magical.magic.sound.SoundState();
    private String anchorSigilDimension = "";
    private int anchorSigilX;
    private int anchorSigilY;
    private int anchorSigilZ;
    private int anchorSigilTicks;
    // The wielder half of the Sword Summoner: which stance they hold, and whether the steel is
    // out. Saved, because those two are the only part of that class they actually own. The swords
    // in the air, which of them are away, the frame and every return clock belong to SwordService
    // and are never saved, the way PileService drops its Piles.
    private final com.efkrdnz.magical.magic.sword.SwordArray swordArray = new com.efkrdnz.magical.magic.sword.SwordArray();
    private int mirrorDecoyEntityId = -1;
    private int nullThreadEntityId = -1;
    private int activeMagicBarrageEntityId = -1;
    private int blackFlamesImbueTicks;
    private float blackFlamesImbueDamage;
    private float blackFlamesImbueKnockback;
    private String soulBondDimension = "";
    private UUID soulBondEntityUuid;
    private UUID soulBondCollapseEntityUuid;
    private int soulBondCollapseTicks;
    private int prideGauge;
    private int wrathGauge;
    private int greedHoard;
    private int slothStillness;
    private int restedStillnessTicks;
    private int manaChargeTicks;
    private int manaChargeLevel;
    private int gluttonyCooldownTicks;
    private int slothBedTicks;
    /**
     * The Crimson Vessel: blood harvested from other things bleeding, and the first fuel every
     * blood skill reaches for. Only the shortfall is ever taken out of the caster.
     *
     * <p>Persisted, unlike the class pool bonuses above, because nothing recomputes it - it is
     * earned, so dropping it on relog would be dropping the fight that filled it.
     */
    private int bloodVessel;
    /** Set whenever a blood cost is paid in health. Healing is suppressed while it runs. */
    private int openWoundTicks;
    /**
     * The nine shapes Blood Manipulation forms along. Authored in its editor, spent by the number
     * row, and kept here rather than in a client-only store because the server is the only side
     * allowed to decide what a cast actually reaches.
     */
    private BloodShapeBook bloodShapes = new BloodShapeBook();
    /**
     * Which of the nine the number row last chose. Persisted and synced for the same reason the
     * active loadout is: it is a choice the player made, and forgetting it on relog would be a small
     * betrayal every single time.
     */
    private int selectedBloodShape;
    /** The Hold a Telekinesis hand was last set to, by name; empty until one is chosen. */
    private String kinesisHold = "";
    /** What the hands have been found to make a pair with. */
    private final java.util.EnumSet<com.efkrdnz.magical.magic.kinesis.HandBond> foundBonds =
            java.util.EnumSet.noneOf(com.efkrdnz.magical.magic.kinesis.HandBond.class);
    private String kinesisStance = "";
    /** The mode each stance that has more than one was last left in, stance name to mode name. */
    private final java.util.Map<String, String> kinesisModes = new java.util.TreeMap<>();
    /**
     * What dark magic charges. Corruption is not a resource: nothing spends it, nothing refunds it,
     * and no amount of time removes it. It only ever goes up, and only Purification brings it down.
     *
     * <p>Persisted for the same reason the Vessel is, and for a harsher one - a debt you could
     * relog away would not be a debt.
     */
    private int corruption;
    private int notice;
    /**
     * Class-passive contributions to the pools, recomputed every slow tick by
     * {@link com.efkrdnz.magical.magic.passive.ClassPassiveEffects}. Derived, so never persisted.
     */
    private int classMaxManaBonus;
    private int classMaxBarrierBonus;
    /** The base of each pool moved by hand ({@code /magical max}), kept apart from what the Greed vault buys. */
    private int baseManaBonus;
    private int baseBarrierBonus;
    private long lastSlothRestDay = -1L;
    private long lastSlothPenaltyDay = -1L;
    /** Bumped when the skill roster is replaced wholesale; saves below it get a one-time re-grant on load. */
    public static final int ROSTER_VERSION = 2;

    /**
     * Bumped when the tuning rules change in a way that makes existing allocations illegal.
     *
     * <p>Version 1 is the shared budget: before it, every stat had its own cap and a proficient
     * player could hold up to five times what the budget now allows.
     */
    public static final int TUNING_BUDGET_VERSION = 1;
    private int tuningBudgetVersion;

    /**
     * Skills refunded by the last budget migration, waiting to be reported.
     *
     * <p>Deliberately not saved. The sweep runs when the state is read off disk and the message goes
     * out at login; a value that survived to the next load would say it twice.
     */
    private transient int pendingTuningRefunds;
    /** Skills that had nowhere to go when an old wheel was converted into loadouts. */
    private transient int pendingLoadoutOverflow;
    /**
     * The last blob handed to this player's client, or null if nothing has been sent yet.
     *
     * <p>Transient and deliberately not carried by {@link #copy()}: a fresh state - a login, a
     * respawn - must always send a first packet rather than inherit somebody else's guard.
     */
    private transient CompoundTag lastSyncedTag;
    private final Set<ResourceLocation> unlockedSkills = new LinkedHashSet<>();
    /**
     * Named sets of cast slots. Always at least one; the active one is what Z/X/C/V point at.
     *
     * <p>This is the single source of truth for what is equipped - there is no parallel array of
     * current skills to keep in step, which is what makes switching a loadout correctly clear a
     * key the new loadout leaves unbound.
     */
    private final List<MagicLoadout> loadouts = new ArrayList<>();
    private int activeLoadout;
    /**
     * Ticks until another loadout may be selected. Armed by casting, never by switching.
     *
     * <p>The rule taxes the chain worth stopping - fire everything, switch, fire everything - while
     * switching when you have not cast, out of combat or mid-reposition, stays free.
     */
    private int loadoutSwapLockTicks;
    private final Set<ResourceLocation> unlockedPassives = new LinkedHashSet<>();
    private final Set<ResourceLocation> disabledPassives = new LinkedHashSet<>();
    private final Set<ResourceLocation> activeCurses = new LinkedHashSet<>();
    private final Map<ResourceLocation, Long> passiveDisabledAtMillis = new LinkedHashMap<>();
    private final Map<ResourceLocation, Integer> passiveLevels = new LinkedHashMap<>();
    private final Map<ResourceLocation, ResourceLocation> skillPerks = new java.util.HashMap<>();
    private boolean unnamed;
    /**
     * Standing on the overworld tower, where no passive works. Set every tick by the tower's guard and
     * never saved, but sent with every sync so the client can end what it runs on its own (Daydream).
     */
    private boolean hushed;
    private final Map<ResourceLocation, MagicSkillTuning> tuning = new LinkedHashMap<>();
    private final Map<ResourceLocation, MagicalClassProgress> classProgress = new LinkedHashMap<>();
    private final Map<ResourceLocation, Integer> skillCooldowns = new LinkedHashMap<>();
    /** What each live cooldown started from. On the wire for the HUD's sweep, never saved. */
    private final Map<ResourceLocation, Integer> cooldownTotals = new LinkedHashMap<>();
    /**
     * Cooldowns changed since the client last heard. Flushed from {@link #sync} and the end of
     * {@link #tickServer}, so every one of the seventeen places that set a cooldown is covered
     * without remembering a second call - including the one that clears them without syncing.
     */
    private transient final Set<ResourceLocation> pendingCooldownSync = new LinkedHashSet<>();
    private transient boolean pendingCooldownReplaceAll;
    private final Map<ResourceLocation, Integer> cooldownEchoCounters = new LinkedHashMap<>();
    /**
     * Long-lived scratch values for class passives, keyed by the passive id that owns them: a kill
     * tally, a tolerance level, a cooldown. Short-lived windows (cast streaks, a few seconds of
     * stacks) live in the handlers instead and are deliberately not persisted.
     */
    private final Map<ResourceLocation, Integer> passiveCounters = new LinkedHashMap<>();
    /**
     * Ritual passives granted by a Blood Sacrifice, and the ticks each has left.
     *
     * <p>Not {@link #passiveCounters}: that map is a general-purpose scratchpad six handlers already
     * write to, and a counter that silently removed its passive at zero would be a trap for every
     * one of them. A ritual clock is its own thing, with its own save key and its own test.
     */
    private final Map<ResourceLocation, Integer> ritualTicks = new LinkedHashMap<>();
    private final Map<ResourceLocation, Integer> envyProgress = new LinkedHashMap<>();
    private final Map<ResourceLocation, Integer> towerClears = new LinkedHashMap<>();
    private final Set<String> claimedTowerRewards = new LinkedHashSet<>();
    private final List<SpaceWaypoint> spaceWaypoints = new ArrayList<>();
    private final int[] slotCooldowns = new int[MagicContent.LOADOUT_SIZE];

    public int mana() {
        return mana;
    }

    public int barrier() {
        return barrier;
    }

    /** How many skills the budget migration reset, and clears the tally as it reports it. */
    public int takePendingLoadoutOverflow() {
        int overflow = pendingLoadoutOverflow;
        pendingLoadoutOverflow = 0;
        return overflow;
    }

    public int takePendingTuningRefunds() {
        int refunds = pendingTuningRefunds;
        pendingTuningRefunds = 0;
        return refunds;
    }

    public int proficiencyXp() {
        return proficiencyXp;
    }

    public int maxMana() {
        int base = MagicalConfig.MAX_MANA.get() + Math.max(0, baseManaBonus) + Math.max(0, maxManaBonus) + Math.max(0, classMaxManaBonus);
        return base - corruptionPenalty(base);
    }

    /** Barrier added per level of the endurance passive, and the share of a blow it deflects. */
    private static final int ENDURANCE_BARRIER_PER_LEVEL = 25;
    private static final float ENDURANCE_REDUCTION_PER_LEVEL = 0.04F;
    private static final float ENDURANCE_REDUCTION_CAP = 0.32F;

    public int maxBarrier() {
        int base = MagicalConfig.MAX_BARRIER.get() + Math.max(0, baseBarrierBonus) + Math.max(0, maxBarrierBonus) + Math.max(0, classMaxBarrierBonus)
                + ENDURANCE_BARRIER_PER_LEVEL * enduranceLevel();
        return base - corruptionPenalty(base);
    }

    /** Endurance only counts while it is switched on, like every other normal passive. */
    private int enduranceLevel() {
        return isPassiveEnabled(MagicPassiveContent.ENDURANCE.id())
                ? passiveLevel(MagicPassiveContent.ENDURANCE.id())
                : 0;
    }

    /**
     * The share of an incoming blow the barrier deflects rather than absorbing.
     *
     * <p>Capped well below 1: at the ceiling a point of barrier stops about one and a half points
     * of damage, which is a real reason to level it and still nothing like immunity.
     */
    public float barrierReduction() {
        return Math.min(ENDURANCE_REDUCTION_CAP, ENDURANCE_REDUCTION_PER_LEVEL * enduranceLevel());
    }

    /**
     * Set by the class-passive slow tick, which is where a race's bonus pool arrives too.
     *
     * <p>Derived on the server from gear, counters and race, and never authored by hand - but still
     * written by {@link #save()} and carried by {@link #copy()}, because the client cannot derive
     * them: it does not run passive handlers. The saved value is only ever a stale mirror; the next
     * slow tick overwrites it.
     */
    public void setClassPoolBonuses(int manaBonus, int barrierBonus) {
        classMaxManaBonus = Math.max(0, manaBonus);
        classMaxBarrierBonus = Math.max(0, barrierBonus);
        // Taking armour off shrinks the ceiling, so re-clamp or the pools sit above their own maximum.
        setMana(mana);
        setBarrier(barrier);
    }

    /** How full the Crimson Vessel is, 0..{@link #MAX_BLOOD_VESSEL}. */
    public int bloodVessel() {
        return bloodVessel;
    }

    /**
     * The Vessel's ceiling. Deliberately small next to the mana pool: it is a war chest for two or
     * three spells, not a second mana bar, and a blood mage who leans on it has to keep killing.
     */
    public static final int MAX_BLOOD_VESSEL = 100;

    /** Adds harvested blood, or spends it when negative. Clamped; never goes past the ceiling. */
    public void addBloodVessel(int amount) {
        bloodVessel = clamp(bloodVessel + amount, 0, MAX_BLOOD_VESSEL);
    }

    /**
     * Takes what the Vessel can cover and reports the remainder, which the caller must find in
     * health. Returns the cost untouched when the Vessel is empty, and zero when it covered it all.
     */
    public int drawFromVessel(int cost) {
        int paid = Math.min(Math.max(0, cost), bloodVessel);
        bloodVessel -= paid;
        return Math.max(0, cost) - paid;
    }

    /** Ticks left on the wound a health payment opened. Healing is suppressed while above zero. */
    public int openWoundTicks() {
        return openWoundTicks;
    }

    /** The shapes Blood Manipulation draws from. Never null; unset slots hold the empty shape. */
    public BloodShapeBook bloodShapes() {
        return bloodShapes;
    }

    /** The Hold of the Telekinesis wheel, by name; empty until one is chosen. */
    public String kinesisHold() {
        return kinesisHold;
    }

    public void setKinesisHold(String hold) {
        kinesisHold = hold == null ? "" : hold;
    }

    public Set<com.efkrdnz.magical.magic.kinesis.HandBond> foundBonds() {
        return java.util.Collections.unmodifiableSet(foundBonds);
    }

    /** True for one that had not been found before; it stays found when a half of it is lost. */
    public boolean findBond(com.efkrdnz.magical.magic.kinesis.HandBond bond) {
        return foundBonds.add(bond);
    }

    /** The stance of the ready hands, by name; empty until one is chosen. */
    public String kinesisStance() {
        return kinesisStance;
    }

    public void setKinesisStance(String stance) {
        kinesisStance = stance == null ? "" : stance;
    }

    /** The mode a stance was last left in, by name; empty for none. */
    public String kinesisMode(String stance) {
        return kinesisModes.getOrDefault(stance, "");
    }

    public void setKinesisMode(String stance, String mode) {
        if (mode == null || mode.isEmpty()) {
            kinesisModes.remove(stance);
        } else {
            kinesisModes.put(stance, mode);
        }
    }

    /** Which shape the next cast will use, 0..8. */
    public int selectedBloodShape() {
        return selectedBloodShape;
    }

    /** Out-of-range indices are ignored rather than clamped: a bad packet must not silently re-aim. */
    public void setSelectedBloodShape(int index) {
        if (BloodShapeBook.isSlot(index)) {
            selectedBloodShape = index;
        }
    }

    public void openWound(int ticks) {
        openWoundTicks = Math.max(openWoundTicks, Math.max(0, ticks));
    }

    /** Counts the wound down one tick; returns true while it is still open. */
    public boolean tickOpenWound() {
        if (openWoundTicks > 0) {
            openWoundTicks--;
        }
        return openWoundTicks > 0;
    }

    /** How far into the debt you are, 0..{@link #MAX_CORRUPTION}. */
    public int corruption() {
        return corruption;
    }

    /**
     * The point past which Corruption stops climbing. It is a ceiling rather than a game over: a
     * fully corrupted mage still casts, just out of pools most of the way gone.
     */
    public static final int MAX_CORRUPTION = 100;

    /**
     * The most Corruption can ever take from a pool. Expressed as a share, so the floor holds at
     * any config value: whatever your ceiling is, forty percent of it stays yours. That floor is
     * the whole reason this is a penalty term rather than a plain subtraction - a pool that could
     * reach zero would make the last cast before Purification impossible, which is a trap and not
     * a cost.
     */
    public static final float MAX_POOL_PENALTY = 0.6F;

    /** Corruption as a 0..1 share of the ceiling, which is how every penalty reads it. */
    public float corruptionFraction() {
        return corruption / (float) MAX_CORRUPTION;
    }

    /** The point past which the deep is looking straight at you. A ceiling, and the top rung. */
    public static final int MAX_NOTICE = 100;

    /** How much of the deep's attention you have drawn, 0..{@link #MAX_NOTICE}. A heat, not a debt: it cools. */
    public int notice() {
        return notice;
    }

    public void addNotice(int amount) {
        setNotice(notice + amount);
    }

    public void setNotice(int value) {
        notice = clamp(value, 0, MAX_NOTICE);
    }

    /** Takes on debt, or writes some off when negative. Clamped at both ends. */
    public void addCorruption(int amount) {
        setCorruption(corruption + amount);
    }

    public void setCorruption(int value) {
        corruption = clamp(value, 0, MAX_CORRUPTION);
        // The ceilings just moved. Re-clamp, or the pools sit above their own maximum until the
        // next thing that happens to touch them.
        setMana(mana);
        setBarrier(barrier);
    }

    /**
     * What Corruption takes off a pool of the given size.
     *
     * <p>Proportional rather than flat, so it scales with the build it is punishing, and softened
     * by {@code willing} - the Dark passive whose whole trade is smaller penalties for faster
     * decay. Read on both sides: the client needs the same ceiling the server is enforcing, and it
     * has the passive set and the Corruption to work it out with.
     */
    private int corruptionPenalty(int base) {
        if (corruption <= 0) {
            return 0;
        }
        float share = MAX_POOL_PENALTY * corruptionFraction();
        if (isPassiveEnabled(MagicPassiveContent.WILLING.id())) {
            share *= 1.0F - DarkService.WILLING_PENALTY_RELIEF;
        }
        return Math.round(base * share);
    }

    public int manaVault() {
        return manaVault;
    }

    /** The vault set outright; only the HUD capture command needs this. */
    public void setManaVault(int value) {
        manaVault = Math.max(0, value);
    }

    public int maxManaBonus() {
        return maxManaBonus;
    }

    public int maxBarrierBonus() {
        return maxBarrierBonus;
    }

    public int baseManaBonus() {
        return baseManaBonus;
    }

    public int baseBarrierBonus() {
        return baseBarrierBonus;
    }

    /**
     * Moves the base of the mana pool by hand. Never touches the vault, what it bought or what it
     * charges next, and never takes the base below the default.
     */
    public void adjustBaseManaBonus(int delta) {
        baseManaBonus = Math.max(0, baseManaBonus + delta);
        setMana(mana);
    }

    /** As {@link #adjustBaseManaBonus(int)}, for the barrier. */
    public void adjustBaseBarrierBonus(int delta) {
        baseBarrierBonus = Math.max(0, baseBarrierBonus + delta);
        setBarrier(barrier);
    }

    public void addMaxManaBonus(int amount) {
        maxManaBonus = Math.max(0, maxManaBonus + Math.max(0, amount));
        setMana(mana);
    }

    public void addMaxBarrierBonus(int amount) {
        maxBarrierBonus = Math.max(0, maxBarrierBonus + Math.max(0, amount));
        setBarrier(barrier);
    }

    public int manaBoostPurchases() {
        return manaBoostPurchases;
    }

    public int barrierBoostPurchases() {
        return barrierBoostPurchases;
    }

    public int greedShopTier() {
        int purchases = manaBoostPurchases + barrierBoostPurchases;
        if (purchases >= 50) {
            return 4;
        }
        if (purchases >= 25) {
            return 3;
        }
        if (purchases >= 10) {
            return 2;
        }
        return 1;
    }

    public ResourceLocation authorityId() {
        return authorityId;
    }

    public ResourceLocation raceId() {
        return raceId;
    }

    public MagicalRace race() {
        return MagicalRaces.get(raceId);
    }

    public boolean hasRace() {
        return MagicalRaces.exists(raceId);
    }

    /**
     * Take a race. Once only: there is no unmaking this, which is the whole reason it is asked
     * before anything else happens.
     *
     * <p>The race's passive and starter skill are granted here rather than by the awakening, so the
     * choice is already paid out by the time the player sees the class chooser behind it.
     */
    public boolean chooseRace(ResourceLocation candidate) {
        MagicalRace chosen = MagicalRaces.get(candidate);
        if (chosen == null || hasRace()) {
            return false;
        }
        raceId = chosen.id();
        unlockPassive(chosen.passiveId());
        unlock(chosen.starterSkill());
        return true;
    }

    public boolean hasAuthority(ResourceLocation id) {
        return id != null && id.equals(authorityId);
    }

    public int activeSubspaceEntityId() {
        return activeSubspaceEntityId;
    }

    public com.efkrdnz.magical.magic.chaos.Fracture fracture() {
        return fracture;
    }

    public com.efkrdnz.magical.magic.causality.Weave weave() {
        return weave;
    }

    public com.efkrdnz.magical.magic.mind.MindState mind() {
        return mind;
    }

    /** The Song and the Riff a wielder of the Authority of Sound has written. */
    public com.efkrdnz.magical.magic.sound.SoundState sound() {
        return sound;
    }

    public com.efkrdnz.magical.magic.causality.Ledger ledger() {
        return ledger;
    }

    public com.efkrdnz.magical.magic.causality.Paradox paradox() {
        return paradox;
    }

    public com.efkrdnz.magical.magic.causality.Anchor anchor() {
        return anchor;
    }

    public com.efkrdnz.magical.magic.incantation.Grimoire grimoire() {
        return grimoire;
    }

    /** The authored shape. The live half - frame, bind, blades, spent metal - is the service's. */
    public com.efkrdnz.magical.magic.sword.SwordArray swordArray() {
        return swordArray;
    }

    /** Ticks left on the anchor sigil, for the HUD's chip; {@link #hasAnchorSigil()} is the flag. */
    public int anchorSigilTicks() {
        return Math.max(0, anchorSigilTicks);
    }

    public boolean hasAnchorSigil() {
        return anchorSigilTicks > 0 && !anchorSigilDimension.isEmpty();
    }

    public String anchorSigilDimension() {
        return anchorSigilDimension;
    }

    public BlockPos anchorSigilPos() {
        return new BlockPos(anchorSigilX, anchorSigilY, anchorSigilZ);
    }

    public int mirrorDecoyEntityId() {
        return mirrorDecoyEntityId;
    }

    public int nullThreadEntityId() {
        return nullThreadEntityId;
    }

    public int activeMagicBarrageEntityId() {
        return activeMagicBarrageEntityId;
    }

    public void setActiveMagicBarrageEntityId(int entityId) {
        activeMagicBarrageEntityId = entityId;
    }

    public int blackFlamesImbueTicks() {
        return blackFlamesImbueTicks;
    }

    public float blackFlamesImbueDamage() {
        return blackFlamesImbueDamage;
    }

    public float blackFlamesImbueKnockback() {
        return blackFlamesImbueKnockback;
    }

    public boolean hasBlackFlamesImbue() {
        return blackFlamesImbueTicks > 0;
    }

    public boolean hasSoulBond() {
        return soulBondEntityUuid != null && !soulBondDimension.isEmpty();
    }

    public String soulBondDimension() {
        return soulBondDimension;
    }

    public UUID soulBondEntityUuid() {
        return soulBondEntityUuid;
    }

    public int soulBondCollapseTicks() {
        return soulBondCollapseTicks;
    }

    public UUID soulBondCollapseEntityUuid() {
        return soulBondCollapseEntityUuid;
    }

    public int proficiencyLevel() {
        return MagicContent.levelForXp(proficiencyXp);
    }

    public int prideGauge() {
        return prideGauge;
    }

    public int wrathGauge() {
        return wrathGauge;
    }

    public int greedHoard() {
        return greedHoard;
    }

    public int slothStillness() {
        return slothStillness;
    }

    public int restedStillnessTicks() {
        return restedStillnessTicks;
    }

    public int manaChargeTicks() {
        return manaChargeTicks;
    }

    public int manaChargeLevel() {
        return manaChargeLevel;
    }

    public int gluttonyCooldownTicks() {
        return gluttonyCooldownTicks;
    }

    public long lastSlothRestDay() {
        return lastSlothRestDay;
    }

    public long lastSlothPenaltyDay() {
        return lastSlothPenaltyDay;
    }

    public Set<ResourceLocation> unlockedSkills() {
        return unlockedSkills;
    }

    public ResourceLocation equippedSkill(int slot) {
        return activeLoadout().slot(slot);
    }

    public List<MagicLoadout> loadouts() {
        ensureALoadoutExists();
        return loadouts;
    }

    public MagicLoadout activeLoadout() {
        ensureALoadoutExists();
        return loadouts.get(activeLoadout);
    }

    public int activeLoadoutIndex() {
        ensureALoadoutExists();
        return activeLoadout;
    }

    public MagicLoadout loadout(int index) {
        ensureALoadoutExists();
        return index >= 0 && index < loadouts.size() ? loadouts.get(index) : null;
    }

    /**
     * Convert a pre-loadout save: three equipped slots plus a flat wheel of extra skills.
     *
     * <p>The old three keep their positions in the first loadout, so a returning player finds Z, X
     * and C exactly where they left them. The wheel then fills forward - the first wheel skill
     * lands on the new fourth key, the rest spill into further loadouts four at a time. Anything
     * past the cap is dropped and counted, because silently losing a skill somebody equipped reads
     * as the mod eating their build.
     */
    private void migrateWheelToLoadouts(CompoundTag tag) {
        MagicLoadout first = new MagicLoadout("Loadout 1");
        loadouts.add(first);

        ListTag equipped = tag.getList("equippedSkills", Tag.TAG_STRING);
        for (int i = 0; i < equipped.size() && i < MagicContent.LOADOUT_SIZE; i++) {
            String raw = equipped.getString(i);
            ResourceLocation id = raw.isEmpty() ? null : ResourceLocation.tryParse(raw);
            if (id != null && MagicContent.get(id) != null) {
                first.setSlot(i, id);
            }
        }

        int cursor = Math.min(equipped.size(), MagicContent.LOADOUT_SIZE);
        for (Tag entry : tag.getList("wheelSkills", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(entry.getAsString());
            if (id == null || MagicContent.get(id) == null) {
                continue;
            }
            int index = cursor / MagicContent.LOADOUT_SIZE;
            if (index >= MagicContent.MAX_LOADOUTS) {
                pendingLoadoutOverflow++;
                continue;
            }
            while (loadouts.size() <= index) {
                loadouts.add(new MagicLoadout("Loadout " + (loadouts.size() + 1)));
            }
            loadouts.get(index).setSlot(cursor % MagicContent.LOADOUT_SIZE, id);
            cursor++;
        }
        activeLoadout = 0;
    }

    /** A player always has somewhere to put a skill, even on a state that was never saved. */
    private void ensureALoadoutExists() {
        if (loadouts.isEmpty()) {
            loadouts.add(new MagicLoadout("Loadout 1"));
        }
        activeLoadout = Math.max(0, Math.min(activeLoadout, loadouts.size() - 1));
    }

    /**
     * Whether this skill sits in any loadout at all, not merely the active one.
     *
     * <p>The codex marks these, because with several loadouts there is otherwise no way to tell
     * what you have already committed, and players bind the same skill in three places.
     */
    public boolean isEquippedAnywhere(ResourceLocation skillId) {
        for (MagicLoadout loadout : loadouts) {
            if (loadout.contains(skillId)) {
                return true;
            }
        }
        return false;
    }

    /** Names of the loadouts holding this skill, for the codex tooltip. */
    public List<String> loadoutsContaining(ResourceLocation skillId) {
        List<String> names = new ArrayList<>();
        for (MagicLoadout loadout : loadouts) {
            if (loadout.contains(skillId)) {
                names.add(loadout.name());
            }
        }
        return names;
    }

    public int loadoutSwapLockTicks() {
        return loadoutSwapLockTicks;
    }

    /** Called after a cast actually succeeds. A refused cast must never lock the switcher. */
    public void armLoadoutSwapLock() {
        loadoutSwapLockTicks = MagicContent.LOADOUT_SWAP_LOCK_TICKS;
    }

    /** Debug only: holds the switcher shut for a fixed spell, so the locked rail can be captured. */
    public void setLoadoutSwapLockTicks(int ticks) {
        loadoutSwapLockTicks = Math.max(0, ticks);
    }

    /**
     * Switch loadouts. Server-authoritative: a client that ignores the lock is refused here.
     *
     * @return true when the active loadout actually changed
     */
    public boolean selectLoadout(int index) {
        ensureALoadoutExists();
        if (index < 0 || index >= loadouts.size() || index == activeLoadout || loadoutSwapLockTicks > 0) {
            return false;
        }
        activeLoadout = index;
        refreshLoadoutCooldownsFromSkills();
        return true;
    }

    public boolean createLoadout(String name) {
        ensureALoadoutExists();
        if (loadouts.size() >= MagicContent.MAX_LOADOUTS) {
            return false;
        }
        loadouts.add(new MagicLoadout(name == null || name.isBlank() ? "Loadout " + (loadouts.size() + 1) : name));
        return true;
    }

    /** The last loadout cannot be deleted; a player with none has no way to cast at all. */
    public boolean deleteLoadout(int index) {
        ensureALoadoutExists();
        if (index < 0 || index >= loadouts.size() || loadouts.size() <= 1) {
            return false;
        }
        loadouts.remove(index);
        if (activeLoadout >= loadouts.size()) {
            activeLoadout = loadouts.size() - 1;
        }
        refreshLoadoutCooldownsFromSkills();
        return true;
    }

    public boolean renameLoadout(int index, String name) {
        ensureALoadoutExists();
        if (index < 0 || index >= loadouts.size()) {
            return false;
        }
        loadouts.get(index).setName(name);
        return true;
    }

    /** Bind a skill into any loadout, not only the active one - the codex edits them all. */
    public boolean setLoadoutSlot(int loadoutIndex, int slot, ResourceLocation skillId) {
        ensureALoadoutExists();
        if (loadoutIndex < 0 || loadoutIndex >= loadouts.size() || slot < 0 || slot >= MagicContent.LOADOUT_SIZE) {
            return false;
        }
        if (skillId != null && !hasUnlocked(skillId)) {
            return false;
        }
        loadouts.get(loadoutIndex).setSlot(slot, skillId);
        if (loadoutIndex == activeLoadout) {
            refreshLoadoutCooldownsFromSkills();
        }
        return true;
    }

    public Map<ResourceLocation, MagicSkillTuning> tuning() {
        return tuning;
    }

    public Set<ResourceLocation> unlockedPassives() {
        return unlockedPassives;
    }

    public Set<ResourceLocation> disabledPassives() {
        return disabledPassives;
    }

    public Set<ResourceLocation> activeCurses() {
        return activeCurses;
    }

    public Map<ResourceLocation, Long> passiveDisabledAtMillis() {
        return passiveDisabledAtMillis;
    }

    public Map<ResourceLocation, Integer> passiveLevels() {
        return passiveLevels;
    }

    public Map<ResourceLocation, MagicalClassProgress> classProgress() {
        return classProgress;
    }

    public Map<ResourceLocation, Integer> cooldownEchoCounters() {
        return cooldownEchoCounters;
    }

    public Map<ResourceLocation, Integer> passiveCounters() {
        return passiveCounters;
    }

    public int passiveCounter(ResourceLocation passiveId) {
        return passiveCounters.getOrDefault(passiveId, 0);
    }

    public void setPassiveCounter(ResourceLocation passiveId, int value) {
        if (value == 0) {
            passiveCounters.remove(passiveId);
        } else {
            passiveCounters.put(passiveId, value);
        }
    }

    /** Adds to a counter and clamps it, returning the new value. */
    public int bumpPassiveCounter(ResourceLocation passiveId, int delta, int min, int max) {
        int next = Math.max(min, Math.min(max, passiveCounter(passiveId) + delta));
        setPassiveCounter(passiveId, next);
        return next;
    }

    public Map<ResourceLocation, Integer> ritualTicks() {
        return ritualTicks;
    }

    /** How long a ritual passive has left, in ticks. Zero when it is not running at all. */
    public int ritualRemaining(ResourceLocation passiveId) {
        return ritualTicks.getOrDefault(passiveId, 0);
    }

    /**
     * Grants a ritual passive, or extends one already running. Never shortens one.
     *
     * <p>A second pact with a shorter duration cutting the first one short would read as the game
     * taking away a boon that was paid for, so the longer of the two clocks always wins.
     */
    public void grantRitualPassive(ResourceLocation passiveId, int ticks) {
        if (ticks <= 0 || MagicPassiveContent.get(passiveId) == null) {
            return;
        }
        unlockPassive(passiveId);
        // A pact half is on for as long as it runs, owned before or not: togglePassive refuses it.
        disabledPassives.remove(passiveId);
        passiveDisabledAtMillis.remove(passiveId);
        ritualTicks.merge(passiveId, ticks, Math::max);
    }

    /** How many ritual prices are running: the number Hellbroker's amplification is a function of. */
    public int activeRitualPriceCount() {
        int count = 0;
        for (ResourceLocation id : ritualTicks.keySet()) {
            if (MagicPassiveContent.isRitualPrice(id)) {
                count++;
            }
        }
        return count;
    }

    /** Ends every running ritual at once. The reset command and a death wipe both want this. */
    public void clearRitualPassives() {
        for (ResourceLocation id : List.copyOf(ritualTicks.keySet())) {
            removePassive(id);
        }
        ritualTicks.clear();
    }

    /**
     * Runs every tick. Returns true when the client needs the new numbers: on an expiry, because a
     * passive vanished, and once a second otherwise, because the codex is drawing a countdown and a
     * frozen one looks like a bug.
     */
    public boolean tickRitualPassives() {
        if (ritualTicks.isEmpty()) {
            return false;
        }
        List<ResourceLocation> done = new ArrayList<>();
        Iterator<Map.Entry<ResourceLocation, Integer>> entries = ritualTicks.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<ResourceLocation, Integer> entry = entries.next();
            int left = entry.getValue() - 1;
            if (left <= 0) {
                entries.remove();
                done.add(entry.getKey());
            } else {
                entry.setValue(left);
            }
        }
        // removePassive touches ritualTicks, so the iteration is finished before anything is removed.
        for (ResourceLocation id : done) {
            removePassive(id);
        }
        if (!done.isEmpty()) {
            return true;
        }
        int shortest = ritualTicks.values().stream().mapToInt(Integer::intValue).min().orElse(0);
        return shortest % 20 == 0;
    }

    public Map<ResourceLocation, Integer> envyProgress() {
        return envyProgress;
    }

    public List<SpaceWaypoint> spaceWaypoints() {
        return List.copyOf(spaceWaypoints);
    }

    public ResourceLocation perkFor(ResourceLocation skill) { return skillPerks.getOrDefault(skill, SkillPerks.NONE); }

    public boolean setSkillPerk(ResourceLocation skill, ResourceLocation perk) {
        if (!hasUnlocked(skill) || !SkillPerks.accepts(skill, perk)) return false;
        if (SkillPerks.NONE.equals(perk)) skillPerks.remove(skill);
        else skillPerks.put(skill, perk);
        return true;
    }

    public boolean unnamed() { return unnamed; }
    public void setUnnamed(boolean value) { unnamed = value; }
    public boolean hushed() { return hushed; }
    public void setHushed(boolean value) { hushed = value; }

    public MagicSkillTuning tuningFor(ResourceLocation skillId) {
        return tuning.computeIfAbsent(skillId, ignored -> MagicSkillTuning.DEFAULT);
    }

    public boolean hasUnlocked(ResourceLocation skillId) {
        return unlockedSkills.contains(skillId);
    }

    public boolean hasPassive(ResourceLocation passiveId) {
        return unlockedPassives.contains(passiveId);
    }

    public boolean isPassiveEnabled(ResourceLocation passiveId) {
        return !unnamed && !hushed && hasPassive(passiveId) && !disabledPassives.contains(passiveId);
    }

    public boolean isSinEnabled(ResourceLocation passiveId) {
        return MagicPassiveContent.isSinPassive(passiveId) && isPassiveEnabled(passiveId);
    }

    public int passiveLevel(ResourceLocation passiveId) {
        if (!hasPassive(passiveId)) {
            return 0;
        }
        MagicPassiveDefinition definition = MagicPassiveContent.get(passiveId);
        int max = definition == null ? 1 : definition.maxLevel();
        return clamp(passiveLevels.getOrDefault(passiveId, 1), 1, max);
    }

    public float passiveReduction(ResourceLocation passiveId) {
        MagicPassiveDefinition definition = MagicPassiveContent.get(passiveId);
        if (definition == null || !isPassiveEnabled(passiveId)) {
            return 0.0F;
        }
        return Math.min(1.0F, passiveLevel(passiveId) * definition.reductionPerLevel());
    }

    public boolean hasCurse(ResourceLocation curseId) {
        return activeCurses.contains(curseId);
    }

    public boolean hasClass(ResourceLocation classId) {
        MagicalClassProgress progress = classProgress.get(classId);
        return progress != null && progress.unlocked();
    }

    /**
     * Whether onboarding is over: the wielder holds a root they could have been offered.
     *
     * <p><b>A secret root does not count, and leaving it out of this loop is a softlock rather
     * than an untidiness.</b> Two call sites read this and both of them are one-way: the login
     * tick stops reopening the starting-class chooser, and {@link #chooseStartingClass} refuses
     * for good. So a player who took the Sword Summoner by finding its rite - a root nothing ever
     * offered them - would silently lose Warrior, Mystic and every tree under them, permanently,
     * with nothing logged. {@code ClassVisibilityTest} pins this along with the other six
     * enumeration points that have to respect the flag.
     */
    public boolean hasAnyRootClass() {
        for (MagicalClassDefinition definition : MagicalClasses.roots()) {
            if (definition.secret()) {
                continue;
            }
            if (hasClass(definition.id())) {
                return true;
            }
        }
        return false;
    }

    public MagicalClassProgress classProgressFor(ResourceLocation classId) {
        return classProgress.computeIfAbsent(classId, ignored -> new MagicalClassProgress());
    }

    public boolean unlockClass(ResourceLocation classId) {
        return unlockClass(null, classId);
    }

    public boolean unlockClass(ServerPlayer player, ResourceLocation classId) {
        if (MagicalClasses.get(classId) == null) {
            return false;
        }
        MagicalClassProgress progress = classProgressFor(classId);
        if (progress.unlocked()) {
            return false;
        }
        progress.unlock();
        unlockClassRewards(MagicalClasses.get(classId), player);
        return true;
    }

    public boolean chooseStartingClass(ServerPlayer player, ResourceLocation classId) {
        if (!MagicalClasses.isStartingRoot(classId) || hasAnyRootClass()) {
            return false;
        }
        return unlockClass(player, classId);
    }

    public boolean evolveClass(ResourceLocation classId) {
        return evolveClass(null, classId);
    }

    /**
     * Take a node of a class evolution tree. Branches converge, so owning <em>any one</em> parent is
     * enough. The XP cost is spent from the tree's base pool rather than merely compared against it,
     * which is what stops a player eventually owning every node.
     */
    public boolean evolveClass(ServerPlayer player, ResourceLocation classId) {
        MagicalClassDefinition definition = MagicalClasses.get(classId);
        if (definition == null || definition.isBase() || hasClass(classId)) {
            return false;
        }
        if (definition.parents().stream().noneMatch(this::hasClass)) {
            return false;
        }
        // The Esper fork: one -kinesis path, for good.
        if (MagicalClasses.forkTakenInstead(classId, this::hasClass) != null) {
            return false;
        }
        MagicalClassProgress pool = classProgressFor(MagicalClasses.baseOf(classId));
        if (!pool.spendXp(definition.xpCost())) {
            return false;
        }
        classProgressFor(classId).unlock();
        unlockClassRewards(definition, player);
        // The saved SwordArray carries no rules, so the rung has to be pushed onto it the instant
        // it changes. SwordService.slowTick re-derives it every ten ticks and would self-correct
        // within half a second, but an evolve followed by a plant in the same tick would plant
        // against the rung below and the shape would be silently re-filtered down to its caps.
        if (player != null) {
            com.efkrdnz.magical.magic.sword.SwordService.refreshRung(player, this);
        }
        return true;
    }

    /** True when the node can be taken right now: not owned, a parent owned, and the pool covers the cost. */
    public boolean canEvolveClass(ResourceLocation classId) {
        MagicalClassDefinition definition = MagicalClasses.get(classId);
        return definition != null
                && !definition.isBase()
                && !hasClass(classId)
                && definition.parents().stream().anyMatch(this::hasClass)
                && MagicalClasses.forkTakenInstead(classId, this::hasClass) == null
                && classProgressFor(MagicalClasses.baseOf(classId)).xp() >= definition.xpCost();
    }

    /** XP always pools at the base of the tree, so callers may pass any node of it. */
    public void addClassXp(ResourceLocation classId, int amount) {
        ResourceLocation baseId = MagicalClasses.baseOf(classId);
        if (hasClass(baseId)) {
            classProgressFor(baseId).addXp(amount);
        }
    }

    /** The spendable XP of the tree the given node belongs to. */
    public int classXpPool(ResourceLocation classId) {
        return classProgressFor(MagicalClasses.baseOf(classId)).xp();
    }

    public boolean unlock(ResourceLocation skillId) {
        if (MagicContent.get(skillId) == null) {
            return false;
        }
        if (com.efkrdnz.magical.magic.kinesis.KinesisLadder.isLadder(skillId.getPath())) {
            return unlockKinesisRung(skillId);
        }
        tuning.computeIfAbsent(skillId, ignored -> MagicSkillTuning.DEFAULT);
        boolean changed = unlockedSkills.add(skillId);
        if (MagicContent.GABRIEL.id().equals(skillId)) {
            for (MagicSkillDefinition subSkill : MagicContent.gabrielSubSkills()) {
                tuning.computeIfAbsent(subSkill.id(), ignored -> MagicSkillTuning.DEFAULT);
                unlockedSkills.add(subSkill.id());
            }
        }
        if (MagicContent.SOVEREIGN_AEGIS.id().equals(skillId)) {
            for (MagicSkillDefinition subSkill : MagicContent.sovereignAegisSubSkills()) {
                tuning.computeIfAbsent(subSkill.id(), ignored -> MagicSkillTuning.DEFAULT);
                unlockedSkills.add(subSkill.id());
            }
        }
        if (MagicContent.BLACK_FLAMES.id().equals(skillId)) {
            for (MagicSkillDefinition subSkill : MagicContent.blackFlamesSubSkills()) {
                tuning.computeIfAbsent(subSkill.id(), ignored -> MagicSkillTuning.DEFAULT);
                unlockedSkills.add(subSkill.id());
            }
        }
        if (MagicContent.SOUL_VOW.id().equals(skillId)) {
            for (MagicSkillDefinition subSkill : MagicContent.soulVowSubSkills()) {
                tuning.computeIfAbsent(subSkill.id(), ignored -> MagicSkillTuning.DEFAULT);
                unlockedSkills.add(subSkill.id());
            }
        }
        if (MagicContent.SPATIAL_ARSENAL.id().equals(skillId)) {
            for (MagicSkillDefinition subSkill : MagicContent.spatialArsenalSubSkills()) {
                tuning.computeIfAbsent(subSkill.id(), ignored -> MagicSkillTuning.DEFAULT);
                unlockedSkills.add(subSkill.id());
            }
        }
        return changed;
    }

    public boolean setAuthority(ResourceLocation authorityId) {
        AuthorityDefinition definition = AuthorityContent.get(authorityId);
        if (definition == null) {
            return false;
        }
        if (authorityId.equals(this.authorityId)) {
            return false;
        }
        clearAuthoritySkills();
        this.authorityId = authorityId;
        definition.skillIds().forEach(this::unlock);
        syncHandSkills();
        return true;
    }

    public void clearAuthority() {
        clearAuthoritySkills();
        authorityId = null;
        syncHandSkills();
        activeSubspaceEntityId = -1;
        fracture.reset();
        // The Grimoire is not the Authority's: its Library and incantations stay with the player.
        weave.clear();
        mind.clear();
        ledger.clear();
        paradox.clear();
        anchor.clear();
        sound.clear();
        swordArray.clear();
        clearSoulBond();
    }

    public void setActiveSubspaceEntityId(int entityId) {
        activeSubspaceEntityId = entityId;
    }

    public void setAnchorSigil(String dimension, BlockPos pos, int ticks) {
        anchorSigilDimension = dimension == null ? "" : dimension;
        anchorSigilX = pos.getX();
        anchorSigilY = pos.getY();
        anchorSigilZ = pos.getZ();
        anchorSigilTicks = Math.max(1, ticks);
    }

    public void clearAnchorSigil() {
        anchorSigilDimension = "";
        anchorSigilTicks = 0;
    }

    public void setMirrorDecoyEntityId(int entityId) {
        mirrorDecoyEntityId = entityId;
    }

    public void setNullThreadEntityId(int entityId) {
        nullThreadEntityId = entityId;
    }

    public void setBlackFlamesImbue(int ticks, float damage, float knockback) {
        blackFlamesImbueTicks = Math.max(0, ticks);
        blackFlamesImbueDamage = Math.max(0.0F, damage);
        blackFlamesImbueKnockback = Math.max(0.0F, knockback);
    }

    public void clearBlackFlamesImbue() {
        blackFlamesImbueTicks = 0;
        blackFlamesImbueDamage = 0.0F;
        blackFlamesImbueKnockback = 0.0F;
    }

    public void setSoulBond(String dimension, UUID entityUuid) {
        soulBondDimension = dimension == null ? "" : dimension;
        soulBondEntityUuid = entityUuid;
        soulBondCollapseEntityUuid = null;
        soulBondCollapseTicks = 0;
    }

    public void clearSoulBond() {
        soulBondDimension = "";
        soulBondEntityUuid = null;
        soulBondCollapseEntityUuid = null;
        soulBondCollapseTicks = 0;
    }

    public void startSoulBondCollapse(UUID fallenEntityUuid, int ticks) {
        soulBondCollapseEntityUuid = fallenEntityUuid;
        soulBondCollapseTicks = Math.max(soulBondCollapseTicks, ticks);
    }

    private void clearAuthoritySkills() {
        if (authorityId == null) {
            return;
        }
        AuthorityDefinition current = AuthorityContent.get(authorityId);
        if (current != null) {
            for (ResourceLocation skillId : current.skillIds()) {
                removeSkill(skillId);
            }
        }
        // What was made of the Authority goes with it.
        for (ResourceLocation skillId : AuthorityContent.fusedWith(authorityId)) {
            removeSkill(skillId);
        }
    }

    /**
     * A rung of a kinesis ladder. A wielder owns at most one rung of a path, so unlocking one is
     * monotone: under a higher rung it changes nothing, over a lower one it takes the lower one's
     * place. That makes it safe to call in any order, which matters because every owned class
     * re-grants its skills on load, in no particular order. The gestures come with the rung, and a save
     * from before one of them existed is given it here.
     */
    private boolean unlockKinesisRung(ResourceLocation rungId) {
        String path = rungId.getPath();
        ResourceLocation owned = ownedKinesisRung(path);
        if (owned != null && !com.efkrdnz.magical.magic.kinesis.KinesisLadder.isBelow(owned.getPath(), path)) {
            grantKinesisModes(owned);
            return false;
        }
        if (owned != null) {
            supersedeKinesisRung(owned, rungId);
        } else {
            tuning.computeIfAbsent(rungId, ignored -> MagicSkillTuning.DEFAULT);
            unlockedSkills.add(rungId);
        }
        grantKinesisModes(rungId);
        return true;
    }

    private void grantKinesisModes(ResourceLocation rungId) {
        for (MagicSkillDefinition mode : MagicContent.kinesisModeDefinitions(rungId)) {
            tuning.computeIfAbsent(mode.id(), ignored -> MagicSkillTuning.DEFAULT);
            unlockedSkills.add(mode.id());
        }
        syncHandSkills();
    }

    /** What the hands and something else make together is there while both are; its tuning stays. */
    private void syncHandSkills() {
        List<MagicSkillDefinition> theirs = MagicContent.handSkills(com.efkrdnz.magical.magic.kinesis.KinesisService.bonds(this));
        for (MagicSkillDefinition skill : MagicContent.handSkills()) {
            if (theirs.contains(skill)) {
                tuning.computeIfAbsent(skill.id(), ignored -> MagicSkillTuning.DEFAULT);
                unlockedSkills.add(skill.id());
            } else {
                unlockedSkills.remove(skill.id());
            }
        }
    }

    /** The rung of the same path as {@code ladderPath} this wielder owns, or null. */
    public ResourceLocation ownedKinesisRung(String ladderPath) {
        com.efkrdnz.magical.magic.kinesis.KinesisLadder.Family family =
                com.efkrdnz.magical.magic.kinesis.KinesisLadder.familyOf(ladderPath);
        if (family == null) {
            return null;
        }
        for (String rung : family.rungs()) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(com.efkrdnz.magical.MagicalMod.MODID, rung);
            if (unlockedSkills.contains(id)) {
                return id;
            }
        }
        return null;
    }

    /**
     * The climb: the higher rung takes the lower one's place in every loadout, its tuning and its
     * clock, and the lower one is gone. Not {@link #removeSkill}, which would take the shared modes
     * with it.
     */
    private void supersedeKinesisRung(ResourceLocation lower, ResourceLocation higher) {
        unlockedSkills.remove(lower);
        unlockedSkills.add(higher);
        MagicSkillTuning carried = tuning.remove(lower);
        tuning.put(higher, carried != null ? carried : MagicSkillTuning.DEFAULT);
        for (MagicLoadout loadout : loadouts) {
            for (int slot = 0; slot < loadout.size(); slot++) {
                if (lower.equals(loadout.slot(slot))) {
                    loadout.setSlot(slot, higher);
                }
            }
        }
        setSkillCooldown(higher, skillCooldown(lower));
        setSkillCooldown(lower, 0);
        skillPerks.remove(lower);
        refreshLoadoutCooldownsFromSkills();
    }

    public boolean removeSkill(ResourceLocation skillId) {
        if (MagicContent.get(skillId) == null) {
            return false;
        }
        boolean removed = unlockedSkills.remove(skillId);
        if (!removed) {
            return false;
        }
        // A rung's modes are shared down the ladder, and a wielder holds one rung, so the modes go
        // with whichever rung is removed.
        MagicContent.kinesisModeDefinitions(skillId).forEach(mode -> removeSkill(mode.id()));
        syncHandSkills();
        if (MagicContent.GABRIEL.id().equals(skillId)) {
            MagicContent.gabrielSubSkills().forEach(subSkill -> removeSkill(subSkill.id()));
        }
        if (MagicContent.SOVEREIGN_AEGIS.id().equals(skillId)) {
            MagicContent.sovereignAegisSubSkills().forEach(subSkill -> removeSkill(subSkill.id()));
        }
        if (MagicContent.BLACK_FLAMES.id().equals(skillId)) {
            MagicContent.blackFlamesSubSkills().forEach(subSkill -> removeSkill(subSkill.id()));
        }
        if (MagicContent.SOUL_VOW.id().equals(skillId)) {
            MagicContent.soulVowSubSkills().forEach(subSkill -> removeSkill(subSkill.id()));
            clearSoulBond();
        }
        if (MagicContent.SPATIAL_ARSENAL.id().equals(skillId)) {
            MagicContent.spatialArsenalSubSkills().forEach(subSkill -> removeSkill(subSkill.id()));
        }
        // Every loadout, not merely the active one: a skill left bound in an inactive loadout would
        // come back the moment the player switched to it.
        for (MagicLoadout loadout : loadouts) {
            loadout.forget(skillId);
        }
        refreshLoadoutCooldownsFromSkills();
        tuning.remove(skillId);
        skillPerks.remove(skillId);
        setSkillCooldown(skillId, 0);
        cooldownEchoCounters.remove(skillId);
        envyProgress.remove(skillId);
        return true;
    }

    public void unlockAll(Set<ResourceLocation> ids) {
        ids.forEach(this::unlock);
    }

    /**
     * The first-spawn grant: the universal starter, then the race's own skill.
     *
     * <p>That second slot used to be a random roll. It is the race's now, so what a character wakes
     * up able to do follows from the one decision the player actually made. A state with no race
     * still rolls, which only happens if the chooser was configured away.
     */
    /** Unlocks whatever of {@link MagicContent#BASE_MAGIC} is missing; true when anything was. */
    public boolean grantBaseMagic() {
        boolean changed = false;
        for (ResourceLocation skillId : MagicContent.BASE_MAGIC) {
            if (!unlockedSkills.contains(skillId)) {
                changed |= unlock(skillId);
            }
        }
        return changed;
    }

    public List<ResourceLocation> unlockStarterAwakening(ServerPlayer player) {
        List<ResourceLocation> unlocked = new ArrayList<>();
        for (ResourceLocation skillId : MagicContent.STARTER_UNLOCKS) {
            if (unlock(skillId)) {
                unlocked.add(skillId);
            }
        }
        MagicalRace chosen = race();
        ResourceLocation bonus = chosen != null
                ? chosen.starterSkill()
                : MagicContent.randomStarterBonusSkill(unlockedSkills, player == null ? net.minecraft.util.RandomSource.create() : player.getRandom());
        if (bonus != null && unlock(bonus)) {
            unlocked.add(bonus);
        }
        return unlocked;
    }

    public boolean unlockPassive(ResourceLocation passiveId) {
        MagicPassiveDefinition definition = MagicPassiveContent.get(passiveId);
        if (definition == null || definition.curse()) {
            return false;
        }
        if (unlockedPassives.contains(passiveId)) {
            // Owning it again changes nothing, least of all its checkbox. Every class re-grants its
            // passives on each load, and the client loads every sync, so clearing the disabled flag
            // here switched a class passive back on the moment its owner switched it off.
            passiveLevels.putIfAbsent(passiveId, 1);
            return false;
        }
        disabledPassives.remove(passiveId);
        passiveDisabledAtMillis.remove(passiveId);
        passiveLevels.put(passiveId, Math.max(1, passiveLevels.getOrDefault(passiveId, 1)));
        ResourceLocation linkedCurse = MagicPassiveContent.linkedCurseForSinPassive(passiveId);
        if (linkedCurse != null) {
            activeCurses.add(linkedCurse);
        }
        if (MagicPassiveContent.SIN_GREED.id().equals(passiveId)) {
            unlock(MagicContent.VAULT_OF_AVARICE.id());
        }
        return unlockedPassives.add(passiveId);
    }

    public boolean removePassive(ResourceLocation passiveId) {
        MagicPassiveDefinition definition = MagicPassiveContent.get(passiveId);
        if (definition == null || definition.curse()) {
            return false;
        }
        boolean removed = unlockedPassives.remove(passiveId);
        if (!removed) {
            return false;
        }
        disabledPassives.remove(passiveId);
        passiveDisabledAtMillis.remove(passiveId);
        passiveLevels.remove(passiveId);
        ResourceLocation linkedCurse = MagicPassiveContent.linkedCurseForSinPassive(passiveId);
        if (linkedCurse != null) {
            activeCurses.remove(linkedCurse);
        }
        if (MagicPassiveContent.SIN_GREED.id().equals(passiveId)) {
            removeSkill(MagicContent.VAULT_OF_AVARICE.id());
        }
        clearPassiveRuntimeState(passiveId);
        // A clock left behind would keep counting for a passive that is no longer there.
        ritualTicks.remove(passiveId);
        return true;
    }

    public boolean setPassiveLevel(ResourceLocation passiveId, int level) {
        MagicPassiveDefinition definition = MagicPassiveContent.get(passiveId);
        if (definition == null || definition.curse()) {
            return false;
        }
        unlockPassive(passiveId);
        passiveLevels.put(passiveId, clamp(level, 1, definition.maxLevel()));
        return true;
    }

    public void unlockPassives(Set<ResourceLocation> ids) {
        ids.forEach(this::unlockPassive);
    }

    public int towerClearedFloor(ResourceLocation towerId) {
        return Math.max(0, towerClears.getOrDefault(towerId, 0));
    }

    public boolean markTowerFloorCleared(ResourceLocation towerId, int floor) {
        int safeFloor = Math.max(0, floor);
        if (safeFloor <= towerClearedFloor(towerId)) {
            return false;
        }
        towerClears.put(towerId, safeFloor);
        return true;
    }

    public Map<ResourceLocation, Integer> towerClears() {
        return Map.copyOf(towerClears);
    }

    public boolean hasClaimedTowerReward(ResourceLocation towerId, int floor) {
        return claimedTowerRewards.contains(towerRewardKey(towerId, floor));
    }

    public boolean claimTowerReward(ResourceLocation towerId, int floor) {
        return claimedTowerRewards.add(towerRewardKey(towerId, floor));
    }

    private static String towerRewardKey(ResourceLocation towerId, int floor) {
        return towerId + "#" + Math.max(0, floor);
    }

    public void togglePassive(ResourceLocation passiveId) {
        if (!hasPassive(passiveId) || MagicPassiveContent.isRacePassive(passiveId)) {
            // A race passive has no checkbox: it is what the player is, not something they switched on.
            return;
        }
        if (ritualTicks.containsKey(passiveId)) {
            // Neither half of a pact is yours to switch off. A boon you could drop would be
            // harmless; a price you could drop would be the whole ability for free, and the two
            // are the same row in the same list, so the rule is one rule. The clock is the only
            // way out, and for a Blood Debt there is not even that.
            return;
        }
        if (disabledPassives.remove(passiveId)) {
            passiveDisabledAtMillis.remove(passiveId);
            ResourceLocation linkedCurse = MagicPassiveContent.linkedCurseForSinPassive(passiveId);
            if (linkedCurse != null) {
                activeCurses.add(linkedCurse);
            }
        } else {
            disabledPassives.add(passiveId);
            passiveDisabledAtMillis.put(passiveId, System.currentTimeMillis());
        }
    }

    public boolean addCurse(ResourceLocation curseId) {
        MagicPassiveDefinition definition = MagicPassiveContent.get(curseId);
        return definition != null && definition.curse() && activeCurses.add(curseId);
    }

    public boolean canDispelCurse(ResourceLocation curseId) {
        MagicPassiveDefinition definition = MagicPassiveContent.get(curseId);
        ResourceLocation linkedSinPassive = MagicPassiveContent.linkedSinPassiveForCurse(curseId);
        if (linkedSinPassive != null) {
            return definition != null
                    && definition.curse()
                    && hasCurse(curseId)
                    && hasPassive(linkedSinPassive)
                    && disabledPassives.contains(linkedSinPassive)
                    && sinCurseDispelRemainingMillis(curseId) <= 0L;
        }
        // The Corruption curse is a statement about how much you are carrying, so the codex button
        // cannot argue with it: pay the debt down first - which only Purification does - and only
        // then is there anything left to dispel.
        if (curseId.equals(MagicPassiveContent.CORRUPTION_CURSE.id()) && corruption >= DarkService.CURSE_AT) {
            return false;
        }
        return definition != null
                && definition.curse()
                && hasCurse(curseId)
                && proficiencyLevel() >= definition.requiredProficiencyToDispel()
                && mana >= definition.dispelManaCost();
    }

    public long sinCurseDispelRemainingMillis(ResourceLocation curseId) {
        ResourceLocation linkedSinPassive = MagicPassiveContent.linkedSinPassiveForCurse(curseId);
        if (linkedSinPassive == null || !hasPassive(linkedSinPassive) || !disabledPassives.contains(linkedSinPassive)) {
            return SIN_CURSE_DISPEL_WAIT_MILLIS;
        }
        long disabledAt = passiveDisabledAtMillis.getOrDefault(linkedSinPassive, System.currentTimeMillis());
        return Math.max(0L, SIN_CURSE_DISPEL_WAIT_MILLIS - (System.currentTimeMillis() - disabledAt));
    }

    public ResourceLocation linkedSinPassiveForCurse(ResourceLocation curseId) {
        return MagicPassiveContent.linkedSinPassiveForCurse(curseId);
    }

    public boolean dispelCurse(ResourceLocation curseId) {
        if (!canDispelCurse(curseId)) {
            return false;
        }
        MagicPassiveDefinition definition = MagicPassiveContent.get(curseId);
        if (MagicPassiveContent.linkedSinPassiveForCurse(curseId) == null) {
            mana -= definition.dispelManaCost();
        }
        return activeCurses.remove(curseId);
    }

    public void setMana(int mana) {
        this.mana = clamp(unnamed ? Math.min(this.mana, mana) : mana, 0, maxMana());
    }

    public void setBarrier(int barrier) {
        this.barrier = clamp(unnamed ? Math.min(this.barrier, barrier) : barrier, 0, maxBarrier());
    }

    public void addMana(int amount) {
        setMana(mana + amount);
    }

    public void addBarrier(int amount) {
        setBarrier(barrier + amount);
    }

    /**
     * Demon's corruption resistance, applied where sin is added rather than where it is spent.
     *
     * <p>Only growth is damped. A reduction passes through whole, so resistance can never make a
     * gauge harder to clear than it is for anyone else.
     */
    private int dampenSinGain(int amount) {
        if (amount <= 0 || !isPassiveEnabled(MagicPassiveContent.CORRUPTION_RESISTANCE.id())) {
            return amount;
        }
        return Math.max(1, Math.round(amount * RacePassives.CORRUPTION_SIN_SCALE));
    }

    public void addPride(int amount) {
        prideGauge = clamp(prideGauge + dampenSinGain(amount), 0, MAX_SIN_GAUGE);
    }

    public void addWrath(int amount) {
        wrathGauge = clamp(wrathGauge + dampenSinGain(amount), 0, MAX_SIN_GAUGE);
    }

    public void addGreedHoard(int amount) {
        greedHoard = clamp(greedHoard + dampenSinGain(amount), 0, MAX_GREED_HOARD);
    }

    public void addSlothStillness(int amount) {
        slothStillness = clamp(slothStillness + dampenSinGain(amount), 0, MAX_SIN_GAUGE);
    }

    public void reduceSlothStillness(int amount) {
        slothStillness = clamp(slothStillness - amount, 0, MAX_SIN_GAUGE);
    }

    public void markSlothRested(long day, int durationTicks) {
        lastSlothRestDay = day;
        lastSlothPenaltyDay = Math.max(lastSlothPenaltyDay, day);
        restedStillnessTicks = Math.max(restedStillnessTicks, durationTicks);
        slothBedTicks = 0;
    }

    public void markSlothPenalty(long day) {
        lastSlothPenaltyDay = day;
    }

    public void incrementSlothBedTicks() {
        slothBedTicks++;
    }

    public void resetSlothBedTicks() {
        slothBedTicks = 0;
    }

    public int slothBedTicks() {
        return slothBedTicks;
    }

    public void addManaCharge(int level, int durationTicks) {
        manaChargeLevel = clamp(Math.max(manaChargeLevel, level), 1, 5);
        manaChargeTicks = Math.max(manaChargeTicks, durationTicks);
    }

    public void setGluttonyCooldown(int ticks) {
        gluttonyCooldownTicks = Math.max(gluttonyCooldownTicks, ticks);
    }

    public float consumeWrathPower() {
        float power = Math.min(0.45F, wrathGauge / (float) MAX_SIN_GAUGE * 0.45F);
        wrathGauge = 0;
        return power;
    }

    public float consumePridePower() {
        float power = Math.min(0.35F, prideGauge / (float) MAX_SIN_GAUGE * 0.35F);
        prideGauge = Math.max(0, prideGauge / 3);
        return power;
    }

    public void addProficiency(int amount) {
        addProficiency(null, amount);
    }

    public void addProficiency(ServerPlayer player, int amount) {
        int previousLevel = proficiencyLevel();
        proficiencyXp = Math.max(0, proficiencyXp + amount);
        grantProficiencyRewards(player, previousLevel, proficiencyLevel());
    }

    public void setProficiencyXp(int xp) {
        setProficiencyXp(null, xp);
    }

    public void setProficiencyXp(ServerPlayer player, int xp) {
        int previousLevel = proficiencyLevel();
        proficiencyXp = Math.max(0, xp);
        grantProficiencyRewards(player, previousLevel, proficiencyLevel());
    }

    public boolean spendMana(int amount) {
        if (mana < amount) {
            return false;
        }
        mana -= amount;
        return true;
    }

    public boolean spendManaWithGreedHoard(int amount) {
        if (spendMana(amount)) {
            return true;
        }
        if (!isSinEnabled(MagicPassiveContent.SIN_GREED.id()) || greedHoard <= 0) {
            return false;
        }
        int missing = amount - mana;
        int manaFromHoard = Math.min(missing, greedHoard / 2);
        if (mana + manaFromHoard < amount) {
            return false;
        }
        greedHoard -= manaFromHoard * 2;
        mana = Math.max(0, mana + manaFromHoard - amount);
        return true;
    }

    public boolean spendManaWithBarrierConversion(int amount) {
        if (spendMana(amount)) {
            return true;
        }
        if (!isPassiveEnabled(MagicPassiveContent.BARRIER_CONVERSION.id()) || barrier <= 0) {
            return false;
        }
        int missing = amount - mana;
        int level = passiveLevel(MagicPassiveContent.BARRIER_CONVERSION.id());
        int barrierPerMana = Math.max(2, 7 - level);
        int barrierNeeded = missing * barrierPerMana;
        if (barrier < barrierNeeded) {
            return false;
        }
        barrier -= barrierNeeded;
        mana = 0;
        return true;
    }

    public boolean spendManaWithVaultTap(int amount) {
        if (!isPassiveEnabled(MagicPassiveContent.VAULT_TAP.id()) || mana >= amount) {
            return false;
        }
        int missing = amount - mana;
        int vaultCost = missing * 3;
        if (manaVault < vaultCost) {
            return false;
        }
        manaVault -= vaultCost;
        mana = 0;
        return true;
    }

    public int depositAllManaToVault() {
        int deposited = mana;
        if (deposited <= 0) {
            return 0;
        }
        manaVault = Math.max(0, manaVault + deposited);
        mana = 0;
        return deposited;
    }

    public boolean buyMaxManaUpgrade() {
        int price = greedUpgradePrice(manaBoostPurchases);
        if (manaVault < price) {
            return false;
        }
        manaVault -= price;
        manaBoostPurchases++;
        maxManaBonus += 10;
        setMana(mana);
        return true;
    }

    public boolean buyMaxBarrierUpgrade() {
        int price = greedUpgradePrice(barrierBoostPurchases);
        if (manaVault < price) {
            return false;
        }
        manaVault -= price;
        barrierBoostPurchases++;
        maxBarrierBonus += 4;
        setBarrier(barrier);
        return true;
    }

    public boolean buyShopPassive(ResourceLocation passiveId) {
        MagicPassiveDefinition definition = MagicPassiveContent.get(passiveId);
        if (definition == null || definition.curse() || definition.shopTier() <= 0 || definition.shopCost() <= 0 || hasPassive(passiveId)) {
            return false;
        }
        if (greedShopTier() < definition.shopTier() || manaVault < definition.shopCost()) {
            return false;
        }
        manaVault -= definition.shopCost();
        unlockPassive(passiveId);
        return true;
    }

    public static int greedUpgradePrice(int existingPurchases) {
        int next = Math.max(1, existingPurchases + 1);
        if (next <= 10) {
            return next * 1000;
        }
        if (next <= 14) {
            return 10000 + (next - 10) * 2500;
        }
        if (next <= 20) {
            return 20000 + (next - 14) * 5000;
        }
        return 50000 + (next - 20) * 10000;
    }

    public void refillMana() {
        mana = maxMana();
    }

    public boolean refillBarrierFromMana() {
        if (barrier >= maxBarrier()) {
            return false;
        }
        int manaPerStep = MagicalConfig.BARRIER_REFILL_MANA_COST.get();
        int barrierPerStep = MagicalConfig.BARRIER_PER_REFILL.get();
        if (mana < manaPerStep) {
            return false;
        }
        mana -= manaPerStep;
        barrier = Math.min(maxBarrier(), barrier + barrierPerStep);
        return true;
    }

    /**
     * Runs an incoming blow through the barrier and returns what is left for the health bar.
     *
     * <p>The reduction applies to what the barrier actually soaks, not to the whole blow: a point
     * of barrier stops more than a point of damage, and anything past what the barrier could cover
     * arrives undiminished. Reducing the overflow too would mean a nearly empty barrier protected
     * the player almost as well as a full one, which is the opposite of what a pool is for.
     *
     * <p>The player is pinned at twenty health by design, so this is the only place in the mod
     * where levelling makes a hit land softer. It runs at step 9 of
     * {@code MagicGameplayEvents.onIncomingDamage} - after the multiplicative passives and before
     * vanilla armour - and that ordering is load-bearing.
     */
    public float absorbDamage(float amount) {
        if (amount <= 0.0F || barrier <= 0) {
            return amount;
        }
        float factor = 1.0F - barrierReduction();
        // How much raw damage this barrier can cover, which is more than its own size once the
        // reduction is running. Guarded against a factor of zero even though the cap forbids it.
        float coverable = factor <= 0.0F ? Float.MAX_VALUE : barrier / factor;
        float covered = Math.min(amount, coverable);
        barrier -= Math.round(covered * factor);
        return amount - covered;
    }

    public void equip(int slot, ResourceLocation skillId) {
        if (slot < 0 || slot >= MagicContent.LOADOUT_SIZE || !hasUnlocked(skillId)) {
            return;
        }
        activeLoadout().setSlot(slot, skillId);
        slotCooldowns[slot] = skillCooldown(skillId);
    }

    public void clearSlot(int slot) {
        if (slot < 0 || slot >= MagicContent.LOADOUT_SIZE) {
            return;
        }
        activeLoadout().setSlot(slot, null);
        slotCooldowns[slot] = 0;
    }

    public void adjustTuning(ResourceLocation skillId, MagicTuningStat stat, int delta) {
        if (!hasUnlocked(skillId)) {
            return;
        }
        int budget = tuningLimit();
        MagicSkillTuning next = tuningFor(skillId).adjust(stat, delta, budget);
        if (!next.fitsIn(budget)) {
            // Refused rather than clamped: the player has spent the budget, and the way to afford
            // this point is to take one back off another stat.
            return;
        }
        tuning.put(skillId, next);
    }

    /**
     * Points available to divide across one skill's stats.
     *
     * <p>Per skill, not per player - and per <em>sub</em>-skill for the families, because tuning is
     * keyed by skill id and each sub-skill owns its own entry. Gabriel's four commands hold four
     * separate budgets.
     */
    public int tuningLimit() {
        // Adaptable is Human's whole identity - "can pursue nearly any path" read as build freedom
        // rather than as a stat. It shifts the ladder up a step (4/6/8/10/11/11) and is still held
        // under ABSOLUTE_MAX, so it buys an earlier choice, never a bigger one.
        int floor = MagicSkillTuning.MAX
                + (isPassiveEnabled(MagicPassiveContent.ADAPTABLE.id()) ? RacePassives.ADAPTABLE_BONUS_POINTS : 0);
        return Math.min(MagicSkillTuning.ABSOLUTE_MAX, floor + proficiencyLevel() * 2);
    }

    public static final int MAX_SPACE_WAYPOINTS = 24;

    public boolean addSpaceWaypoint(SpaceWaypoint waypoint) {
        if (waypoint == null || spaceWaypoints.size() >= MAX_SPACE_WAYPOINTS) {
            return false;
        }
        spaceWaypoints.add(waypoint);
        return true;
    }

    public boolean removeSpaceWaypoint(int index) {
        if (index < 0 || index >= spaceWaypoints.size()) {
            return false;
        }
        spaceWaypoints.remove(index);
        return true;
    }

    public SpaceWaypoint spaceWaypoint(int index) {
        return index < 0 || index >= spaceWaypoints.size() ? null : spaceWaypoints.get(index);
    }

    public int cooldown(int slot) {
        return slot >= 0 && slot < slotCooldowns.length ? slotCooldowns[slot] : 0;
    }

    public boolean isOnCooldown(int slot) {
        return cooldown(slot) > 0;
    }

    public void setCooldown(int slot, int ticks) {
        if (slot >= 0 && slot < slotCooldowns.length) {
            slotCooldowns[slot] = Math.max(0, ticks);
        }
    }

    public int skillCooldown(ResourceLocation skillId) {
        return skillId == null ? 0 : Math.max(0, skillCooldowns.getOrDefault(skillId, 0));
    }

    public boolean isSkillOnCooldown(ResourceLocation skillId) {
        return skillCooldown(skillId) > 0;
    }

    public void setSkillCooldown(ResourceLocation skillId, int ticks) {
        if (skillId == null) {
            return;
        }
        int cooldown = Math.max(0, ticks);
        if (cooldown == 0) {
            skillCooldowns.remove(skillId);
            cooldownTotals.remove(skillId);
        } else {
            skillCooldowns.put(skillId, cooldown);
            cooldownTotals.put(skillId, cooldown);
        }
        mirrorSkillCooldownToLoadout(skillId, cooldown);
        pendingCooldownSync.add(skillId);
    }

    public void clearCooldowns() {
        skillCooldowns.clear();
        cooldownTotals.clear();
        cooldownEchoCounters.clear();
        Arrays.fill(slotCooldowns, 0);
        pendingCooldownSync.clear();
        pendingCooldownReplaceAll = true;
    }

    /** The whole list, replacing whatever the client holds: login, respawn, a dimension change. */
    public void syncAllCooldowns(ServerPlayer player) {
        pendingCooldownReplaceAll = true;
        flushCooldownSync(player);
    }

    private void flushCooldownSync(ServerPlayer player) {
        if (!pendingCooldownReplaceAll && pendingCooldownSync.isEmpty()) {
            return;
        }
        List<com.efkrdnz.magical.network.CooldownSyncPayload.Entry> entries = new ArrayList<>();
        if (pendingCooldownReplaceAll) {
            skillCooldowns.forEach((id, left) -> entries.add(new com.efkrdnz.magical.network.CooldownSyncPayload.Entry(
                    id, left, cooldownTotals.getOrDefault(id, left))));
        } else {
            for (ResourceLocation id : pendingCooldownSync) {
                int left = skillCooldowns.getOrDefault(id, 0);
                entries.add(new com.efkrdnz.magical.network.CooldownSyncPayload.Entry(
                        id, left, left == 0 ? 0 : cooldownTotals.getOrDefault(id, left)));
            }
        }
        MagicalNetwork.sendCooldowns(player, new com.efkrdnz.magical.network.CooldownSyncPayload(pendingCooldownReplaceAll, entries));
        pendingCooldownReplaceAll = false;
        pendingCooldownSync.clear();
    }

    public boolean consumeCooldownEcho(ResourceLocation skillId) {
        if (skillId == null || !isPassiveEnabled(MagicPassiveContent.COOLDOWN_ECHO.id())) {
            return false;
        }
        int level = passiveLevel(MagicPassiveContent.COOLDOWN_ECHO.id());
        int threshold = Math.max(3, 6 - level);
        int count = cooldownEchoCounters.getOrDefault(skillId, 0) + 1;
        if (count >= threshold) {
            cooldownEchoCounters.remove(skillId);
            return true;
        }
        cooldownEchoCounters.put(skillId, count);
        return false;
    }

    public boolean tickTimedSinEffects(ServerPlayer player) {
        boolean changed = false;
        if (gluttonyCooldownTicks > 0) {
            gluttonyCooldownTicks--;
            changed = true;
        }
        if (restedStillnessTicks > 0) {
            restedStillnessTicks--;
            changed = true;
        }
        if (manaChargeTicks > 0) {
            manaChargeTicks--;
            if (player.tickCount % Math.max(8, 34 - manaChargeLevel * 5) == 0 && mana < maxMana()) {
                mana = Math.min(maxMana(), mana + Math.max(1, manaChargeLevel));
            }
            if (manaChargeTicks <= 0) {
                manaChargeLevel = 0;
            }
            changed = true;
        }
        if (wrathGauge > 0 && player.tickCount % 40 == 0) {
            wrathGauge = Math.max(0, wrathGauge - 2);
            changed = true;
        }
        if (prideGauge > 0 && player.tickCount % 60 == 0) {
            prideGauge = Math.max(0, prideGauge - 1);
            changed = true;
        }
        return changed;
    }

    public void recordEnvyExposure(ServerPlayer player, ResourceLocation skillId, float damage) {
        if (skillId == null || hasUnlocked(skillId) || !isSinEnabled(MagicPassiveContent.SIN_ENVY.id())) {
            return;
        }
        MagicSkillDefinition definition = MagicContent.get(skillId);
        if (definition == null || !MagicContent.envyMayAwaken(definition)) {
            return;
        }
        int required = envyRequired(definition);
        int gained = Math.max(1, Math.round(Math.max(1.0F, damage) * TierTables.envyGain(definition.tier())));
        int progress = Math.min(required, envyProgress.getOrDefault(skillId, 0) + gained);
        if (progress >= required && envyAwakens(player, definition)) {
            unlock(skillId);
            envyProgress.remove(skillId);
            player.displayClientMessage(Component.translatable("message.magical.envy_awakened", SkillNames.chat(definition)), false);
            return;
        }
        envyProgress.put(skillId, progress);
    }

    private boolean envyAwakens(ServerPlayer player, MagicSkillDefinition definition) {
        return player.getRandom().nextInt(100) < TierTables.envyChance(definition.tier());
    }

    /** Envy progress a skill needs to awaken; the HUD draws the satellite's gauge against it. */
    public int envyRequired(MagicSkillDefinition definition) {
        return TierTables.envyRequiredBase(definition.tier()) + Math.max(0, definition.baseManaCost());
    }

    public boolean tickServer(ServerPlayer player) {
        boolean changed = false;
        // The Corruption curse's whole effect, and the only curse in the file that has one: at the
        // top of the ladder mana stops coming back on its own. Everything else still refills it -
        // potions, vault taps, class passives - so the curse is a hard squeeze rather than a wall.
        boolean manaStilled = hasCurse(MagicPassiveContent.CORRUPTION_CURSE.id());
        if (!unnamed && !manaStilled && player.tickCount % MagicalConfig.MANA_REGEN_INTERVAL_TICKS.get() == 0 && mana < maxMana()) {
            mana = Math.min(maxMana(), mana + MagicalConfig.MANA_PER_REGEN.get());
            changed = true;
        }
        for (int i = 0; i < slotCooldowns.length; i++) {
            if (slotCooldowns[i] > 0) {
                slotCooldowns[i]--;
            }
        }
        if (!skillCooldowns.isEmpty()) {
            skillCooldowns.replaceAll((id, cooldown) -> Math.max(0, cooldown - 1));
            skillCooldowns.entrySet().removeIf(entry -> entry.getValue() <= 0);
            cooldownTotals.keySet().retainAll(skillCooldowns.keySet());
            refreshLoadoutCooldownsFromSkills();
        }
        // Deliberately does not set changed: like the cooldowns above it, this counts down without
        // costing a packet a tick. The client learns the value from the sync the cast already sends
        // and runs the countdown itself, for the greyed-out switcher.
        if (loadoutSwapLockTicks > 0) {
            loadoutSwapLockTicks--;
        }
        // Race comes first and gates everything under it: the awakening's second skill is the
        // race's, so granting it before the choice would hand out somebody else's magic. Same
        // re-opening trick as the class chooser below, for the same reason.
        boolean awaitingRace = MagicalConfig.STARTER_UNLOCK_ON_LOGIN.get() && !hasRace();
        if (awaitingRace && !CAPTURE_WORLD && player.tickCount > 40 && player.tickCount % 20 == 0
                && player.containerMenu == player.inventoryMenu) {
            RaceSelectService.open(player);
        }
        if (!awaitingRace && MagicalConfig.STARTER_UNLOCK_ON_LOGIN.get() && unlockedSkills.isEmpty()) {
            for (ResourceLocation skillId : unlockStarterAwakening(player)) {
                MagicSkillDefinition skill = MagicContent.get(skillId);
                if (skill != null) {
                    player.displayClientMessage(Component.translatable("message.magical.skill_unlocked", SkillNames.chat(skill)), false);
                }
            }
            changed = true;
        }
        // The Grimoire and its four incantations are everyone's magic, old characters' too. Granted after
        // the awakening above, which only runs on an empty book.
        if (!awaitingRace && grantBaseMagic()) {
            changed = true;
        }
        if (!awaitingRace && MagicalConfig.STARTER_UNLOCK_ON_LOGIN.get() && unlockedPassives.isEmpty()) {
            unlockPassives(MagicPassiveContent.STARTER_PASSIVES);
            changed = true;
        }
        // No starting class yet: put the chooser on screen and keep it there. Re-opening from the
        // server is what actually enforces the choice, since a client can close a container itself.
        if (!awaitingRace && !CAPTURE_WORLD && MagicalConfig.STARTER_UNLOCK_ON_LOGIN.get() && !hasAnyRootClass()
                && player.tickCount > 40 && player.tickCount % 20 == 0
                && player.containerMenu == player.inventoryMenu) {
            ClassSelectService.open(player);
        }
        if (tickTimedSinEffects(player)) {
            changed = true;
        }
        if (anchorSigilTicks > 0) {
            anchorSigilTicks--;
            if (anchorSigilTicks <= 0) {
                clearAnchorSigil();
                changed = true;
            }
        }
        if (blackFlamesImbueTicks > 0) {
            blackFlamesImbueTicks--;
            if (blackFlamesImbueTicks <= 0) {
                clearBlackFlamesImbue();
                changed = true;
            }
        }
        if (soulBondCollapseTicks > 0) {
            soulBondCollapseTicks--;
            if (soulBondCollapseTicks <= 0) {
                soulBondCollapseEntityUuid = null;
            }
            changed = true;
        }
        if (tickRitualPassives()) {
            changed = true;
        }
        if (ensureSinCursesForEnabledPassives()) {
            changed = true;
        }
        if (changed) {
            sync(player);
        }
        // Catches the slow-tick clear that never syncs, and anything set from an entity tick.
        flushCooldownSync(player);
        return changed;
    }

    public PlayerMagicState copy() {
        PlayerMagicState copy = new PlayerMagicState();
        copy.mana = mana;
        copy.skillPerks.putAll(skillPerks);
        copy.unnamed = unnamed;
        copy.hushed = hushed;
        copy.barrier = barrier;
        copy.proficiencyXp = proficiencyXp;
        copy.tuningBudgetVersion = tuningBudgetVersion;
        copy.pendingTuningRefunds = pendingTuningRefunds;
        copy.manaVault = manaVault;
        copy.maxManaBonus = maxManaBonus;
        copy.maxBarrierBonus = maxBarrierBonus;
        // Derived, but still copied: ClientMagicState rebuilds through copy(), so dropping these
        // here leaves the HUD drawing the base ceiling while the server spends the real one.
        copy.classMaxManaBonus = classMaxManaBonus;
        copy.classMaxBarrierBonus = classMaxBarrierBonus;
        copy.baseManaBonus = baseManaBonus;
        copy.baseBarrierBonus = baseBarrierBonus;
        // save() is the wire format and ClientMagicState rebuilds through copy(), so the Vessel
        // has to be in both or the HUD bar stays empty while the server spends a full one.
        copy.bloodVessel = bloodVessel;
        copy.openWoundTicks = openWoundTicks;
        // The client rebuilds through copy(), so a book left out here would save and load perfectly
        // on the server and open empty in the editor - in multiplayer only, after a resync, with
        // nothing logged anywhere.
        copy.bloodShapes = bloodShapes.copy();
        copy.selectedBloodShape = selectedBloodShape;
        copy.kinesisHold = kinesisHold;
        copy.foundBonds.addAll(foundBonds);
        copy.kinesisStance = kinesisStance;
        copy.kinesisModes.putAll(kinesisModes);
        copy.corruption = corruption;
        copy.notice = notice;
        copy.manaBoostPurchases = manaBoostPurchases;
        copy.barrierBoostPurchases = barrierBoostPurchases;
        copy.authorityId = authorityId;
        copy.raceId = raceId;
        copy.activeSubspaceEntityId = activeSubspaceEntityId;
        copy.fracture.copyFrom(fracture);
        copy.grimoire.copyFrom(grimoire);
        copy.weave.copyFrom(weave);
        copy.mind.copyFrom(mind);
        copy.sound.copyFrom(sound);
        copy.ledger.copyFrom(ledger);
        copy.paradox.copyFrom(paradox);
        copy.anchor.copyFrom(anchor);
        // The client rebuilds through copy(), so an Array left out here would save and load
        // perfectly on the server and arrive empty on the client - in multiplayer only, after a
        // resync, with nothing logged anywhere.
        copy.swordArray.copyFrom(swordArray);
        copy.anchorSigilDimension = anchorSigilDimension;
        copy.anchorSigilX = anchorSigilX;
        copy.anchorSigilY = anchorSigilY;
        copy.anchorSigilZ = anchorSigilZ;
        copy.anchorSigilTicks = anchorSigilTicks;
        copy.mirrorDecoyEntityId = mirrorDecoyEntityId;
        copy.nullThreadEntityId = nullThreadEntityId;
        copy.activeMagicBarrageEntityId = activeMagicBarrageEntityId;
        copy.blackFlamesImbueTicks = blackFlamesImbueTicks;
        copy.blackFlamesImbueDamage = blackFlamesImbueDamage;
        copy.blackFlamesImbueKnockback = blackFlamesImbueKnockback;
        copy.soulBondDimension = soulBondDimension;
        copy.soulBondEntityUuid = soulBondEntityUuid;
        copy.soulBondCollapseEntityUuid = soulBondCollapseEntityUuid;
        copy.soulBondCollapseTicks = soulBondCollapseTicks;
        copy.unlockedSkills.addAll(unlockedSkills);
        loadouts.forEach(loadout -> copy.loadouts.add(loadout.copy()));
        copy.activeLoadout = activeLoadout;
        copy.loadoutSwapLockTicks = loadoutSwapLockTicks;
        copy.prideGauge = prideGauge;
        copy.wrathGauge = wrathGauge;
        copy.greedHoard = greedHoard;
        copy.slothStillness = slothStillness;
        copy.restedStillnessTicks = restedStillnessTicks;
        copy.manaChargeTicks = manaChargeTicks;
        copy.manaChargeLevel = manaChargeLevel;
        copy.gluttonyCooldownTicks = gluttonyCooldownTicks;
        copy.slothBedTicks = slothBedTicks;
        copy.lastSlothRestDay = lastSlothRestDay;
        copy.lastSlothPenaltyDay = lastSlothPenaltyDay;
        copy.unlockedPassives.addAll(unlockedPassives);
        copy.disabledPassives.addAll(disabledPassives);
        copy.activeCurses.addAll(activeCurses);
        copy.passiveDisabledAtMillis.putAll(passiveDisabledAtMillis);
        copy.passiveLevels.putAll(passiveLevels);
        tuning.forEach((id, value) -> copy.tuning.put(id, value));
        classProgress.forEach((id, progress) -> copy.classProgress.put(id, progress.copy()));
        copy.skillCooldowns.putAll(skillCooldowns);
        copy.cooldownTotals.putAll(cooldownTotals);
        copy.cooldownEchoCounters.putAll(cooldownEchoCounters);
        copy.passiveCounters.putAll(passiveCounters);
        copy.ritualTicks.putAll(ritualTicks);
        copy.envyProgress.putAll(envyProgress);
        copy.towerClears.putAll(towerClears);
        copy.claimedTowerRewards.addAll(claimedTowerRewards);
        copy.spaceWaypoints.addAll(spaceWaypoints);
        System.arraycopy(slotCooldowns, 0, copy.slotCooldowns, 0, slotCooldowns.length);
        return copy;
    }

    /**
     * Push this state to the client that owns it.
     *
     * <p>This is called from over a hundred sites and some of them sit on a tick path, so it does
     * exactly one pass over the state: the tag it serialises is both the dedupe key and the packet
     * body. It used to make three passes - a deep copy for the attachment, a second deep copy for
     * the payload, then the serialise - and the attachment copy was actively wrong as well as
     * expensive, because it left every caller holding an object the attachment no longer used.
     */
    public void sync(ServerPlayer player) {
        flushCooldownSync(player);
        if (player.getData(MagicalAttachments.MAGIC_STATE.get()) != this) {
            // Every caller in the tree reads the attachment before mutating it, so this is the rare
            // path: a state that is not the player's own still has to be installed before it is sent.
            player.setData(MagicalAttachments.MAGIC_STATE.get(), copy());
        }
        CompoundTag snapshot = save();
        if (hushed) {
            snapshot.putBoolean(HUSHED_KEY, true);
        }
        if (snapshot.equals(lastSyncedTag)) {
            // Byte-identical to what this client was last given, so it already holds exactly this.
            return;
        }
        lastSyncedTag = snapshot;
        MagicalNetwork.syncMagicState(player, snapshot);
    }

    /** Sends the state even if it has not changed: a client that wrote ahead of a refusal is put back. */
    public void resync(ServerPlayer player) {
        lastSyncedTag = null;
        sync(player);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("mana", mana);
        CompoundTag perksTag = new CompoundTag();
        skillPerks.forEach((skill, perk) -> perksTag.putString(skill.toString(), perk.toString()));
        tag.put("skillPerks", perksTag);
        tag.putBoolean("unnamed", unnamed);
        tag.putInt("barrier", barrier);
        tag.putInt("proficiencyXp", proficiencyXp);
        tag.putInt("manaVault", manaVault);
        tag.putInt("maxManaBonus", maxManaBonus);
        tag.putInt("maxBarrierBonus", maxBarrierBonus);
        // These are derived server-side and re-computed every slow tick, so writing them to disk is
        // redundant - but save() is also the wire format, and the client has no way to derive them:
        // it never runs the passive handlers. Left out, the HUD reports the base pool while the
        // server spends the real one, and a race's bonus mana looks like a spell that costs nothing.
        tag.putInt("bloodVessel", bloodVessel);
        tag.putInt("openWoundTicks", openWoundTicks);
        // Omitted entirely while nothing is drawn: this is on the wire for every player on every
        // sync, and the overwhelming majority of them will never own the skill that writes it.
        if (!bloodShapes.isEmpty()) {
            tag.put("bloodShapes", bloodShapes.save());
            tag.putInt("selectedBloodShape", selectedBloodShape);
        }
        if (!foundBonds.isEmpty()) {
            ListTag found = new ListTag();
            foundBonds.forEach(bond -> found.add(StringTag.valueOf(bond.name())));
            tag.put("handBonds", found);
        }
        if (!kinesisHold.isEmpty()) {
            tag.putString("kinesisHold", kinesisHold);
        }
        if (!kinesisStance.isEmpty()) {
            tag.putString("kinesisStance", kinesisStance);
        }
        if (!kinesisModes.isEmpty()) {
            CompoundTag modes = new CompoundTag();
            kinesisModes.forEach(modes::putString);
            tag.put("kinesisModes", modes);
        }
        tag.putInt("corruption", corruption);
        tag.putInt("notice", notice);
        tag.putInt("classMaxManaBonus", classMaxManaBonus);
        tag.putInt("classMaxBarrierBonus", classMaxBarrierBonus);
        tag.putInt("baseManaBonus", baseManaBonus);
        tag.putInt("baseBarrierBonus", baseBarrierBonus);
        tag.putInt("manaBoostPurchases", manaBoostPurchases);
        tag.putInt("barrierBoostPurchases", barrierBoostPurchases);
        if (authorityId != null) {
            tag.putString("authorityId", authorityId.toString());
        }
        if (raceId != null) {
            tag.putString("raceId", raceId.toString());
        }
        tag.putInt("activeSubspaceEntityId", activeSubspaceEntityId);
        tag.put("fracture", fracture.save());
        tag.put("grimoire", grimoire.save());
        tag.put("weave", weave.save());
        tag.put("mind", mind.save());
        tag.put("sound", sound.save());
        tag.putFloat("ledger", ledger.held());
        tag.putFloat("paradox", paradox.value());
        tag.putLong("paradoxFired", paradox.lastFired());
        tag.putLong("paradoxShut", paradox.shutUntil());
        tag.put("causalAnchor", anchor.save());
        // Omitted entirely while the Array is untouched - the bloodShapes precedent - because this
        // tag rides every sync for every player and the overwhelming majority never find the rite.
        if (!swordArray.isDefault()) {
            tag.put("swordArray", swordArray.save());
        }
        tag.putString("anchorSigilDimension", anchorSigilDimension);
        tag.putInt("anchorSigilX", anchorSigilX);
        tag.putInt("anchorSigilY", anchorSigilY);
        tag.putInt("anchorSigilZ", anchorSigilZ);
        tag.putInt("anchorSigilTicks", anchorSigilTicks);
        tag.putInt("mirrorDecoyEntityId", mirrorDecoyEntityId);
        tag.putInt("nullThreadEntityId", nullThreadEntityId);
        tag.putInt("activeMagicBarrageEntityId", activeMagicBarrageEntityId);
        tag.putInt("blackFlamesImbueTicks", blackFlamesImbueTicks);
        tag.putFloat("blackFlamesImbueDamage", blackFlamesImbueDamage);
        tag.putFloat("blackFlamesImbueKnockback", blackFlamesImbueKnockback);
        tag.putString("soulBondDimension", soulBondDimension);
        if (soulBondEntityUuid != null) {
            tag.putUUID("soulBondEntityUuid", soulBondEntityUuid);
        }
        if (soulBondCollapseEntityUuid != null) {
            tag.putUUID("soulBondCollapseEntityUuid", soulBondCollapseEntityUuid);
        }
        tag.putInt("soulBondCollapseTicks", soulBondCollapseTicks);
        tag.putInt("prideGauge", prideGauge);
        tag.putInt("wrathGauge", wrathGauge);
        tag.putInt("greedHoard", greedHoard);
        tag.putInt("slothStillness", slothStillness);
        tag.putInt("restedStillnessTicks", restedStillnessTicks);
        tag.putInt("manaChargeTicks", manaChargeTicks);
        tag.putInt("manaChargeLevel", manaChargeLevel);
        tag.putInt("gluttonyCooldownTicks", gluttonyCooldownTicks);
        tag.putLong("lastSlothRestDay", lastSlothRestDay);
        tag.putLong("lastSlothPenaltyDay", lastSlothPenaltyDay);

        ListTag unlocked = new ListTag();
        for (ResourceLocation id : unlockedSkills) {
            unlocked.add(StringTag.valueOf(id.toString()));
        }
        tag.put("unlockedSkills", unlocked);

        // Every loadout is written, empty ones included. Dropping the empties would shift the
        // indices that activeLoadout refers to, and would silently discard a name the player chose
        // for a set they had not filled in yet. Six of them cost under a kilobyte.
        ListTag loadoutTags = new ListTag();
        for (MagicLoadout loadout : loadouts) {
            loadoutTags.add(loadout.save());
        }
        tag.put("loadouts", loadoutTags);
        tag.putInt("activeLoadout", activeLoadout);
        // On the wire so the client can grey the switcher; the server counts it down without syncing.
        tag.putInt("loadoutSwapLockTicks", loadoutSwapLockTicks);

        ListTag passives = new ListTag();
        for (ResourceLocation id : unlockedPassives) {
            CompoundTag passiveTag = new CompoundTag();
            passiveTag.putString("id", id.toString());
            passiveTag.putInt("level", passiveLevel(id));
            passives.add(passiveTag);
        }
        tag.put("unlockedPassives", passives);

        ListTag disabled = new ListTag();
        for (ResourceLocation id : disabledPassives) {
            disabled.add(StringTag.valueOf(id.toString()));
        }
        tag.put("disabledPassives", disabled);

        tag.putInt("tuningBudgetVersion", tuningBudgetVersion);

        CompoundTag disabledAtTag = new CompoundTag();
        passiveDisabledAtMillis.forEach((id, disabledAt) -> disabledAtTag.putLong(id.toString(), Math.max(0L, disabledAt)));
        tag.put("passiveDisabledAtMillis", disabledAtTag);

        ListTag curses = new ListTag();
        for (ResourceLocation id : activeCurses) {
            curses.add(StringTag.valueOf(id.toString()));
        }
        tag.put("activeCurses", curses);

        CompoundTag tuningTag = new CompoundTag();
        tuning.forEach((id, value) -> {
            // unlock() seeds a DEFAULT entry for every skill it grants, so writing the map out whole
            // put a five-field record on the wire for each of the ~90 skills a finished character
            // owns, nearly all of them zeroes. A key that is absent already loads back as DEFAULT.
            if (!MagicSkillTuning.DEFAULT.equals(value)) {
                tuningTag.put(id.toString(), value.save());
            }
        });
        tag.put("tuning", tuningTag);
        tag.putInt("rosterVersion", ROSTER_VERSION);

        CompoundTag classesTag = new CompoundTag();
        classProgress.forEach((id, value) -> classesTag.put(id.toString(), value.save()));
        tag.put("classes", classesTag);

        CompoundTag echoTag = new CompoundTag();
        cooldownEchoCounters.forEach((id, count) -> echoTag.putInt(id.toString(), Math.max(0, count)));
        tag.put("cooldownEchoCounters", echoTag);

        CompoundTag passiveCounterTag = new CompoundTag();
        passiveCounters.forEach((id, count) -> passiveCounterTag.putInt(id.toString(), count));
        tag.put("passiveCounters", passiveCounterTag);

        CompoundTag ritualTag = new CompoundTag();
        ritualTicks.forEach((id, ticks) -> ritualTag.putInt(id.toString(), Math.max(0, ticks)));
        tag.put("ritualTicks", ritualTag);

        CompoundTag envyTag = new CompoundTag();
        envyProgress.forEach((id, progress) -> envyTag.putInt(id.toString(), Math.max(0, progress)));
        tag.put("envyProgress", envyTag);

        CompoundTag towerTag = new CompoundTag();
        towerClears.forEach((id, floor) -> towerTag.putInt(id.toString(), Math.max(0, floor)));
        tag.put("towerClears", towerTag);

        ListTag claimedTowerRewardsTag = new ListTag();
        for (String key : claimedTowerRewards) {
            claimedTowerRewardsTag.add(StringTag.valueOf(key));
        }
        tag.put("claimedTowerRewards", claimedTowerRewardsTag);

        ListTag waypointTags = new ListTag();
        for (SpaceWaypoint waypoint : spaceWaypoints) {
            waypointTags.add(waypoint.save());
        }
        tag.put("spaceWaypoints", waypointTags);
        return tag;
    }

    /**
     * The allocation with every stat outside the skill's current view zeroed, so a skill whose view
     * shrank (the Cyclone kept its id and lost Size and Duration) hands those points back. Asks the
     * handler registry only when it knows the skill, so a load before registration keeps all.
     */
    private static MagicSkillTuning inView(ResourceLocation id, MagicSkillTuning saved) {
        if (!com.efkrdnz.magical.magic.cast.SkillCastRegistry.has(id)) {
            return saved;
        }
        List<MagicTuningStat> view = MagicSkillTuningView.statsFor(MagicContent.get(id));
        MagicSkillTuning kept = saved;
        for (MagicTuningStat stat : MagicTuningStat.values()) {
            int points = switch (stat) {
                case DAMAGE -> saved.damage();
                case SPEED -> saved.speed();
                case SIZE -> saved.size();
                case DURATION -> saved.duration();
                case EFFICIENCY -> saved.efficiency();
            };
            if (!view.contains(stat) && points != 0) {
                kept = kept.adjust(stat, -points);
            }
        }
        return kept;
    }

    public static PlayerMagicState load(CompoundTag tag) {
        PlayerMagicState state = new PlayerMagicState();
        state.mana = tag.contains("mana") ? tag.getInt("mana") : MagicalConfig.MAX_MANA.get();
        state.barrier = tag.contains("barrier") ? tag.getInt("barrier") : MagicalConfig.MAX_BARRIER.get();
        state.proficiencyXp = tag.getInt("proficiencyXp");
        state.manaVault = tag.getInt("manaVault");
        state.maxManaBonus = tag.getInt("maxManaBonus");
        state.maxBarrierBonus = tag.getInt("maxBarrierBonus");
        // Absent on saves written before these were carried; getInt gives 0, and the server's next
        // slow tick puts the real figure back within half a second.
        // Absent on any save written before blood magic existed, which getInt reads as zero:
        // an empty Vessel and no open wound, which is exactly the right starting state.
        state.bloodVessel = clamp(tag.getInt("bloodVessel"), 0, MAX_BLOOD_VESSEL);
        state.openWoundTicks = Math.max(0, tag.getInt("openWoundTicks"));
        state.bloodShapes = BloodShapeBook.load(tag.getList("bloodShapes", Tag.TAG_COMPOUND));
        state.setSelectedBloodShape(tag.getInt("selectedBloodShape"));
        state.setKinesisHold(tag.getString("kinesisHold"));
        for (Tag entry : tag.getList("handBonds", Tag.TAG_STRING)) {
            for (com.efkrdnz.magical.magic.kinesis.HandBond bond : com.efkrdnz.magical.magic.kinesis.HandBond.values()) {
                if (bond.name().equals(entry.getAsString())) {
                    state.foundBonds.add(bond);
                }
            }
        }
        state.setKinesisStance(tag.getString("kinesisStance"));
        CompoundTag modes = tag.getCompound("kinesisModes");
        for (String stance : modes.getAllKeys()) {
            state.setKinesisMode(stance, modes.getString(stance));
        }
        state.corruption = clamp(tag.getInt("corruption"), 0, MAX_CORRUPTION);
        state.notice = clamp(tag.getInt("notice"), 0, MAX_NOTICE);
        state.classMaxManaBonus = tag.getInt("classMaxManaBonus");
        state.classMaxBarrierBonus = tag.getInt("classMaxBarrierBonus");
        state.baseManaBonus = Math.max(0, tag.getInt("baseManaBonus"));
        state.baseBarrierBonus = Math.max(0, tag.getInt("baseBarrierBonus"));
        state.manaBoostPurchases = tag.getInt("manaBoostPurchases");
        state.barrierBoostPurchases = tag.getInt("barrierBoostPurchases");
        if (tag.contains("authorityId")) {
            ResourceLocation loadedAuthority = ResourceLocation.parse(tag.getString("authorityId"));
            if (AuthorityContent.get(loadedAuthority) != null) {
                state.authorityId = loadedAuthority;
            }
        }
        if (tag.contains("raceId")) {
            ResourceLocation loadedRace = ResourceLocation.parse(tag.getString("raceId"));
            if (MagicalRaces.exists(loadedRace)) {
                state.raceId = loadedRace;
            }
        }
        state.activeSubspaceEntityId = tag.contains("activeSubspaceEntityId") ? tag.getInt("activeSubspaceEntityId") : -1;
        state.fracture.load(tag.getList("fracture", com.efkrdnz.magical.magic.chaos.Fracture.tagType()));
        state.grimoire.load(tag.getCompound("grimoire"));
        state.weave.load(tag.getCompound("weave"));
        state.mind.load(tag.getCompound("mind"));
        state.sound.load(tag.getCompound("sound"));
        state.ledger.set(tag.getFloat("ledger"));
        state.paradox.restore(tag.getFloat("paradox"),
                tag.contains("paradoxFired") ? tag.getLong("paradoxFired") : Long.MIN_VALUE,
                tag.contains("paradoxShut") ? tag.getLong("paradoxShut") : Long.MIN_VALUE);
        state.anchor.load(tag.getCompound("causalAnchor"));
        state.anchorSigilDimension = tag.getString("anchorSigilDimension");
        state.anchorSigilX = tag.getInt("anchorSigilX");
        state.anchorSigilY = tag.getInt("anchorSigilY");
        state.anchorSigilZ = tag.getInt("anchorSigilZ");
        state.anchorSigilTicks = Math.max(0, tag.getInt("anchorSigilTicks"));
        state.mirrorDecoyEntityId = tag.contains("mirrorDecoyEntityId") ? tag.getInt("mirrorDecoyEntityId") : -1;
        state.nullThreadEntityId = tag.contains("nullThreadEntityId") ? tag.getInt("nullThreadEntityId") : -1;
        state.activeMagicBarrageEntityId = tag.contains("activeMagicBarrageEntityId") ? tag.getInt("activeMagicBarrageEntityId") : -1;
        state.blackFlamesImbueTicks = Math.max(0, tag.getInt("blackFlamesImbueTicks"));
        state.blackFlamesImbueDamage = Math.max(0.0F, tag.getFloat("blackFlamesImbueDamage"));
        state.blackFlamesImbueKnockback = Math.max(0.0F, tag.getFloat("blackFlamesImbueKnockback"));
        state.soulBondDimension = tag.getString("soulBondDimension");
        if (tag.hasUUID("soulBondEntityUuid")) {
            state.soulBondEntityUuid = tag.getUUID("soulBondEntityUuid");
        }
        if (tag.hasUUID("soulBondCollapseEntityUuid")) {
            state.soulBondCollapseEntityUuid = tag.getUUID("soulBondCollapseEntityUuid");
        }
        state.soulBondCollapseTicks = Math.max(0, tag.getInt("soulBondCollapseTicks"));
        if (state.soulBondCollapseTicks <= 0) {
            state.soulBondCollapseEntityUuid = null;
        }
        state.mana = clamp(state.mana, 0, state.maxMana());
        state.barrier = clamp(state.barrier, 0, state.maxBarrier());
        state.prideGauge = tag.getInt("prideGauge");
        state.wrathGauge = tag.getInt("wrathGauge");
        state.greedHoard = tag.getInt("greedHoard");
        state.slothStillness = tag.getInt("slothStillness");
        state.restedStillnessTicks = tag.getInt("restedStillnessTicks");
        state.manaChargeTicks = tag.getInt("manaChargeTicks");
        state.manaChargeLevel = tag.getInt("manaChargeLevel");
        state.gluttonyCooldownTicks = tag.getInt("gluttonyCooldownTicks");
        state.lastSlothRestDay = tag.contains("lastSlothRestDay") ? tag.getLong("lastSlothRestDay") : -1L;
        state.lastSlothPenaltyDay = tag.contains("lastSlothPenaltyDay") ? tag.getLong("lastSlothPenaltyDay") : -1L;

        ListTag unlocked = tag.getList("unlockedSkills", Tag.TAG_STRING);
        for (Tag entry : unlocked) {
            ResourceLocation id = ResourceLocation.parse(entry.getAsString());
            ResourceLocation fusedOf = AuthorityContent.fusedOf(id);
            // A skill made of an Authority is not kept by a save that no longer holds it.
            if (fusedOf == null || fusedOf.equals(state.authorityId)) {
                state.unlock(id);
            }
        }
        AuthorityDefinition loadedAuthority = AuthorityContent.get(state.authorityId);
        if (loadedAuthority != null) {
            loadedAuthority.skillIds().forEach(state::unlock);
        }
        state.syncHandSkills();

        if (tag.contains("loadouts")) {
            for (Tag entry : tag.getList("loadouts", Tag.TAG_COMPOUND)) {
                state.loadouts.add(MagicLoadout.load((CompoundTag) entry));
            }
            state.activeLoadout = tag.getInt("activeLoadout");
        } else {
            state.migrateWheelToLoadouts(tag);
        }
        state.loadoutSwapLockTicks = Math.max(0, tag.getInt("loadoutSwapLockTicks"));
        // A slot may name a skill the player has since lost - to a class change, a curse, a command.
        // Binding survives the skill otherwise, and the key would silently do nothing.
        for (MagicLoadout loadout : state.loadouts) {
            for (int slot = 0; slot < MagicContent.LOADOUT_SIZE; slot++) {
                ResourceLocation id = loadout.slot(slot);
                if (id != null && !state.hasUnlocked(id)) {
                    loadout.setSlot(slot, null);
                }
            }
        }
        state.ensureALoadoutExists();

        ListTag passives = tag.getList("unlockedPassives", Tag.TAG_STRING);
        for (Tag entry : passives) {
            state.unlockPassive(ResourceLocation.parse(entry.getAsString()));
        }
        ListTag leveledPassives = tag.getList("unlockedPassives", Tag.TAG_COMPOUND);
        for (Tag entry : leveledPassives) {
            CompoundTag passiveTag = (CompoundTag) entry;
            ResourceLocation id = ResourceLocation.parse(passiveTag.getString("id"));
            state.setPassiveLevel(id, passiveTag.contains("level") ? passiveTag.getInt("level") : 1);
        }

        ListTag disabled = tag.getList("disabledPassives", Tag.TAG_STRING);
        for (Tag entry : disabled) {
            ResourceLocation id = ResourceLocation.parse(entry.getAsString());
            if (state.hasPassive(id)) {
                state.disabledPassives.add(id);
            }
        }

        CompoundTag disabledAtTag = tag.getCompound("passiveDisabledAtMillis");
        for (String key : disabledAtTag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.parse(key);
            if (state.disabledPassives.contains(id)) {
                state.passiveDisabledAtMillis.put(id, Math.max(0L, disabledAtTag.getLong(key)));
            }
        }
        long now = System.currentTimeMillis();
        for (ResourceLocation id : state.disabledPassives) {
            if (MagicPassiveContent.isSinPassive(id)) {
                state.passiveDisabledAtMillis.putIfAbsent(id, now);
            }
        }

        ListTag curses = tag.getList("activeCurses", Tag.TAG_STRING);
        for (Tag entry : curses) {
            state.addCurse(ResourceLocation.parse(entry.getAsString()));
        }

        int rosterVersion = tag.contains("rosterVersion") ? tag.getInt("rosterVersion") : 1;
        state.unnamed = tag.getBoolean("unnamed");
        // Only ever in a sync: save() leaves it out, so a load from disk always reads false.
        state.hushed = tag.getBoolean(HUSHED_KEY);
        // The first server tick recomputes transient unnaming against the live domes.
        CompoundTag perks = tag.getCompound("skillPerks");
        for (String key : perks.getAllKeys()) {
            ResourceLocation skill = ResourceLocation.tryParse(key);
            ResourceLocation perk = ResourceLocation.tryParse(perks.getString(key));
            if (skill != null && perk != null) state.setSkillPerk(skill, perk);
        }
        state.tuningBudgetVersion = tag.getInt("tuningBudgetVersion");
        // Under the old rules every stat had its own cap, so a saved skill can hold far more than
        // the budget now allows. Those allocations are refunded whole - proficiencyXp is already
        // read above, so tuningLimit() is the real budget by the time we get here.
        boolean migrateBudget = state.tuningBudgetVersion < TUNING_BUDGET_VERSION;
        int budget = state.tuningLimit();
        CompoundTag tuningTag = tag.getCompound("tuning");
        for (String key : tuningTag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.parse(key);
            if (MagicContent.get(id) == null) {
                // A removed skill (Fault Line and the rest of the old Primordial five): its points
                // come back as a refund. The entry is never put back, so the next save forgets it
                // and a later load cannot refund it again.
                if (!MagicSkillTuning.DEFAULT.equals(MagicSkillTuning.load(tuningTag.getCompound(key)))) {
                    state.pendingTuningRefunds++;
                }
            } else {
                MagicSkillTuning saved = MagicSkillTuning.load(tuningTag.getCompound(key));
                if (migrateBudget && !saved.fitsIn(budget)) {
                    state.pendingTuningRefunds++;
                    saved = MagicSkillTuning.DEFAULT;
                }
                MagicSkillTuning viewed = inView(id, saved);
                if (viewed != saved) {
                    state.pendingTuningRefunds++;
                    saved = viewed;
                }
                state.tuning.put(id, saved);
            }
        }
        CompoundTag classesTag = tag.getCompound("classes");
        for (String key : classesTag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.parse(key);
            if (MagicalClasses.get(id) != null) {
                state.classProgress.put(id, MagicalClassProgress.load(classesTag.getCompound(key)));
            }
        }
        // Below the classes and not up with the other tag reads, because SwordService.rulesFor
        // reads the class progress and SwordArray.load clamps the stance it reads against the rung
        // it is already holding. Loaded before the rung is on, a Sword God's Rain is clamped back
        // to Guard - and refreshRung cannot put back what the load already threw away, so it is a
        // permanent loss on the disk and, because the client rebuilds from this same tag, the
        // wrong stance on every sync as well.
        // getIntArray answers an empty array for an absent or mistyped key, and load() is total
        // and clears first, so the omitted-while-default save needs no guard on the way back in.
        state.swordArray.setRules(com.efkrdnz.magical.magic.sword.SwordService.rulesFor(state));
        state.swordArray.load(new IntArrayTag(tag.getIntArray("swordArray")));
        CompoundTag echoTag = tag.getCompound("cooldownEchoCounters");
        for (String key : echoTag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.parse(key);
            if (MagicContent.get(id) != null) {
                state.cooldownEchoCounters.put(id, Math.max(0, echoTag.getInt(key)));
            }
        }
        CompoundTag passiveCounterTag = tag.getCompound("passiveCounters");
        for (String key : passiveCounterTag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.parse(key);
            // Only keep counters whose passive still exists, so a removed passive cannot leak into saves.
            if (MagicPassiveContent.get(id) != null) {
                state.setPassiveCounter(id, passiveCounterTag.getInt(key));
            }
        }
        CompoundTag ritualTag = tag.getCompound("ritualTicks");
        for (String key : ritualTag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.parse(key);
            // Same rule as the counters: a clock for a passive that no longer exists is dropped
            // rather than carried, so deleting an entry from the catalogue cannot poison a save.
            if (MagicPassiveContent.get(id) != null) {
                state.ritualTicks.put(id, Math.max(0, ritualTag.getInt(key)));
            }
        }
        // Half of a pact is only ever granted with its clock running, and the clock running out is
        // what takes it away, so one held with no clock was handed out for good - by the old
        // passive unlockall, which counted all thirty-two as ordinary passives. Dropped here so
        // every save that command touched is repaired on the next load, on both sides.
        for (ResourceLocation id : List.copyOf(state.unlockedPassives)) {
            if (MagicPassiveContent.isRitual(id) && state.ritualRemaining(id) <= 0) {
                state.removePassive(id);
            }
        }
        CompoundTag envyTag = tag.getCompound("envyProgress");
        for (String key : envyTag.getAllKeys()) {
            ResourceLocation id = ResourceLocation.parse(key);
            if (MagicContent.get(id) != null && !state.hasUnlocked(id)) {
                state.envyProgress.put(id, Math.max(0, envyTag.getInt(key)));
            }
        }
        CompoundTag towerTag = tag.getCompound("towerClears");
        for (String key : towerTag.getAllKeys()) {
            state.towerClears.put(ResourceLocation.parse(key), Math.max(0, towerTag.getInt(key)));
        }
        ListTag claimedTowerRewardsTag = tag.getList("claimedTowerRewards", Tag.TAG_STRING);
        for (Tag entry : claimedTowerRewardsTag) {
            String key = entry.getAsString();
            if (!key.isBlank()) {
                state.claimedTowerRewards.add(key);
            }
        }
        ListTag waypointTags = tag.getList("spaceWaypoints", Tag.TAG_COMPOUND);
        for (Tag entry : waypointTags) {
            if (state.spaceWaypoints.size() >= 24) {
                break;
            }
            state.spaceWaypoints.add(SpaceWaypoint.load((CompoundTag) entry));
        }
        for (ResourceLocation classId : state.classProgress.keySet()) {
            if (state.hasClass(classId)) {
                state.unlockClassRewards(MagicalClasses.get(classId), null);
            }
        }
        if (rosterVersion < ROSTER_VERSION && !state.unlockedSkills.isEmpty() && state.unlockedSkills.stream().noneMatch(PlayerMagicState::isProgressionSkill)) {
            // the old roster was scrapped under this save: grant the new starter awakening once
            state.unlockStarterAwakening(null);
        }
        state.tuningBudgetVersion = TUNING_BUDGET_VERSION;
        state.ensureSinCursesForEnabledPassives();
        return state;
    }

    /** A normal-progression (non-class, non-created, non-sub, non-hidden) skill. */
    private static boolean isProgressionSkill(ResourceLocation id) {
        MagicSkillDefinition definition = MagicContent.get(id);
        return definition != null && definition.tier() >= 0
                && !MagicContent.CLASS_REWARD_SKILLS.contains(id)
                && !MagicContent.CREATED_SKILLS.contains(id)
                && !MagicContent.isSubSkill(id);
    }

    private boolean ensureSinCursesForEnabledPassives() {
        boolean changed = false;
        for (ResourceLocation passiveId : unlockedPassives) {
            if (!disabledPassives.contains(passiveId)) {
                ResourceLocation linkedCurse = MagicPassiveContent.linkedCurseForSinPassive(passiveId);
                if (linkedCurse != null) {
                    changed |= activeCurses.add(linkedCurse);
                }
            }
        }
        return changed;
    }

    private void clearPassiveRuntimeState(ResourceLocation passiveId) {
        if (MagicPassiveContent.SIN_PRIDE.id().equals(passiveId)) {
            prideGauge = 0;
        } else if (MagicPassiveContent.SIN_GREED.id().equals(passiveId)) {
            greedHoard = 0;
        } else if (MagicPassiveContent.SIN_ENVY.id().equals(passiveId)) {
            envyProgress.clear();
        } else if (MagicPassiveContent.SIN_GLUTTONY.id().equals(passiveId)) {
            manaChargeTicks = 0;
            manaChargeLevel = 0;
            gluttonyCooldownTicks = 0;
        } else if (MagicPassiveContent.SIN_WRATH.id().equals(passiveId)) {
            wrathGauge = 0;
        } else if (MagicPassiveContent.SIN_SLOTH.id().equals(passiveId)) {
            slothStillness = 0;
            restedStillnessTicks = 0;
            slothBedTicks = 0;
        } else if (MagicPassiveContent.MANA_FLIGHT.id().equals(passiveId)) {
            // Flight ability flags are corrected on the next player tick.
        }
    }

    private void mirrorSkillCooldownToLoadout(ResourceLocation skillId, int cooldown) {
        MagicLoadout active = activeLoadout();
        for (int i = 0; i < slotCooldowns.length; i++) {
            if (skillId.equals(active.slot(i))) {
                slotCooldowns[i] = cooldown;
            }
        }
    }

    private void refreshLoadoutCooldownsFromSkills() {
        MagicLoadout active = activeLoadout();
        for (int i = 0; i < slotCooldowns.length; i++) {
            ResourceLocation id = active.slot(i);
            slotCooldowns[i] = id == null ? 0 : skillCooldown(id);
        }
    }

    private void grantProficiencyRewards(ServerPlayer player, int previousLevel, int newLevel) {
        if (newLevel <= previousLevel) {
            return;
        }
        for (int level = previousLevel + 1; level <= newLevel; level++) {
            ResourceLocation reward = MagicContent.randomProficiencyReward(unlockedSkills, player == null ? net.minecraft.util.RandomSource.create() : player.getRandom());
            if (reward != null && unlock(reward) && player != null) {
                player.displayClientMessage(Component.translatable("message.magical.skill_unlocked", SkillNames.chat(reward)), false);
            }
        }
    }

    private void unlockClassRewards(MagicalClassDefinition definition, ServerPlayer player) {
        if (definition != null) {
            for (ResourceLocation reward : definition.rewardSkills()) {
                if (unlock(reward) && player != null) {
                    player.displayClientMessage(Component.translatable("message.magical.skill_unlocked", SkillNames.chat(reward)), false);
                }
            }
            for (ResourceLocation passiveId : definition.rewardPassives()) {
                MagicPassiveDefinition passive = MagicPassiveContent.get(passiveId);
                if (passive != null && unlockPassive(passiveId) && player != null) {
                    player.displayClientMessage(Component.translatable("message.magical.passive_unlocked", Component.translatable(passive.nameKey())), false);
                }
            }
            syncHandSkills();
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public String toString() {
        return "PlayerMagicState{" +
                "mana=" + mana +
                ", barrier=" + barrier +
                ", proficiencyXp=" + proficiencyXp +
                ", unlockedSkills=" + unlockedSkills +
                ", unlockedPassives=" + unlockedPassives +
                ", passiveLevels=" + passiveLevels +
                ", activeCurses=" + activeCurses +
                ", loadouts=" + loadouts.size() + "@" + activeLoadout +
                '}';
    }
}
