package com.efkrdnz.magical.magic.menu;

import com.efkrdnz.magical.classes.MagicalClassDefinition;
import com.efkrdnz.magical.classes.MagicalClasses;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicPassiveContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.MagicSkillTuningView;
import com.efkrdnz.magical.magic.MagicTuningStat;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.registry.MagicalAttachments;
import com.efkrdnz.magical.registry.MagicalMenus;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;

public final class MagicPyramidMenu extends AbstractContainerMenu {
    public static final int BUTTON_TIER_BASE = 100;
    public static final int BUTTON_BELOW_TIER_BASE = 120;
    /** The Authority row: its own layer below every school, not a forbidden school of its own. */
    public static final int AUTHORITY_TIER = -6;

    /** The heading over the Authority row: the held Authority's name, or a plain word when none is held. */
    public static String authorityRowLabelKey(ResourceLocation authorityId) {
        com.efkrdnz.magical.magic.AuthorityDefinition held = authorityId == null ? null : com.efkrdnz.magical.magic.AuthorityContent.get(authorityId);
        return held == null ? "screen.magical.authority_row" : held.nameKey();
    }
    /**
     * The skill list is the one band whose width is the size of the roster, so it is the one band
     * that grows every time content is added. It sits above every fixed control for that reason -
     * at 200 it had a hundred ids of room and the forbidden schools used the last of them.
     */
    public static final int BUTTON_SKILL_BASE = 3000;
    public static final int BUTTON_SLOT_BASE = 300;
    public static final int BUTTON_EQUIP_SELECTED = 400;
    public static final int BUTTON_CLEAR_SLOT = 401;
    /** Past the skill band, because its width is MAX_LOADOUTS and that is no longer small. */
    public static final int BUTTON_LOADOUT_SELECT_BASE = 4000;
    public static final int BUTTON_LOADOUT_NEW = 2020;
    public static final int BUTTON_LOADOUT_DELETE = 2021;
    public static final int BUTTON_LOADOUT_BIND_BASE = 2030;
    public static final int BUTTON_LOADOUT_CLEAR_BASE = 2040;
    public static final int BUTTON_CLASS_SELECT_BASE = 700;
    public static final int BUTTON_EVOLVE_SELECTED_CLASS = 800;
    public static final int BUTTON_EVOLVE_CLASS_BASE = 900;
    public static final int BUTTON_TUNE_BASE = 1000;
    public static final int BUTTON_PASSIVE_TOGGLE_BASE = 1300;
    public static final int BUTTON_CURSE_DISPEL_BASE = 1500;
    /** Past every other base: a family of fourteen gestures is seven hundred ids. */
    public static final int BUTTON_AEGIS_TUNE_BASE = 4500;
    public static final int BUTTON_OPEN_CLASS_SELECT = 1900;
    public static final int BUTTON_OPEN_CLASS_TREE = 1901;

    private final Player player;
    private final PlayerMagicState state;
    private int selectedTier;
    private int selectedSkillIndex;
    private int selectedSlot;
    private int editedLoadout;
    private int selectedClassIndex;
    private final ContainerData data;

    public MagicPyramidMenu(int containerId, Inventory inventory) {
        super(MagicalMenus.MAGIC_PYRAMID.get(), containerId);
        this.player = inventory.player;
        this.state = player.getData(MagicalAttachments.MAGIC_STATE);
        this.selectedTier = initialSelectedTier();
        this.selectedSkillIndex = firstUnlockedSkillIndexForTier(selectedTier);
        this.selectedSlot = 0;
        this.data = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> selectedTier;
                    case 1 -> selectedSkillIndex;
                    case 2 -> selectedSlot;
                    case 3 -> editedLoadout;
                    case 4 -> selectedClassIndex;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                switch (index) {
                    case 0 -> selectedTier = value;
                    case 1 -> selectedSkillIndex = value;
                    case 2 -> selectedSlot = value;
                    case 3 -> editedLoadout = value;
                    case 4 -> selectedClassIndex = value;
                    default -> {
                    }
                }
            }

            @Override
            public int getCount() {
                return 5;
            }
        };
        addDataSlots(data);
    }

    /** The codex has no slots at all - not even the inventory - so there is nowhere to shift-click an item to. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    /**
     * Whether a press on a cast card should select the skill bound to it as well as the slot.
     *
     * <p>It should not on the first press. Moving the cursor onto a key used to drag the pyramid,
     * the owned-skill list and the detail panel over to whatever was already bound there, so a
     * player who had picked a skill and reached for the key to put it on lost the skill on the
     * way. The first press only says which key; pressing the key the cursor is already on is the
     * one that reads it.
     *
     * <p>Both sides ask this one question - the menu, which owns the selection, and the screen,
     * which has to guess the same answer a tick early so the pyramid does not flip after the fact.
     */
    public static boolean cardPressOpensSkill(int pressedSlot, int selectedSlot) {
        return pressedSlot == selectedSlot;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= BUTTON_TIER_BASE && id < BUTTON_TIER_BASE + MagicContent.maxTier() + 1) {
            int tier = id - BUTTON_TIER_BASE;
            if (!tierHasUnlockedSkill(tier)) {
                return true;
            }
            selectedTier = tier;
            selectedSkillIndex = firstUnlockedSkillIndexForTier(tier);
            return true;
        }
        if (id >= BUTTON_BELOW_TIER_BASE && id < BUTTON_BELOW_TIER_BASE + belowTierCount()) {
            int tier = -1 - (id - BUTTON_BELOW_TIER_BASE);
            if (!tierHasUnlockedSkill(tier)) {
                return true;
            }
            selectedTier = tier;
            selectedSkillIndex = firstUnlockedSkillIndexForTier(tier);
            return true;
        }
        if (id >= BUTTON_SKILL_BASE && id < BUTTON_SKILL_BASE + MagicContent.orderedSkillIds().size()) {
            ResourceLocation skillId = MagicContent.skillIdByIndex(id - BUTTON_SKILL_BASE);
            MagicSkillDefinition definition = MagicContent.get(skillId);
            if (definition != null && definition.tier() == selectedTier) {
                selectedSkillIndex = id - BUTTON_SKILL_BASE;
            }
            return true;
        }
        if (id >= BUTTON_SLOT_BASE && id < BUTTON_SLOT_BASE + MagicContent.LOADOUT_SIZE) {
            int pressed = id - BUTTON_SLOT_BASE;
            boolean opensSkill = cardPressOpensSkill(pressed, selectedSlot);
            selectedSlot = pressed;
            // The second press points at the skill too, so the detail panel and the points below it
            // follow the key the player is about to change. An empty card only moves the cursor.
            MagicSkillDefinition bound = opensSkill ? skillForSlot(state, selectedSlot) : null;
            if (bound != null) {
                selectedTier = bound.tier();
                selectedSkillIndex = MagicContent.skillIndex(bound.id());
            }
            return true;
        }
        if (id == BUTTON_EQUIP_SELECTED) {
            ResourceLocation skillId = selectedSkillId();
            if (skillId != null) {
                state.equip(selectedSlot, skillId);
                syncIfServer();
            }
            return true;
        }
        if (id == BUTTON_CLEAR_SLOT) {
            state.clearSlot(selectedSlot);
            syncIfServer();
            return true;
        }
        // Picking a loadout here both moves the edit cursor and switches to it, so binding a skill
        // in the codex takes effect on the keys without closing the screen first.
        //
        // The swap lock still applies. It cannot fire from the codex itself - keybinds are inert
        // while a screen is open - but it stops cast, open codex, swap, close, cast from laundering
        // the one-second penalty a cast is supposed to carry. If it refuses, the cursor still moves
        // so the loadout stays editable, and the active marker staying put shows why.
        if (id >= BUTTON_LOADOUT_SELECT_BASE && id < BUTTON_LOADOUT_SELECT_BASE + MagicContent.MAX_LOADOUTS) {
            int index = id - BUTTON_LOADOUT_SELECT_BASE;
            if (index < state.loadouts().size()) {
                editedLoadout = index;
                if (state.selectLoadout(index)) {
                    syncIfServer();
                }
            }
            return true;
        }
        if (id == BUTTON_LOADOUT_NEW) {
            if (state.createLoadout(null)) {
                editedLoadout = state.loadouts().size() - 1;
                syncIfServer();
            }
            return true;
        }
        if (id == BUTTON_LOADOUT_DELETE) {
            if (state.deleteLoadout(editedLoadout)) {
                clampEditedLoadout();
                syncIfServer();
            }
            return true;
        }
        if (id >= BUTTON_LOADOUT_BIND_BASE && id < BUTTON_LOADOUT_BIND_BASE + MagicContent.LOADOUT_SIZE) {
            ResourceLocation skillId = selectedSkillId();
            if (skillId != null && state.setLoadoutSlot(editedLoadout, id - BUTTON_LOADOUT_BIND_BASE, skillId)) {
                syncIfServer();
            }
            return true;
        }
        if (id >= BUTTON_LOADOUT_CLEAR_BASE && id < BUTTON_LOADOUT_CLEAR_BASE + MagicContent.LOADOUT_SIZE) {
            if (state.setLoadoutSlot(editedLoadout, id - BUTTON_LOADOUT_CLEAR_BASE, null)) {
                syncIfServer();
            }
            return true;
        }
        if (id == BUTTON_OPEN_CLASS_TREE) {
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer && state.hasAnyRootClass()) {
                com.efkrdnz.magical.magic.ClassTreeService.open(serverPlayer);
            }
            return true;
        }
        if (id == BUTTON_OPEN_CLASS_SELECT) {
            // Reopen path for a player who still has no root class: swap the codex for the chooser.
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer && !state.hasAnyRootClass()) {
                com.efkrdnz.magical.magic.ClassSelectService.open(serverPlayer);
            }
            return true;
        }
        if (id >= BUTTON_CLASS_SELECT_BASE && id < BUTTON_CLASS_SELECT_BASE + MagicalClasses.all().size()) {
            selectedClassIndex = id - BUTTON_CLASS_SELECT_BASE;
            return true;
        }
        if (id == BUTTON_EVOLVE_SELECTED_CLASS) {
            MagicalClassDefinition selected = selectedClass();
            if (selected != null) {
                if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                    state.evolveClass(serverPlayer, selected.id());
                } else {
                    state.evolveClass(selected.id());
                }
                syncIfServer();
            }
            return true;
        }
        if (id >= BUTTON_EVOLVE_CLASS_BASE && id < BUTTON_EVOLVE_CLASS_BASE + MagicalClasses.all().size()) {
            int index = id - BUTTON_EVOLVE_CLASS_BASE;
            int current = 0;
            for (MagicalClassDefinition definition : MagicalClasses.all()) {
                if (current == index) {
                    if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                        state.evolveClass(serverPlayer, definition.id());
                    } else {
                        state.evolveClass(definition.id());
                    }
                    syncIfServer();
                    return true;
                }
                current++;
            }
            return true;
        }
        if (id >= BUTTON_TUNE_BASE && id < BUTTON_TUNE_BASE + (MagicTuningStat.values().length * 10)) {
            ResourceLocation skillId = selectedSkillId();
            if (skillId == null) {
                return true;
            }
            int encoded = id - BUTTON_TUNE_BASE;
            MagicTuningStat stat = MagicTuningStat.values()[encoded / 10];
            MagicSkillDefinition skill = MagicContent.get(skillId);
            if (!MagicSkillTuningView.statsFor(skill).contains(stat)) {
                return true;
            }
            int delta = encoded % 10 == 0 ? -1 : 1;
            state.adjustTuning(skillId, stat, delta);
            syncIfServer();
            return true;
        }
        int parentSubskillTuneLimit = java.util.stream.Stream.of(
                        MagicContent.sovereignAegisSubSkills(),
                        MagicContent.gabrielSubSkills(),
                        MagicContent.blackFlamesSubSkills(),
                        MagicContent.spatialArsenalSubSkills(),
                        MagicContent.soulVowSubSkills(),
                        MagicContent.mostKinesisSubSkills())
                .mapToInt(java.util.List::size)
                .max()
                .orElse(0) * MagicTuningStat.values().length * 10;
        if (id >= BUTTON_AEGIS_TUNE_BASE && id < BUTTON_AEGIS_TUNE_BASE + parentSubskillTuneLimit) {
            ResourceLocation selectedId = selectedSkillId();
            java.util.List<MagicSkillDefinition> subSkills;
            if (MagicContent.SOVEREIGN_AEGIS.id().equals(selectedId) && state.hasUnlocked(MagicContent.SOVEREIGN_AEGIS.id())) {
                subSkills = MagicContent.sovereignAegisSubSkills();
            } else if (MagicContent.GABRIEL.id().equals(selectedId) && state.hasUnlocked(MagicContent.GABRIEL.id())) {
                subSkills = MagicContent.gabrielSubSkills();
            } else if (MagicContent.BLACK_FLAMES.id().equals(selectedId) && state.hasUnlocked(MagicContent.BLACK_FLAMES.id())) {
                subSkills = MagicContent.blackFlamesSubSkills();
            } else if (MagicContent.SPATIAL_ARSENAL.id().equals(selectedId) && state.hasUnlocked(MagicContent.SPATIAL_ARSENAL.id())) {
                subSkills = MagicContent.spatialArsenalSubSkills();
            } else if (MagicContent.SOUL_VOW.id().equals(selectedId) && state.hasUnlocked(MagicContent.SOUL_VOW.id())) {
                subSkills = MagicContent.soulVowSubSkills();
            } else if (selectedId != null && MagicContent.isKinesis(selectedId) && state.hasUnlocked(selectedId)) {
                // Empty for anything that is not a rung, and then nothing below it is tuned.
                subSkills = MagicContent.kinesisSubSkills(selectedId, com.efkrdnz.magical.magic.kinesis.KinesisService.bonds(state));
            } else {
                return true;
            }
            int encoded = id - BUTTON_AEGIS_TUNE_BASE;
            int subIndex = encoded / (MagicTuningStat.values().length * 10);
            int remainder = encoded % (MagicTuningStat.values().length * 10);
            if (subIndex < 0 || subIndex >= subSkills.size()) {
                return true;
            }
            MagicSkillDefinition skill = subSkills.get(subIndex);
            MagicTuningStat stat = MagicTuningStat.values()[remainder / 10];
            if (!MagicSkillTuningView.statsFor(skill).contains(stat)) {
                return true;
            }
            int delta = remainder % 10 == 0 ? -1 : 1;
            state.adjustTuning(skill.id(), stat, delta);
            syncIfServer();
            return true;
        }
        if (id >= BUTTON_PASSIVE_TOGGLE_BASE && id < BUTTON_PASSIVE_TOGGLE_BASE + MagicPassiveContent.normalPassives().size()) {
            ResourceLocation passiveId = MagicPassiveContent.normalPassives().get(id - BUTTON_PASSIVE_TOGGLE_BASE).id();
            state.togglePassive(passiveId);
            syncIfServer();
            return true;
        }
        if (id >= BUTTON_CURSE_DISPEL_BASE && id < BUTTON_CURSE_DISPEL_BASE + MagicPassiveContent.curses().size()) {
            ResourceLocation curseId = MagicPassiveContent.curses().get(id - BUTTON_CURSE_DISPEL_BASE).id();
            state.dispelCurse(curseId);
            syncIfServer();
            return true;
        }
        return super.clickMenuButton(player, id);
    }

    public int selectedTier() {
        return data.get(0);
    }

    public int selectedSkillIndex() {
        return data.get(1);
    }

    public int selectedSlot() {
        return data.get(2);
    }

    public int selectedClassIndex() {
        return data.get(4);
    }

    public MagicalClassDefinition selectedClass() {
        int index = 0;
        for (MagicalClassDefinition definition : MagicalClasses.all()) {
            if (index == selectedClassIndex) {
                return definition;
            }
            index++;
        }
        return MagicalClasses.get(MagicalClasses.BLACKSMITH);
    }

    public ResourceLocation selectedSkillId() {
        if (selectedSkillIndex < 0 || selectedSkillIndex >= MagicContent.orderedSkillIds().size()) {
            return null;
        }
        ResourceLocation skillId = MagicContent.skillIdByIndex(selectedSkillIndex);
        MagicSkillDefinition definition = MagicContent.get(skillId);
        return definition != null && definition.tier() == selectedTier ? skillId : null;
    }

    /**
     * The skill a cast card carries: null when the card is empty, out of range, or bound to
     * something this player no longer owns. Both sides read it - the menu selects it, the screen
     * turns to the layer it lives on - so the card and the panel never disagree.
     */
    public static MagicSkillDefinition skillForSlot(PlayerMagicState state, int slot) {
        if (slot < 0 || slot >= MagicContent.LOADOUT_SIZE) {
            return null;
        }
        ResourceLocation equipped = state.equippedSkill(slot);
        if (equipped == null || !state.hasUnlocked(equipped)) {
            return null;
        }
        return MagicContent.get(equipped);
    }

    private int firstUnlockedSkillIndexForTier(int tier) {
        for (MagicSkillDefinition definition : MagicContent.skillsForTier(tier)) {
            if (state.hasUnlocked(definition.id())) {
                return MagicContent.skillIndex(definition.id());
            }
        }
        return -1;
    }

    private int initialSelectedTier() {
        int preferred = Math.min(state.proficiencyLevel(), MagicContent.maxTier());
        for (int tier = preferred; tier >= 0; tier--) {
            if (tierHasUnlockedSkill(tier)) {
                return tier;
            }
        }
        for (int tier = MagicContent.maxTier(); tier >= MagicContent.minTier(); tier--) {
            if (tierHasUnlockedSkill(tier)) {
                return tier;
            }
        }
        return 0;
    }

    private boolean tierHasUnlockedSkill(int tier) {
        for (MagicSkillDefinition definition : MagicContent.skillsForTier(tier)) {
            if (state.hasUnlocked(definition.id())) {
                return true;
            }
        }
        return false;
    }

    private int belowTierCount() {
        int count = Math.max(3, -Math.min(MagicContent.minTier(), -1));
        // The authority row sits one layer below the deepest school, and only when it is owned.
        return tierHasUnlockedSkill(AUTHORITY_TIER) ? Math.max(count, -AUTHORITY_TIER) : count;
    }

    private void clampEditedLoadout() {
        editedLoadout = Math.max(0, Math.min(editedLoadout, state.loadouts().size() - 1));
    }

    /**
     * Which loadout the codex is editing, as a ContainerData slot the server owns.
     *
     * <p>Deliberately does not clamp. This menu's {@code state} is the player's attachment, and on
     * the client that attachment is never written - the synced copy lives in {@code
     * ClientMagicState}. Clamping here measured the cursor against an empty client state, so it
     * saw one loadout, forced the cursor back to zero on every frame, and destroyed the value the
     * server had just synced: picking any loadout but the first appeared to do nothing at all.
     *
     * <p>The screen clamps against the live client state, and the server clamps after a delete.
     */
    public int editedLoadout() {
        return editedLoadout;
    }

    private void syncIfServer() {
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            state.sync(serverPlayer);
        }
    }

}
