package com.efkrdnz.magical.magic.visual.name;

import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicSkillDefinition;
import com.efkrdnz.magical.magic.visual.VisualProfiles;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/**
 * A skill's name as the server writes it: chat and the action bar.
 *
 * <p>Both take one colour per component and never move, so a styled name goes out as a still
 * frame - its {@link SkillNameStyle#signature() signature} colour, bold if the style is - and a
 * {@link SkillNameStyle.Kind#CORRUPTED corrupted} one is bracketed by a scrambled glyph either side,
 * because scrambling letters of the name itself in a line that never redraws would leave them
 * scrambled for good. A skill with no style gets exactly the translatable it always got, unless it
 * {@link #sharesName shares its name}, which adds its tier in grey.
 */
public final class SkillNames {

    /** Code tier 4, the row the codex draws as Tier 5: a name there must be lettered, not listed. */
    public static final int LETTERED_TIER = 4;

    private SkillNames() {}

    /** The style a skill's name is lettered in; {@link SkillNameStyle#PLAIN} for no skill at all. */
    public static SkillNameStyle styleOf(@Nullable MagicSkillDefinition definition) {
        if (definition == null) return SkillNameStyle.PLAIN;
        if (definition.tier() == MagicContent.PRIMORDIAL_LAYER) {
            return SkillNameStyle.primordial(definition.color(), 0xA897CA, 100 + Math.floorMod(definition.id().getPath().hashCode(), 60));
        }
        return VisualProfiles.of(definition).nameStyle();
    }

    /** {@link #chat(MagicSkillDefinition)} by id; an unknown id is written as its path. */
    public static MutableComponent chat(ResourceLocation id) {
        MagicSkillDefinition definition = MagicContent.get(id);
        return definition == null ? Component.literal(id.getPath()) : chat(definition);
    }

    /** The name for a chat or action-bar line. */
    public static MutableComponent chat(MagicSkillDefinition definition) {
        return chat(definition, styleOf(definition));
    }

    /**
     * True for a skill whose name another skill also bears: each law of the Sovereign Aegis has a
     * namesake among Gabriel's commands, one tier up. A screen tells them apart by lettering and
     * epithet; a chat line has neither, so these carry their tier there. {@code JudgementNameTest}
     * holds this set to the lang file.
     */
    public static boolean sharesName(ResourceLocation id) {
        return SHARED_NAMES.contains(id);
    }

    private static final Set<ResourceLocation> SHARED_NAMES = Set.of(
            MagicContent.JUDGEMENT.id(), MagicContent.GABRIEL_JUDGEMENT.id(),
            MagicContent.AEGIS_ULTIMATE_PROTECTION.id(), MagicContent.GABRIEL_ULTIMATE_PROTECTION.id(),
            MagicContent.AEGIS_PERFECT_SEAL.id(), MagicContent.GABRIEL_PERFECT_SEAL.id(),
            // One skill climbing five rows: the unlock line says which tier it reached.
            MagicContent.TELEKINESIS.id(), MagicContent.TELEKINESIS_2.id(), MagicContent.TELEKINESIS_3.id(),
            MagicContent.TELEKINESIS_4.id(), MagicContent.TELEKINESIS_5.id());

    static MutableComponent chat(MagicSkillDefinition definition, SkillNameStyle style) {
        MutableComponent name = lettered(definition, style);
        if (!sharesName(definition.id())) {
            return name;
        }
        MutableComponent tier = Component.literal(" (")
                .append(Component.translatable("screen.magical.tier", definition.tier() + 1))
                .append(")")
                .withStyle(ChatFormatting.GRAY);
        return Component.empty().append(name).append(tier);
    }

    private static MutableComponent lettered(MagicSkillDefinition definition, SkillNameStyle style) {
        MutableComponent name = Component.translatable(definition.nameKey());
        if (style.plain()) {
            return name;
        }
        name.withStyle(Style.EMPTY.withColor(style.signature()).withBold(style.isBold()));
        if (style.kind() != SkillNameStyle.Kind.CORRUPTED && style.kind() != SkillNameStyle.Kind.PRIMORDIAL) {
            return name;
        }
        Style glitch = Style.EMPTY.withColor(style.secondary()).withBold(style.isBold()).withObfuscated(true);
        return Component.empty()
                .append(Component.literal("x").withStyle(glitch))
                .append(name)
                .append(Component.literal("x").withStyle(glitch));
    }
}
