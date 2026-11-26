package com.efkrdnz.magical.inscription;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.efkrdnz.magical.inscription.core.DesignText;
import com.efkrdnz.magical.inscription.core.Drawing;
import com.efkrdnz.magical.inscription.core.Flourish;
import com.efkrdnz.magical.inscription.core.Preset;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

class DrawingCodecTest {
    private static Drawing across(Drawing drawing) {
        ByteBuf buf = Unpooled.buffer();
        DrawingCodec.STREAM.encode(buf, drawing);
        Drawing back = DrawingCodec.STREAM.decode(buf);
        assertEquals(0, buf.readableBytes(), "everything written is read");
        return back;
    }

    @Test
    void everyPresetCrossesTheWireWhole() {
        for (Preset preset : Preset.values()) {
            Drawing drawing = preset.drawing();
            Drawing back = across(drawing);
            assertEquals(DesignText.write(drawing), DesignText.write(back), preset.key());
            assertEquals(drawing.flourish(), back.flourish(), preset.key());
        }
    }

    @Test
    void theEdgeOfAFlourishCrossesToo() {
        Drawing drawing = Preset.SPARK_EDGE.drawing().written(new Flourish("UNDER THE EDGE", Flourish.Edge.BOTTOM));
        assertEquals(drawing.flourish(), across(drawing).flourish());
    }
}
