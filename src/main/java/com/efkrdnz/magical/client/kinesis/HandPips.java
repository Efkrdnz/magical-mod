package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.HandPair.State;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Two small hands at the ends of the hearts' row, while the ready hands are out or one is broken: pale
 * is ready, gold at work, grey resting, and red broken with the seconds it has left.
 */
public final class HandPips {
    static final int SIZE = 9;
    private static final int FROM_BOTTOM = 39;
    /** Half the width of vanilla's hotbar and of the rows over it. */
    private static final int CENTRE_COLUMN = 91;
    private static final int GAP = 3;
    private static final int READY = 0xFFF2EDFF;
    private static final int BUSY = 0xFFFFD36B;
    private static final int RESTING = 0xFF8C84A3;
    private static final int BROKEN = 0xFFFF7A82;
    /** The Chaos gauge, to the outside of the left hand: a column that fills from the bottom. */
    static final int GAUGE = 3;
    private static final int TRACK = 0xA0140608;
    private static final int GATHERING = 0xFF9A2330;
    private static final int FULL = 0xFFFF4A3A;
    private static final int RAGING = 0xFFFF2A14;
    private static final int RAGING_HOT = 0xFFFFB347;

    private HandPips() {}

    public static void render(GuiGraphics graphics, Minecraft minecraft) {
        ClientReadyHands.Shown own = ClientReadyHands.own();
        if (own == null || minecraft.player == null || minecraft.player.isSpectator()) {
            return;
        }
        long now = minecraft.level.getGameTime();
        HandPair pair = own.payload.pair();
        if (!own.payload.out() && pair.whole(now)) {
            return;
        }
        int busy = ClientKinesisHands.busy(own.payload.wielder()) | own.striking();
        int y = graphics.guiHeight() - FROM_BOTTOM;
        int middle = graphics.guiWidth() / 2;
        boolean isGauged = ClientChaos.isBonded();
        int left = middle - CENTRE_COLUMN - GAP - SIZE;
        pip(graphics, minecraft, "kinesis/hand_left", left, y, pair, HandPair.LEFT, busy, now, isGauged ? GAUGE + GAP : 0);
        pip(graphics, minecraft, "kinesis/hand_right", middle + CENTRE_COLUMN + GAP, y, pair, HandPair.RIGHT, busy, now, 0);
        if (isGauged) {
            gauge(graphics, left - GAP - GAUGE, y, now);
        }
    }

    /** How much of the column is lit, from the bottom, and in what: dim as it gathers, bright when full, flickering in Mayhem. */
    private static void gauge(GuiGraphics graphics, int x, int y, long now) {
        float share = ClientChaos.share();
        int lit = Math.round(share * SIZE);
        graphics.fill(x, y, x + GAUGE, y + SIZE, TRACK);
        int color = ClientChaos.isRaging() ? (now / 2 % 2 == 0 ? RAGING : RAGING_HOT) : share >= 0.999F ? FULL : GATHERING;
        if (lit > 0) {
            graphics.fill(x, y + SIZE - lit, x + GAUGE, y + SIZE, color);
        }
    }

    private static void pip(GuiGraphics graphics, Minecraft minecraft, String sprite, int x, int y, HandPair pair, int side, int busy, long now, int outside) {
        State state = pair.state(side, busy, now);
        graphics.blitSprite(RenderType::guiTextured, ResourceLocation.fromNamespaceAndPath(MagicalMod.MODID, sprite), x, y, SIZE, SIZE, color(state));
        if (state != State.BROKEN) {
            return;
        }
        String left = Integer.toString(seconds(pair.hand(side).until() - now));
        int textX = side == HandPair.LEFT ? x - GAP - outside - minecraft.font.width(left) : x + SIZE + GAP;
        graphics.drawString(minecraft.font, left, textX, y + 1, BROKEN, true);
    }

    /** Rounded up: a hand with a tick left is not back. */
    static int seconds(long ticks) {
        return (int) Math.max(0L, (ticks + 19L) / 20L);
    }

    static int color(State state) {
        return switch (state) {
            case READY -> READY;
            case BUSY -> BUSY;
            case RESTING -> RESTING;
            case BROKEN -> BROKEN;
        };
    }
}
