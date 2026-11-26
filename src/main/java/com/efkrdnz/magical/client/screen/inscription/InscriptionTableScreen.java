package com.efkrdnz.magical.client.screen.inscription;

import static com.efkrdnz.magical.client.screen.inscription.InscriptionArt.ink;
import static com.efkrdnz.magical.client.screen.inscription.TableChrome.KEY;
import static com.efkrdnz.magical.client.screen.inscription.TableChrome.say;

import com.efkrdnz.magical.client.hud.HudDebug;
import com.efkrdnz.magical.client.hud.HudQuiet;
import com.efkrdnz.magical.client.hud.MagicalClientConfig;
import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Draconic;
import com.efkrdnz.magical.inscription.core.DesignText;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.MarkStrokes;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Preset;
import com.efkrdnz.magical.inscription.core.Review;
import com.efkrdnz.magical.inscription.core.SlotLevels;
import com.efkrdnz.magical.inscription.core.Spell;
import com.efkrdnz.magical.inscription.core.StepEvent;
import com.efkrdnz.magical.network.EngravePayload;
import com.efkrdnz.magical.network.EngraveResultPayload;
import com.efkrdnz.magical.registry.MagicalSounds;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * The Inscription Table, after Arcane Engineering by Gorilla of Destiny, used with their leave: an item's
 * plate, the marks that are cut into it, a test run of what they do and what it says in words.
 *
 * <p>Frameless over a scrim as the mod's other workshops are; the plate is the one solid thing. The screen
 * only asks: what is cut is settled by {@code InscriptionService}.
 */
public final class InscriptionTableScreen extends Screen implements HudDebug.Captured, HudQuiet {
    private static final float FADE_TICKS = 4.0F;
    private static final int MESSAGE_TICKS = 80;
    private static final int REFRESH_TICKS = 10;

    /** What was being drawn, for as long as this player is on this server. */
    private static TableBench kept;
    private static Object keptFor;

    private final TableBench bench;
    private final PlateView view = new PlateView();
    private final PlateHands hands;
    private final ReadingPane readingPane;
    private final SelectedPane selectedPane;
    private final AboutPane aboutPane;
    private final String laid;
    private InscriptionTableLayout layout;
    private TableChrome chrome;
    private TableList list;
    private Chisel chisel;
    private boolean asked;
    private int tab;
    private int ticks;
    private String message = "";
    private int messageColour;
    private int messageUntil;
    private boolean opened;

    private InscriptionTableScreen(String laid, boolean costs) {
        super(Component.translatable("screen.magical.open_inscription_table"));
        Object connection = Minecraft.getInstance().getConnection();
        if (kept == null || keptFor != connection) {
            kept = new TableBench();
            keptFor = connection;
        }
        this.bench = kept;
        this.bench.costs(costs);
        this.laid = laid;
        this.hands = new PlateHands(bench, view);
        this.readingPane = new ReadingPane(bench);
        this.selectedPane = new SelectedPane(bench, () -> list = TableLists.spells(bench));
        this.aboutPane = new AboutPane(bench);
    }

    public static void open(String laid, boolean costs) {
        Minecraft.getInstance().setScreen(new InscriptionTableScreen(laid, costs));
    }

    /** The server has answered. */
    public static void engraved(EngraveResultPayload result) {
        if (Minecraft.getInstance().screen instanceof InscriptionTableScreen screen) {
            screen.bench.refresh();
            screen.answered();
            screen.tell(say(result.key()), result.cut() ? InscriptionArt.GOLD : InscriptionArt.RED);
        }
    }

    @Override
    protected void init() {
        layout = new InscriptionTableLayout(width, height);
        chrome = new TableChrome(bench, font, layout);
        if (!opened) {
            opened = true;
            bench.hold(null);
            bench.refresh();
            lay();
        }
    }

    /** What is on the table when it is opened. */
    private void lay() {
        Preset preset = Preset.byKey(laid);
        PlateKind plate = PlateKind.byKey(laid);
        Drawing imported = com.efkrdnz.magical.client.inscription.DesignFiles.takeWaiting();
        if (imported != null) {
            com.efkrdnz.magical.inscription.core.RuneFit fit = bench.receive(imported);
            tell(say(KEY + "designs.laid", imported.name()), InscriptionArt.NEAR);
            runes(fit);
        } else if (preset != null) {
            runes(bench.receive(preset.drawing()));
        } else if (plate != null) {
            bench.takeDraft(plate);
        } else if (bench.target() == null && bench.design().isEmpty() && !bench.items().isEmpty()) {
            int held = Minecraft.getInstance().player.getInventory().selected;
            bench.take(bench.items().stream().filter(item -> item.slot() == held).findFirst().orElse(bench.items().getFirst()));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void tell(String text, int colour) {
        message = text;
        messageColour = colour;
        messageUntil = ticks + MESSAGE_TICKS;
    }

    // ------------------------------------------------------------------ time

    @Override
    public void tick() {
        ticks++;
        if (ticks % REFRESH_TICKS == 0) {
            bench.refresh();
        }
        if (chisel == null) {
            bench.run().tick();
            if (hands.tick()) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(MagicalSounds.INSCRIPTION_CUT.get(), 1.1F, 0.45F));
            }
            return;
        }
        chisel.tick();
        if (asked && chisel.overdue()) {
            answered();
            tell(say(KEY + "no_answer"), InscriptionArt.RED);
            return;
        }
        if (chisel.age() % 5 == 1 && !asked) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(MagicalSounds.INSCRIPTION_CUT.get(), 0.95F + 0.06F * (chisel.age() % 3), 0.5F));
        }
        if (bench.target() == null) {
            answered();
        } else if (chisel.done() && !asked) {
            asked = true;
            bench.expect(true);
            PacketDistributor.sendToServer(new EngravePayload(bench.target().slot(), bench.targetItem(), chisel.drawing()));
        }
    }

    private void answered() {
        chisel = null;
        asked = false;
        bench.expect(false);
    }

    private void engrave() {
        if (bench.target() == null) {
            tell(say(KEY + "only_practice"), InscriptionArt.AMBER);
        } else if (Review.refuses(bench.problems())) {
            tell(say(KEY + "refused"), InscriptionArt.RED);
            tab = 0;
        } else if (!bench.affords()) {
            tell(say(KEY + "short"), InscriptionArt.RED);
            tab = 2;
        } else if (bench.unsaved() || bench.mends()) {
            hands.forget();
            aboutPane.named(true);
            chisel = new Chisel(bench.drawing());
        } else {
            tell(say(KEY + "as_it_is"), InscriptionArt.MUTED);
        }
    }

    // ------------------------------------------------------------------ drawing

    private float fade(float partial) {
        if (MagicalClientConfig.current().reducedMotion()) {
            return 1.0F;
        }
        float t = Mth.clamp((ticks + partial) / FADE_TICKS, 0.0F, 1.0F);
        return Math.max(0.1F, 1.0F - (1.0F - t) * (1.0F - t));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, ink(InscriptionArt.SCRIM, (InscriptionArt.SCRIM >>> 24) / 255.0F * fade(partial)));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        float alpha = fade(partial);
        boolean covered = list != null;
        int px = covered ? -999 : mx;
        int py = covered ? -999 : my;
        chrome.paint(g, px, py, tab, alpha);
        panes(g, px, py, alpha);
        plate(g, px, py, partial, alpha);
        caption(g, px, py, alpha);
        if (covered) {
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 300.0F);
            list.paint(g, font, layout.list(), mx, my, alpha);
            g.pose().popPose();
            if (list.closed()) {
                list = null;
            }
        }
    }

    private void panes(GuiGraphics g, int mx, int my, float alpha) {
        readingPane.still();
        if (layout.wide() || tab == 0) {
            readingPane.paint(g, font, layout.reading(), mx, my, alpha);
        }
        if (layout.wide() || tab == 1) {
            selectedPane.paint(g, font, layout.selected(), mx, my, alpha);
        }
        if (layout.wide() || tab == 2) {
            aboutPane.paint(g, font, layout.about(), mx, my, alpha, ticks);
        }
    }

    private void plate(GuiGraphics g, int mx, int my, float partial, float alpha) {
        view.lay(layout.plate(), bench.plate(), layout.fit(bench.plate()));
        int colour = bench.material() == null ? InscriptionArt.draft(bench.plate()) : InscriptionArt.material(bench.material());
        int rgb = bench.drawing().light();
        view.clip(g);
        view.body(g, colour, alpha);
        if (chisel != null) {
            cutting(g, partial, colour, rgb, alpha);
        } else {
            boolean blink = ticks / 5 % 2 == 0;
            view.flourish(g, hands.seen(), bench.drawing().flourish(), colour, alpha);
            hands.paint(g, font, mx, my, readingPane.hoveredCell(), blink, rgb, colour, alpha);
            if (bench.mends()) {
                view.scorched(g, bench.scorched(), alpha);
            }
            view.seen(g, font, bench.run(), rgb, alpha, this::said, this::word);
        }
        g.disableScissor();
    }

    private void cutting(GuiGraphics g, float partial, int colour, int rgb, float alpha) {
        Design design = chisel.drawing().design();
        float cut = chisel.cut(partial);
        view.marks(g, font, design, null, colour, alpha, (int) cut);
        int index = 0;
        for (int at = 0; at < design.plate().cells(); at++) {
            Mark mark = design.at(at);
            if (mark != null && index++ == (int) cut) {
                view.sparks(g, MarkStrokes.of(design, at, mark.flag()), at, cut % 1.0F, chisel.age(), rgb);
            }
        }
    }

    /** What a caster that has just fired is called in Draconic. */
    private String word(StepEvent event) {
        Mark caster = bench.design().at(bench.run().circuit().parts().get(event.part()).first());
        Spell spell = caster == null ? null : caster.spell();
        return spell == null || spell.isEmpty() ? "" : Draconic.wordOf(spell.ids().get(0));
    }

    private String said(StepEvent event) {
        return switch (event.type()) {
            case CAST -> {
                Mark caster = bench.design().at(bench.run().circuit().parts().get(event.part()).first());
                Spell spell = caster == null ? Spell.NONE : caster.spell();
                yield spell == null || spell.isEmpty() ? say(KEY + "seen.cast")
                        : spell.ids().stream().map(id -> SelectedPane.name(spell.kind(), id)).distinct().collect(Collectors.joining(", "));
            }
            case FIZZLE -> say(KEY + "seen.fizzle");
            case BURST -> say(KEY + "seen.burst", SlotLevels.numeral(event.level()));
            default -> "";
        };
    }

    private void caption(GuiGraphics g, int mx, int my, float alpha) {
        String text;
        int colour = InscriptionArt.MUTED;
        Mark under = bench.design().at(view.at(mx, my));
        if (chisel != null) {
            text = say(KEY + "cutting");
            colour = InscriptionArt.GOLD;
        } else if (ticks < messageUntil) {
            text = message;
            colour = messageColour;
        } else if (!hands.penReading().isEmpty()) {
            text = hands.penReading();
            colour = InscriptionArt.GOLD;
        } else if (!chrome.caption().isEmpty()) {
            text = chrome.caption();
        } else if (hands.writes()) {
            text = say(KEY + "writing");
        } else if (under != null) {
            text = TableChrome.describe(under);
            colour = InscriptionArt.NEAR;
        } else {
            text = bench.holds(MarkKind.LETTER) ? say(KEY + "write_here") : "";
        }
        Rect at = layout.caption();
        g.drawString(font, InscriptionArt.cut(font, text, at.w()), at.x(), at.y(), ink(colour, alpha), true);
    }

    // ------------------------------------------------------------------ the mouse

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (chisel != null) {
            return true;
        }
        if (list != null) {
            list.press(layout.list(), mx, my);
            list = list.closed() ? null : list;
            return true;
        }
        aboutPane.named(true);
        int by = button == 1 ? -1 : 1;
        int tool = chrome.toolAt(mx, my);
        if (tool >= 0) {
            hands.take(tool);
            tab = layout.wide() ? tab : 1;
            return true;
        }
        if (chrome.pressTop(mx, my, by)) {
            hands.forget();
            return true;
        }
        if (chrome.tabAt(mx, my) >= 0) {
            tab = chrome.tabAt(mx, my);
            return true;
        }
        return pressTry(mx, my, by) || pressFoot(mx, my) || pressPane(mx, my, by) || hands.press(mx, my, button, hasShiftDown());
    }

    private boolean pressTry(double mx, double my, int by) {
        if (!chrome.pressTry(mx, my, by)) {
            return false;
        }
        if (!bench.run().canRun()) {
            tell(say(KEY + "too_much_to_run"), InscriptionArt.RED);
        }
        return true;
    }

    private boolean pressPane(double mx, double my, int by) {
        if ((layout.wide() || tab == 1) && selectedPane.press(layout.selected(), mx, my, by)) {
            return true;
        }
        return (layout.wide() || tab == 2) && aboutPane.press(layout.about(), font, mx, my);
    }

    private boolean pressFoot(double mx, double my) {
        TableChrome.Foot foot = chrome.footAt(mx, my);
        if (foot == null) {
            return false;
        }
        switch (foot) {
            case UNDO -> bench.undo();
            case REDO -> bench.redo();
            case PRESETS -> list = TableDesigns.open(bench, this::tell);
            case COPY -> copyText();
            case PASTE -> pasteText();
            case CLEAR -> bench.edit(Design.empty(bench.plate()));
            case ENGRAVE -> engrave();
        }
        return true;
    }

    private void copyText() {
        minecraft.keyboardHandler.setClipboard(DesignText.write(bench.drawing()));
        tell(say(KEY + "copied"), InscriptionArt.NEAR);
    }

    private void pasteText() {
        DesignText.Read read = DesignText.read(minecraft.keyboardHandler.getClipboard());
        if (!read.ok()) {
            tell(say(KEY + "paste." + read.problem().name().toLowerCase(Locale.ROOT)), InscriptionArt.RED);
            return;
        }
        hands.forget();
        com.efkrdnz.magical.inscription.core.RuneFit fit = bench.receive(read.drawing());
        tell(read.dropped() == 0 ? say(KEY + "pasted") : say(KEY + "pasted_some", read.dropped()),
                read.dropped() == 0 ? InscriptionArt.NEAR : InscriptionArt.AMBER);
        runes(fit);
    }

    /** What laying a design did to a forged weapon's runes, said over whatever was said before it. */
    private void runes(com.efkrdnz.magical.inscription.core.RuneFit fit) {
        String words = RuneFitWords.say(fit);
        if (!words.isEmpty()) {
            tell(words, RuneFitWords.warns(fit) ? InscriptionArt.RED : InscriptionArt.AMBER);
        }
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return chisel == null && list == null && hands.drag(mx, my, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return hands.release();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int by = (int) Math.signum(sy);
        if (chisel != null || by == 0 || hands.busy()) {
            return true;
        }
        if (list != null) {
            list.wheel(sy);
        } else if (InscriptionArt.in(layout.palette(), mx, my)) {
            int now = bench.pen() ? TableTools.PEN : bench.hand() == null ? 0 : bench.hand().kind().ordinal() + 1;
            hands.take(Math.floorMod(now - by, TableTools.count()));
        } else if (view.over(mx, my)) {
            hands.wheel(mx, my, by, hasControlDown(), layout.fit(bench.plate()));
        } else if (!chrome.wheelTop(mx, my, by)
                && !((layout.wide() || tab == 1) && selectedPane.wheel(layout.selected(), mx, my, by))
                && InscriptionArt.in(layout.reading(), mx, my) && (layout.wide() || tab == 0)) {
            readingPane.wheel(sy);
        }
        return true;
    }

    // ------------------------------------------------------------------ the keys

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            escape();
            return true;
        }
        if (chisel != null || list != null || hands.busy()) {
            return true;
        }
        if (aboutPane.naming()) {
            naming(key);
            return true;
        }
        if (hasControlDown()) {
            return control(key) || super.keyPressed(key, scan, modifiers);
        }
        if (hands.writes()) {
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                hands.back();
            } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                hands.forget();
            }
            return true;
        }
        return plain(key) || super.keyPressed(key, scan, modifiers);
    }

    private void escape() {
        if (asked) {
            return;
        }
        if (chisel != null) {
            chisel = null;
        } else if (list != null) {
            list = null;
        } else if (aboutPane.naming()) {
            aboutPane.named(false);
        } else if (!hands.drop()) {
            onClose();
        }
    }

    private void naming(int key) {
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            aboutPane.backspace();
        } else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            aboutPane.named(true);
        }
    }

    private boolean control(int key) {
        switch (key) {
            case GLFW.GLFW_KEY_Z -> {
                if (hasShiftDown()) {
                    bench.redo();
                } else {
                    bench.undo();
                }
            }
            case GLFW.GLFW_KEY_Y -> bench.redo();
            case GLFW.GLFW_KEY_A -> bench.selectAll(java.util.stream.IntStream.range(0, bench.plate().cells()).boxed().collect(Collectors.toSet()));
            case GLFW.GLFW_KEY_C -> copy();
            case GLFW.GLFW_KEY_V -> paste();
            default -> {
                return false;
            }
        }
        return true;
    }

    /** What is selected, or all of it as text when nothing is. */
    private void copy() {
        if (bench.selection().isEmpty()) {
            copyText();
        } else {
            bench.copySelection();
            tell(say(KEY + "lifted", bench.selection().size()), InscriptionArt.NEAR);
        }
    }

    private void paste() {
        if (bench.clip() != null) {
            hands.paste();
        } else {
            pasteText();
        }
    }

    private boolean plain(int key) {
        double mx = minecraft.mouseHandler.xpos() * width / minecraft.getWindow().getScreenWidth();
        double my = minecraft.mouseHandler.ypos() * height / minecraft.getWindow().getScreenHeight();
        int tool = TableTools.byKey(key);
        if (tool >= 0) {
            hands.take(tool);
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_R -> hands.turn(mx, my);
            case GLFW.GLFW_KEY_F -> hands.flip(mx, my);
            case GLFW.GLFW_KEY_SPACE -> bench.run().toggle();
            case GLFW.GLFW_KEY_DELETE, GLFW.GLFW_KEY_BACKSPACE -> bench.scrapeSelection();
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(char typed, int modifiers) {
        if (chisel != null || list != null) {
            return true;
        }
        if (aboutPane.naming()) {
            aboutPane.type(typed);
            return true;
        }
        return hands.write(typed) || super.charTyped(typed, modifiers);
    }

    @Override
    public void onClose() {
        aboutPane.named(true);
        bench.run().reset();
        bench.expect(false);
        super.onClose();
    }
}
