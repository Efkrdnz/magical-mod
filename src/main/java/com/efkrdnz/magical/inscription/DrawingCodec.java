package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Design;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Facing;
import com.efkrdnz.magical.inscription.core.Flourish;
import com.efkrdnz.magical.inscription.core.Mark;
import com.efkrdnz.magical.inscription.core.MarkKind;
import com.efkrdnz.magical.inscription.core.PlateKind;
import com.efkrdnz.magical.inscription.core.Spell;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A drawing on the wire. Counted before it is read, so a forged one costs nothing: past a cap it is not
 * a drawing at all. What is inside the caps is repaired by the marks themselves.
 */
public final class DrawingCodec {
    private static final StreamCodec<ByteBuf, String> NAME = ByteBufCodecs.stringUtf8(Drawing.MAX_NAME * 4);
    private static final StreamCodec<ByteBuf, String> ID = ByteBufCodecs.stringUtf8(Spell.MAX_ID_LENGTH);
    private static final StreamCodec<ByteBuf, String> FLOURISH = ByteBufCodecs.stringUtf8(Flourish.MAX_TEXT * 4);

    public static final StreamCodec<ByteBuf, Drawing> STREAM = StreamCodec.of(DrawingCodec::write, DrawingCodec::read);

    private DrawingCodec() {
    }

    private static void write(ByteBuf buf, Drawing drawing) {
        Design design = drawing.design();
        PlateKind plate = design.plate();
        NAME.encode(buf, drawing.name());
        buf.writeMedium(drawing.light());
        FLOURISH.encode(buf, drawing.flourish().text());
        buf.writeByte(drawing.flourish().edge().ordinal());
        buf.writeByte(plate.ordinal());
        List<Integer> cut = new ArrayList<>();
        for (int cell = 0; cell < plate.cells() && cut.size() < Design.MAX_CELLS; cell++) {
            if (design.at(cell) != null) {
                cut.add(cell);
            }
        }
        buf.writeByte(cut.size());
        for (int cell : cut) {
            Mark mark = design.at(cell);
            buf.writeByte(cell);
            buf.writeByte(mark.kind().ordinal() | mark.facing().ordinal() << 4 | (mark.flag() ? 0x40 : 0));
            buf.writeByte(mark.value());
            if (mark.is(MarkKind.CASTER)) {
                writeSpell(buf, mark.spell());
            }
        }
    }

    private static void writeSpell(ByteBuf buf, Spell spell) {
        buf.writeByte(spell.kind().ordinal() | spell.from().ordinal() << 1 | spell.at().ordinal() << 3);
        buf.writeByte(spell.ids().size());
        spell.ids().forEach(id -> ID.encode(buf, id));
    }

    private static Drawing read(ByteBuf buf) {
        String name = NAME.decode(buf);
        int light = buf.readUnsignedMedium();
        String written = FLOURISH.decode(buf);
        Flourish flourish = new Flourish(written, Flourish.Edge.values()[buf.readUnsignedByte() & 1]);
        int kind = buf.readUnsignedByte();
        int cut = buf.readUnsignedByte();
        if (kind >= PlateKind.values().length || cut > Design.MAX_CELLS) {
            throw new DecoderException("not a drawing: plate " + kind + ", " + cut + " cells");
        }
        PlateKind plate = PlateKind.values()[kind];
        Mark[] marks = new Mark[plate.cells()];
        int parts = 0;
        for (int i = 0; i < cut; i++) {
            int cell = buf.readUnsignedByte();
            Mark mark = readMark(buf);
            parts += mark.kind().metal() ? 0 : 1;
            if (parts > Design.MAX_PARTS) {
                throw new DecoderException("not a drawing: too many parts");
            }
            if (cell < marks.length) {
                marks[cell] = mark;
            }
        }
        return new Drawing(Design.of(plate, marks), name, light, flourish);
    }

    private static Mark readMark(ByteBuf buf) {
        int head = buf.readUnsignedByte();
        int value = buf.readUnsignedByte();
        int kind = head & 15;
        if (kind >= MarkKind.values().length) {
            throw new DecoderException("not a mark: " + kind);
        }
        MarkKind mark = MarkKind.values()[kind];
        Spell spell = mark == MarkKind.CASTER ? readSpell(buf) : null;
        return new Mark(mark, Facing.of(head >> 4 & 3), value, (head & 0x40) != 0, spell);
    }

    private static Spell readSpell(ByteBuf buf) {
        int head = buf.readUnsignedByte();
        int count = buf.readUnsignedByte();
        if (count > Spell.MAX_VERSES) {
            throw new DecoderException("not a spell: " + count + " verses");
        }
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ids.add(ID.decode(buf));
        }
        return new Spell(Spell.Kind.values()[head & 1], ids, Spell.From.values()[Math.min(head >> 1 & 3, Spell.From.values().length - 1)],
                Spell.At.values()[Math.min(head >> 3 & 7, Spell.At.values().length - 1)]);
    }
}
