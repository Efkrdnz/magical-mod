package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.client.ClientMagicState;
import com.efkrdnz.magical.client.MagicalKeyMappings;
import com.efkrdnz.magical.client.text.SkillNameText;
import com.efkrdnz.magical.magic.kinesis.HandBonds;
import com.efkrdnz.magical.magic.kinesis.KinesisHold;
import com.efkrdnz.magical.magic.kinesis.KinesisService;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.Phase;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;

/** Two lines over the hotbar while a hand is up: what is held, and what the hand can do with it. */
public final class KinesisHandHint {
    /** Clear of vanilla's action bar, where a refusal is said. */
    private static final int FROM_BOTTOM = 87;
    private static final int LINE = 11;
    private static final int INK = 0xFFE9E2FF;
    private static final int GOLD = 0xFFFFD36B;
    private static final int SCRIM = 0x8C0B0714;

    private KinesisHandHint() {}

    public static void render(GuiGraphics graphics, Minecraft minecraft) {
        ClientKinesisHands.Shown hand = ClientKinesisHands.own();
        if (hand == null || !KinesisGestureInput.holding()) {
            // What a button does with no key down.
            throwBack(graphics, minecraft);
            return;
        }
        int rung = hand.payload.rung();
        Phase phase = hand.phase();
        if (KinesisHoldWheel.active() || phase == Phase.AIR && hand.age <= ClientKinesisHands.TAP_TICKS) {
            return;
        }
        List<Component> lines = new ArrayList<>();
        if (phase != Phase.AIR) {
            lines.add(holdLine(minecraft, hand));
        }
        MutableComponent line = Component.empty();
        KinesisHold hold = HoldPage.current(rung);
        for (String key : keys(phase, KinesisService.bonds(ClientMagicState.get()), rung, hold)) {
            if (!line.getSiblings().isEmpty()) {
                line.append("   ");
            }
            line.append(text(key, hold));
        }
        lines.add(line);
        draw(graphics, minecraft.font, lines);
    }

    private static Component text(String key, KinesisHold hold) {
        return switch (key) {
            case "left", "right" -> Component.translatable("hud.magical.kinesis." + key,
                    SkillNameText.plain(HoldPage.skill(hold, key.equals("right"))));
            case "wheel", "stances" -> Component.translatable("hud.magical.kinesis." + key, MagicalKeyMappings.HOLD_WHEEL.getTranslatedKeyMessage());
            default -> Component.translatable("hud.magical.kinesis." + key);
        };
    }

    /** What a palm has caught can go back the way it came. */
    private static void throwBack(GuiGraphics graphics, Minecraft minecraft) {
        MutableComponent line = Component.empty();
        for (boolean left : new boolean[] {true, false}) {
            if (ClientReadyHands.throwable(left)) {
                line.append(line.getSiblings().isEmpty() ? "" : "   ")
                        .append(Component.translatable("hud.magical.kinesis.throw_" + (left ? "left" : "right")));
            }
        }
        if (!line.getSiblings().isEmpty()) {
            draw(graphics, minecraft.font, List.of(line));
        }
    }

    /** The Hold, and the one body held with what health it has left. */
    private static Component holdLine(Minecraft minecraft, ClientKinesisHands.Shown hand) {
        Component name = HoldPage.name(HoldPage.current(hand.payload.rung()));
        List<Integer> held = hand.payload.held();
        if (held.size() == 1 && minecraft.level.getEntity(held.get(0)) instanceof LivingEntity body) {
            return Component.translatable("hud.magical.kinesis.holding", name, body.getDisplayName().getString(),
                    (int) Math.ceil(body.getHealth()), (int) Math.ceil(body.getMaxHealth()));
        }
        return held.size() > 1 ? Component.translatable("hud.magical.kinesis.holding_many", name, held.size()) : name;
    }

    private static void draw(GuiGraphics graphics, Font font, List<Component> lines) {
        int width = lines.stream().mapToInt(font::width).max().orElse(0);
        int x = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() - FROM_BOTTOM - LINE * (lines.size() - 1);
        graphics.fill(x - width / 2 - 4, y - 3, x + width / 2 + 4, y + LINE * lines.size(), SCRIM);
        for (int i = 0; i < lines.size(); i++) {
            boolean title = lines.size() > 1 && i == 0;
            graphics.drawString(font, lines.get(i), x - font.width(lines.get(i)) / 2, y + LINE * i, title ? GOLD : INK, true);
        }
    }

    static List<String> keys(Phase phase, HandBonds bonds, int rung, KinesisHold hold) {
        List<String> keys = new ArrayList<>();
        if (phase == Phase.AIR) {
            if (rung >= 3) {
                keys.add("stillness");
            }
            if (rung >= 2) {
                keys.add("repulse");
            }
            if (rung >= 4) {
                keys.add("ascension");
            }
            keys.add("stances");
            return keys;
        }
        if (hold.has(false, bonds)) {
            keys.add("left");
        }
        if (hold.has(true, bonds)) {
            keys.add("right");
        }
        keys.add("wheel");
        return keys;
    }
}
