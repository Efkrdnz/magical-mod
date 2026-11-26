package com.efkrdnz.magical.client.inscription;

import com.efkrdnz.magical.inscription.Inscription;
import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Circuit;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.Part;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws the grooves, and the charge in them. The charge is drawn as a beacon's beam is: without light and
 * without blending, and into the depth, so it does not matter whether the item is drawn before it or after.
 */
final class PlateLight {
    /** How wide a line is, in cells: a picture in the inventory has no room for a fine one. */
    static final float FINE = 0.30F;
    static final float COARSE = 0.85F;

    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final int GROOVE = 0x12161E;
    private static final int SCORCH = 0x060405;
    private static final int EMBER = 0x9A3412;
    private static final int FLASH = 0xFFFFFF;
    /** Elv-ish is inlaid, in a pale gilt that reads on any plate. */
    private static final int INLAY = 0xD8B868;
    private static final float INLAY_WIDE = 0.55F;
    private static final float GROOVE_UP = 0.004F;
    private static final float LIGHT_UP = 0.008F;
    private static final float BEAD_UP = 0.012F;

    private PlateLight() {
    }

    /** One draw of it: where the plate is, and how bright the world is there. */
    private record Pen(PoseStack.Pose pose, PlateFrame frame, VertexConsumer out, int light) {
    }

    static void draw(PlateMesh mesh, PlateFrame frame, Inscription inscription, Charge charge, float fine, PoseStack poses,
            MultiBufferSource buffers, int light) {
        float width = fine * mesh.placement().cell();
        ClientInscriptions.Live live = ClientInscriptions.of(inscription.id());
        Pen grooves = new Pen(poses.last(), frame, buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE)), light);
        for (PlateMesh.Line line : mesh.lines()) {
            boolean black = charge.scorched().contains(line.cell());
            line(grooves, line, black ? width * 1.8F : width, GROOVE_UP, black ? SCORCH : GROOVE);
        }
        for (PlateMesh.Line line : mesh.inlay()) {
            line(grooves, line, width * INLAY_WIDE, GROOVE_UP, INLAY);
        }
        int rgb = inscription.drawing().light();
        Pen glow = new Pen(poses.last(), frame, buffers.getBuffer(RenderType.beaconBeam(WHITE, false)), LightTexture.FULL_BRIGHT);
        double now = runeTime();
        for (PlateMesh.Line line : mesh.lines()) {
            Mark mark = mesh.circuit().design().at(line.cell());
            if (mark != null && mark.is(com.efkrdnz.magical.inscription.core.MarkKind.RUNE)
                    && !charge.scorched().contains(line.cell())) {
                // A forge rune burns in its own drifting colour, brighter with charge in it.
                float lit = bright(mesh, charge, live, line.cell());
                int own = com.efkrdnz.magical.inscription.core.RuneGlow.colour(mark.value(), now, line.cell());
                float shine = Math.max(lit, 0.45F + 0.35F * com.efkrdnz.magical.inscription.core.RuneGlow.breath(now, line.cell()));
                line(glow, line, width, LIGHT_UP, mix(GROOVE, own, shine));
                continue;
            }
            float bright = bright(mesh, charge, live, line.cell());
            if (bright > 0.0F) {
                line(glow, line, width, LIGHT_UP, mix(mix(GROOVE, rgb, bright), FLASH, 0.25F * bright));
            }
            if (charge.scorched().contains(line.cell())) {
                line(glow, line, width * 0.5F, LIGHT_UP, EMBER);
            }
            float flash = live == null ? 0.0F : live.flash(line.cell());
            if (flash > 0.0F) {
                line(glow, line, width * (1.0F + flash), BEAD_UP, mix(rgb, FLASH, flash));
            }
        }
        if (live != null) {
            float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
            live.beads().forEach(bead -> bead(glow, mesh.placement(), bead, partial, mix(rgb, FLASH, 0.75F)));
        }
    }

    /** The clock forge runes shimmer by: the wall clock in ticks, or the still frame. */
    private static double runeTime() {
        boolean reduced = com.efkrdnz.magical.client.hud.MagicalClientConfig.SPEC.isLoaded()
                && com.efkrdnz.magical.client.hud.MagicalClientConfig.REDUCED_MOTION.get();
        return com.efkrdnz.magical.inscription.core.RuneGlow.time(net.minecraft.Util.getMillis() / 50.0D, reduced);
    }

    /** How bright what is in this cell is: a full slot, a lit line, or nothing. */
    private static float bright(PlateMesh mesh, Charge charge, ClientInscriptions.Live live, int cell) {
        Circuit circuit = mesh.circuit();
        Mark mark = circuit.design().at(cell);
        if (mark == null) {
            return 0.0F;
        }
        Part part = circuit.partAt(cell);
        if (part != null && part.holdsSlots()) {
            return slot(part, charge, cell);
        }
        if (live == null) {
            return 0.0F;
        }
        if (mark.kind().metal()) {
            return live.lit(circuit.netAt(cell)) ? 1.0F : 0.0F;
        }
        return part != null && (live.lit(part.out()) || live.lit(part.in())) ? 0.8F : 0.0F;
    }

    /** The slot nearest the way out fills first and is the first to go. */
    private static float slot(Part part, Charge charge, int cell) {
        List<Integer> cells = part.cells();
        int fromOut = cells.size() - 1 - cells.indexOf(cell);
        int full = charge.full(part);
        return fromOut < full ? 1.0F : fromOut == full ? charge.filling(part) * 0.7F : 0.0F;
    }

    private static void bead(Pen pen, PlatePlacement placement, ClientInscriptions.Bead bead, float partial, int rgb) {
        List<Integer> cells = bead.cells();
        float along = bead.along(partial);
        int from = Mth.clamp(Mth.floor(along), 0, cells.size() - 1);
        int to = Math.min(cells.size() - 1, from + 1);
        int a = cells.get(from);
        int b = cells.get(to);
        if (a >= placement.plate().cells() || b >= placement.plate().cells() || !placement.on(a) && !placement.on(b)) {
            return;
        }
        float t = Mth.clamp(along - from, 0.0F, 1.0F);
        float x = Mth.lerp(t, placement.x(a, 0.5F, 0.5F), placement.x(b, 0.5F, 0.5F));
        float y = Mth.lerp(t, placement.y(a, 0.5F, 0.5F), placement.y(b, 0.5F, 0.5F));
        float r = placement.cell() * 0.55F;
        line(pen, new PlateMesh.Line(a, x - r, y, x + r, y), r * 2.0F, BEAD_UP, rgb);
    }

    /** A line on the front of the plate, and on its back if it has one. */
    private static void line(Pen pen, PlateMesh.Line line, float width, float up, int rgb) {
        float dx = line.x1() - line.x0();
        float dy = line.y1() - line.y0();
        float length = Mth.sqrt(dx * dx + dy * dy);
        if (length < 1.0E-5F) {
            return;
        }
        float ox = dx / length * width * 0.3F;
        float oy = dy / length * width * 0.3F;
        float px = -dy / length * width * 0.5F;
        float py = dx / length * width * 0.5F;
        float[] x = {line.x0() - ox + px, line.x1() + ox + px, line.x1() + ox - px, line.x0() - ox - px};
        float[] y = {line.y0() - oy + py, line.y1() + oy + py, line.y1() + oy - py, line.y0() - oy - py};
        int argb = 0xFF000000 | rgb;
        for (int i = 0; i < 4; i++) {
            vertex(pen, x[i], y[i], pen.frame().half() + up, argb, 1.0F);
        }
        for (int i = 3; i >= 0 && pen.frame().back(); i--) {
            vertex(pen, x[i], y[i], -pen.frame().half() - up, argb, -1.0F);
        }
    }

    private static void vertex(Pen pen, float u, float v, float out, int argb, float facing) {
        PlateFrame f = pen.frame();
        float nx = f.normalX();
        float ny = f.normalY();
        float nz = f.normalZ();
        pen.out().addVertex(pen.pose(), f.x() + f.rightX() * u + f.downX() * v + nx * out, f.y() + f.rightY() * u + f.downY() * v + ny * out,
                        f.z() + f.rightZ() * u + f.downZ() * v + nz * out)
                .setColor(argb).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(pen.light())
                .setNormal(pen.pose(), nx * facing, ny * facing, nz * facing);
    }

    private static int mix(int from, int to, float t) {
        float k = Mth.clamp(t, 0.0F, 1.0F);
        int r = Math.round(Mth.lerp(k, from >> 16 & 0xFF, to >> 16 & 0xFF));
        int g = Math.round(Mth.lerp(k, from >> 8 & 0xFF, to >> 8 & 0xFF));
        int b = Math.round(Mth.lerp(k, from & 0xFF, to & 0xFF));
        return r << 16 | g << 8 | b;
    }
}
