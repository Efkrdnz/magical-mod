package com.efkrdnz.magical.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.inscription.core.DesignFile;
import com.efkrdnz.magical.inscription.core.Preset;
import com.efkrdnz.magical.inscription.examples.ExampleShelf;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** However many examples a server's packs hold, what is sent is a payload a client will take. */
class InscriptionExamplesPayloadTest {
    private static List<ExampleShelf.Shelved> shelf(int count, int padding) {
        List<ExampleShelf.Shelved> out = new ArrayList<>();
        String text = "─".repeat(padding);
        for (int i = 0; i < count; i++) {
            DesignFile.Entry entry = new DesignFile.Entry("e" + i, Preset.SPARK_EDGE.drawing(), "", List.of());
            out.add(new ExampleShelf.Shelved(entry, text));
        }
        return out;
    }

    @Test
    void aSmallShelfGoesWhole() {
        InscriptionExamplesPayload payload = InscriptionExamplesPayload.of(shelf(61, 600));
        assertEquals(61, payload.keys().size());
        assertEquals(61, payload.texts().size());
    }

    @Test
    void aShelfTooBigToSendIsCutShortUnderTheLimit() {
        InscriptionExamplesPayload payload = InscriptionExamplesPayload.of(shelf(ExampleShelf.MAX, 20_000));
        assertTrue(payload.keys().size() < ExampleShelf.MAX, "something is left out");
        assertTrue(payload.keys().size() > 0, "but not everything");
        int bytes = payload.texts().stream().mapToInt(InscriptionExamplesPayload::utf8).sum();
        assertTrue(bytes <= InscriptionExamplesPayload.MAX_BYTES, bytes + " bytes");
    }
}
