package com.efkrdnz.magical.magic;

import com.efkrdnz.magical.MagicalMod;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

public final class AuthorityContent {
    private static final Map<ResourceLocation, AuthorityDefinition> AUTHORITIES = new LinkedHashMap<>();

    public static final ResourceLocation SPACE = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "authority_of_space");
    public static final ResourceLocation SOUL = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "authority_of_soul");
    public static final ResourceLocation MANA = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "authority_of_mana");
    public static final ResourceLocation CHAOS = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "authority_of_chaos");
    public static final ResourceLocation CAUSALITY = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "authority_of_causality");
    public static final ResourceLocation MIND = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "authority_of_mind");
    public static final ResourceLocation SOUND = ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, "authority_of_sound");

    public static final AuthorityDefinition AUTHORITY_OF_SPACE = register(
            SPACE,
            0x88DFFF,
            List.of(MagicContent.CREATE_SUBSPACE.id(), MagicContent.MANIPULATE_SPACE.id(), MagicContent.POCKET_DIMENSION.id(), MagicContent.SPATIAL_ARSENAL.id()));

    public static final AuthorityDefinition AUTHORITY_OF_SOUL = register(
            SOUL,
            0xD8F0FF,
            List.of(MagicContent.SOUL_VOW.id(), MagicContent.WEIGH.id(), MagicContent.SOUL_SIGHT.id()));

    // The Grimoire and its incantations left this Authority for everyone (MagicContent.BASE_MAGIC);
    // what it grants beyond them is the next design's (verse sovereignty).
    public static final AuthorityDefinition AUTHORITY_OF_MANA = register(
            MANA,
            0xF0F4FF,
            List.of());

    public static final AuthorityDefinition AUTHORITY_OF_CHAOS = register(
            CHAOS,
            0xFF4FD8,
            List.of(MagicContent.BURDEN.id(), MagicContent.FRACTURE.id(), MagicContent.LAST_GRAIN.id(),
                    MagicContent.CRITICALITY.id()));

    public static final AuthorityDefinition AUTHORITY_OF_CAUSALITY = register(
            CAUSALITY,
            0xE8A33D,
            List.of(MagicContent.CAUSAL_BOARD.id(), MagicContent.CAUSAL_ANCHOR.id(),
                    MagicContent.DECREE.id(), MagicContent.RECOMPENSE.id(), MagicContent.SUSPEND.id()));

    public static final AuthorityDefinition AUTHORITY_OF_MIND = register(
            MIND,
            0xBDA4FF,
            List.of(MagicContent.DAYDREAM.id(), MagicContent.UNVEIL.id(), MagicContent.INSIST.id(), MagicContent.LULL.id()));

    public static final AuthorityDefinition AUTHORITY_OF_SOUND = register(
            SOUND,
            0x6FE0C0,
            List.of(MagicContent.SCORE.id(), MagicContent.SONG.id(), MagicContent.RIFF.id()));

    private AuthorityContent() {}

    private static AuthorityDefinition register(ResourceLocation id, int color, List<ResourceLocation> skillIds) {
        AuthorityDefinition definition = new AuthorityDefinition(id, color, List.copyOf(skillIds));
        AUTHORITIES.put(id, definition);
        return definition;
    }

    /**
     * Skills a Magic Originator makes out of an Authority's own: each is kept only while that Authority
     * is held, and goes with it however it goes (a command, another Authority taken).
     */
    private static final Map<ResourceLocation, ResourceLocation> FUSED = Map.of(
            MagicContent.SOULFIRE.id(), SOUL,
            MagicContent.REQUIEM.id(), SOUL,
            MagicContent.SOUL_LANTERN.id(), SOUL,
            MagicContent.TIDEBOUND.id(), SOUL);

    /** The Authority a made skill belongs to; null for a skill no Authority owns. */
    public static ResourceLocation fusedOf(ResourceLocation skillId) {
        return FUSED.get(skillId);
    }

    /** Every made skill of this Authority. */
    public static List<ResourceLocation> fusedWith(ResourceLocation authorityId) {
        return FUSED.entrySet().stream().filter(entry -> entry.getValue().equals(authorityId)).map(Map.Entry::getKey).sorted().toList();
    }

    public static AuthorityDefinition get(ResourceLocation id) {
        return AUTHORITIES.get(id);
    }

    public static List<AuthorityDefinition> all() {
        return List.copyOf(AUTHORITIES.values());
    }

    public static List<String> commandIds() {
        return AUTHORITIES.keySet().stream().map(ResourceLocation::getPath).toList();
    }
}
