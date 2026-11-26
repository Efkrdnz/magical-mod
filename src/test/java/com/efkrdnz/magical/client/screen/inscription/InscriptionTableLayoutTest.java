package com.efkrdnz.magical.client.screen.inscription;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.client.screen.CodexLayout.Rect;
import com.efkrdnz.magical.inscription.core.PlateKind;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class InscriptionTableLayoutTest {
    private static List<InscriptionTableLayout> sizes() {
        List<InscriptionTableLayout> sizes = new ArrayList<>();
        for (int w = 320; w <= 960; w += 20) {
            for (int h = 240; h <= 540; h += 15) {
                sizes.add(new InscriptionTableLayout(w, h));
            }
        }
        return sizes;
    }

    private static boolean apart(Rect a, Rect b) {
        return a.x() + a.w() <= b.x() || b.x() + b.w() <= a.x() || a.y() + a.h() <= b.y() || b.y() + b.h() <= a.y();
    }

    @Test
    void nothingIsOnAnythingElseAndAllOfItIsOnTheScreen() {
        for (InscriptionTableLayout layout : sizes()) {
            for (int tab = 0; tab < InscriptionTableLayout.TABS; tab++) {
                List<Rect> shown = layout.shown(tab);
                for (int i = 0; i < shown.size(); i++) {
                    Rect rect = shown.get(i);
                    assertTrue(rect.x() >= 0 && rect.y() >= 0 && rect.x() + rect.w() <= layout.width()
                            && rect.y() + rect.h() <= layout.height() && rect.w() > 0 && rect.h() > 0, layout + " " + rect);
                    for (int j = i + 1; j < shown.size(); j++) {
                        assertTrue(apart(rect, shown.get(j)), layout + " " + rect + " " + shown.get(j));
                    }
                }
            }
        }
    }

    @Test
    void everyPlateFitsWhereItLies() {
        for (InscriptionTableLayout layout : sizes()) {
            for (PlateKind kind : PlateKind.values()) {
                int cell = layout.fit(kind);
                assertTrue(cell * kind.width() <= layout.plate().w() && cell * kind.height() <= layout.plate().h(),
                        layout + " " + kind + " at " + cell);
            }
        }
    }

    @Test
    void thereIsRoomToSayThings() {
        for (InscriptionTableLayout layout : sizes()) {
            assertTrue(layout.reading().h() >= 5 * 10, layout.toString());
            assertTrue(InscriptionTableLayout.rows(layout.selected()) >= 10, layout + " " + InscriptionTableLayout.rows(layout.selected()));
            assertTrue(InscriptionTableLayout.rows(layout.about()) >= 6, layout.toString());
            assertTrue(layout.contactsShown() >= 2, layout.toString());
            assertTrue(layout.itemsShown() >= 9, layout.toString());
        }
    }

    @Test
    void rowsStayInTheirPane() {
        for (InscriptionTableLayout layout : sizes()) {
            for (Rect pane : List.of(layout.selected(), layout.about())) {
                Rect last = null;
                for (int i = 0; i < InscriptionTableLayout.rows(pane); i++) {
                    Rect row = InscriptionTableLayout.row(pane, i);
                    assertTrue(row.x() >= pane.x() && row.x() + row.w() <= pane.x() + pane.w()
                            && row.y() + row.h() <= pane.y() + pane.h(), layout + " " + row);
                    assertFalse(last != null && !apart(last, row));
                    last = row;
                }
            }
        }
    }
}
