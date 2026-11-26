package com.efkrdnz.magical.client;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.client.hud.HudPalette;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.PhraseText;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.Reading;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** What is said of an inscribed item: its name and what it carries; under Shift, what it does, who cut it and whose system it is. */
@EventBusSubscriber(modid = MagicalMod.MODID, value = Dist.CLIENT)
public final class InscriptionTooltip {
    private static final String KEY = "inscription.magical.tooltip.";
    /** A tooltip is not the place for a whole reading. */
    private static final int MOST_LINES = 8;
    private static final int WIDTH = 46;

    private InscriptionTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Inscription inscription = Inscription.of(event.getItemStack());
        if (inscription != null) {
            event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), lines(inscription, Screen.hasShiftDown()));
        }
    }

    static List<Component> lines(Inscription inscription, boolean all) {
        List<Component> lines = new ArrayList<>();
        String name = inscription.drawing().name();
        lines.add((name.isEmpty() ? Component.translatable(KEY + "inscribed") : Component.literal(name)).withColor(HudPalette.ink(inscription.drawing().light()) & 0xFFFFFF));
        lines.add(Component.translatable(KEY + "carries", inscription.circuit().slots(0),
                inscription.drawing().design().cellsOf(MarkKind.CASTER).size()).withStyle(ChatFormatting.GRAY));
        if (!all) {
            lines.add(Component.translatable(KEY + "more").withStyle(ChatFormatting.DARK_GRAY));
            return lines;
        }
        List<Reading.Line> reading = inscription.reading();
        for (int i = 0; i < Math.min(MOST_LINES, reading.size()); i++) {
            for (String part : wrapped(PhraseText.of(reading.get(i).phrase()).getString())) {
                lines.add(Component.literal(part).withStyle(ChatFormatting.GRAY));
            }
        }
        if (reading.size() > MOST_LINES) {
            lines.add(Component.literal("...").withStyle(ChatFormatting.GRAY));
        }
        if (!inscription.engraver().isEmpty()) {
            lines.add(Component.translatable(KEY + "by", inscription.engraver()).withStyle(ChatFormatting.DARK_GRAY));
        }
        lines.add(Component.translatable("inscription.magical.credit").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    private static List<String> wrapped(String text) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && line.length() + 1 + word.length() > WIDTH) {
                lines.add(line.toString());
                line.setLength(0);
                line.append(' ');
            }
            line.append(line.isEmpty() || line.charAt(line.length() - 1) == ' ' ? "" : " ").append(word);
        }
        lines.add(line.toString());
        return lines;
    }
}
