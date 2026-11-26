package com.efkrdnz.magical.client.screen.inscription;

import static com.efkrdnz.magical.client.screen.inscription.InscriptionArt.ink;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.MarkStrokes;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Trigger;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Everything on the table but the plate and the panes: the items, the marks, the buttons and the credit. */
final class TableChrome {
    static final String KEY = "screen.magical.inscription.";
    static final String CREDIT_KEY = "inscription.magical.credit";
    private static final int LIT = 0x8FD4FF;
    private static final int BAR = 2;

    /** The buttons at the foot, in the order they stand. */
    enum Foot {
        UNDO, REDO, PRESETS, COPY, PASTE, CLEAR, ENGRAVE;

        String key() {
            return KEY + "foot." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private final TableBench bench;
    private final Font font;
    private InscriptionTableLayout layout;
    private int itemScroll;
    private int contactPage;
    private String caption = "";

    TableChrome(TableBench bench, Font font, InscriptionTableLayout layout) {
        this.bench = bench;
        this.font = font;
        this.layout = layout;
    }

    static String say(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    /** What the pointer is over, in words; nothing when it is over none of this. */
    String caption() {
        return caption;
    }

    void paint(GuiGraphics g, double mx, double my, int tab, float alpha) {
        caption = "";
        items(g, mx, my, alpha);
        palette(g, mx, my, alpha);
        tries(g, mx, my, alpha);
        contacts(g, mx, my, alpha);
        if (!layout.wide()) {
            tabs(g, mx, my, tab, alpha);
        }
        foot(g, mx, my, alpha);
        Rect credit = layout.credit();
        String text = say(CREDIT_KEY);
        g.drawString(font, text, credit.right() - font.width(text), credit.y(), ink(InscriptionArt.MUTED, alpha), true);
    }

    // ------------------------------------------------------------------ the top

    private void items(GuiGraphics g, double mx, double my, float alpha) {
        List<TableBench.Target> items = bench.items();
        itemScroll = Mth.clamp(itemScroll, 0, Math.max(0, items.size() - layout.itemsShown()));
        for (int i = 0; i < Math.min(layout.itemsShown(), items.size() - itemScroll); i++) {
            TableBench.Target item = items.get(i + itemScroll);
            Rect at = layout.item(i);
            boolean here = bench.target() != null && bench.target().slot() == item.slot();
            boolean over = InscriptionArt.in(at, mx, my);
            g.renderItem(item.stack(), at.x() + 2, at.y() + 1);
            if (here || over) {
                g.fill(at.x() + 3, at.bottom() - 2, at.right() - 3, at.bottom() - 1,
                        ink(here ? InscriptionArt.GOLD : InscriptionArt.MUTED, alpha));
            }
            pip(g, at, item.stack(), here, alpha);
            if (over) {
                caption = item.stack().getHoverName().getString();
            }
        }
        if (items.size() > layout.itemsShown()) {
            Rect last = layout.item(layout.itemsShown() - 1);
            int x = last.right() - 2;
            g.fill(x, last.y() + 4, x + 1, last.bottom() - 4, ink(InscriptionArt.MUTED, alpha * 0.6F));
        }
        Rect draft = layout.draft();
        boolean over = InscriptionArt.in(draft, mx, my);
        String text = say(KEY + "draft", say("inscription.magical.plate." + bench.draftKind().key()));
        g.drawString(font, InscriptionArt.cut(font, text, draft.w()), draft.x(), draft.y() + 2,
                ink(bench.target() == null ? InscriptionArt.GOLD : over ? InscriptionArt.BRIGHT : InscriptionArt.MUTED, alpha), true);
        if (over) {
            caption = say(KEY + "draft.desc");
        }
    }

    /** A spot in the light of what is cut into it; amber while what is drawn is something else. */
    private void pip(GuiGraphics g, Rect at, ItemStack stack, boolean here, float alpha) {
        Inscription cut = Inscription.of(stack);
        int colour = here && bench.unsaved() ? InscriptionArt.AMBER : cut == null ? -1 : cut.drawing().light();
        if (colour >= 0) {
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 200.0F);
            g.fill(at.right() - 6, at.y(), at.right() - 2, at.y() + 4, ink(0x000000, alpha * 0.8F));
            g.fill(at.right() - 5, at.y() + 1, at.right() - 3, at.y() + 3, ink(colour, alpha));
            g.pose().popPose();
        }
    }

    boolean pressTop(double mx, double my, int by) {
        for (int i = 0; i < layout.itemsShown(); i++) {
            if (InscriptionArt.in(layout.item(i), mx, my) && i + itemScroll < bench.items().size()) {
                bench.take(bench.items().get(i + itemScroll));
                return true;
            }
        }
        if (!InscriptionArt.in(layout.draft(), mx, my)) {
            return false;
        }
        PlateKind[] kinds = PlateKind.values();
        PlateKind now = bench.draftKind();
        bench.takeDraft(bench.target() != null ? now : kinds[Math.floorMod(now.ordinal() + by, kinds.length)]);
        return true;
    }

    boolean wheelTop(double mx, double my, int by) {
        if (InscriptionArt.in(layout.draft(), mx, my)) {
            return pressTop(mx, my, -by);
        }
        if (my < layout.item(0).bottom() && my >= layout.item(0).y()) {
            itemScroll = Math.max(0, itemScroll - by);
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ the marks

    private void palette(GuiGraphics g, double mx, double my, float alpha) {
        int held = bench.pen() ? TableTools.PEN : bench.hand() == null ? 0 : bench.hand().kind().ordinal() + 1;
        for (int i = 0; i < InscriptionTableLayout.TOOLS; i++) {
            Rect at = layout.tool(i);
            MarkKind kind = TableTools.kind(i);
            boolean over = InscriptionArt.in(at, mx, my);
            int colour = i == held ? InscriptionArt.GOLD : over ? InscriptionArt.BRIGHT : InscriptionArt.NEAR;
            int size = Math.min(at.h() - 2, 14);
            if (i == held) {
                g.fill(at.x(), at.y(), at.x() + 1, at.bottom(), ink(InscriptionArt.GOLD, alpha));
            }
            float x = at.x() + 2;
            float y = at.y() + (at.h() - size) / 2.0F;
            if (i == TableTools.PEN) {
                InscriptionArt.plain(g, List.of(new float[] {.22F, .82F, .70F, .22F}, new float[] {.70F, .22F, .82F, .32F},
                        new float[] {.82F, .32F, .34F, .92F}, new float[] {.22F, .82F, .34F, .92F}, new float[] {.18F, .96F, .26F, .88F}),
                        x, y, size, 1.0F, ink(colour, alpha));
            } else if (kind == null) {
                InscriptionArt.plain(g, List.of(new float[] {.3F, .15F, .3F, .75F}, new float[] {.3F, .15F, .72F, .57F},
                        new float[] {.3F, .75F, .45F, .6F}, new float[] {.45F, .6F, .72F, .57F}, new float[] {.48F, .6F, .6F, .9F}),
                        x, y, size, 1.0F, ink(colour, alpha));
            } else {
                InscriptionArt.plain(g, MarkStrokes.icon(TableTools.picture(kind)), x, y, size, 1.2F, ink(colour, alpha));
            }
            if (layout.wide()) {
                String name = say(i == TableTools.PEN ? KEY + "pen" : kind == null ? KEY + "hand" : "inscription.magical.mark." + kind.key());
                String key = TableTools.keyName(i);
                g.drawString(font, InscriptionArt.cut(font, name, at.w() - size - 18), at.x() + size + 6, at.y() + (at.h() - 8) / 2,
                        ink(colour, alpha), true);
                g.drawString(font, key, at.right() - font.width(key) - 2, at.y() + (at.h() - 8) / 2, ink(InscriptionArt.FAINT, alpha), true);
            }
            if (over) {
                String tool = i == TableTools.PEN ? KEY + "pen" : kind == null ? KEY + "hand" : "inscription.magical.mark." + kind.key();
                caption = say(tool + ".desc");
                caption = layout.wide() ? caption : say(tool) + ": " + caption;
            }
        }
    }

    int toolAt(double mx, double my) {
        for (int i = 0; i < InscriptionTableLayout.TOOLS; i++) {
            if (InscriptionArt.in(layout.tool(i), mx, my)) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ trying it

    private void tries(GuiGraphics g, double mx, double my, float alpha) {
        TableRun run = bench.run();
        for (int i = 0; i < layout.tryControls(); i++) {
            Rect at = layout.tryControl(i);
            boolean over = InscriptionArt.in(at, mx, my);
            int argb = ink(!run.canRun() ? InscriptionArt.FAINT : over ? InscriptionArt.BRIGHT : run.running() && i == 0 ? LIT : InscriptionArt.NEAR, alpha);
            int x = at.x() + 2;
            int y = at.y() + 2;
            switch (i) {
                case 0 -> {
                    if (run.running()) {
                        g.fill(x, y, x + BAR, y + 8, argb);
                        g.fill(x + 4, y, x + 4 + BAR, y + 8, argb);
                    } else {
                        triangle(g, x, y, argb);
                    }
                }
                case 1 -> {
                    triangle(g, x, y, argb);
                    g.fill(x + 6, y, x + 8, y + 8, argb);
                }
                case 2 -> g.fill(x, y + 1, x + 7, y + 8, argb);
                default -> g.drawString(font, "x" + (run.speed() >= 1.0F ? "1" : run.speed() >= 0.5F ? ".5" : ".25"), x, y, argb, true);
            }
            if (over) {
                caption = say(KEY + "try." + i);
            }
        }
    }

    private static void triangle(GuiGraphics g, int x, int y, int argb) {
        for (int i = 0; i < 5; i++) {
            g.fill(x + i, y + i * 4 / 5, x + i + 1, y + 8 - i * 4 / 5, argb);
        }
    }

    private void contacts(GuiGraphics g, double mx, double my, float alpha) {
        List<Trigger> all = bench.run().contacts();
        int shown = layout.contactsShown();
        int pages = Math.max(1, (all.size() + shown - 1) / shown);
        contactPage = Math.floorMod(contactPage, pages);
        for (int i = 0; i < Math.min(shown, all.size() - contactPage * shown); i++) {
            Trigger trigger = all.get(contactPage * shown + i);
            Rect at = layout.contact(i);
            boolean over = InscriptionArt.in(at, mx, my);
            boolean on = bench.run().held(trigger);
            int colour = on ? LIT : over ? InscriptionArt.BRIGHT : InscriptionArt.MUTED;
            g.fill(at.x(), at.y() + 4, at.x() + 4, at.y() + 8, ink(colour, on ? alpha : alpha * 0.4F));
            g.drawString(font, InscriptionArt.cut(font, say("inscription.magical.trigger." + trigger.key()), at.w() - 9), at.x() + 7, at.y() + 2,
                    ink(colour, alpha), true);
            if (over) {
                caption = say(KEY + (trigger.momentary() ? "try.tap" : "try.hold"), say("inscription.magical.trigger." + trigger.key()));
            }
        }
        if (pages > 1) {
            Rect at = layout.contactPager();
            boolean over = InscriptionArt.in(at, mx, my);
            g.drawString(font, ">", at.x() + 2, at.y() + 2, ink(over ? InscriptionArt.BRIGHT : InscriptionArt.GOLD, alpha), true);
            caption = over ? say(KEY + "try.more") : caption;
        }
    }

    boolean pressTry(double mx, double my, int by) {
        TableRun run = bench.run();
        for (int i = 0; i < layout.tryControls(); i++) {
            if (InscriptionArt.in(layout.tryControl(i), mx, my)) {
                switch (i) {
                    case 0 -> run.toggle();
                    case 1 -> run.step();
                    case 2 -> run.reset();
                    default -> run.nextSpeed(by);
                }
                return true;
            }
        }
        List<Trigger> all = run.contacts();
        int shown = layout.contactsShown();
        for (int i = 0; i < Math.min(shown, all.size() - contactPage * shown); i++) {
            if (InscriptionArt.in(layout.contact(i), mx, my)) {
                run.press(all.get(contactPage * shown + i));
                return true;
            }
        }
        if (all.size() > shown && InscriptionArt.in(layout.contactPager(), mx, my)) {
            contactPage += by;
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ tabs and foot

    private void tabs(GuiGraphics g, double mx, double my, int tab, float alpha) {
        for (int i = 0; i < InscriptionTableLayout.TABS; i++) {
            Rect at = layout.tab(i);
            boolean over = InscriptionArt.in(at, mx, my);
            g.drawString(font, InscriptionArt.cut(font, say(KEY + "tab." + i), at.w() - 2), at.x(), at.y(),
                    ink(i == tab ? InscriptionArt.GOLD : over ? InscriptionArt.BRIGHT : InscriptionArt.MUTED, alpha), true);
        }
    }

    int tabAt(double mx, double my) {
        for (int i = 0; i < InscriptionTableLayout.TABS && !layout.wide(); i++) {
            if (InscriptionArt.in(layout.tab(i), mx, my)) {
                return i;
            }
        }
        return -1;
    }

    private boolean live(Foot foot) {
        return switch (foot) {
            case UNDO -> bench.canUndo();
            case REDO -> bench.canRedo();
            case PRESETS, PASTE -> true;
            case COPY, CLEAR -> !bench.design().isEmpty();
            case ENGRAVE -> bench.mayEngrave();
        };
    }

    private void foot(GuiGraphics g, double mx, double my, float alpha) {
        for (Foot foot : Foot.values()) {
            Rect at = layout.foot(foot.ordinal());
            boolean over = InscriptionArt.in(at, mx, my);
            boolean scrapes = foot == Foot.ENGRAVE && bench.scrapes();
            String text = InscriptionArt.cut(font, say(scrapes ? KEY + "foot.scrape_off" : foot == Foot.ENGRAVE && bench.mends() ? KEY + "foot.mend" : foot.key()), at.w());
            int colour = !live(foot) ? InscriptionArt.FAINT : over ? InscriptionArt.BRIGHT : foot == Foot.ENGRAVE ? InscriptionArt.GOLD : InscriptionArt.NEAR;
            int x = foot == Foot.ENGRAVE ? at.right() - font.width(text) : at.x();
            g.drawString(font, text, x, at.y() + 2, ink(colour, alpha), true);
            if (over) {
                caption = say(foot.key() + ".desc");
            }
        }
    }

    Foot footAt(double mx, double my) {
        for (Foot foot : Foot.values()) {
            if (InscriptionArt.in(layout.foot(foot.ordinal()), mx, my)) {
                return foot;
            }
        }
        return null;
    }

    /** What a mark is called when the pointer is on it. */
    static String describe(Mark mark) {
        String name = say("inscription.magical.mark." + mark.kind().key());
        String meaning = mark.is(MarkKind.LETTER) ? Character.toString((char) mark.value()) : SelectedPane.meaning(mark);
        return meaning.isEmpty() ? name : name + ": " + meaning;
    }
}
